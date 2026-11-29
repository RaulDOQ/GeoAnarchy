package me.rauldoq.geoAnarchy.country;

import org.junit.jupiter.api.Test;
import static me.rauldoq.geoAnarchy.country.Countries.Presence.*;
import static org.junit.jupiter.api.Assertions.*;

class CountryPresenceTest {
    @Test void unavailableAndFailedLookupsDoNotConfirmDeletion() {
        assertEquals(UNAVAILABLE, Countries.NONE.presence("id"));
        assertEquals(UNAVAILABLE, LandsHook.presence(false, () -> { throw new AssertionError(); }));
        assertEquals(UNKNOWN, LandsHook.presence(true, () -> null));
        assertEquals(UNKNOWN, LandsHook.presence(true, () -> { throw new IllegalStateException(); }));
    }
}
