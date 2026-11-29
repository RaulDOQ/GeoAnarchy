package me.rauldoq.geoAnarchy.country;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CountryPresenceTest {
    @Test void onlyConfirmedLandsDeletionsRemoveAListing() {
        assertFalse(LandsHook.confirmedDeletion(false, false, () -> { throw new AssertionError(); }));
        assertFalse(LandsHook.confirmedDeletion(true, true, () -> false));
        assertFalse(LandsHook.confirmedDeletion(true, false, () -> { throw new IllegalStateException(); }));
        assertFalse(LandsHook.confirmedDeletion(true, false, () -> true));
        assertTrue(LandsHook.confirmedDeletion(true, false, () -> false));
    }
}
