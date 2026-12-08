package me.rauldoq.geoAnarchy.game;

import me.rauldoq.geoAnarchy.GeoAnarchy;
import me.rauldoq.geoAnarchy.config.Messages;
import me.rauldoq.geoAnarchy.country.Countries;
import me.rauldoq.geoAnarchy.country.Country;
import me.rauldoq.geoAnarchy.economy.Economy;
import me.rauldoq.geoAnarchy.storage.Database;
import me.rauldoq.geoAnarchy.storage.Database.Bounty;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import java.util.logging.Level;

/**
 * t61: bounties. {@code /recompensa <jogador> <valor>} takes the money from the poster now (it leaves the economy) and
 * puts it on the target's head; posts on one player add up. When the target dies to a player, the killer gets all of
 * it, unless he is in the target's country, its nation or an allied country: then it stays. A post nobody collected in
 * some days goes back to its poster, minus a fee (that part leaves the economy). Staff: /recompensa remover (in full).
 * <p>
 * Money moves as GeoAnarchy's other payments: a post is saved before its money is taken with a key the economy keeps
 * ({@code takeOnce}), so a failure in between is finished by {@link #tidy}; a payout or a return becomes "owed" money
 * in the same database step that removes the bounty, and {@code OwedRefunds} gives it ({@code giveOnce}), again every
 * five minutes until it works. Server thread only.
 */
public final class Bounties implements TabExecutor, Listener {

    private static final long DAY_MILLIS = 86_400_000L;

    /** recompensas.yml: the least a post may be, from what it is announced, the days it lasts, the fee on a return. */
    record Rules(long minCents, long announceCents, int days, int feePercent) {
    }

    enum Result { POSTED, TOO_LOW, SELF, OWN_COUNTRY, NOT_ENOUGH, NO_ECONOMY }

    private final GeoAnarchy plugin;
    private final Database database;
    private final Supplier<Economy> economy;
    private final Supplier<Countries> countries;
    private final LongSupplier clock;
    private final Runnable payOwed;
    private final Supplier<Rules> rules;
    private File file;
    private long loadedAt = -1;
    private Rules loaded;

    public Bounties(GeoAnarchy plugin) {
        this(plugin, plugin.database(), plugin::economy, plugin::countries, System::currentTimeMillis,
                plugin.owedRefunds(), null);
    }

    Bounties(GeoAnarchy plugin, Database database, Supplier<Economy> economy, Supplier<Countries> countries,
             LongSupplier clock, Runnable payOwed, Supplier<Rules> rules) {
        this.plugin = plugin;
        this.database = database;
        this.economy = economy;
        this.countries = countries;
        this.clock = clock;
        this.payOwed = payOwed;
        this.rules = rules != null ? rules : this::fromFile;
        if (plugin != null) {
            file = new File(plugin.getDataFolder(), "recompensas.yml");
            if (!file.exists()) {
                plugin.saveResource(file.getName(), false);
            }
        }
    }

    private Rules fromFile() {
        if (file.lastModified() != loadedAt) {
            loadedAt = file.lastModified();
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
            loaded = new Rules(Math.round(Math.max(0.01, yaml.getDouble("minimo", 500)) * 100),
                    Math.round(Math.max(0, yaml.getDouble("anuncio", 1000)) * 100),
                    Math.max(1, yaml.getInt("dias", 7)), Math.max(0, Math.min(100, yaml.getInt("taxa", 10))));
        }
        return loaded;
    }

    private static String key(long id) {
        return "geoanarchy:bounty:" + id;
    }

    // ---- The rules ----

    /** A post: checked, saved, then its money taken. */
    Result post(UUID poster, UUID target, String targetName, long cents) {
        Economy money = economy.get();
        if (!money.available()) {
            return Result.NO_ECONOMY;
        }
        if (cents < rules.get().minCents()) {
            return Result.TOO_LOW;
        }
        if (poster.equals(target)) {
            return Result.SELF;
        }
        List<String> mine = countries.get().of(poster).stream().map(Country::id).toList();
        if (countries.get().of(target).stream().anyMatch(country -> mine.contains(country.id()))) {
            return Result.OWN_COUNTRY;
        }
        if (money.geoBalance(poster) < cents) {
            return Result.NOT_ENOUGH;
        }
        long id = database.addBounty(target, targetName, poster, cents, clock.getAsLong());
        if (!money.takeOnce(key(id), poster, cents, "Recompensa por " + targetName)) {
            database.dropBounty(id);
            return Result.NOT_ENOUGH;
        }
        database.openBounty(id); // should this fail, tidy() opens it: its money was taken
        return Result.POSTED;
    }

    /** Everything on a player's head, in cents. */
    long total(UUID target) {
        return database.bountiesOn(target).stream().mapToLong(Bounty::cents).sum();
    }

    /**
     * The target died to the killer. @return what the killer gets; 0 when there was nothing; minus the bounty when it
     * stays (the killer is of the target's side)
     */
    long claim(UUID target, UUID killer, String targetName) {
        List<Bounty> posts = database.bountiesOn(target);
        if (posts.isEmpty() || killer.equals(target)) {
            return 0;
        }
        if (countries.get().friends(killer, target)) {
            return -posts.stream().mapToLong(Bounty::cents).sum();
        }
        long paid = database.settleBounties(posts, killer, 100, "Recompensa: " + targetName, clock.getAsLong());
        payOwed.run();
        return paid;
    }

    /**
     * Every five minutes: posts a failure left half done are opened (their money was taken) or dropped (it was not),
     * and posts older than the rules' days go back to their posters, minus the fee. @return the posts given back
     */
    List<Bounty> tidy() {
        Economy money = economy.get();
        if (!money.available()) {
            return List.of();
        }
        for (Bounty post : database.unopenedBounties()) {
            if (money.paid(key(post.id()))) {
                database.openBounty(post.id());
            } else {
                database.dropBounty(post.id());
            }
        }
        Rules now = rules.get();
        List<Bounty> back = new ArrayList<>();
        for (Bounty post : database.bountiesBefore(clock.getAsLong() - now.days() * DAY_MILLIS)) {
            database.settleBounties(List.of(post), null, 100 - now.feePercent(), "Recompensa devolvida: " + post.targetName(), clock.getAsLong());
            back.add(post);
        }
        if (!back.isEmpty()) {
            payOwed.run();
        }
        return back;
    }

    /** Staff: every bounty on the target goes back to its poster in full. @return the cents given back */
    long remove(UUID target) {
        long back = database.settleBounties(database.bountiesOn(target), null, 100, "Recompensa removida pela equipe", clock.getAsLong());
        payOwed.run();
        return back;
    }

    // ---- The server side ----

    /** Every five minutes (and once after the start). */
    public void run() {
        try {
            Rules now = rules.get();
            for (Bounty post : tidy()) {
                Player poster = Bukkit.getPlayer(post.poster());
                if (poster != null) {
                    plugin.messages().send(poster, "bounty-expired", "player", post.targetName(), "days", String.valueOf(now.days()),
                            "amount", economy.get().geos(post.cents() * (100 - now.feePercent()) / 100), "fee", String.valueOf(now.feePercent()));
                }
            }
        } catch (RuntimeException error) {
            plugin.getLogger().log(Level.WARNING, "Bounties: the check failed; trying again in five minutes.", error);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getPlayer();
        Player killer = victim.getKiller();
        if (killer == null || killer.equals(victim)) {
            return;
        }
        try {
            long got = claim(victim.getUniqueId(), killer.getUniqueId(), victim.getName());
            Messages texts = plugin.messages();
            String amount = economy.get().geos(Math.abs(got));
            if (got > 0) {
                texts.send(killer, "bounty-claimed", "player", victim.getName(), "amount", amount);
                if (got >= rules.get().announceCents()) {
                    Bukkit.getServer().sendMessage(texts.game("bounty-claimed-all", "killer", killer.getName(),
                            "player", victim.getName(), "amount", amount));
                }
            } else if (got < 0) {
                texts.send(killer, "bounty-kept", "player", victim.getName(), "amount", amount);
            }
        } catch (RuntimeException error) {
            // nothing moved (the database step is all or nothing): the bounty stays on the head
            plugin.getLogger().log(Level.WARNING, "Bounties: could not pay the bounty on " + victim.getName() + "; it stays.", error);
        }
    }

    /** /recompensa: the top 10; /recompensa <jogador> <valor>: a post; /recompensa remover <jogador>: staff. */
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        Messages texts = plugin.messages();
        Economy money = economy.get();
        Rules now = rules.get();
        if (args.length == 0) {
            List<Database.BountyTotal> top = database.bountyTop(10);
            texts.send(sender, top.isEmpty() ? "bounty-top-empty" : "bounty-top-head");
            for (int i = 0; i < top.size(); i++) {
                texts.send(sender, "bounty-top-line", "rank", String.valueOf(i + 1), "player", top.get(i).name(),
                        "amount", money.geos(top.get(i).cents()));
            }
            return true;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("remover") && sender.hasPermission("geoanarchy.recompensa.remover")) {
            OfflinePlayer target = Bukkit.getOfflinePlayerIfCached(args[1]);
            long back = target == null ? 0 : remove(target.getUniqueId());
            texts.send(sender, back > 0 ? "bounty-removed" : "bounty-none", "player", args[1], "amount", money.geos(back));
            return true;
        }
        if (args.length != 2) {
            texts.send(sender, "bounty-usage", "min", money.geos(now.minCents()));
            return true;
        }
        if (!(sender instanceof Player poster)) {
            texts.send(sender, "players-only");
            return true;
        }
        OfflinePlayer target = Bukkit.getOfflinePlayerIfCached(args[0]);
        OptionalLong cents = money.parse(args[1]);
        if (target == null || target.getName() == null) {
            texts.send(sender, "bounty-unknown", "player", args[0]);
            return true;
        }
        if (cents.isEmpty()) {
            texts.send(sender, "bounty-bad-amount", "typed", args[1]);
            return true;
        }
        String amount = money.geos(cents.getAsLong());
        Result result;
        try {
            result = post(poster.getUniqueId(), target.getUniqueId(), target.getName(), cents.getAsLong());
        } catch (RuntimeException error) {
            plugin.getLogger().log(Level.WARNING, "Bounties: a post on " + target.getName() + " failed.", error);
            texts.send(sender, "bounty-error");
            return true;
        }
        switch (result) {
            case POSTED -> {
                String total = money.geos(total(target.getUniqueId()));
                texts.send(sender, "bounty-posted", "player", target.getName(), "amount", amount, "total", total,
                        "days", String.valueOf(now.days()), "fee", String.valueOf(now.feePercent()));
                if (cents.getAsLong() >= now.announceCents()) {
                    Bukkit.getServer().sendMessage(texts.game("bounty-announce", "player", target.getName(), "amount", amount, "total", total));
                }
            }
            case TOO_LOW -> texts.send(sender, "bounty-too-low", "min", money.geos(now.minCents()));
            case SELF -> texts.send(sender, "bounty-self");
            case OWN_COUNTRY -> texts.send(sender, "bounty-own-country", "player", target.getName());
            case NOT_ENOUGH -> texts.send(sender, "bounty-not-enough", "amount", amount, "balance", money.geos(money.geoBalance(poster.getUniqueId())));
            case NO_ECONOMY -> texts.send(sender, "bounty-no-economy");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            Bukkit.getOnlinePlayers().forEach(player -> options.add(player.getName()));
            if (sender.hasPermission("geoanarchy.recompensa.remover")) {
                options.add("remover");
            }
        } else if (args.length == 2 && !args[0].equalsIgnoreCase("remover")) {
            Collections.addAll(options, "500", "1000", "5000");
        } else if (args.length == 2) {
            database.bountyTop(10).forEach(total -> options.add(total.name()));
        }
        String typed = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        options.removeIf(option -> !option.toLowerCase(Locale.ROOT).startsWith(typed));
        return options;
    }
}
