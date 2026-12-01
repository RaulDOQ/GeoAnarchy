package me.rauldoq.geoAnarchy.game;

import me.rauldoq.geoAnarchy.config.Settings;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DrunkTest {

    private static final Settings.Drunk SHIPPED =
            Settings.load(YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml"))).drunk();

    @Test
    void nothingUpToTheStartLevelAndEverythingFromTheFullLevel() {
        assertEquals(0, Drunk.share(0, 3, 40));
        assertEquals(0, Drunk.share(3, 3, 40));
        assertEquals(0, Drunk.share(-20, 3, 40), "a hangover is a level below zero");
        assertEquals(1, Drunk.share(40, 3, 40));
        assertEquals(1, Drunk.share(100, 3, 40));
        // one vodka (20) is already easy to see, a beer (5) barely
        assertEquals(0.46, Drunk.share(20, 3, 40), 0.01);
        assertTrue(Drunk.share(5, 3, 40) < 0.06);
        for (int level = 3; level < 40; level++) {
            assertTrue(Drunk.share(level, 3, 40) < Drunk.share(level + 1, 3, 40), "level " + level);
        }
    }

    @Test
    void fallsGrowWithTheDrinks() {
        assertEquals(0, Drunk.fallChance(0, 1.5));
        assertEquals(0, Drunk.fallChance(1, 0), "0 a minute switches the falls off");
        // a chance a second that adds up to the falls a minute of the settings
        assertEquals(1.5, Drunk.fallChance(1, 1.5) * 60, 1e-9);
        assertEquals(0.54, Drunk.fallChance(0.36, 1.5) * 60, 1e-9);
        assertTrue(Drunk.fallChance(0.2, 1.5) < Drunk.fallChance(0.8, 1.5));
    }

    @Test
    void hiccupsComeFasterTheDrunkerThePlayer() {
        assertEquals(60, Drunk.hiccupSeconds(0, 15, 60, 0.5));
        assertEquals(15, Drunk.hiccupSeconds(1, 15, 60, 0.5));
        assertEquals(7.5, Drunk.hiccupSeconds(1, 15, 60, 0), "luck makes it half...");
        assertEquals(22.5, Drunk.hiccupSeconds(1, 15, 60, 1), "...to one and a half times as long");
        assertTrue(Drunk.hiccupSeconds(0.3, 15, 60, 0.5) > Drunk.hiccupSeconds(0.7, 15, 60, 0.5));
    }

    @Test
    void aFileWithoutTheDrunkSectionUsesTheShippedValues() throws Exception {
        YamlConfiguration old = new YamlConfiguration();
        old.loadFromString("coffee:\n  worst-seconds: 15\n");
        assertEquals(SHIPPED, Settings.load(old).drunk());
        assertEquals(new Settings.Drunk(true, false, 3, 40, 10, 3, 3, 6, 10, 40, 0.12), SHIPPED);
    }

    @Test
    void oddSettingsAreKeptSane() throws Exception {
        YamlConfiguration odd = new YamlConfiguration();
        odd.loadFromString("drunk:\n  start-level: 40\n  full-level: 10\n  warp-level: 0\n"
                + "  falls:\n    min-seconds: 6\n    max-seconds: 2\n  hiccups:\n    max-seconds: 0\n");
        Settings.Drunk drunk = Settings.load(odd).drunk();
        assertEquals(41, drunk.fullLevel(), "the full level is always above the start level");
        assertEquals(0, drunk.warpLevel(), "0 switches the warped screen off");
        assertEquals(6, drunk.fallMaxSeconds());
        assertEquals(0, drunk.hiccupMaxSeconds(), "0 switches the hiccups off");
    }
}
