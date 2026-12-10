package me.rauldoq.geoAnarchy.economy;

import me.rauldoq.geoAnarchy.storage.Database;

import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * Money a player is owed because giving it back failed: a /depositar whose money left the wallet but could not
 * reach the country's bank, and whose refund then failed too (the economy could not save, say). It is kept in
 * geoanarchy.db and given back every few minutes until it works, so it is never lost.
 */
public final class OwedRefunds implements Runnable {

    private final Database database;
    private final Supplier<Economy> economy;
    private final Logger log;

    public OwedRefunds(Database database, Supplier<Economy> economy, Logger log) {
        this.database = database;
        this.economy = economy;
        this.log = log;
    }

    /** Only a returned refusal certifies that the bank moved no money. */
    public boolean refundDeposit(long id, java.util.UUID player, long cents) {
        return economy.get().giveOnce("geoanarchy:bank-refund:" + id, player, cents, "discord:/depositar devolvido");
    }

    public static String stepKey(java.util.UUID player, String step) {
        return "step:" + player + ":" + step;
    }

    /** t180: one weekly mission's pay, "2026-12-07:facil": once per player, level and week. */
    public static String missionKey(java.util.UUID player, String mission) {
        return "mission:" + player + ":" + mission;
    }

    private static final String STEP = "Primeiros passos: ";
    private static final String MISSION = "Missão da semana: ";

    /** Keep the same key on a deferred payment, including owed step rows from older versions. */
    public void reward(java.util.UUID player, String step, long cents) {
        give(stepKey(player, step), player, cents, STEP + step);
    }

    /** t180: a weekly mission's Geos; if the economy can't take it now, it is owed and given later with the same key. */
    public void missionReward(java.util.UUID player, String mission, long cents) {
        give(missionKey(player, mission), player, cents, MISSION + mission);
    }

    private void give(String key, java.util.UUID player, long cents, String reason) {
        if (!economy.get().giveOnce(key, player, cents, reason))
            database.addOwed(player, cents, reason, System.currentTimeMillis());
    }

    /** Tries every money still owed again. Runs on the server thread. */
    @Override
    public void run() {
        for (Database.Owed owed : database.owed()) {
            String key = owed.reason().startsWith(STEP) ? stepKey(owed.player(), owed.reason().substring(STEP.length()))
                    : owed.reason().startsWith(MISSION) ? missionKey(owed.player(), owed.reason().substring(MISSION.length()))
                    : "geoanarchy:owed:" + owed.id();
            if (owed.bankRefund()) key = "geoanarchy:bank-refund:" + owed.id();
            if (economy.get().giveOnce(key, owed.player(), owed.cents(), owed.reason())) {
                database.deleteOwed(owed);
                log.info("Gave back " + owed.cents() + " cents owed to " + owed.player() + " (" + owed.reason() + ").");
            }
        }
    }
}
