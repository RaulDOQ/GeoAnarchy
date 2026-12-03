package me.rauldoq.geoAnarchy.game;

import me.rauldoq.geoAnarchy.config.Settings;
import me.rauldoq.geoAnarchy.game.Week.Place;
import me.rauldoq.geoAnarchy.game.Week.Score;
import me.rauldoq.geoAnarchy.storage.Database;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeekTest {

    private static long at(int year, int month, int day, int hour, int minute) {
        return ZonedDateTime.of(LocalDateTime.of(year, month, day, hour, minute), Week.ZONE).toInstant().toEpochMilli();
    }

    private static Score score(String name, long value) {
        return new Score(name.toLowerCase(), name, value, String.valueOf(value));
    }

    private static List<String> names(Place place) {
        return place.who().stream().map(Score::name).toList();
    }

    @Test
    void theWeekEndsOnMondayAtMidnightInSaoPaulo() {
        // 2026-12-02 is a Wednesday; the next Monday is 2026-12-07
        long monday = at(2026, 12, 7, 0, 0);
        assertEquals(monday, Week.end(at(2026, 12, 2, 15, 30)));
        assertEquals(monday, Week.end(at(2026, 12, 6, 23, 59)), "Sunday night still ends at the coming midnight");
        assertEquals(at(2026, 12, 14, 0, 0), Week.end(monday), "a week that began at midnight runs a full week");
        assertEquals(at(2026, 12, 14, 0, 0), Week.end(at(2026, 12, 7, 0, 1)));
        // 00:00 in São Paulo is 03:00 UTC (no daylight saving time since 2019)
        assertEquals(java.time.Instant.parse("2026-12-07T03:00:00Z").toEpochMilli(), monday);
        // a server down for two weeks: the week that began then still ends at the first Monday after it
        assertEquals(at(2026, 11, 30, 0, 0), Week.end(at(2026, 11, 23, 12, 0)));
    }

    @Test
    void theGainIsNowMinusTheStartAndNewcomersStartFromZero() {
        Map<String, Long> gains = Week.gains(Map.of("a", 500L, "b", 90L, "new", 40L, "down", 10L),
                Map.of("a", 200L, "b", 90L, "down", 30L, "gone", 5L));
        assertEquals(300, gains.get("a"));
        assertEquals(0, gains.get("b"));
        assertEquals(40, gains.get("new"), "not there when the week began: new since then, so all of it counts");
        assertEquals(0, gains.get("down"), "a number that went down gains nothing");
        assertEquals(4, gains.size(), "someone with a start but no number now is left out");
    }

    @Test
    void thePodiumIsThreePlacesBestFirstOnlyAboveZero() {
        List<Place> places = Week.podium(List.of(score("Ana", 5), score("Bia", 50), score("Caio", 0), score("Duda", 20),
                score("Edu", 10)));
        assertEquals(3, places.size());
        assertEquals(List.of("Bia"), names(places.get(0)));
        assertEquals(List.of("Duda"), names(places.get(1)));
        assertEquals(List.of("Edu"), names(places.get(2)));
        assertEquals(List.of(1, 2, 3), places.stream().map(Place::rank).toList());
        assertTrue(Week.podium(List.of(score("Caio", 0))).isEmpty(), "nobody gained anything: an empty podium");
    }

    @Test
    void tiesShareThePlaceAndTheNextPlaceIsSkipped() {
        // two tied first: both 1st, the next is 3rd, and that is the whole podium
        List<Place> places = Week.podium(List.of(score("Zeca", 9), score("ana", 9), score("Bia", 4), score("Caio", 2)));
        assertEquals(2, places.size());
        assertEquals(1, places.get(0).rank());
        assertEquals(List.of("ana", "Zeca"), names(places.get(0)), "names in order within a place, ignoring case");
        assertEquals(3, places.get(1).rank());
        assertEquals(List.of("Bia"), names(places.get(1)));
        assertEquals(Set.of("zeca", "ana", "bia"), Week.winners(places));

        // three tied for third: all three get the tag
        places = Week.podium(List.of(score("A", 9), score("B", 8), score("C", 1), score("D", 1), score("E", 1)));
        assertEquals(List.of(1, 2, 3), places.stream().map(Place::rank).toList());
        assertEquals(List.of("C", "D", "E"), names(places.get(2)));
        assertEquals(5, Week.winners(places).size());

        // capped grinders: everyone the same, everyone 1st
        places = Week.podium(List.of(score("A", 7), score("B", 7), score("C", 7), score("D", 7)));
        assertEquals(1, places.size());
        assertEquals(4, places.get(0).who().size());
    }

    @Test
    void theRankingsChannelComesFromThePluginWhenTheServerFileLacksIt() {
        YamlConfiguration shipped = YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml"));
        assertEquals(1577744135840858152L, Settings.load(shipped).rankingsChannel());

        // the server's config.yml from before 3.12.3 has no such key: Bukkit gives the plugin's own as the default
        YamlConfiguration live = new YamlConfiguration();
        live.set("discord.channels.war", 1L);
        live.setDefaults(shipped);
        assertEquals(1577744135840858152L, Settings.load(live).rankingsChannel());

        live.set("discord.channels.rankings", 0);
        assertEquals(0, Settings.load(live).rankingsChannel(), "0 = no posts");
        live.set("discord.channels.rankings", "");
        assertEquals(0, Settings.load(live).rankingsChannel(), "empty = no posts");
        live.set("discord.channels.rankings", "1234");
        assertEquals(1234, Settings.load(live).rankingsChannel(), "an id in quotes works too");
        assertEquals(0, Settings.load(new YamlConfiguration()).rankingsChannel(), "nothing anywhere: no posts");
    }

    @Test
    void theWeekIsKeptAndReplacedAllAtOnce(@TempDir Path folder) throws Exception {
        try (Database database = new Database(folder.resolve("geoanarchy.db"))) {
            database.saveWeekly(Map.of("start", 1L, "base.xp.a", 10L), false);
            database.saveWeekly(Map.of("base.xp.b", 20L), false);
            assertEquals(Map.of("start", 1L, "base.xp.a", 10L, "base.xp.b", 20L), database.weekly());
            database.saveWeekly(Map.of("start", 2L, "tag.xp.a", 1L), true);
            assertEquals(Map.of("start", 2L, "tag.xp.a", 1L), database.weekly(), "a new week replaces everything");
        }
        try (Database again = new Database(folder.resolve("geoanarchy.db"))) {
            assertEquals(2L, again.weekly().get("start"), "kept across a restart");
        }
    }

    @Test
    void timeLeftReadsWell() {
        assertEquals("3d 4h", Weekly.left((3 * 24 + 4) * 3_600_000L + 5_000));
        assertEquals("5h 12min", Weekly.left((5 * 60 + 12) * 60_000L));
        assertEquals("1min", Weekly.left(-5));
        assertEquals("12.300", Weekly.number(12_300));
    }
}
