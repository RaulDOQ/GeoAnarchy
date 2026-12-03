package me.rauldoq.geoAnarchy.country;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Offers of white peace between two countries at war (/paz). Both sides must want it: one side offers, and the war
 * only ends when the other side answers while the offer is still open. Asking again from the same side just opens
 * its offer again; it never ends the war on its own.
 */
final class PeaceOffers {

    private final Map<String, Long> open = new ConcurrentHashMap<>();
    private final long millis;

    PeaceOffers(long millis) {
        this.millis = millis;
    }

    /**
     * A side asks for peace with its enemy.
     *
     * @return true when the enemy's own offer is still open, so both want it and the war ends; false when this
     *         side's offer was opened (or opened again) and now waits for the enemy
     */
    boolean want(String side, String enemy, long now) {
        Long theirs = open.remove(enemy + ">" + side);
        if (theirs != null && theirs > now) {
            open.remove(side + ">" + enemy);
            return true;
        }
        open.put(side + ">" + enemy, now + millis);
        return false;
    }
}
