package me.rauldoq.geoAnarchy.game;

import me.rauldoq.geoAnarchy.config.Messages;
import me.rauldoq.geoAnarchy.economy.Economy;
import me.rauldoq.geoAnarchy.economy.OwedRefunds;
import me.rauldoq.geoAnarchy.game.Missions.Done;
import me.rauldoq.geoAnarchy.game.Missions.Kind;
import me.rauldoq.geoAnarchy.game.Missions.Mission;
import me.rauldoq.geoAnarchy.game.Missions.Rules;
import me.rauldoq.geoAnarchy.storage.Database;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** t180: the week's pick, what counts, the pay once and the week's turn. */
class MissionsTest {

    private static final Logger QUIET = Logger.getLogger("MissionsTest");
    private static final UUID ANA = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID BETO = UUID.fromString("00000000-0000-0000-0000-00000000000b");
    private static final YamlConfiguration SHIPPED = YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml"));

    static {
        QUIET.setUseParentHandlers(false);
    }

    @TempDir
    Path folder;

    /** Wednesday 2026-12-09 15:00 in São Paulo. */
    private final long[] now = {at(2026, 12, 9, 15, 0)};
    private final FakeEconomy economy = new FakeEconomy();
    private final List<Done> done = new ArrayList<>();
    /** One mission a level, so the same three every week: easy 3 ores, medium 2 chunks, hard 5 logs. */
    private final Rules small = rules(Map.of("facil", "minerios 3", "media", "chunks 2", "dificil", "troncos 5"));
    private Database database;
    private OwedRefunds owed;

    private static long at(int year, int month, int day, int hour, int minute) {
        return ZonedDateTime.of(LocalDateTime.of(year, month, day, hour, minute), Week.ZONE).toInstant().toEpochMilli();
    }

    private static Rules rules(Map<String, String> pools) {
        YamlConfiguration c = new YamlConfiguration();
        c.set("missions.enabled", true);
        pools.forEach((level, entry) -> c.set("missions." + level + ".pool", List.of(entry)));
        c.set("missions.facil.geos", 1000);
        c.set("missions.media.geos", 2500);
        c.set("missions.dificil.geos", 5000);
        c.set("missions.facil.xp", 4000);
        c.set("missions.skills.minerios", "mineracao");
        return Rules.load(c, warning -> { throw new AssertionError(warning); });
    }

    @BeforeEach
    void open() throws Exception {
        database = new Database(folder.resolve("geoanarchy.db"));
        owed = new OwedRefunds(database, () -> economy, QUIET);
    }

    @AfterEach
    void close() {
        database.close();
    }

    private Missions missions(Rules rules) {
        return new Missions(null, database, owed, () -> now[0], () -> rules, QUIET, done::add);
    }

    private static Mission of(Missions missions, String level) {
        return missions.missions().stream().filter(mission -> mission.level().equals(level)).findFirst().orElseThrow();
    }

    @Test
    void theShippedConfigHasThePayAndAPoolOfFiveALevelAndTheLiveConfigGetsItFromTheJar() {
        Rules shipped = Rules.load(SHIPPED, warning -> { throw new AssertionError(warning); });
        // the live config.yml has no missions section: Bukkit gives the jar's config.yml as its defaults
        YamlConfiguration live = new YamlConfiguration();
        live.setDefaults(SHIPPED);
        Rules fromJar = Rules.load(live, warning -> { throw new AssertionError(warning); });
        for (Rules rules : List.of(shipped, fromJar)) {
            assertTrue(rules.enabled());
            assertEquals(Map.of("facil", 1000L, "media", 2500L, "dificil", 5000L), rules.geos(), "the owner's range: 5k only for hard");
            assertEquals(Map.of("facil", 4000L, "media", 10000L, "dificil", 20000L), rules.xp());
            for (String level : Missions.LEVELS) {
                assertEquals(5, rules.pool().get(level).size(), level);
                assertEquals(EnumSet.allOf(Kind.class), EnumSet.copyOf(rules.pool().get(level).stream().map(Mission::kind).toList()),
                        level + ": every kind once");
            }
            assertEquals("mineracao", rules.skills().get(Kind.MINERIOS));
            assertEquals("defesa", rules.skills().get(Kind.CHUNKS));
            assertEquals(1200, rules.newChunkTicks(), "60 seconds");
        }
        // harder is always more of the same thing
        for (Kind kind : Kind.values()) {
            long easy = target(shipped, "facil", kind), medium = target(shipped, "media", kind), hard = target(shipped, "dificil", kind);
            assertTrue(easy < medium && medium < hard, kind + ": " + easy + " < " + medium + " < " + hard);
        }
        List<String> warnings = new ArrayList<>();
        YamlConfiguration bad = new YamlConfiguration();
        bad.set("missions.facil.pool", List.of("minerios 120", "voar 10", "troncos", "chunks 2.800"));
        Rules partly = Rules.load(bad, warnings::add);
        assertEquals(List.of(120L, 2800L), partly.pool().get("facil").stream().map(Mission::target).toList());
        assertEquals(2, warnings.size(), "each bad entry is named in the log");
        assertFalse(Rules.load(new YamlConfiguration(), warning -> { }).enabled(), "nothing configured at all: off");
    }

    private static long target(Rules rules, String level, Kind kind) {
        return rules.pool().get(level).stream().filter(mission -> mission.kind() == kind).findFirst().orElseThrow().target();
    }

    @Test
    void theWeekStartsOnMondayInSaoPauloAndCountsUpByOne() {
        LocalDate monday = LocalDate.of(2026, 12, 7);
        assertEquals(monday, Week.monday(at(2026, 12, 7, 0, 0)));
        assertEquals(monday, Week.monday(at(2026, 12, 9, 15, 0)));
        assertEquals(monday, Week.monday(at(2026, 12, 13, 23, 59)), "Sunday night is still the same week");
        assertEquals(LocalDate.of(2026, 11, 30), Week.monday(at(2026, 12, 6, 23, 59)));
        assertEquals(Week.end(at(2026, 12, 9, 15, 0)), at(2026, 12, 14, 0, 0), "the same week as the rankings'");
        assertEquals(Missions.index(monday) + 1, Missions.index(monday.plusWeeks(1)));
        assertEquals(0, Missions.index(LocalDate.of(1970, 1, 5)));
    }

    @Test
    void theWeeksPickIsStableHasThreeKindsAndNeverRepeatsTwoWeeksRunning() {
        Rules shipped = Rules.load(SHIPPED, warning -> { });
        long first = Missions.index(LocalDate.of(2026, 12, 7));
        List<Mission> before = null;
        Set<String> seen = new HashSet<>();
        for (long week = first; week < first + 260; week++) {
            List<Mission> pick = Missions.pick(week, shipped.pool());
            assertEquals(pick, Missions.pick(week, shipped.pool()), "the same pick every time (after a restart too)");
            assertEquals(Missions.LEVELS, pick.stream().map(Mission::level).toList(), "easy, medium, hard");
            assertEquals(3, EnumSet.copyOf(pick.stream().map(Mission::kind).toList()).size(), "three different kinds");
            if (before != null) {
                for (int level = 0; level < 3; level++) {
                    assertNotEquals(before.get(level), pick.get(level), "week " + week + ", " + Missions.LEVELS.get(level));
                }
            }
            pick.forEach(mission -> seen.add(mission.id()));
            before = pick;
        }
        assertEquals(15, seen.size(), "every mission of the pool comes up");

        // a restart in the middle of the week picks the same three
        Missions one = missions(shipped);
        Missions two = missions(shipped);
        assertEquals(one.missions(), two.missions());
        assertEquals(3, one.missions().size());

        // a pool whose lists don't line up still gets three kinds
        Rules clash = rules(Map.of("facil", "minerios 1", "media", "minerios 2", "dificil", "troncos 3"));
        Map<String, List<Mission>> pool = new HashMap<>(clash.pool());
        pool.put("media", List.of(new Mission("media", Kind.MINERIOS, 2), new Mission("media", Kind.MONSTROS, 9)));
        List<Mission> fixed = Missions.pick(first, pool);
        assertEquals(List.of(Kind.MINERIOS, Kind.MONSTROS, Kind.TRONCOS), fixed.stream().map(Mission::kind).toList());
    }

    @Test
    void onlyNaturalOresLogsRipeCropsAndNaturalMonstersCount() {
        assertEquals(Kind.MINERIOS, Missions.blockKind("COAL_ORE", false));
        assertEquals(Kind.MINERIOS, Missions.blockKind("DEEPSLATE_DIAMOND_ORE", false));
        assertNull(Missions.blockKind("NETHER_GOLD_ORE", false), "GeoSkills does not mark nether ores");
        assertEquals(Kind.TRONCOS, Missions.blockKind("OAK_LOG", false));
        assertNull(Missions.blockKind("STRIPPED_OAK_LOG", false));
        assertEquals(Kind.COLHEITAS, Missions.blockKind("WHEAT", true));
        assertNull(Missions.blockKind("WHEAT", false), "an unripe crop counts nothing");
        assertEquals(Kind.COLHEITAS, Missions.blockKind("COCOA", true));
        assertNull(Missions.blockKind("STONE", true));
        assertNull(Missions.blockKind("SUGAR_CANE", true));

        // GeoSkills keeps a chunk's placed blocks as a sorted list of packed positions: a placed ore is found
        int[] marks = {Missions.pack(-33, -50, 7), Missions.pack(5, 64, 12), Missions.pack(5, 65, 12)};
        java.util.Arrays.sort(marks);
        assertTrue(Missions.marked(marks, -33, -50, 7), "placed by a player: no count");
        assertTrue(Missions.marked(marks, 5, 65, 12));
        assertFalse(Missions.marked(marks, 5, 66, 12), "the natural block above it counts");
        assertFalse(Missions.marked(marks, -33, -51, 7));
        assertFalse(Missions.marked(null, 0, 0, 0), "a chunk where nobody placed anything");
        // the same position in the next chunk is another chunk's list, so only the position inside the chunk is packed
        assertEquals(Missions.pack(5, 64, 12), Missions.pack(5 + 16, 64, 12 - 32));
        assertNotEquals(Missions.pack(5, 64, 12), Missions.pack(5, -64, 12));

        assertTrue(Missions.naturalEnemy(true, SpawnReason.NATURAL));
        assertFalse(Missions.naturalEnemy(true, SpawnReason.SPAWNER), "mob farm on a spawner");
        assertFalse(Missions.naturalEnemy(true, SpawnReason.SPAWNER_EGG));
        assertFalse(Missions.naturalEnemy(true, SpawnReason.COMMAND));
        assertFalse(Missions.naturalEnemy(false, SpawnReason.NATURAL), "a cow is not a monster");
    }

    @Test
    void aChunkCountsOnceAndOnlyIfItWasNewLand() {
        Missions missions = missions(small);
        Mission chunks = of(missions, "media");
        missions.entered(ANA, 10, 600);       // walked into it: about 30 seconds of being near it before
        missions.entered(ANA, 10, 650);       // walking in place on the border, back and forth
        missions.entered(ANA, 11, 610);
        missions.entered(ANA, 10, 700);
        assertArrayEquals(new long[]{2, 1}, missions.progressOf(ANA, chunks), "two chunks, each once: done");
        missions.entered(BETO, 12, 1_200);    // a minute near it already: someone's ground, not new land
        missions.entered(BETO, 13, 50_000);   // a water stream or an old path
        assertArrayEquals(new long[]{0, 0}, missions.progressOf(BETO, chunks));
        missions.entered(BETO, 10, 900);      // the same chunk counts for another player too while it is still new
        assertArrayEquals(new long[]{1, 0}, missions.progressOf(BETO, chunks));
    }

    @Test
    void eachMissionPaysOnceEvenAfterARestartOrALostRow() {
        Missions missions = missions(small);
        Mission ores = of(missions, "facil");
        missions.add(ANA, Kind.MINERIOS, 1);
        missions.add(ANA, Kind.MINERIOS, 1);
        missions.add(ANA, Kind.MONSTROS, 50);   // not this week's: nothing
        assertEquals(0, economy.geoBalance(ANA));
        missions.add(ANA, Kind.MINERIOS, 1);
        assertEquals(100_000, economy.geoBalance(ANA), "₲ 1.000 the moment it is done");
        assertEquals(1, done.size());
        assertEquals(4000, done.get(0).xp());
        assertEquals("mineracao", done.get(0).skill());
        missions.add(ANA, Kind.MINERIOS, 10);
        assertEquals(100_000, economy.geoBalance(ANA), "done: more ore pays nothing more");
        assertEquals(1, done.size());

        Missions restarted = missions(small);
        assertArrayEquals(new long[]{3, 1}, restarted.progressOf(ANA, ores), "kept across the restart");
        restarted.add(ANA, Kind.MINERIOS, 5);
        assertEquals(100_000, economy.geoBalance(ANA));
        assertEquals(1, done.size());

        // even if the row were lost, the economy's key pays the week's easy mission once
        database.keepMissionsOf("2000-01-03");
        Missions lost = missions(small);
        lost.add(ANA, Kind.MINERIOS, 3);
        assertEquals(100_000, economy.geoBalance(ANA));

        // the economy is down at that moment: the money is owed, then given once with the same key
        economy.available = false;
        missions.add(BETO, Kind.TRONCOS, 5);
        assertEquals(0, economy.geoBalance(BETO));
        assertEquals(1, database.owed().size());
        economy.available = true;
        owed.run();
        owed.run();
        assertEquals(500_000, economy.geoBalance(BETO), "₲ 5.000 for the hard one, once");
        assertTrue(database.owed().isEmpty());
        assertTrue(economy.done.contains(OwedRefunds.missionKey(BETO, "2026-12-07:dificil")));
    }

    @Test
    void theWeeksTurnClearsTheProgressAndPaysAgainNextWeek() {
        now[0] = at(2026, 12, 13, 23, 50);
        Missions missions = missions(small);
        Mission ores = of(missions, "facil");
        missions.add(ANA, Kind.MINERIOS, 3);
        missions.add(BETO, Kind.MINERIOS, 2);
        missions.flush();
        assertEquals(100_000, economy.geoBalance(ANA));
        assertEquals(2, database.missions("2026-12-07").size());

        now[0] = at(2026, 12, 14, 0, 0);    // Monday 00:00 in São Paulo
        assertTrue(missions.turn());
        assertFalse(missions.turn(), "once");
        assertArrayEquals(new long[]{0, 0}, missions.progressOf(ANA, ores));
        assertArrayEquals(new long[]{0, 0}, missions.progressOf(BETO, ores));
        assertTrue(database.missions("2026-12-07").isEmpty(), "last week's rows are gone");
        missions.add(ANA, Kind.MINERIOS, 3);
        assertEquals(200_000, economy.geoBalance(ANA), "a new week, a new pay");

        // a server that was off at the turn starts in the new week with nothing of the old one
        missions.add(BETO, Kind.MINERIOS, 1);
        missions.flush();
        now[0] = at(2026, 12, 21, 9, 0);
        Missions afterTheWeekend = missions(small);
        assertArrayEquals(new long[]{0, 0}, afterTheWeekend.progressOf(BETO, ores));
        assertTrue(database.missions("2026-12-14").isEmpty());
    }

    @Test
    void progressIsSavedInBatchesAndKeptAcrossARestart() {
        Missions missions = missions(small);
        Mission logs = of(missions, "dificil");
        missions.add(ANA, Kind.TRONCOS, 2);
        assertTrue(database.missions("2026-12-07").isEmpty(), "not written at every block");
        missions.flush();   // every 30 seconds, and when the plugin stops
        assertArrayEquals(new long[]{2, 0}, missions(small).progressOf(ANA, logs));
    }

    @Test
    void everyLevelKindAndSkillHasItsTexts() {
        YamlConfiguration file = YamlConfiguration.loadConfiguration(new File("src/main/resources/messages.yml"));
        Messages messages = new Messages(file, null);
        Rules shipped = Rules.load(SHIPPED, warning -> { });
        for (String level : Missions.LEVELS) {
            assertTrue(file.isString("game.missions.level." + level), level);
        }
        for (Kind kind : Kind.values()) {
            assertTrue(file.isString("game.missions.task." + kind.id), kind.id);
            assertTrue(file.isString("game.missions.skill." + shipped.skills().get(kind)), shipped.skills().get(kind));
        }
        for (String key : List.of("header", "line", "line-done", "footer", "disabled", "done", "join", "new-week", "usage", "added")) {
            String text = PlainTextComponentSerializer.plainText().serialize(messages.game("missions." + key,
                    "left", "3d 4h", "level", "Fácil", "task", "Minere 120 minérios", "done", "37", "target", "120",
                    "geos", "1.000", "xp", "4.000", "skill", "Mineração", "total", "3", "player", "Ana"));
            assertFalse(text.contains("Texto ausente") || text.contains("<prefix>") || text.contains("<gray>"), key + ": " + text);
        }
        assertEquals("[GeoAnarchy] Missão da semana cumprida: Minere 120 minérios! +₲ 1.000 e 4.000 XP de Mineração.",
                PlainTextComponentSerializer.plainText().serialize(messages.game("missions.done", "task", "Minere 120 minérios",
                        "geos", "1.000", "xp", "4.000", "skill", "Mineração")));
    }

    private static final class FakeEconomy implements Economy {
        final Map<UUID, Long> balances = new HashMap<>();
        final Set<String> done = new HashSet<>();
        boolean available = true;

        @Override public boolean available() { return available; }
        @Override public OptionalLong parse(String typed) { return OptionalLong.empty(); }
        @Override public String geos(long cents) { return Economy.NONE.geos(cents); }
        @Override public long geoBalance(UUID player) { return balances.getOrDefault(player, 0L); }
        @Override public boolean take(UUID player, long cents, String reason) { throw new AssertionError(); }
        @Override public boolean give(UUID player, long cents, String reason) { throw new AssertionError("giveOnce only"); }

        @Override
        public boolean giveOnce(String key, UUID player, long cents, String reason) {
            if (!available) {
                return false;
            }
            if (done.add(key)) {
                balances.merge(player, cents, Long::sum);
            }
            return true;
        }

        @Override public Optional<String> accountName(String typedName) { return Optional.empty(); }
        @Override public Pay pay(UUID from, String toName, long cents) { throw new AssertionError(); }
        @Override public Pay payOnce(String paymentId, UUID from, String toName, long cents) { throw new AssertionError(); }
        @Override public boolean paid(String key) { return done.contains(key); }
        @Override public Optional<Price> price(String item) { return Optional.empty(); }
    }
}
