package me.rauldoq.geoAnarchy.country;

import me.angeschossen.lands.api.LandsIntegration;
import me.angeschossen.lands.api.applicationframework.util.ULID;
import me.angeschossen.lands.api.events.ChunkDeleteEvent;
import me.angeschossen.lands.api.events.LandInvitePlayerEvent;
import me.angeschossen.lands.api.events.land.DeleteReason;
import me.angeschossen.lands.api.events.memberholder.MemberHolderEvent;
import me.angeschossen.lands.api.events.memberholder.MemberHolderUpkeepEvent;
import me.angeschossen.lands.api.events.war.WarDeclareEvent;
import me.angeschossen.lands.api.events.war.WarEndEvent;
import me.angeschossen.lands.api.events.war.WarStartEvent;
import me.angeschossen.lands.api.events.war.captureflag.CaptureFlagCapturedEvent;
import me.angeschossen.lands.api.flags.type.Flags;
import me.angeschossen.lands.api.flags.type.RoleFlag;
import me.angeschossen.lands.api.land.Land;
import me.angeschossen.lands.api.memberholder.MemberHolder;
import me.angeschossen.lands.api.nation.Nation;
import me.angeschossen.lands.api.player.LandPlayer;
import me.angeschossen.lands.api.war.War;
import me.angeschossen.lands.api.war.WarState;
import me.angeschossen.lands.api.war.captureflag.CaptureFlag;
import me.angeschossen.lands.api.war.enums.WarResult;
import me.angeschossen.lands.api.war.enums.WarTeam;
import me.rauldoq.geoAnarchy.alerts.AlertKind;
import me.rauldoq.geoAnarchy.alerts.AlertService;
import me.rauldoq.geoAnarchy.alerts.AlertService.Alert;
import me.rauldoq.geoAnarchy.config.Messages;
import me.rauldoq.geoAnarchy.config.Settings;
import me.rauldoq.geoAnarchy.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Tameable;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Level;

/**
 * Everything that touches the Lands plugin: reading countries, turning Lands' events into alerts, and the war rules.
 * Every reference to the Lands API is in this file, so the plugin still loads on a server without Lands.
 * <p>
 * Written against the Lands API 7.25 and checked against Lands 9.3.0, which the server runs.
 * Lands may call its events from another thread; nothing here needs the server thread.
 */
public final class LandsHook implements Countries, Listener {

    private final Plugin plugin;
    private final LandsIntegration lands;
    private final AlertService alerts;
    private final Supplier<Settings> settings;
    private final Supplier<Messages> messages;
    private final Supplier<Economy> economy;
    /** Posts a text in the public war channel. */
    private final Consumer<String> announce;
    private final Consumer<String> countryDeleted;

    /** Wars that were declared and have not started: "attackerId>defenderId" to the moment the fight begins. */
    private final Map<String, Long> declared = new ConcurrentHashMap<>();
    /** Chunks lost for unpaid upkeep, counted per country until the alert goes out. */
    private final Map<String, Integer> lostChunks = new ConcurrentHashMap<>();
    /** t135: the countries whose members can't hurt each other (/pais pvp). */
    private final CountryPvp pvp;
    /** t139: the 30% win, what the loser pays, the offline capture cap; and the defence advantage. */
    private final WarStakes stakes;
    private final DefenseAdvantage advantage;
    /** t140: the gradients of country names (Lands keeps them in solid colours). */
    private final StyledNames styled;
    /** t146: the declarer's war cry (Geo Ultra+), or null. */
    private final java.util.function.Function<Player, String> warCry;

    public LandsHook(Plugin plugin, AlertService alerts, Supplier<Settings> settings, Supplier<Messages> messages,
                     Supplier<Economy> economy, Consumer<String> announce, Consumer<String> countryDeleted,
                     me.rauldoq.geoAnarchy.storage.Database database, java.util.function.Function<Player, String> warCry) {
        this.warCry = warCry;
        this.plugin = plugin;
        this.lands = LandsIntegration.of(plugin);
        this.alerts = alerts;
        this.settings = settings;
        this.messages = messages;
        this.economy = economy;
        this.announce = announce;
        this.countryDeleted = countryDeleted;
        this.pvp = new CountryPvp(new java.io.File(plugin.getDataFolder(), "country-pvp.yml"));
        this.stakes = new WarStakes(plugin, lands, database, settings, messages, economy);
        this.advantage = new DefenseAdvantage(lands, stakes::recorded, settings, messages);
        this.styled = new StyledNames(new java.io.File(plugin.getDataFolder(), "country-names.yml"), plugin.getLogger());
    }

    @Override
    public boolean claimedNear(org.bukkit.World world, int x, int z, int radiusChunks) {
        int cx = x >> 4;
        int cz = z >> 4;
        for (int dx = -radiusChunks; dx <= radiusChunks; dx++) {
            for (int dz = -radiusChunks; dz <= radiusChunks; dz++) {
                if (lands.getLandByUnloadedChunk(world, cx + dx, cz + dz) != null) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public List<Country> all() {
        List<Country> out = new ArrayList<>();
        for (Land land : lands.getLands()) {
            if (quietly(land::exists, true) && isCountry(land)) {
                out.add(country(land));
            }
        }
        return out;
    }

    @Override
    public List<Standing> standings() {
        List<Standing> out = new ArrayList<>();
        for (Land land : lands.getLands()) {
            if (quietly(land::exists, true) && isCountry(land)) {
                me.angeschossen.lands.api.levels.Level level = quietly(land::getLevel, null);
                int number = 0;
                for (var at = level; at != null && number < 1000; at = at.getPrevious()) {
                    number++;
                }
                String levelName = level == null ? "" : quietly(() -> stripColors(level.getName()), "");
                out.add(new Standing(land.getULID().toString(), land.getName(), number, levelName,
                        land.getChunksAmount(), quietly(() -> land.getStats().getWon(), 0)));
            }
        }
        return out;
    }

    @Override
    public List<Country> led(UUID player, java.util.Collection<String> leaderRoles) {
        List<Country> out = new ArrayList<>();
        for (Land land : lands.getLands()) {
            if (isCountry(land) && (player.equals(land.getOwnerUID())
                    || (land.isTrusted(player) && hasLeaderRole(land, player, leaderRoles)))) {
                out.add(country(land));
            }
        }
        // founded ones first, like of()
        out.sort(java.util.Comparator.comparing(c -> !player.equals(c.founder())));
        return out;
    }

    @Override
    public List<UUID> leaders(String countryId, java.util.Collection<String> leaderRoles) {
        Land land = find(countryId);
        if (land == null) {
            return List.of();
        }
        List<UUID> out = new ArrayList<>();
        if (land.getOwnerUID() != null) {
            out.add(land.getOwnerUID());
        }
        for (UUID member : land.getTrustedPlayers()) {
            if (!member.equals(land.getOwnerUID()) && hasLeaderRole(land, member, leaderRoles)) {
                out.add(member);
            }
        }
        return out;
    }

    private static boolean hasLeaderRole(Land land, UUID player, java.util.Collection<String> leaderRoles) {
        String role = quietly(() -> stripColors(land.getDefaultArea().getRole(player).getName()), "");
        for (String wanted : leaderRoles) {
            if (!role.isEmpty() && role.equalsIgnoreCase(stripColors(wanted))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public Optional<Country> at(org.bukkit.Location where) {
        if (where.getWorld() == null) {
            return Optional.empty();
        }
        Land land = quietly(() -> lands.getLandByChunk(where.getWorld(), where.getBlockX() >> 4, where.getBlockZ() >> 4), null);
        return land == null || !isCountry(land) ? Optional.empty() : Optional.of(country(land));
    }

    @Override
    public Optional<int[]> home(String countryId, org.bukkit.World world) {
        Land land = find(countryId);
        if (land == null) {
            return Optional.empty();
        }
        org.bukkit.Location spawn = quietly(land::getSpawn, null);
        if (spawn != null && world.equals(spawn.getWorld())) {
            return Optional.of(new int[]{spawn.getBlockX(), spawn.getBlockZ()});
        }
        var chunks = quietly(() -> land.getChunks(world), List.<me.angeschossen.lands.api.land.ChunkCoordinate>of());
        for (var chunk : chunks) {
            return Optional.of(new int[]{(chunk.getX() << 4) + 8, (chunk.getZ() << 4) + 8});
        }
        return Optional.empty();
    }

    /** Starts listening to Lands. Call once, from onEnable. */
    public void listen() {
        Bukkit.getPluginManager().registerEvents(this, plugin);
        // Two events are newer than the API this is compiled against, so they are looked up by name.
        listenByName("me.angeschossen.lands.api.events.memberholder.MemberHolderUpkeepReminderEvent", this::onUpkeepReminder);
        listenByName("me.angeschossen.lands.api.events.memberholder.MemberHolderRelationRequestEvent", this::onRelationRequest);
        Bukkit.getScheduler().runTaskTimer(plugin, () -> guarded(this::finishCloseWars), 20L, 20L);
        // t139: the war stakes (their debts are collected every five minutes) and the defence advantage (every second)
        Bukkit.getPluginManager().registerEvents(stakes, plugin);
        Bukkit.getPluginManager().registerEvents(advantage, plugin);
        Bukkit.getScheduler().runTaskTimer(plugin, () -> guarded(stakes::collectAll), 200L, 20L * 300);
        Bukkit.getScheduler().runTaskTimer(plugin, () -> guarded(advantage::tick), 40L, 20L);
        // t139b: a war still running from before 3.18 is adopted under the new rules, once Lands has loaded everything
        lands.onLoad(() -> Bukkit.getScheduler().runTaskTimer(plugin, () -> guarded(stakes::adoptRunning), 20L, 20L));
        // t138: Lands 9.3.0 drops wars.yml's in-war actions (BLOCK_BREAK, INTERACT_CONTAINER...); put them back.
        Plugin landsPlugin = Bukkit.getPluginManager().getPlugin("Lands");
        if (landsPlugin != null) {
            LandsWarActions warActions = new LandsWarActions(plugin, lands, landsPlugin.getDataFolder());
            Bukkit.getScheduler().runTaskTimer(plugin, warActions::check, 20L, 1200L);
        }
    }

    private void listenByName(String className, Consumer<Event> handler) {
        try {
            Class<? extends Event> type = Class.forName(className).asSubclass(Event.class);
            Bukkit.getPluginManager().registerEvent(type, this, EventPriority.MONITOR, (listener, event) -> {
                if (type.isInstance(event)) {
                    guarded(() -> handler.accept(event));
                }
            }, plugin, true);
        } catch (ClassNotFoundException | LinkageError | ClassCastException missing) {
            plugin.getLogger().info("This Lands version has no " + className.substring(className.lastIndexOf('.') + 1)
                    + "; the alert that depends on it is off.");
        }
    }

    /** An alert must never break Lands, so nothing thrown here leaves the handler. */
    private void guarded(Runnable work) {
        try {
            work.run();
        } catch (Throwable error) {
            plugin.getLogger().log(Level.WARNING, "Could not send a country alert.", error);
        }
    }

    // ---- Countries ----

    /**
     * Only real countries count. Lands also keeps camps (the free one-day camp a new player can place) and admin
     * areas as lands; joining or owning one of those is not having a country.
     */
    private static boolean isCountry(Land land) {
        return quietly(() -> land.getLandType() == me.angeschossen.lands.api.land.enums.LandType.LAND, true);
    }

    @Override
    public boolean available() {
        return Bukkit.getPluginManager().isPluginEnabled("Lands");
    }

    static boolean confirmedDeletion(boolean available, boolean cancelled, java.util.function.BooleanSupplier exists) {
        try {
            return available && !cancelled && !exists.getAsBoolean();
        } catch (RuntimeException | LinkageError unavailable) {
            return false;
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCountryDeleted(me.angeschossen.lands.api.events.LandDeleteEvent event) {
        Land land = event.getLand();
        String id = land.getULID().toString();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (confirmedDeletion(available(), event.isCancelled(), land::exists)) {
                removeListing(id);
                styled.forget(id);
            }
        });
    }

    /** t127: a line for everyone online (a new country needs none: Lands announces it itself), from the server thread. An empty text in messages.yml turns that news off. */
    private void news(String key, String... values) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            var line = messages.get().game(key, values);
            if (!net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(line).isBlank()) {
                Bukkit.broadcast(line);
            }
        });
    }

    /**
     * The countries a player founded or lives in, in the order of Lands' list of every land. An online player's come
     * from Lands' own record of them, so the chat tags and the newcomer checks, every five seconds, don't walk every
     * country (OPT-07). An offline player has no record: the walk, as before.
     */
    private List<Land> countriesOf(UUID player) {
        LandPlayer record = lands.getLandPlayer(player);
        List<Land> out = new ArrayList<>();
        for (Land land : record == null ? lands.getLands() : record.getLands()) {
            if (isCountry(land) && (player.equals(land.getOwnerUID()) || land.isTrusted(player))) {
                out.add(land);
            }
        }
        if (record != null && out.size() > 1) {
            // in two or more: the walk's order, so the same one comes first as before
            List<ULID> order = lands.getLands().stream().map(Land::getULID).toList();
            out.sort(java.util.Comparator.comparingInt(land -> order.indexOf(land.getULID())));
        }
        return out;
    }

    @Override
    public List<Country> of(UUID player) {
        List<Country> founded = new ArrayList<>();
        List<Country> citizen = new ArrayList<>();
        for (Land land : countriesOf(player)) {
            (player.equals(land.getOwnerUID()) ? founded : citizen).add(country(land));
        }
        founded.addAll(citizen);
        return founded;
    }

    @Override
    public Optional<String> coloredName(UUID player) {
        List<Land> countries = countriesOf(player);
        Land shown = countries.stream().filter(land -> player.equals(land.getOwnerUID())).findFirst()
                .orElse(countries.isEmpty() ? null : countries.get(0));
        return Optional.ofNullable(shown).map(this::colored);
    }

    /** Its gradient (t140) while Lands still has the name it was given with, else its colours as Lands keeps them. */
    private String colored(Land land) {
        String gradient = styled.get(land.getULID().toString(), land.getName());
        return gradient != null ? gradient : quietly(land::getColorName, land.getName());
    }

    /**
     * t140: runs the command, then for up to two minutes (Lands may ask to confirm) looks at the player's countries
     * every second: the first that is new or has a new name, and has this plain name, keeps the gradient.
     */
    @Override
    public void named(Player player, String plain, String baked, Runnable command) {
        UUID uuid = player.getUniqueId();
        Map<String, String> before = new java.util.HashMap<>();
        for (Land land : countriesOf(uuid)) {
            before.put(land.getULID().toString(), quietly(land::getColorName, land.getName()));
        }
        command.run();
        int[] seconds = {120};
        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            if (--seconds[0] < 0 || !player.isOnline()) {
                task.cancel();
                return;
            }
            for (Land land : countriesOf(uuid)) {
                String id = land.getULID().toString();
                boolean changed = !quietly(land::getColorName, land.getName()).equals(before.get(id));
                if (changed && (plain == null ? before.containsKey(id) : plain.equals(land.getName()))) {
                    task.cancel();
                    if (baked == null) {
                        styled.forget(id);
                    } else {
                        styled.keep(id, plain, baked);
                        messages.get().send(player, "country-name-styled");
                    }
                    return;
                }
            }
        }, 20L, 20L);
    }

    @Override
    public Optional<Status> status(String countryId) {
        Land land = find(countryId);
        if (land == null) {
            return Optional.empty();
        }
        Country country = country(land);
        List<String> online = new ArrayList<>();
        for (Player player : land.getOnlinePlayers()) {
            online.add(player.getName());
        }
        online.sort(String.CASE_INSENSITIVE_ORDER);
        return Optional.of(new Status(country, land.getBalance(), quietly(land::getUpkeepCosts, 0.0),
                land.getChunksAmount(), quietly(() -> stripColors(land.getLevel().getName()), ""),
                country.members().size(), online, war(land)));
    }

    private War warOf(Land land) {
        return quietly(() -> land.isInWar() ? land.getWar() : null, null);
    }

    private WarInfo war(Land land) {
        String id = land.getULID().toString();
        War war = warOf(land);
        if (war != null) {
            boolean attacking = id.equals(war.getAttacker().getULID().toString());
            MemberHolder enemy = attacking ? war.getDefender() : war.getAttacker();
            int attackerPoints = score(war, WarTeam.ATTACKER);
            int defenderPoints = score(war, WarTeam.DEFENDER);
            return new WarInfo(enemy.getName(), attacking, true, 0,
                    attacking ? attackerPoints : defenderPoints, attacking ? defenderPoints : attackerPoints);
        }
        for (Map.Entry<String, Long> entry : declared.entrySet()) {
            String[] sides = entry.getKey().split(">");
            if (sides.length == 2 && (sides[0].equals(id) || sides[1].equals(id))) {
                boolean attacking = sides[0].equals(id);
                Land enemy = find(attacking ? sides[1] : sides[0]);
                if (enemy != null) {
                    return new WarInfo(enemy.getName(), attacking, false, entry.getValue(), 0, 0);
                }
            }
        }
        return null;
    }

    /**
     * A side's score as Lands counts it: captures and flags (and kills, worth 0 here). getPoints() alone leaves the
     * captures out. getWarMode() is newer than the API this is compiled against, so it is called by name.
     */
    private static int score(War war, WarTeam team) {
        return quietly(() -> {
            try {
                java.lang.reflect.Method mode = War.class.getMethod("getWarMode");
                return ((Number) mode.getReturnType().getMethod("getScore", War.class, WarTeam.class)
                        .invoke(mode.invoke(war), war, team)).intValue();
            } catch (ReflectiveOperationException older) {
                return (team == WarTeam.ATTACKER ? war.getAttackerStats() : war.getDefenderStats()).getPoints();
            }
        }, 0);
    }

    @Override
    public boolean canDeposit(String countryId, UUID player) {
        Land land = find(countryId);
        if (land == null) {
            return false;
        }
        if (player.equals(land.getOwnerUID())) {
            return true;
        }
        // "Deposit into the bank" is looked up by name, because older Lands libraries don't list it.
        RoleFlag deposit = quietly(() -> lands.getFlagRegistry().getRole("balance_deposit"), Flags.BALANCE_WITHDRAW);
        return land.isTrusted(player) && land.getDefaultArea().hasRoleFlag(player, deposit);
    }

    @Override
    public boolean addToBank(String countryId, double amount) {
        Land land = find(countryId);
        return land != null && amount > 0 && land.modifyBalance(amount);
    }

    private void removeListing(String id) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> countryDeleted.accept(id));
    }

    private Land find(String countryId) {
        try {
            Land land = lands.getLandByULID(ULID.fromString(countryId));
            if (land == null || !available()) return null;
            if (land.exists()) return isCountry(land) ? land : null;
            removeListing(countryId);
            return null;
        } catch (RuntimeException | LinkageError notAnId) {
            return null;
        }
    }

    private static Country country(MemberHolder holder) {
        return new Country(holder.getULID().toString(), holder.getName(), holder.getOwnerUID(), Set.copyOf(members(holder)));
    }

    /** Everyone in a country: its members and its founder. */
    static Set<UUID> members(MemberHolder holder) {
        Set<UUID> members = new HashSet<>(holder.getTrustedPlayers());
        if (holder.getOwnerUID() != null) {
            members.add(holder.getOwnerUID());
        }
        return members;
    }

    private static String stripColors(String text) {
        return text == null ? "" : text.replaceAll("<[^>]*>", "").replaceAll("[&§][0-9a-fk-orx]", "").trim();
    }

    static <T> T quietly(Supplier<T> read, T fallback) {
        try {
            T value = read.get();
            return value == null ? fallback : value;
        } catch (Throwable notInThisVersion) {
            return fallback;
        }
    }

    // ---- War rules ----

    /** How many of the players on the server belong to at least one of these countries. Each one counts once. */
    static int membersOnline(Collection<Country> countries, Collection<UUID> online) {
        int count = 0;
        for (UUID player : online) {
            if (countries.stream().anyMatch(country -> country.members().contains(player))) {
                count++;
            }
        }
        return count;
    }

    /**
     * A war can only be declared on a country with enough of its own people online; for a nation, the people of
     * all its countries count. Runs before onWarDeclare (MONITOR, ignoreCancelled), so a refused declaration
     * sends no alert.
     */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onWarDeclareCheck(WarDeclareEvent event) {
        MemberHolder defender = event.getDefender();
        List<Country> defenders = new ArrayList<>();
        for (MemberHolder land : defender instanceof Nation nation ? nation.getLands() : List.of(defender)) {
            defenders.add(country(land));
        }
        List<UUID> online = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            online.add(player.getUniqueId());
        }
        int found = membersOnline(defenders, online);
        int needed = settings.get().warDeclareMinOnline();
        if (found < needed) {
            event.setCancelled(true);
            Player declarer = event.getLandPlayer().getPlayer();
            if (declarer != null) {
                messages.get().send(declarer, "war-needs-online", "country", defender.getName(),
                        "needed", String.valueOf(needed), "online", String.valueOf(found));
            }
        }
    }

    /**
     * The player behind a hit: whoever struck, or whoever shot the arrow, trident, snowball, firework rocket or
     * splash potion, threw the lingering potion whose cloud does the harm, lit the TNT, or owns the tamed wolf (any
     * tamed pet). Potion effects that do no damage themselves (poison, slowness), end crystals, TNT minecarts and
     * fishing rods are left out: rare, and accepted.
     */
    static Player attacker(Entity damager) {
        if (damager instanceof Projectile projectile) {
            return projectile.getShooter() instanceof Player shooter ? shooter : null;
        }
        if (damager instanceof AreaEffectCloud cloud) {
            return cloud.getSource() instanceof Player thrower ? thrower : null;
        }
        if (damager instanceof TNTPrimed tnt) {
            return tnt.getSource() instanceof Player lighter ? lighter : null;
        }
        if (damager instanceof Tameable pet && pet.isTamed()) {
            return pet.getOwner() instanceof Player owner ? owner : null;
        }
        return damager instanceof Player player ? player : null;
    }

    /** Opposite sides of a war. Someone on neither side (NEUTRAL) is nobody's enemy. */
    static boolean enemies(WarTeam one, WarTeam other) {
        return one != WarTeam.NEUTRAL && other == one.getOpposite();
    }

    /** Lands keeps only started wars in getWars(): one still in its hour of preparation is not there. */
    private boolean atWar(Player one, org.bukkit.Location from, Player other) {
        LandPlayer first = lands.getLandPlayer(one.getUniqueId());
        LandPlayer second = lands.getLandPlayer(other.getUniqueId());
        if (first != null && second != null) {
            for (War war : first.getWars()) {
                if (enemies(war.getTeam(first), war.getTeam(second)) && mayFightHere(war, from, first, other, second)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Where a war fight counts (t76). Inside countries, only inside the two countries at war; the wild always.
     * This holds for everyone, so two enemies meeting in a neutral country don't fight there. Allies: Lands itself
     * puts the countries allied to a side into that side's team (they can also place capture flags for it), and
     * freezes every relation of those countries until the war ends. A country allied to both sides, which Lands puts
     * with the attacker, fights for neither. wars.allies-fight: false = allies don't fight at all.
     */
    private boolean mayFightHere(War war, org.bukkit.Location from, LandPlayer first, Player other, LandPlayer second) {
        boolean firstAlly = !member(war, first);
        boolean secondAlly = !member(war, second);
        if ((firstAlly || secondAlly) && (!settings.get().warAllies()
                || firstAlly && alliedToBoth(war, first) || secondAlly && alliedToBoth(war, second))) {
            return false;
        }
        Land here = landAt(from);
        Land there = landAt(other);
        return (here == null || side(war, here)) && (there == null || side(war, there));
    }

    /** One side of the war: the attacker or defender itself, or a country of a nation that is. */
    private static boolean side(WarState war, Land land) {
        return belongs(war.getAttacker(), land) || belongs(war.getDefender(), land);
    }

    /** The land is this country, or one of the countries of this nation. */
    static boolean belongs(MemberHolder holder, Land land) {
        Nation nation = land.getNation();
        return holder.getULID().equals(land.getULID()) || nation != null && holder.getULID().equals(nation.getULID());
    }

    /**
     * t146 /ec: the enemy land a player stands on, with the war rules' own "enemy" (the other team of one of the
     * player's started wars, as Lands puts allies in teams) and "where" (that side's own countries, a nation's
     * included; its allies' land is not the war's ground, as in mayFightHere).
     */
    @Override
    public Optional<String> enemyLand(Player player) {
        return quietly(() -> {
            LandPlayer me = lands.getLandPlayer(player.getUniqueId());
            Land here = me == null ? null : landAt(player);
            if (here != null) {
                for (War war : me.getWars()) {
                    WarTeam team = war.getTeam(me);
                    MemberHolder enemy = team == WarTeam.ATTACKER ? war.getDefender() : team == WarTeam.DEFENDER ? war.getAttacker() : null;
                    if (enemy != null && belongs(enemy, here)) {
                        return Optional.of(here.getName());
                    }
                }
            }
            return Optional.<String>empty();
        }, Optional.empty());
    }

    /** t61: a country of one is a country of the other, shares its nation, or is allied to it (or to its nation). */
    @Override
    public boolean friends(UUID one, UUID other) {
        return quietly(() -> {
            for (Land mine : countriesOf(one)) {
                for (Land theirs : countriesOf(other)) {
                    for (MemberHolder a : mine.getNation() == null ? List.<MemberHolder>of(mine) : List.of(mine, mine.getNation())) {
                        for (MemberHolder b : theirs.getNation() == null ? List.<MemberHolder>of(theirs) : List.of(theirs, theirs.getNation())) {
                            if (a.getULID().equals(b.getULID()) || a.isAlly(b)) {
                                return true;
                            }
                        }
                    }
                }
            }
            return false;
        }, false);
    }

    private static boolean member(War war, LandPlayer player) {
        return player.getLands().stream().anyMatch(land -> side(war, land));
    }

    private static boolean alliedToBoth(War war, LandPlayer player) {
        return alliedTo(war.getAttacker(), player) && alliedTo(war.getDefender(), player);
    }

    private static boolean alliedTo(MemberHolder side, LandPlayer player) {
        for (Land land : player.getLands()) {
            Nation nation = land.getNation();
            if (side.isAlly(land) || nation != null && side.isAlly(nation)) {
                return true;
            }
        }
        return false;
    }

    /**
     * t124 (2026-12-03): every member of a country who dies without a bed or a respawn anchor comes back at the
     * country's spawn. Lands does this only for roles with its "spawn teleport" flag, which only the Fundador has;
     * `/pais spawn` stays off (LuckPerms denies it). The country is the one Lands picks: the one they own, else the
     * first they belong to. A bed or an anchor always wins, and the landing spot of a new player (t120) gives way.
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRespawn(org.bukkit.event.player.PlayerRespawnEvent event) {
        if (event.isBedSpawn() || event.isAnchorSpawn()
                || event.getRespawnReason() != org.bukkit.event.player.PlayerRespawnEvent.RespawnReason.DEATH) {
            return;
        }
        LandPlayer player = lands.getLandPlayer(event.getPlayer().getUniqueId());
        Land home = player == null ? null : player.getOwningLand();
        if (home == null && player != null) {
            home = player.getLands().stream().findFirst().orElse(null);
        }
        org.bukkit.Location spawn = home == null ? null : home.getSpawn();
        if (spawn != null && spawn.getWorld() != null) {
            event.setRespawnLocation(spawn);
        }
    }

    /** Standing in a country, a camp or an admin land: anything Lands has claimed. */
    private boolean inLand(Player player) {
        return landAt(player) != null;
    }

    private Land landAt(Player player) {
        return landAt(player.getLocation());
    }

    private Land landAt(org.bukkit.Location at) {
        return lands.getLandByChunk(at.getWorld(), at.getBlockX() >> 4, at.getBlockZ() >> 4);
    }

    /** t105 #3: a hit from this spot is stopped: it or the victim is in a country, and the two are not at war there. */
    private boolean stopped(Player attacker, org.bukkit.Location from, Player victim) {
        return (inLand(victim) || landAt(from) != null) && !atWar(attacker, from, victim);
    }

    /** t105 #3 "shots both": a shot (arrow, trident, potion, rocket...) or a potion's cloud, judged at both ends. */
    static boolean shot(Entity damager) {
        return damager instanceof Projectile || damager instanceof AreaEffectCloud;
    }

    /**
     * Inside a country players only fight in war: a hit is stopped when it comes from one or the victim stands in one,
     * unless the two are enemies in a war that has started. A fight that began outside stops at the border too,
     * whatever Lands' combat tag says.
     * <p>
     * t135: members of a country that switched off PvP between members (/pais pvp desligar) never hurt each other,
     * anywhere.
     * <p>
     * LOW comes before Lands (NORMAL) and CombatLogX (MONITOR), and both skip cancelled hits, so a stopped hit
     * never tags anyone as in combat. It only ever cancels.
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlayerHit(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }
        Player attacker = attacker(event.getDamager());
        if (attacker == null || attacker.equals(victim)) {
            return;
        }
        if (pvp.anyOff() && quietly(() -> pvp.stops(of(attacker.getUniqueId()), victim.getUniqueId()), false)) {
            event.setCancelled(true);
            if (alerts.allow("pvp:" + attacker.getUniqueId(), 3_000)) {
                attacker.sendActionBar(messages.get().game("country-pvp-blocked"));
            }
            return;
        }
        if (!settings.get().pvpOnlyInWar()) {
            return;
        }
        // t105 #3: a hit counts where it lands. A pet or TNT is judged where it is, not where its owner stands (a wolf
        // biting in the wild while its owner is in a country); a punch is the attacker's spot. A shot or a cloud must
        // pass at both ends, where it lands and where its shooter stands: nobody shoots out of a country's safety.
        Entity damager = event.getDamager();
        if (quietly(() -> stopped(attacker, damager.getLocation(), victim)
                || shot(damager) && stopped(attacker, attacker.getLocation(), victim), false)) {
            event.setCancelled(true);
            if (alerts.allow("pvp:" + attacker.getUniqueId(), 3_000)) {
                attacker.sendActionBar(messages.get().game("pvp-only-in-war"));
            }
        }
    }

    // ---- How a war ends: white peace, and the loser's level ----

    /** How long an offer of peace waits for the other side's answer. */
    private static final int PEACE_MINUTES = 5;
    private final PeaceOffers peaceOffers = new PeaceOffers(PEACE_MINUTES * 60_000L);

    /**
     * /paz <país>: white peace, only if both sides want it. Someone who may manage the war (Lands' war_manage; the
     * founder always) offers it, and someone who may manage it on the other side accepts with the same command
     * within the offer's minutes. Lands then ends the war with no winner, its own draw: no robbery, no level lost.
     * In the hour of preparation the declared war is simply called off.
     */
    @Override
    public void peace(Player player, String enemyName) {
        Messages texts = messages.get();
        UUID id = player.getUniqueId();
        for (Land own : lands.getLands()) {
            if (!isCountry(own) || !(id.equals(own.getOwnerUID()) || own.isTrusted(id))) {
                continue;
            }
            War started = warOf(own);
            // getWarDeclaration() is newer than the API this is compiled against, so it is called by name.
            WarState war = started != null ? started : quietly(() -> (WarState) call(MemberHolder.class, own, "getWarDeclaration"), null);
            // an ally is in its friend's war (t76) but makes no peace for it
            MemberHolder enemy = war == null || !side(war, own) ? null : war.getEnemy(own);
            if (enemy == null || enemy.equals(own)
                    || !(enemy.getName().equalsIgnoreCase(enemyName) || enemy.getCMDName().equalsIgnoreCase(enemyName))) {
                continue;
            }
            if (!id.equals(own.getOwnerUID()) && !own.getDefaultArea().hasRoleFlag(id, Flags.WAR_MANAGE)) {
                texts.send(player, "peace-not-allowed", "country", own.getName());
                return;
            }
            if (!peaceOffers.want(own.getULID().toString(), enemy.getULID().toString(), System.currentTimeMillis())) {
                String minutes = String.valueOf(PEACE_MINUTES);
                texts.send(player, "peace-offered", "enemy", enemy.getName(), "country", own.getName(), "minutes", minutes);
                for (Player other : enemy.getOnlinePlayers()) {
                    texts.send(other, "peace-offer", "country", own.getName(), "minutes", minutes);
                }
                return;
            }
            if (!endAsDraw(war)) {
                texts.send(player, "peace-failed");
                return;
            }
            declared.remove(war.getAttacker().getULID() + ">" + war.getDefender().getULID());
            for (MemberHolder side : List.of(own, enemy)) {
                for (Player other : side.getOnlinePlayers()) {
                    texts.send(other, "peace-made", "attacker", war.getAttacker().getName(), "defender", war.getDefender().getName());
                }
            }
            plugin.getLogger().info("White peace: the war between " + war.getAttacker().getName() + " and "
                    + war.getDefender().getName() + " ended as a draw.");
            return;
        }
        texts.send(player, "peace-no-war", "country", enemyName);
    }

    /** t139: after a player logs in, what they lost in a war while away and what they still owe. */
    @Override
    public void afterLogin(Player player) {
        guarded(() -> stakes.join(player));
    }

    /**
     * t135: /pais pvp [ligar|desligar] for the player's country (the one they founded, else the one they are in).
     * Who may switch it: the founder, or a role with Lands' "edit the land's settings" flag. Every member online is told.
     */
    @Override
    public void countryPvp(Player player, String choice) {
        Messages texts = messages.get();
        UUID id = player.getUniqueId();
        List<Land> own = countriesOf(id);
        Land land = own.stream().filter(l -> id.equals(l.getOwnerUID())).findFirst().orElse(own.isEmpty() ? null : own.get(0));
        if (land == null) {
            texts.send(player, "country-pvp-no-country");
            return;
        }
        String country = land.getName();
        String key = land.getULID().toString();
        boolean ligar = choice.equalsIgnoreCase("ligar");
        // no word (or another word), or it already is so: how it is now
        if ((!ligar && !choice.equalsIgnoreCase("desligar")) || pvp.on(key) == ligar) {
            texts.send(player, pvp.on(key) ? "country-pvp-on" : "country-pvp-off", "country", country);
            return;
        }
        if (!CountryPvp.maySwitch(id, land.getOwnerUID(),
                quietly(() -> land.getDefaultArea().hasRoleFlag(id, Flags.SETTING_EDIT_LAND), false))) {
            texts.send(player, "country-pvp-not-allowed", "country", country);
            return;
        }
        try {
            pvp.set(key, ligar);
        } catch (java.io.IOException error) {
            plugin.getLogger().log(Level.WARNING, "Could not save country-pvp.yml: the switch holds until the next restart.", error);
        }
        plugin.getLogger().info(player.getName() + " switched PvP between the members of " + country + (ligar ? " on." : " off."));
        for (Player member : land.getOnlinePlayers()) {
            texts.send(member, ligar ? "country-pvp-switched-on" : "country-pvp-switched-off", "player", player.getName(), "country", country);
        }
    }

    /**
     * Ends a war (or calls off a declared one) with no winner: Lands' own draw, so nobody is robbed or loses a level.
     * end(winner, surrendered) is newer than the API this is compiled against, so it is called by name.
     */
    private static boolean endAsDraw(WarState war) {
        return end(war, null);
    }

    /** t139: ends a war with this winner (null: a draw), as a fought end, not a surrender. */
    static boolean end(WarState war, MemberHolder winner) {
        return quietly(() -> call(war.getClass(), war, "end", new Class<?>[]{MemberHolder.class, boolean.class},
                winner, false), null) != null;
    }

    /**
     * Once a second: the last seconds of each war, before Lands ends it at the time limit (Lands checks once a
     * second too). Lands has no draw margin for Escaramuça (it deletes the setting from modes.yml), and it calls a
     * war a draw when the defender leads but killed nobody. So, with 5 seconds left:
     * <ul>
     *   <li>a lead of wars.draw-margin points or less is ended here as a draw;</li>
     *   <li>a defender ahead by more, with no kills, gets one kill in the war's stats (kills are worth 0 points),
     *       so Lands lets the side with more points win.</li>
     * </ul>
     */
    private void finishCloseWars() {
        int margin = settings.get().warDrawMargin();
        Set<War> seen = new HashSet<>();
        for (Land land : lands.getLands()) {
            War war = warOf(land);
            if (war == null || !seen.add(war) || quietly(war::getTimeLeft, Long.MAX_VALUE) > 5) { // seconds
                continue;
            }
            int attacker = score(war, WarTeam.ATTACKER);
            int defender = score(war, WarTeam.DEFENDER);
            if (drawByMargin(attacker, defender, margin) && endAsDraw(war)) {
                plugin.getLogger().info("The war between " + war.getAttacker().getName() + " and "
                        + war.getDefender().getName() + " ended " + attacker + " x " + defender + ": a draw (margin " + margin + ").");
            } else if (defender > attacker + margin && war.getDefenderStats().getKills() == 0) {
                war.getDefenderStats().setKills(1);
            }
        }
    }

    /** A lead of 1 to margin points at the time limit is a draw; equal scores are already Lands' own draw. */
    static boolean drawByMargin(int attacker, int defender, int margin) {
        return attacker != defender && Math.abs(attacker - defender) <= margin;
    }

    /** A country by the name Lands puts in its commands ({loser}: spaces become _), or by its own name. */
    private Land named(String name) {
        for (Land land : lands.getLands()) {
            if (isCountry(land) && (land.getCMDName().equalsIgnoreCase(name) || land.getName().equalsIgnoreCase(name))) {
                return land;
            }
        }
        return null;
    }

    /**
     * /geoanarchy rebaixar <país> <níveis> [vencedor]: run by Lands from the console when a country loses or
     * surrenders a war (modes.yml: the skirmish goal's cmds.loser). Lowers it through Lands' own admin command, which
     * also shows the new level to its players, and tells both countries in chat. Chunks above the lower level's
     * limit stay, but it can't claim more. The first level is the floor.
     */
    @Override
    public void lowerLevel(String name, int levels, String winnerName) {
        Land land = named(name);
        if (land == null) {
            plugin.getLogger().warning("rebaixar: no country called " + name + ".");
            return;
        }
        me.angeschossen.lands.api.levels.Level to = land.getLevel();
        int dropped = 0;
        while (dropped < levels && to.getPrevious() != null) {
            to = to.getPrevious();
            dropped++;
        }
        // Level.getId() is newer than the API this is compiled against.
        Object level = dropped == 0 ? null : call(me.angeschossen.lands.api.levels.Level.class, to, "getId");
        if (level == null) {
            plugin.getLogger().info(land.getName() + " lost a war and keeps its level (the first level, or no level ids).");
            return;
        }
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "lands admin land " + land.getCMDName() + " level " + level + " true");
        Land winner = named(winnerName);
        String[] values = {"country", land.getName(), "levels", String.valueOf(dropped), "level", stripColors(to.getName())};
        land.getOnlinePlayers().forEach(player -> messages.get().send(player, "level-lost", values));
        if (winner != null) {
            winner.getOnlinePlayers().forEach(player -> messages.get().send(player, "level-lost-enemy", values));
        }
        plugin.getLogger().info(land.getName() + " lost a war: " + dropped + " level(s) down, to " + level + ".");
    }

    /** Calls a public method by name; null when this Lands version has no such method or it fails. */
    static Object call(Class<?> type, Object target, String method, Class<?>[] types, Object... args) {
        try {
            return type.getMethod(method, types).invoke(target, args);
        } catch (ReflectiveOperationException missing) {
            return null;
        }
    }

    static Object call(Class<?> type, Object target, String method) {
        return call(type, target, method, new Class<?>[0]);
    }

    // ---- Alerts ----

    private Alert alert(String key, String... placeholders) {
        Messages texts = messages.get();
        String title = key.contains(".") ? key.substring(0, key.indexOf('.')) : key;
        return new Alert(texts.text("alert." + title + ".title"), texts.text("alert." + key, placeholders));
    }

    private static String when(long epochMillis) {
        long seconds = epochMillis / 1000;
        return "<t:" + seconds + ":R> (<t:" + seconds + ":t>)";
    }

    /** t146: declarations waiting to be sent, "attackerId>defenderId" to whoever opened Lands' menu last. */
    private final Map<String, Player> unsent = new java.util.HashMap<>();

    /**
     * t146: Lands fires WarDeclareEvent when its declaration menu opens, before "Enviar declaração de guerra" (seen on
     * the test server). A menu closed without sending, or opened twice, must announce nothing: once sent, both sides
     * are "in war" (already in the hour of preparation), so the alerts wait for that, looking every second for up to
     * ten minutes, one wait per pair.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWarDeclare(WarDeclareEvent event) {
        MemberHolder attacker = event.getAttacker();
        MemberHolder defender = event.getDefender();
        String key = attacker.getULID() + ">" + defender.getULID();
        boolean waiting = unsent.containsKey(key);
        unsent.put(key, event.getLandPlayer() == null ? null : event.getLandPlayer().getPlayer());
        if (waiting) {
            return;
        }
        int[] seconds = {600};
        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            boolean sent = quietly(() -> attacker.isInWar() && defender.isInWar(), false);
            if (sent || --seconds[0] < 0) {
                task.cancel();
                Player declarer = unsent.remove(key);
                if (sent) {
                    announceDeclared(attacker, defender, declarer);
                }
            }
        }, 20L, 20L);
    }

    private void announceDeclared(MemberHolder attacker, MemberHolder defender, Player declarer) {
        guarded(() -> {
            long startsAt = System.currentTimeMillis() + settings.get().warPreparationMinutes() * 60_000L;
            declared.put(attacker.getULID() + ">" + defender.getULID(), startsAt);
            String when = when(startsAt);
            alerts.toCountry(country(defender), AlertKind.WAR, alert("war-declared.defender",
                    "attacker", attacker.getName(), "country", defender.getName(), "when", when));
            alerts.toCountry(country(attacker), AlertKind.WAR, alert("war-declared.attacker",
                    "defender", defender.getName(), "country", attacker.getName(), "when", when));
            // t146: an Ultra+ declarer's war cry ends the announcement, in Discord and (after Lands' own line) in chat
            String cry = warCry.apply(declarer);
            String player = declarer == null ? "" : declarer.getName();
            announce.accept(messages.get().text(cry == null ? "alert.war-declared.public" : "alert.war-declared.public-cry",
                    "attacker", attacker.getName(), "defender", defender.getName(), "when", when, "player", player, "cry", cry));
            if (cry != null) {
                news("war-cry", "player", player, "attacker", attacker.getName(), "defender", defender.getName(), "cry", cry);
            }
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWarStart(WarStartEvent event) {
        guarded(() -> {
            MemberHolder attacker = event.getWar().getAttacker();
            MemberHolder defender = event.getWar().getDefender();
            declared.remove(attacker.getULID() + ">" + defender.getULID());
            Alert alert = alert("war-started.text", "attacker", attacker.getName(), "defender", defender.getName());
            alerts.toCountry(country(attacker), AlertKind.WAR, alert);
            alerts.toCountry(country(defender), AlertKind.WAR, alert);
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWarEnd(WarEndEvent event) {
        guarded(() -> {
            MemberHolder attacker = event.getWar().getAttacker();
            MemberHolder defender = event.getWar().getDefender();
            declared.remove(attacker.getULID() + ">" + defender.getULID());
            MemberHolder winner = event.getWinner();
            MemberHolder loser = event.getLoser();
            WarResult result = event.getResult();
            if (winner == null || loser == null || result == WarResult.DRAW || result == WarResult.ADMIN) {
                Alert alert = alert(result == WarResult.ADMIN ? "war-ended.admin" : "war-ended.draw",
                        "attacker", attacker.getName(), "defender", defender.getName());
                alerts.toCountry(country(attacker), AlertKind.WAR, alert);
                alerts.toCountry(country(defender), AlertKind.WAR, alert);
                return;
            }
            boolean surrendered = result == WarResult.SURRENDERED;
            alerts.toCountry(country(winner), AlertKind.WAR, alert(surrendered ? "war-ended.surrendered-won" : "war-ended.won",
                    "country", winner.getName(), "enemy", loser.getName()));
            alerts.toCountry(country(loser), AlertKind.WAR, alert(surrendered ? "war-ended.surrendered-lost" : "war-ended.lost",
                    "country", loser.getName(), "enemy", winner.getName()));
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onFlagCaptured(CaptureFlagCapturedEvent event) {
        guarded(() -> {
            CaptureFlag flag = event.getCaptureFlag();
            War war = warOf(flag);
            if (war == null) {
                return;
            }
            // Whoever placed the flag is the invader; the other side is losing ground.
            boolean attackerPlaced = "ATTACKER".equalsIgnoreCase(String.valueOf(flag.getPlacedByTeam()));
            MemberHolder invader = attackerPlaced ? war.getAttacker() : war.getDefender();
            MemberHolder victim = attackerPlaced ? war.getDefender() : war.getAttacker();
            if (invader == null || victim == null) {
                return;
            }
            long cooldown = settings.get().flagCooldownMinutes() * 60_000L;
            if (alerts.allow("flag:" + victim.getULID(), cooldown)) {
                alerts.toCountry(country(victim), AlertKind.WAR,
                        alert("flag.text", "enemy", invader.getName(), "country", victim.getName()));
            }
        });
    }

    /**
     * The war a capture flag belongs to. The server's Lands has CaptureFlag.getWar(); the library this is compiled
     * against does not, so it is called by name. Null if not found.
     */
    static War warOf(CaptureFlag flag) {
        return call(CaptureFlag.class, flag, "getWar") instanceof War war ? war : null;
    }

    /** At collection time: the country could not pay. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onUpkeep(MemberHolderUpkeepEvent event) {
        guarded(() -> {
            if (event.getBalance() < event.getUpkeep()) {
                MemberHolder holder = event.getMemberHolder();
                alerts.toCountry(country(holder), AlertKind.UPKEEP, alert("upkeep-unpaid.text",
                        "country", holder.getName(), "upkeep", geos(event.getUpkeep()), "bank", geos(event.getBalance())));
            }
        });
    }

    /** In the hours before collection: the bank is short. */
    private void onUpkeepReminder(Event raw) {
        if (!(raw instanceof MemberHolderUpkeepEvent event) || event.getBalance() >= event.getUpkeep()) {
            return;
        }
        MemberHolder holder = event.getMemberHolder();
        long cooldown = settings.get().upkeepCooldownHours() * 3_600_000L;
        if (alerts.allow("upkeep:" + holder.getULID(), cooldown)) {
            alerts.toCountry(country(holder), AlertKind.UPKEEP, alert("upkeep-short.text",
                    "country", holder.getName(), "upkeep", geos(event.getUpkeep()), "bank", geos(event.getBalance()),
                    "missing", geos(Math.max(0, event.getUpkeep() - event.getBalance()))));
        }
    }

    /**
     * t83: a war never takes a country's last chunks. With wars.min-chunks-kept or fewer, a captured chunk stays the
     * defender's; the capture still scores (Lands counts it before the unclaim and claims the chunk for the capturer
     * only if the unclaim went through). The capturers standing in the chunk are told.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onWarCapture(ChunkDeleteEvent event) {
        guarded(() -> {
            int keep = settings.get().warMinChunksKept();
            Land land = event.getLand();
            if (keep <= 0 || event.getReason() != DeleteReason.WAR_CAPTURED || land == null
                    || event.getUnclaimType() != ChunkDeleteEvent.UnclaimType.DEFAULT || land.getChunksAmount() > keep) {
                return;
            }
            event.setCancelled(true);
            var line = messages.get().game("war-min-chunks", "country", land.getName(), "chunks", String.valueOf(keep));
            for (Player player : event.getWorld().getPlayers()) {
                if (player.getLocation().getBlockX() >> 4 == event.getX() && player.getLocation().getBlockZ() >> 4 == event.getZ()) {
                    player.sendMessage(line);
                }
            }
        });
    }

    /** Chunks released for unpaid upkeep come one event at a time, so they are counted and reported together. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChunkDelete(ChunkDeleteEvent event) {
        guarded(() -> {
            if (event.getReason() != DeleteReason.UPKEEP || event.getLand() == null) {
                return;
            }
            Land land = event.getLand();
            String id = land.getULID().toString();
            if (lostChunks.merge(id, 1, Integer::sum) == 1) {
                Country country = country(land);
                Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, () -> guarded(() -> {
                    Integer amount = lostChunks.remove(id);
                    if (amount != null) {
                        alerts.toCountry(country, AlertKind.UPKEEP, alert("chunks-lost.text",
                                "country", country.name(), "amount", String.valueOf(amount)));
                        news("news-upkeep-lost", "country", country.name(), "amount", String.valueOf(amount));
                    }
                }), 60L);
            }
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInvite(LandInvitePlayerEvent event) {
        guarded(() -> {
            if (event.getTargetUUID() != null && event.getLand() != null
                    && alerts.allow("invite:" + event.getLand().getULID() + ":" + event.getTargetUUID(), 600_000)) {
                alerts.toPlayer(event.getTargetUUID(), AlertKind.INVITES,
                        alert("invite.text", "country", event.getLand().getName()));
            }
        });
    }

    /** Another country asked for an alliance or another change of relation. */
    private void onRelationRequest(Event raw) {
        if (!(raw instanceof MemberHolderEvent event)) {
            return;
        }
        try {
            MemberHolder sender = event.getMemberHolder();
            MemberHolder target = (MemberHolder) raw.getClass().getMethod("getTarget").invoke(raw);
            String intent = String.valueOf(raw.getClass().getMethod("getIntent").invoke(raw)).toLowerCase();
            String key = switch (intent) {
                case "ally" -> "relation.ally";
                case "enemy" -> "relation.enemy";
                default -> "relation.neutral";
            };
            if (sender != null && target != null
                    && alerts.allow("relation:" + sender.getULID() + ":" + target.getULID() + ":" + key, 600_000)) {
                alerts.toCountry(country(target), AlertKind.DIPLOMACY,
                        alert(key, "sender", sender.getName(), "country", target.getName()));
            }
        } catch (ReflectiveOperationException | ClassCastException different) {
            plugin.getLogger().log(Level.FINE, "Relation request event has a different shape in this Lands version.", different);
        }
    }

    private String geos(double amount) {
        return economy.get().geos(Math.round(amount * 100));
    }
}
