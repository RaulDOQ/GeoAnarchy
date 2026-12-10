package me.rauldoq.geoAnarchy.game;

import me.rauldoq.geoAnarchy.GeoAnarchy;
import me.rauldoq.geoAnarchy.config.Messages;
import me.rauldoq.geoAnarchy.economy.OwedRefunds;
import me.rauldoq.geoAnarchy.storage.Database;
import me.rauldoq.geoAnarchy.storage.Database.MissionRow;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * t180: the weekly missions, /missoes. Three a week, the same for everyone: an easy, a medium and a hard one, each of a
 * different kind. The week is the weekly rankings' week (Monday 00:00 in São Paulo); each week takes the next mission
 * of each level's list in config.yml, so a restart changes nothing and no mission comes two weeks running.
 * <p>
 * Each one pays once per player and week, the moment it is done: Geos through the economy with a key it keeps (never
 * twice; if the economy can't take it then, it is owed and paid later with the same key, see {@link OwedRefunds}),
 * and skill XP through GeoSkills' own {@code /skills admin xp}.
 * <p>
 * Only real play counts: ores and logs nobody placed (GeoSkills marks every placed block that gives skill XP in its
 * chunk's own data), hostile mobs that spawned by themselves (not from spawners or eggs) killed by the player, ripe
 * crops broken by hand, and chunks walked into that almost nobody had been near before (the game's own "inhabited
 * time" of the chunk: walking in place, water streams and going back over the same ground count nothing; boats don't
 * count). The progress is kept in geoanarchy.db (table missions), saved every 30 seconds and at once when a mission
 * is done; the rows of a past week go at the week's turn. Server thread only.
 */
public final class Missions implements Listener {

    /** The three levels, easy first: their ids in config.yml, messages.yml and the staff command. */
    static final List<String> LEVELS = List.of("facil", "media", "dificil");

    /** What a mission counts. Its id is the word in config.yml ("minerios 120"). */
    enum Kind {
        MINERIOS, TRONCOS, MONSTROS, COLHEITAS, CHUNKS;

        final String id = name().toLowerCase(Locale.ROOT);

        static Kind of(String id) {
            for (Kind kind : values()) {
                if (kind.id.equalsIgnoreCase(id)) {
                    return kind;
                }
            }
            return null;
        }
    }

    /** One mission: its level, what it counts and how many. */
    record Mission(String level, Kind kind, long target) {
        /** "facil:minerios": its row in the missions table. */
        String id() {
            return level + ":" + kind.id;
        }
    }

    /**
     * config.yml's missions section.
     * @param geos          whole Geos per level
     * @param skills        the GeoSkills skill that gets each kind's XP ("" = none)
     * @param newChunkTicks a chunk counts as new land while its inhabited time is below this
     */
    record Rules(boolean enabled, Map<String, List<Mission>> pool, Map<String, Long> geos, Map<String, Long> xp,
                 Map<Kind, String> skills, long newChunkTicks) {

        /**
         * Read with the one-argument getters only: they fall back to the config.yml inside the jar, which is how a
         * live config.yml without this section gets the plugin's own missions.
         */
        static Rules load(ConfigurationSection c, Consumer<String> warn) {
            Map<String, List<Mission>> pool = new HashMap<>();
            Map<String, Long> geos = new HashMap<>();
            Map<String, Long> xp = new HashMap<>();
            for (String level : LEVELS) {
                String at = "missions." + level + ".";
                geos.put(level, Math.max(0, c.getLong(at + "geos")));
                xp.put(level, Math.max(0, c.getLong(at + "xp")));
                List<Mission> list = new ArrayList<>();
                for (String entry : c.getStringList(at + "pool")) {
                    String[] part = entry.trim().split("\\s+");
                    Kind kind = part.length == 2 ? Kind.of(part[0]) : null;
                    long target = kind == null ? 0 : number(part[1]);
                    if (target > 0) {
                        list.add(new Mission(level, kind, target));
                    } else {
                        warn.accept(at + "pool: \"" + entry + "\" is not a kind and a number, such as \"minerios 120\"; left out.");
                    }
                }
                pool.put(level, List.copyOf(list));
            }
            Map<Kind, String> skills = new EnumMap<>(Kind.class);
            for (Kind kind : Kind.values()) {
                skills.put(kind, Objects.requireNonNullElse(c.getString("missions.skills." + kind.id), "").trim().toLowerCase(Locale.ROOT));
            }
            long seconds = c.getLong("missions.new-chunk-seconds");
            return new Rules(c.getBoolean("missions.enabled"), pool, geos, xp, skills, (seconds > 0 ? seconds : 60) * 20);
        }

        private static long number(String typed) {
            try {
                return Long.parseLong(typed.replace(".", ""));
            } catch (NumberFormatException notANumber) {
                return 0;
            }
        }
    }

    /** A mission just done, for the player's side of it: the XP, the line and the sound. */
    record Done(UUID player, Mission mission, long geos, long xp, String skill) {
    }

    /** Crops that count once ripe. GeoSkills never marks them as placed: a planted crop starts unripe. */
    private static final Set<String> CROPS = Set.of("WHEAT", "CARROTS", "POTATOES", "BEETROOTS", "NETHER_WART", "COCOA");
    /** GeoSkills' list of the blocks players placed in a chunk (its PlacedBlocks), in the chunk's own data. */
    private static final NamespacedKey PLACED = Objects.requireNonNull(NamespacedKey.fromString("geoskills:placed"));
    /** The day the join note was last shown, in the settings table. */
    private static final String NOTE = "missions-note";
    private static final int SAVE_SECONDS = 30;

    private static final class Progress {
        long count;
        boolean done;
    }

    private final GeoAnarchy plugin;
    private final Database database;
    private final OwedRefunds payer;
    private final LongSupplier clock;
    private final Supplier<Rules> rules;
    private final Logger log;
    private final Consumer<Done> finished;

    /** The week's Monday, "2026-12-07". */
    private String week;
    private Rules pickedFrom;
    private List<Mission> picked = List.of();
    private final Map<UUID, Map<String, Progress>> progress = new HashMap<>();
    private final Set<UUID> dirty = new HashSet<>();
    /** The chunk each player was in at the last look, and the chunks counted for them since they joined. */
    private final Map<UUID, Long> lastChunk = new HashMap<>();
    private final Map<UUID, Set<Long>> explored = new HashMap<>();
    private int seconds;
    private FileConfiguration loadedFrom;
    private Rules loaded;

    public Missions(GeoAnarchy plugin) {
        this(plugin, plugin.database(), plugin.owedRefunds(), System::currentTimeMillis, null, plugin.getLogger(), null);
    }

    Missions(GeoAnarchy plugin, Database database, OwedRefunds payer, LongSupplier clock, Supplier<Rules> rules,
             Logger log, Consumer<Done> finished) {
        this.plugin = plugin;
        this.database = database;
        this.payer = payer;
        this.clock = clock;
        this.rules = rules != null ? rules : this::fromConfig;
        this.log = log;
        this.finished = finished != null ? finished : this::celebrate;
        week = Week.monday(clock.getAsLong()).toString();
        database.keepMissionsOf(week);
        for (MissionRow row : database.missions(week)) {
            Progress saved = new Progress();
            saved.count = row.progress();
            saved.done = row.done();
            progress.computeIfAbsent(row.player(), id -> new HashMap<>()).put(row.mission(), saved);
        }
    }

    private Rules fromConfig() {
        FileConfiguration config = plugin.getConfig();
        if (config != loadedFrom) {
            loadedFrom = config;
            loaded = Rules.load(config, warning -> log.warning("Weekly missions: " + warning));
        }
        return loaded;
    }

    // ---- The week ----

    /** Weeks since the first Monday of 1970: what each week's pick turns on. */
    static long index(LocalDate monday) {
        return Math.floorDiv(monday.toEpochDay() - 4, 7);
    }

    /**
     * The week's missions, easy first: each level takes the entry of its list the week's number points at, or the next
     * one whose kind no easier level took. Lists of the same kinds in shifted order (as in config.yml) never need that.
     */
    static List<Mission> pick(long week, Map<String, List<Mission>> pool) {
        List<Mission> out = new ArrayList<>();
        Set<Kind> taken = EnumSet.noneOf(Kind.class);
        for (String level : LEVELS) {
            List<Mission> list = pool.getOrDefault(level, List.of());
            for (int step = 0; step < list.size(); step++) {
                Mission mission = list.get((int) Math.floorMod(week + step, (long) list.size()));
                if (taken.add(mission.kind())) {
                    out.add(mission);
                    break;
                }
            }
        }
        return List.copyOf(out);
    }

    /** This week's missions, easy first; none while they are off. */
    List<Mission> missions() {
        turn();
        Rules now = rules.get();
        if (now != pickedFrom) {
            pickedFrom = now;
            picked = now.enabled() ? pick(index(LocalDate.parse(week)), now.pool()) : List.of();
        }
        return picked;
    }

    /** At the week's turn, last week's progress goes and the new missions start from zero. @return true if it turned */
    boolean turn() {
        String now = Week.monday(clock.getAsLong()).toString();
        if (now.equals(week)) {
            return false;
        }
        week = now;
        pickedFrom = null;
        progress.clear();
        dirty.clear();
        explored.clear();
        try {
            database.keepMissionsOf(week);
        } catch (IllegalStateException error) {
            log.log(Level.WARNING, "Weekly missions: could not delete last week's rows (they are ignored anyway).", error);
        }
        if (plugin != null && !missions().isEmpty()) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                plugin.messages().send(player, "missions.new-week");
            }
        }
        return true;
    }

    // ---- Progress ----

    /** Counts something a player did for this week's mission of that kind, if there is one. */
    void add(UUID player, Kind kind, long amount) {
        for (Mission mission : missions()) {
            if (mission.kind() == kind) {
                progress(player, mission, amount);
            }
        }
    }

    private void progress(UUID player, Mission mission, long amount) {
        Progress at = progress.computeIfAbsent(player, id -> new HashMap<>()).computeIfAbsent(mission.id(), id -> new Progress());
        if (at.done || amount <= 0) {
            return;
        }
        at.count = Math.min(mission.target(), at.count + Math.min(amount, mission.target()));
        dirty.add(player);
        if (at.count >= mission.target()) {
            at.done = true;
            flush(); // marked done before the money moves; the money itself is once per key whatever happens
            Rules now = rules.get();
            long geos = now.geos().getOrDefault(mission.level(), 0L);
            if (geos > 0) {
                payer.missionReward(player, week + ":" + mission.level(), geos * 100);
            }
            finished.accept(new Done(player, mission, geos, now.xp().getOrDefault(mission.level(), 0L), now.skills().get(mission.kind())));
        }
    }

    /** How far a player is in a mission: {count, 1 if done}. */
    long[] progressOf(UUID player, Mission mission) {
        Progress at = progress.getOrDefault(player, Map.of()).get(mission.id());
        return at == null ? new long[]{0, 0} : new long[]{at.count, at.done ? 1 : 0};
    }

    /** A player walked into a chunk. It counts once, and only if it was new land: nobody had been near it for long. */
    void entered(UUID player, long chunk, long inhabitedTicks) {
        if (inhabitedTicks < rules.get().newChunkTicks() && explored.computeIfAbsent(player, id -> new HashSet<>()).add(chunk)) {
            add(player, Kind.CHUNKS, 1);
        }
    }

    /** Saves what changed. A failure keeps it for the next try. */
    public void flush() {
        if (dirty.isEmpty()) {
            return;
        }
        List<MissionRow> rows = new ArrayList<>();
        for (UUID player : dirty) {
            progress.getOrDefault(player, Map.of()).forEach((mission, at) -> rows.add(new MissionRow(player, mission, at.count, at.done)));
        }
        try {
            database.saveMissions(week, rows);
            dirty.clear();
        } catch (IllegalStateException error) {
            log.log(Level.WARNING, "Weekly missions: could not save the progress; trying again in " + SAVE_SECONDS + " seconds.", error);
        }
    }

    // ---- What counts ----

    /** What breaking this block counts for, before the placed-block check: null for nothing. */
    static Kind blockKind(String material, boolean ripe) {
        if (material.endsWith("_ORE") && !material.startsWith("NETHER_")) {
            return Kind.MINERIOS;
        }
        if (material.endsWith("_LOG") && !material.startsWith("STRIPPED_")) {
            return Kind.TRONCOS;
        }
        return ripe && CROPS.contains(material) ? Kind.COLHEITAS : null;
    }

    /** A kill counts for a hostile mob the game spawned by itself: not from a spawner, an egg or a command. */
    static boolean naturalEnemy(boolean enemy, SpawnReason reason) {
        return enemy && reason == SpawnReason.NATURAL;
    }

    /** GeoSkills' number for a block inside its chunk (its PlacedBlocks.pack). */
    static int pack(int x, int y, int z) {
        return ((y + 2048) << 8) | ((x & 15) << 4) | (z & 15);
    }

    /** True if GeoSkills' sorted list of placed blocks of the chunk has this one. */
    static boolean marked(int[] marks, int x, int y, int z) {
        return marks != null && Arrays.binarySearch(marks, pack(x, y, z)) >= 0;
    }

    private static boolean playing(Player player) {
        return player.getGameMode() == GameMode.SURVIVAL;
    }

    private boolean wanted(Kind kind) {
        for (Mission mission : missions()) {
            if (mission.kind() == kind) {
                return true;
            }
        }
        return false;
    }

    /** Before GeoSkills (MONITOR) forgets the mark of the block being broken. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        String name = block.getType().name();
        Kind kind = blockKind(name, CROPS.contains(name) && block.getBlockData() instanceof Ageable age && age.getAge() >= age.getMaximumAge());
        if (kind == null || !playing(event.getPlayer()) || !wanted(kind)) {
            return;
        }
        if (kind != Kind.COLHEITAS && marked(block.getChunk().getPersistentDataContainer().get(PLACED, PersistentDataType.INTEGER_ARRAY),
                block.getX(), block.getY(), block.getZ())) {
            return;
        }
        add(event.getPlayer().getUniqueId(), kind, 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onKill(EntityDeathEvent event) {
        LivingEntity dead = event.getEntity();
        Player killer = dead.getKiller();
        if (killer != null && playing(killer) && naturalEnemy(dead instanceof Enemy, dead.getEntitySpawnReason())) {
            add(killer.getUniqueId(), Kind.MONSTROS, 1);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastChunk.remove(event.getPlayer().getUniqueId());
        // explored stays until the week turns (or a restart): a relog must not make the chunks walked out new again
    }

    /** Every second: the week's turn, the chunks players walk into (not by boat), and every 30 seconds a save. */
    public void tick() {
        if (wanted(Kind.CHUNKS)) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!playing(player) || player.getWorld().getEnvironment() != World.Environment.NORMAL || player.getVehicle() instanceof Boat) {
                    continue;
                }
                Chunk chunk = player.getChunk();
                Long before = lastChunk.put(player.getUniqueId(), chunk.getChunkKey());
                if (before == null || before != chunk.getChunkKey()) {
                    entered(player.getUniqueId(), chunk.getChunkKey(), chunk.getInhabitedTime());
                }
            }
        }
        if (++seconds % SAVE_SECONDS == 0) {
            flush();
        }
    }

    // ---- What players see ----

    private static String plain(net.kyori.adventure.text.Component text) {
        return PlainTextComponentSerializer.plainText().serialize(text);
    }

    private String task(Mission mission) {
        return plain(plugin.messages().game("missions.task." + mission.kind().id, "target", Weekly.number(mission.target())));
    }

    private String skillName(String skill) {
        Messages texts = plugin.messages();
        return skill != null && texts.has("game.missions.skill." + skill) ? plain(texts.game("missions.skill." + skill)) : String.valueOf(skill);
    }

    /** /missoes: the three, with the progress, the pay and the time left in the week. */
    public void show(CommandSender to) {
        Messages texts = plugin.messages();
        List<Mission> list = missions();
        if (list.isEmpty()) {
            texts.send(to, "missions.disabled");
            return;
        }
        long now = clock.getAsLong();
        texts.send(to, "missions.header", "left", Weekly.left(Week.end(now) - now));
        Rules current = rules.get();
        for (Mission mission : list) {
            long[] at = to instanceof Player player ? progressOf(player.getUniqueId(), mission) : new long[]{0, 0};
            texts.send(to, at[1] == 1 ? "missions.line-done" : "missions.line",
                    "level", plain(texts.game("missions.level." + mission.level())), "task", task(mission),
                    "done", Weekly.number(at[0]), "target", Weekly.number(mission.target()),
                    "geos", Weekly.number(current.geos().getOrDefault(mission.level(), 0L)),
                    "xp", Weekly.number(current.xp().getOrDefault(mission.level(), 0L)),
                    "skill", skillName(current.skills().get(mission.kind())));
        }
        texts.send(to, "missions.footer");
    }

    /** After the login, at most once a day (São Paulo) and never at a first join: how many are left this week. */
    public void joinNote(Player player) {
        List<Mission> list = missions();
        UUID id = player.getUniqueId();
        List<Mission> left = list.stream().filter(mission -> progressOf(id, mission)[1] == 0).toList();
        String today = Instant.ofEpochMilli(clock.getAsLong()).atZone(Week.ZONE).toLocalDate().toString();
        if (left.isEmpty() || !player.hasPlayedBefore() || today.equals(database.setting(id, NOTE).orElse(""))) {
            return;
        }
        database.setSetting(id, NOTE, today);
        long geos = left.stream().mapToLong(mission -> rules.get().geos().getOrDefault(mission.level(), 0L)).sum();
        plugin.messages().send(player, "missions.join", "left", String.valueOf(left.size()),
                "total", String.valueOf(list.size()), "geos", Weekly.number(geos));
    }

    /** The line, the sound, and the XP through GeoSkills' own console command (only while GeoSkills runs). */
    private void celebrate(Done done) {
        Player player = Bukkit.getPlayer(done.player());
        if (player == null) {
            return;
        }
        String skill = done.skill();
        if (done.xp() > 0 && skill != null && !skill.isEmpty() && Bukkit.getPluginManager().isPluginEnabled("GeoSkills")) {
            String command = "geoskills:skills admin xp " + player.getName() + " " + skill + " " + done.xp();
            try {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
            } catch (RuntimeException error) {
                log.log(Level.WARNING, "Weekly missions: /" + command + " failed.", error);
            }
        }
        plugin.messages().send(player, "missions.done", "task", task(done.mission()), "geos", Weekly.number(done.geos()),
                "xp", Weekly.number(done.xp()), "skill", skillName(skill));
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.7f, 1.0f);
        log.info("Weekly missions: " + player.getName() + " did " + done.mission().id() + " of the week of " + week
                + " (₲ " + done.geos() + " and " + done.xp() + " XP of " + skill + ").");
    }

    /** For the log at start: "facil minerios 120, media colheitas 1200, dificil chunks 2800". */
    public String describe() {
        List<String> out = new ArrayList<>();
        missions().forEach(mission -> out.add(mission.level() + " " + mission.kind().id + " " + mission.target()));
        return "week of " + week + ": " + (out.isEmpty() ? "off" : String.join(", ", out));
    }

    /** /geoanarchy missao <jogador> <facil|media|dificil> <quantidade>: progress by hand, to test. */
    public void command(CommandSender sender, String[] args) {
        Messages texts = plugin.messages();
        Player target = args.length == 4 ? Bukkit.getPlayerExact(args[1]) : null;
        String level = args.length == 4 ? args[2].toLowerCase(Locale.ROOT) : "";
        long amount = args.length == 4 ? Rules.number(args[3]) : 0;
        Mission mission = missions().stream().filter(m -> m.level().equals(level)).findFirst().orElse(null);
        if (target == null || mission == null || amount <= 0) {
            texts.send(sender, "missions.usage");
            return;
        }
        progress(target.getUniqueId(), mission, amount);
        long[] at = progressOf(target.getUniqueId(), mission);
        texts.send(sender, "missions.added", "player", target.getName(), "task", task(mission),
                "done", Weekly.number(at[0]), "target", Weekly.number(mission.target()));
    }
}
