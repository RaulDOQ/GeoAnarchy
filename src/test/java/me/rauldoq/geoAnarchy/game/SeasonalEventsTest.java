package me.rauldoq.geoAnarchy.game;

import me.rauldoq.geoAnarchy.game.SeasonalEvents.Event;
import me.rauldoq.geoAnarchy.game.SeasonalEvents.Run;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** t73: when each seasonal event runs, from the dates of eventos.yml. */
class SeasonalEventsTest {

    private static final Event NATAL = new Event("natal", "Natal", "12-20", "12-26", "Ponche de Natal", "natal-{ano}");
    private static final Event CARNAVAL = new Event("carnaval", "Carnaval", "pascoa-51", "pascoa-46", "Caipirinha", "carnaval-{ano}");
    private static final Event JUNINA = new Event("festa-junina", "Festa Junina", "06-01", "06-30", "Quentão", "festa-junina-{ano}");

    private static long at(int year, int month, int day, int hour, int minute) {
        return LocalDateTime.of(year, month, day, hour, minute).atZone(SeasonalEvents.ZONE).toInstant().toEpochMilli();
    }

    @Test
    void easterIsRightForKnownYears() {
        assertEquals(LocalDate.of(2026, 4, 5), SeasonalEvents.easter(2026));
        assertEquals(LocalDate.of(2027, 3, 28), SeasonalEvents.easter(2027));
        assertEquals(LocalDate.of(2028, 4, 16), SeasonalEvents.easter(2028));
        assertEquals(LocalDate.of(2030, 4, 21), SeasonalEvents.easter(2030));
    }

    @Test
    void carnavalRunsFromTheFridayBeforeToAshWednesday() {
        Run run = SeasonalEvents.run(CARNAVAL, 2027);
        assertEquals(at(2027, 2, 5, 0, 0), run.start(), "Friday 5 February 2027");
        assertEquals(at(2027, 2, 11, 0, 0), run.end(), "all of Ash Wednesday, 10 February");
        assertEquals(java.time.DayOfWeek.FRIDAY, SeasonalEvents.day("pascoa-51", 2028).getDayOfWeek());
        assertEquals(java.time.DayOfWeek.WEDNESDAY, SeasonalEvents.day("pascoa-46", 2028).getDayOfWeek());
    }

    @Test
    void anEventRunsFromItsFirstDayToTheEndOfItsLast() {
        List<Event> all = List.of(NATAL, CARNAVAL, JUNINA);
        assertNull(SeasonalEvents.due(all, at(2026, 12, 19, 23, 59)));
        assertEquals("natal-2026", SeasonalEvents.due(all, at(2026, 12, 20, 0, 0)).id());
        assertEquals("natal-2026", SeasonalEvents.due(all, at(2026, 12, 26, 23, 59)).id());
        assertNull(SeasonalEvents.due(all, at(2026, 12, 27, 0, 0)));
        assertEquals("carnaval-2027", SeasonalEvents.due(all, at(2027, 2, 8, 12, 0)).id());
        assertEquals("festa-junina-2027", SeasonalEvents.due(all, at(2027, 6, 15, 12, 0)).id());
        assertNull(SeasonalEvents.due(all, at(2027, 7, 1, 0, 0)));
    }

    @Test
    void anEventAcrossNewYearBelongsToTheYearItStarted() {
        Event reveillon = new Event("reveillon", "Réveillon", "12-30", "01-02", "Champanhe", "reveillon-{ano}");
        Run run = SeasonalEvents.due(List.of(reveillon), at(2027, 1, 1, 10, 0));
        assertEquals("reveillon-2026", run.id());
        assertEquals(at(2027, 1, 3, 0, 0), run.end());
        assertEquals("reveillon-2026", SeasonalEvents.tag(reveillon, run.year()));
    }

    @Test
    void theListShowsThisYearsDatesUntilTheyArePast() {
        assertEquals(2026, SeasonalEvents.next(NATAL, at(2026, 12, 6, 12, 0)).year());
        assertEquals(2026, SeasonalEvents.next(NATAL, at(2026, 12, 26, 12, 0)).year());
        assertEquals(2027, SeasonalEvents.next(NATAL, at(2026, 12, 27, 0, 0)).year());
        assertEquals(at(2027, 2, 5, 0, 0), SeasonalEvents.next(CARNAVAL, at(2026, 12, 6, 12, 0)).start());
    }

    @Test
    void tagsAndBoostMinutes() {
        assertEquals("natal-2026", SeasonalEvents.tag(NATAL, 2026));
        assertEquals("festa-junina-2027", SeasonalEvents.tag(JUNINA, 2027));
        assertEquals(10_080, SeasonalEvents.minutesLeft(at(2026, 12, 20, 0, 0), at(2026, 12, 27, 0, 0)));
        assertEquals(1, SeasonalEvents.minutesLeft(0, 1));
    }

    @Test
    void theShippedFileHasTheThreeEventsWithReadableDates() {
        YamlConfiguration file = YamlConfiguration.loadConfiguration(new File("src/main/resources/eventos.yml"));
        assertEquals(List.of("natal", "carnaval", "festa-junina"), List.copyOf(file.getConfigurationSection("eventos").getKeys(false)));
        for (String key : file.getConfigurationSection("eventos").getKeys(false)) {
            var one = file.getConfigurationSection("eventos." + key);
            Event event = new Event(key, one.getString("nome"), one.getString("inicio"), one.getString("fim"),
                    one.getString("bebida"), one.getString("tag"));
            assertEquals(key + "-2027", SeasonalEvents.tag(event, 2027));
            SeasonalEvents.run(event, 2027);
        }
        assertEquals(25, file.getInt("bonus-xp"));
    }
}
