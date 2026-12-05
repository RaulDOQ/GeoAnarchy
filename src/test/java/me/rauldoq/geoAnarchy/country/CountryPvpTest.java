package me.rauldoq.geoAnarchy.country;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** t135, /pais pvp: on until a country switches it off, kept across restarts, and who may switch it. */
class CountryPvpTest {

    private static final UUID ANA = UUID.randomUUID();
    private static final UUID BIA = UUID.randomUUID();
    private static final UUID CAIO = UUID.randomUUID();
    private static final Country BRASIL = new Country("brasil-id", "Brasil", ANA, Set.of(ANA, BIA));
    private static final Country CHILE = new Country("chile-id", "Chile", CAIO, Set.of(CAIO));

    @TempDir
    Path folder;

    private CountryPvp store() {
        return new CountryPvp(new File(folder.toFile(), "country-pvp.yml"));
    }

    @Test
    void onUntilSwitchedOffAndKeptAcrossRestarts() throws Exception {
        CountryPvp pvp = store();
        assertTrue(pvp.on("brasil-id"), "every country starts with it on (no file yet)");
        assertFalse(pvp.anyOff());
        assertTrue(pvp.set("brasil-id", false));
        assertFalse(pvp.set("brasil-id", false), "already off: nothing changes");
        assertFalse(pvp.on("brasil-id"));
        assertTrue(pvp.on("chile-id"), "other countries keep theirs");

        CountryPvp restarted = store();
        assertFalse(restarted.on("brasil-id"), "read back from the file after a restart");
        assertTrue(restarted.on("chile-id"));
        assertTrue(restarted.set("brasil-id", true));
        assertTrue(store().on("brasil-id"), "switched on again, also after a restart");
        assertFalse(store().anyOff());
    }

    @Test
    void theFounderOrWhoEditsTheSettingsMaySwitch() {
        assertTrue(CountryPvp.maySwitch(ANA, ANA, false), "the founder always");
        assertTrue(CountryPvp.maySwitch(BIA, ANA, true), "a role with setting_edit_land");
        assertFalse(CountryPvp.maySwitch(BIA, ANA, false), "a plain member");
        assertFalse(CountryPvp.maySwitch(BIA, null, false), "a country without a founder");
    }

    @Test
    void onlyHitsBetweenMembersOfACountryWithItOffAreStopped() throws Exception {
        CountryPvp pvp = store();
        assertFalse(pvp.stops(List.of(BRASIL), BIA), "on: members hit each other as before");
        pvp.set("brasil-id", false);
        assertTrue(pvp.stops(List.of(BRASIL), BIA), "off: a member can't hurt another");
        assertTrue(pvp.stops(List.of(BRASIL), ANA), "nor the founder");
        assertFalse(pvp.stops(List.of(BRASIL), CAIO), "someone from another country still can be hit");
        assertFalse(pvp.stops(List.of(CHILE), ANA), "and Chile, with it on, can still hit Brasil's members");
        assertFalse(pvp.stops(List.of(), BIA), "an attacker without a country");
    }
}
