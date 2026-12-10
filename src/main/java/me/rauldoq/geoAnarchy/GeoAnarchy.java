package me.rauldoq.geoAnarchy;

import me.rauldoq.geoAnarchy.alerts.AlertService;
import me.rauldoq.geoAnarchy.alerts.Prefs;
import me.rauldoq.geoAnarchy.bot.ActionCommands;
import me.rauldoq.geoAnarchy.bot.Bot;
import me.rauldoq.geoAnarchy.bot.InfoCommands;
import me.rauldoq.geoAnarchy.bot.LinkCommands;
import me.rauldoq.geoAnarchy.bot.NotifyCommand;
import me.rauldoq.geoAnarchy.bot.PainelCommand;
import me.rauldoq.geoAnarchy.bot.PublishUpdateCommand;
import me.rauldoq.geoAnarchy.bot.UpdateNotifications;
import me.rauldoq.geoAnarchy.config.Messages;
import me.rauldoq.geoAnarchy.config.Settings;
import me.rauldoq.geoAnarchy.country.Countries;
import me.rauldoq.geoAnarchy.country.GeoCountriesHook;
import me.rauldoq.geoAnarchy.economy.Economy;
import me.rauldoq.geoAnarchy.economy.GeoEconomyBridge;
import me.rauldoq.geoAnarchy.economy.OwedRefunds;
import me.rauldoq.geoAnarchy.economy.Payments;
import me.rauldoq.geoAnarchy.chat.ChatTags;
import me.rauldoq.geoAnarchy.chat.GeoPlaceholders;
import me.rauldoq.geoAnarchy.game.Coffee;
import me.rauldoq.geoAnarchy.game.Drunk;
import me.rauldoq.geoAnarchy.game.GameCommands;
import me.rauldoq.geoAnarchy.game.JoinListener;
import me.rauldoq.geoAnarchy.game.PlayerMode;
import me.rauldoq.geoAnarchy.game.Ranks;
import me.rauldoq.geoAnarchy.game.RunOnce;
import me.rauldoq.geoAnarchy.game.StoreDelivery;
import me.rauldoq.geoAnarchy.game.Supporters;
import me.rauldoq.geoAnarchy.game.VipOrders;
import me.rauldoq.geoAnarchy.game.VipService;
import me.rauldoq.geoAnarchy.game.Weekly;
import me.rauldoq.geoAnarchy.link.LinkService;
import me.rauldoq.geoAnarchy.storage.Database;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.logging.Level;

/**
 * GeoAnarchy: the server's Discord bot and small utilities.
 * <ul>
 *   <li><b>link</b>: a Minecraft account and a Discord account become one player.</li>
 *   <li><b>alerts</b>: private messages in Discord about your country (war, upkeep, invites).</li>
 *   <li><b>bot</b>: the Discord commands, buttons and panels.</li>
 *   <li><b>game</b>: the Minecraft commands (/vincular, /discord, /mapa, /ranks, VIP).</li>
 *   <li><b>country</b> and <b>economy</b>: the only places that talk to GeoCountries and GeoEconomy.</li>
 * </ul>
 * GeoCountries, GeoEconomy and even Discord are optional: whatever is missing switches its part off and the rest runs.
 */
public final class GeoAnarchy extends JavaPlugin {

    private volatile Settings settings;
    private volatile Messages messages;
    private final java.util.concurrent.ExecutorService bankWriter = java.util.concurrent.Executors.newSingleThreadExecutor();
    public java.util.concurrent.Executor bankWriter() { return bankWriter; }

    private Database database;
    private OwedRefunds owedRefunds;
    private LinkService links;
    private Prefs prefs;
    private AlertService alerts;
    private Bot bot;
    private Ranks ranks;
    private Weekly weekly;
    private VipService vips;
    private VipOrders vipOrders;
    private Supporters supporters;
    private Coffee coffee;
    private me.rauldoq.geoAnarchy.game.Dishes dishes;
    private Payments payments;
    private PlayerMode playerMode;
    private volatile Countries countries = Countries.NONE;
    private me.rauldoq.geoAnarchy.onboarding.Onboarding onboarding;
    private me.rauldoq.geoAnarchy.onboarding.Newcomers newcomers;
    private volatile Economy economy = Economy.NONE;
    private me.rauldoq.geoAnarchy.game.LoginSpot loginSpot;
    private me.rauldoq.geoAnarchy.game.WarCries warCries;
    private me.rauldoq.geoAnarchy.game.SeasonalEvents seasonalEvents;
    private me.rauldoq.geoAnarchy.game.SupplyDrops supplyDrops;
    private me.rauldoq.geoAnarchy.game.Missions missions;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadTexts();

        try {
            database = new Database(getDataFolder().toPath().resolve("geoanarchy.db"));
        } catch (SQLException error) {
            getLogger().log(Level.SEVERE, "Could not open geoanarchy.db. The plugin is switching itself off.", error);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        links = new LinkService(database, System::currentTimeMillis,
                settings.codeMinutes(), settings.maxAttempts(), settings.lockMinutes());
        prefs = new Prefs(database);
        alerts = new AlertService(links, prefs, System::currentTimeMillis);
        ranks = new Ranks(Ranks.server(), System::currentTimeMillis, System::nanoTime, () -> settings.ranksRefreshMinutes());
        vips = new VipService(command -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command));
        vipOrders = new VipOrders(getDataFolder().toPath().resolve("vip-orders.yml"));
        payments = new Payments(database, this::economy, this::messages, System::currentTimeMillis,
                () -> Math.round(settings.payDailyLimit() * 100), getLogger());
        owedRefunds = new OwedRefunds(database, this::economy, getLogger());

        // t146: the Ultra+ war cries, read when a war is declared (so before GeoCountries is connected)
        // t146: the blocked words for the war cry (and GeoUltra's /bio, its own copy); staff edit the file, read again when changed
        File words = new File(getDataFolder(), "palavras-bloqueadas.txt");
        if (!words.exists()) {
            saveResource(words.getName(), false);
        }
        warCries = new me.rauldoq.geoAnarchy.game.WarCries(new File(getDataFolder(), "war-cries.yml"), this::messages, getLogger(),
                new me.rauldoq.geoAnarchy.game.BlockedWords(words, getLogger()));
        bot = new Bot(this);
        alerts.setSender(bot);
        // t143: buyers in the store, and their Discord role
        supporters = new Supporters(getDataFolder().toPath().resolve("supporters.yml"),
                player -> links.byMinecraft(player).map(Database.Link::discord), bot::giveSupporterRole, getLogger());
        new LinkCommands(this, bot).register();
        new InfoCommands(this, bot).register();
        new ActionCommands(this, bot).register();
        new NotifyCommand(this, bot).register();
        bot.add(new PainelCommand());
        UpdateNotifications updates = new UpdateNotifications(getDataFolder().toPath(), getLogger());
        bot.add(updates);
        bot.add(new PublishUpdateCommand(updates));
        bot.addListener(updates);

        connectToOtherPlugins();

        // /geoanarchy playermode: staff play as regular players (their staff groups and op put aside meanwhile)
        playerMode = new PlayerMode(this);
        getServer().getPluginManager().registerEvents(playerMode, this);
        GameCommands commands = new GameCommands(this);
        for (String name : getDescription().getCommands().keySet()) {
            PluginCommand command = getCommand(name);
            if (command != null) {
                command.setExecutor(commands);
                command.setTabCompleter(commands);
            }
        }
        // t146: /gritodeguerra (/grito), and /ec's limits (never in combat, never on enemy land in a war)
        PluginCommand cry = getCommand("gritodeguerra");
        if (cry != null) {
            cry.setExecutor(warCries);
            cry.setTabCompleter(warCries);
        }
        // t61: /recompensa (/bounty): Geos on a player's head, paid to whoever kills them; checked every five minutes
        me.rauldoq.geoAnarchy.game.Bounties bounties = new me.rauldoq.geoAnarchy.game.Bounties(this);
        PluginCommand bounty = getCommand("recompensa");
        if (bounty != null) {
            bounty.setExecutor(bounties);
            bounty.setTabCompleter(bounties);
        }
        getServer().getPluginManager().registerEvents(bounties, this);
        Bukkit.getScheduler().runTaskTimer(this, bounties::run, 20L * 60, 20L * 300);
        getServer().getPluginManager().registerEvents(new me.rauldoq.geoAnarchy.game.EnderChestRule(this, this::messages, () -> countries), this);
        // t156: explosions never break blocks (Lands' old rule, now ours)
        getServer().getPluginManager().registerEvents(new me.rauldoq.geoAnarchy.game.Explosions(), this);
        // t179: road signs: "[Lisboa]" on a sign's first line shows the way and the distance (lugares.txt + countries)
        try {
            getServer().getPluginManager().registerEvents(new me.rauldoq.geoAnarchy.game.DirectionSigns(this::messages,
                    () -> countries, getResource("lugares.txt")), this);
        } catch (java.io.IOException | RuntimeException error) {
            getLogger().log(Level.WARNING, "Direction signs are off: lugares.txt could not be read.", error);
        }
        getServer().getPluginManager().registerEvents(new JoinListener(this), this);
        // a new player's first minutes: the continent they start on, then the guide book
        onboarding = me.rauldoq.geoAnarchy.onboarding.Onboarding.create(this);
        if (onboarding != null) {
            getServer().getPluginManager().registerEvents(onboarding, this);
            PluginCommand start = getCommand("comecar");
            if (start != null) {
                start.setExecutor(onboarding);
                start.setTabCompleter(onboarding);
            }
            // after landing: the first steps, protection and tips (/guia, /passos, /dicas...)
            newcomers = me.rauldoq.geoAnarchy.onboarding.Onboarding.startNewcomers(this, onboarding);
        }
        getServer().getPluginManager().registerEvents(ranks, this);
        // The weekly rankings: worked out every few minutes, and the week ends on Monday at 00:00 (São Paulo).
        weekly = new Weekly(this, ranks, System::currentTimeMillis);
        Bukkit.getScheduler().runTaskTimer(this, weekly::tick, 20L * 30, 20L * 60);
        // t180: the weekly missions (/missoes), counted from what players do; the week turns with the rankings' week
        try {
            missions = new me.rauldoq.geoAnarchy.game.Missions(this);
            getServer().getPluginManager().registerEvents(missions, this);
            Bukkit.getScheduler().runTaskTimer(this, missions::tick, 20L, 20L);
            getLogger().info("Weekly missions: " + missions.describe() + ".");
        } catch (RuntimeException error) {
            missions = null;
            getLogger().log(Level.WARNING, "Could not start the weekly missions. /missoes is off.", error);
        }
        // t73: the seasonal events of eventos.yml (Natal, Carnaval, Festa Junina), checked every minute
        seasonalEvents = new me.rauldoq.geoAnarchy.game.SeasonalEvents(this, System::currentTimeMillis);
        getServer().getPluginManager().registerEvents(seasonalEvents, this);
        Bukkit.getScheduler().runTaskTimer(this, seasonalEvents::tick, 20L * 20, 20L * 60);
        // t77: supply drops in open land (suprimentos.yml), checked every two seconds
        supplyDrops = new me.rauldoq.geoAnarchy.game.SupplyDrops(this, System::currentTimeMillis);
        Bukkit.getScheduler().runTaskTimer(this, supplyDrops::tick, 20L * 30, 40L);
        coffee = new Coffee(this);
        getServer().getPluginManager().registerEvents(coffee, this);
        // t168: the Brazilian dishes (recipes, their effects, feijoada's no-hunger)
        dishes = new me.rauldoq.geoAnarchy.game.Dishes(this);
        getServer().getPluginManager().registerEvents(dishes, this);
        dishes.register();
        // the drunk look of BreweryX drinks: a warped screen, falls and hiccups
        Drunk.start(this);

        // Chat placeholders (%geoanarchy_country% and the rest), read by VentureChat.
        ChatTags chatTags = new ChatTags(this, () -> countries);
        chatTags.start();
        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            try {
                if (GeoPlaceholders.register(this, chatTags, () -> newcomers)) {
                    getLogger().info("Chat placeholders ready: %geoanarchy_country%, %geoanarchy_name%, %geoanarchy_prefix%.");
                }
            } catch (Throwable error) {
                getLogger().log(Level.WARNING, "Could not register the chat placeholders.", error);
            }
        }

        // run-once.txt: console commands prepared as a file. Scheduled tasks start once the server has finished
        // starting, so LuckPerms and the rest are ready by then.
        Bukkit.getScheduler().runTaskLater(this, () -> RunOnce.run(getDataFolder().toPath(),
                command -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command), getLogger()), 40L);

        // Discord payments a failure or a restart left half done are booked without waiting for a click. First once the
        // server has started (GeoEconomy is ready by then), then every five minutes.
        Bukkit.getScheduler().runTaskTimer(this, payments::reconcile, 40L, 20L * 300);
        // Money whose refund failed (a /depositar the bank refused) is given back as soon as the economy can save.
        Bukkit.getScheduler().runTaskTimer(this, owedRefunds, 60L, 20L * 300);
        // Every tick: read a few players for /ranks, so the command itself never has to read anyone.
        Bukkit.getScheduler().runTaskTimer(this, ranks::tick, 1L, 1L);
        // Once an hour: use up VIP time. Every five minutes: forget link codes that ran out.
        Bukkit.getScheduler().runTaskTimerAsynchronously(this, links::tidy, 20L * 300, 20L * 300);

        bot.start(settings);
        getLogger().info("Loaded " + links.size() + " linked account(s). GeoCountries: "
                + (countries.available() ? "connected" : "not found") + ". GeoEconomy: "
                + (economy != Economy.NONE ? "connected" : "not found") + ".");
    }

    /** Each connection is tried on its own, so one missing or changed plugin never stops the others. */
    private void connectToOtherPlugins() {
        if (getServer().getPluginManager().isPluginEnabled("GeoCountries")) {
            try {
                GeoCountriesHook hook = GeoCountriesHook.connect(this, alerts, this::settings, this::messages, this::economy,
                        text -> bot.announce(settings.warChannel(), text), warCries::of);
                if (hook != null) {
                    countries = hook;
                }
            } catch (Throwable error) {
                getLogger().log(Level.WARNING, "Could not connect to GeoCountries. Country alerts are off.", error);
            }
        }
        Plugin geoEconomy = getServer().getPluginManager().getPlugin("GeoEconomy");
        if (geoEconomy != null) {
            try {
                economy = GeoEconomyBridge.connect(geoEconomy);
            } catch (Throwable error) {
                getLogger().log(Level.WARNING, "Could not connect to GeoEconomy (it has to be 1.0.0 or newer). /saldo, /preco, /depositar and /pagar are off.", error);
            }
        }
        // /reportar (Essentials' /helpop) to the staff's Discord channel, while discord.channels.reports is set.
        if (getServer().getPluginManager().getPlugin("Essentials") != null) {
            me.rauldoq.geoAnarchy.bot.ReportRelay.listen(this);
        }
        // t121/t129: a player who leaves before logging in is saved at their own spot, not at AuthMe's spawn.
        if (getServer().getPluginManager().getPlugin("AuthMe") != null) {
            try {
                loginSpot = new me.rauldoq.geoAnarchy.game.LoginSpot();
                getServer().getPluginManager().registerEvents(loginSpot, this);
            } catch (Throwable error) {
                loginSpot = null;
                getLogger().log(Level.WARNING, "Could not watch AuthMe logins: a player who leaves before logging in is saved at the spawn.", error);
            }
        }
        // Muted players (Essentials or VentureChat) can't use the country chat or /marry chat either (t48).
        me.rauldoq.geoAnarchy.game.MutedChat.listen(this);
        // VentureChat's /ignore and /spy always send on venturechat:data, a channel it opens only behind a proxy; without
        // it they work but end in "command failed". Opened here for VentureChat; no client listens to it (t114).
        Plugin ventureChat = getServer().getPluginManager().getPlugin("VentureChat");
        if (ventureChat != null && !getServer().getMessenger().isOutgoingChannelRegistered(ventureChat, "venturechat:data")) {
            getServer().getMessenger().registerOutgoingPluginChannel(ventureChat, "venturechat:data");
        }
        // The store: each CentralCart delivery gets its ID, so a delivery sent again is not given twice, and its buyer
        // becomes a supporter (t143).
        if (getServer().getPluginManager().getPlugin("CentralCart") != null) {
            try {
                Class.forName(StoreDelivery.EVENT);
                getServer().getPluginManager().registerEvents(new StoreDelivery(getLogger(), supporters), this);
                getLogger().info("CentralCart: store deliveries get their ID (a delivery sent again is not given twice).");
            } catch (Throwable error) {
                getLogger().warning("CentralCart is here but its CommandPreExecuteEvent is not (a CentralCart update?): "
                        + "store deliveries get no ID, so one sent again after a restart would be given twice.");
            }
        }
    }

    @Override
    public void onDisable() {
        if (dishes != null) {
            dishes.unregister();
        }
        if (supplyDrops != null) {
            supplyDrops.stop();
        }
        if (loginSpot != null) {
            loginSpot.putBackAll();
        }
        if (newcomers != null) {
            me.rauldoq.geoAnarchy.onboarding.Onboarding.stopNewcomers(newcomers);
        }
        if (bot != null) {
            bot.stop();
        }
        if (missions != null) {
            missions.flush();
        }
        bankWriter.close(); // drain confirmed bank outcomes before closing SQLite
        if (database != null) {
            database.close();
        }
    }

    /** Reads config.yml and messages.yml again. A new token or new channels need a restart. */
    public void reload() {
        reloadConfig();
        loadTexts();
        if (dishes != null) {
            dishes.register();
        }
    }

    private void loadTexts() {
        settings = Settings.load(getConfig());
        File file = new File(getDataFolder(), "messages.yml");
        if (!file.exists()) {
            saveResource("messages.yml", false);
        }
        YamlConfiguration defaults = null;
        try (InputStream stream = getResource("messages.yml")) {
            if (stream != null) {
                defaults = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
            }
        } catch (java.io.IOException ignored) {
            // the file on disk is enough
        }
        messages = new Messages(YamlConfiguration.loadConfiguration(file), defaults);
    }

    /**
     * Runs something on the server thread and hands back its result. Discord's commands arrive on Discord's
     * own threads, and the game may only be touched from the server thread.
     */
    public <T> CompletableFuture<T> onMain(Supplier<T> work) {
        CompletableFuture<T> result = new CompletableFuture<>();
        if (!isEnabled()) {
            result.completeExceptionally(new IllegalStateException("The plugin is switched off."));
            return result;
        }
        if (Bukkit.isPrimaryThread()) {
            try {
                result.complete(work.get());
            } catch (Throwable error) {
                result.completeExceptionally(error);
            }
            return result;
        }
        Bukkit.getScheduler().runTask(this, () -> {
            try {
                result.complete(work.get());
            } catch (Throwable error) {
                result.completeExceptionally(error);
            }
        });
        return result;
    }

    /** Notes down something a player did through Discord, to show them at their next login. */
    public void rememberAction(UUID player, String text) {
        database.log(player, text, System.currentTimeMillis());
    }

    public Settings settings() {
        return settings;
    }

    public Messages messages() {
        return messages;
    }

    public Database database() {
        return database;
    }

    public LinkService links() {
        return links;
    }

    public Prefs prefs() {
        return prefs;
    }

    public AlertService alerts() {
        return alerts;
    }

    public Bot bot() {
        return bot;
    }

    public Ranks ranks() {
        return ranks;
    }

    public Weekly weekly() {
        return weekly;
    }

    public VipService vips() {
        return vips;
    }

    public VipOrders vipOrders() {
        return vipOrders;
    }

    public Supporters supporters() {
        return supporters;
    }

    public Coffee coffee() {
        return coffee;
    }

    public me.rauldoq.geoAnarchy.game.Dishes dishes() {
        return dishes;
    }

    public Countries countries() {
        return countries;
    }

    public Payments payments() {
        return payments;
    }

    public PlayerMode playerMode() {
        return playerMode;
    }

    public OwedRefunds owedRefunds() {
        return owedRefunds;
    }

    public Economy economy() {
        return economy;
    }

    public me.rauldoq.geoAnarchy.game.SeasonalEvents seasonalEvents() {
        return seasonalEvents;
    }

    public me.rauldoq.geoAnarchy.game.SupplyDrops supplyDrops() {
        return supplyDrops;
    }

    /** t180: null if they could not start. */
    public me.rauldoq.geoAnarchy.game.Missions missions() {
        return missions;
    }
}
