package me.rauldoq.geoAnarchy.country;

import me.angeschossen.lands.api.LandsIntegration;
import me.angeschossen.lands.api.applicationframework.util.ULID;
import me.angeschossen.lands.api.events.land.block.LandBlockPlaceEvent;
import me.angeschossen.lands.api.events.war.WarEndEvent;
import me.angeschossen.lands.api.events.war.WarStartEvent;
import me.angeschossen.lands.api.events.war.captureflag.CaptureFlagCapturedEvent;
import me.angeschossen.lands.api.land.Land;
import me.angeschossen.lands.api.land.block.LandBlock;
import me.angeschossen.lands.api.land.block.LandBlockType;
import me.angeschossen.lands.api.memberholder.MemberHolder;
import me.angeschossen.lands.api.nation.Nation;
import me.angeschossen.lands.api.war.War;
import me.angeschossen.lands.api.war.WarState;
import me.angeschossen.lands.api.war.captureflag.CaptureFlag;
import me.angeschossen.lands.api.war.enums.WarResult;
import me.angeschossen.lands.api.war.enums.WarStatus;
import me.angeschossen.lands.api.war.enums.WarTeam;
import me.rauldoq.geoAnarchy.config.Messages;
import me.rauldoq.geoAnarchy.config.Settings;
import me.rauldoq.geoAnarchy.economy.Economy;
import me.rauldoq.geoAnarchy.storage.Database;
import me.rauldoq.geoAnarchy.storage.Database.WarDebt;
import me.rauldoq.geoAnarchy.storage.Database.WarStart;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.logging.Level;

/**
 * t139 (the owner's war rules of 2026-12-05): what a war costs.
 * <ul>
 *   <li>At a war's start its two sides' chunks and members, with each member's money, are saved (geoanarchy.db).</li>
 *   <li>A side that captures 30% of the other's chunks at the start (at least 3) wins at once. The loser's bank pays
 *       30% (Lands robs its "end" share, 20%; the rest is taken here) and the loser drops a level (Lands' cmds).</li>
 *   <li>That win and a surrender also take 30% of what each member of the loser had at the start, members who left
 *       since too: what they have now, up to that; the rest is a debt, taken on login and every five minutes into
 *       the winner's bank, dropped if the winner country is gone. Money in cents, a take at most once per attempt.</li>
 *   <li>A country with nobody online loses at most wars.offline-capture-cap-percent of its chunks per war day.</li>
 * </ul>
 * A war already fighting without a saved start (it began before 3.18) is adopted: see {@link #adoptRunning()}.
 */
public final class WarStakes implements Listener {

    static final long DAY = 86_400_000L;
    /** Records of wars that never ended here (Lands deleted them quietly) are forgotten after this long. */
    private static final long FORGET_AFTER = 7 * DAY;
    static final int PERCENT = 30;
    static final int MIN_TARGET = 3;

    private final Plugin plugin;
    private final LandsIntegration lands;
    private final Database database;
    private final Supplier<Settings> settings;
    private final Supplier<Messages> messages;
    private final Supplier<Economy> economy;
    /** The wars with a saved start, by "attackerId>defenderId". */
    private final Map<String, WarStart> started = new ConcurrentHashMap<>();
    /** Wars a 30% capture is about to end (once each). */
    private final Set<String> capturing = ConcurrentHashMap.newKeySet();
    /** The war being ended right now by a 30% capture: its end makes the members pay. */
    private volatile String endingByCapture;
    /** Wars that just ended with a loser who pays, until their bill is settled. */
    private final Map<String, Ended> fresh = new ConcurrentHashMap<>();
    /** Lands' ids of the wars that ended since the server started: never adopted again. */
    private final Set<String> closed = ConcurrentHashMap.newKeySet();

    /** A war that ended with a loser who pays: the members' debts and the loser's bank before Lands robbed it. */
    record Ended(List<Long> debts, MemberHolder winner, MemberHolder loser, double bankBefore, boolean surrender) {
    }

    WarStakes(Plugin plugin, LandsIntegration lands, Database database, Supplier<Settings> settings,
              Supplier<Messages> messages, Supplier<Economy> economy) {
        this.plugin = plugin;
        this.lands = lands;
        this.database = database;
        this.settings = settings;
        this.messages = messages;
        this.economy = economy;
        database.forgetWars(System.currentTimeMillis() - FORGET_AFTER);
        for (WarStart start : database.warStarts()) {
            started.put(start.war(), start);
        }
    }

    // ---- The arithmetic ----

    /** Chunks a side must capture to win at once: 30% of the enemy's chunks at the start, rounded up, at least 3. */
    static int target(int enemyChunks) {
        return Math.max(MIN_TARGET, (Math.max(0, enemyChunks) * PERCENT + 99) / 100);
    }

    /** 30% of an amount of cents, rounded down. */
    static long share(long cents) {
        return Math.max(0, cents) * PERCENT / 100;
    }

    /** What the loser's bank still pays after Lands' own robbery, so the winner gets 30% of the bank before the end. */
    static long topUp(long bankBefore, long bankAfter) {
        long robbed = Math.max(0, bankBefore - bankAfter);
        return Math.max(0, Math.min(share(bankBefore) - robbed, bankAfter));
    }

    /** What to take from a member now: what they owe, up to what they have. */
    static long takeNow(long owed, long balance) {
        return Math.max(0, Math.min(owed, balance));
    }

    /** How many chunks a side with nobody online may lose per war day (at least 1). 0 = no limit. */
    static int cap(int startChunks, int percent) {
        return percent <= 0 ? 0 : Math.max(1, Math.max(0, startChunks) * percent / 100);
    }

    /**
     * An adopted war's estimate of a side's chunks at the war's start: what it has now plus what the enemy captured
     * from it in this war (Lands counts captures, not which chunks). Chunks it took from the enemy are not taken off,
     * nor captures it kept at the minimum size: the estimate is never below the truth, so the 30% is never easier.
     */
    static int adoptedStart(int chunksNow, int capturedByEnemy) {
        return Math.max(0, chunksNow) + Math.max(0, capturedByEnemy);
    }

    /** When the current war day began: war days are 24 h blocks from the war's start. */
    static long dayStart(long started, long now) {
        return now <= started ? started : started + (now - started) / DAY * DAY;
    }

    static long cents(double geos) {
        return Math.round(geos * 100);
    }

    static String key(WarState war) {
        return war.getAttacker().getULID() + ">" + war.getDefender().getULID();
    }

    /** The take of one attempt at a debt: GeoEconomy moves the money at most once per key. */
    static String takeKey(String nonce, int attempt) {
        return "geoanarchy:war-debt:" + nonce + ":" + attempt;
    }

    /** "5h07" or "12 min": how long until a moment. */
    static String until(long millis) {
        long minutes = Math.max(1, (millis + 59_999) / 60_000);
        return minutes < 60 ? minutes + " min" : minutes / 60 + "h" + String.format("%02d", minutes % 60);
    }

    // ---- The war's start and its captures ----

    /** True for a war that started on this version (it follows the new rules). */
    boolean recorded(WarState war) {
        return war != null && started.containsKey(key(war));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWarStart(WarStartEvent event) {
        War war = event.getWar();
        Runnable save = () -> safely("save a war's start", () -> {
            MemberHolder attacker = war.getAttacker();
            MemberHolder defender = war.getDefender();
            long now = System.currentTimeMillis();
            WarStart start = new WarStart(key(war), LandsHook.quietly(() -> war.getStarted().getTime(), now),
                    attacker.getChunksAmount(), defender.getChunksAmount());
            database.startWar(start, balances(attacker), balances(defender));
            started.put(start.war(), start);
            plugin.getLogger().info("War " + attacker.getName() + " x " + defender.getName() + " started: "
                    + start.attackerChunks() + " x " + start.defenderChunks() + " chunks; winning at once takes "
                    + target(start.defenderChunks()) + " (attacker) or " + target(start.attackerChunks()) + " (defender).");
        });
        if (Bukkit.isPrimaryThread()) {
            save.run();
        } else {
            Bukkit.getScheduler().runTask(plugin, save);
        }
    }

    private Map<UUID, Long> balances(MemberHolder side) {
        Economy money = economy.get();
        Map<UUID, Long> out = new HashMap<>();
        for (UUID member : LandsHook.members(side)) {
            out.put(member, money.available() ? Math.max(0, money.geoBalance(member)) : 0L);
        }
        return out;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onCaptured(CaptureFlagCapturedEvent event) {
        safely("count a capture", () -> {
            CaptureFlag flag = event.getCaptureFlag();
            War war = LandsHook.warOf(flag);
            WarStart start = war == null ? null : started.get(key(war));
            if (start == null) {
                return;
            }
            boolean byAttacker = "ATTACKER".equalsIgnoreCase(String.valueOf(flag.getPlacedByTeam()));
            MemberHolder captor = byAttacker ? war.getAttacker() : war.getDefender();
            MemberHolder victim = byAttacker ? war.getDefender() : war.getAttacker();
            var at = flag.getPosition();
            String chunk = at.getWorld().getName() + ":" + at.getChunkX() + ":" + at.getChunkZ();
            boolean nobodyOnline = victim.getOnlinePlayers().isEmpty();
            int held = database.capture(start.war(), chunk, byAttacker ? "A" : "D", System.currentTimeMillis(), nobodyOnline);
            int target = target(byAttacker ? start.defenderChunks() : start.attackerChunks());
            plugin.getLogger().info(captor.getName() + " captured " + chunk + " from " + victim.getName()
                    + (nobodyOnline ? " (nobody of it online)" : "") + ": " + held + " of " + target + " chunks to win.");
            winIfReached(war, captor, victim, held, target);
        });
    }

    /** A side that holds its target wins: the war is ended on the next tick (once). */
    private void winIfReached(War war, MemberHolder captor, MemberHolder victim, int held, int target) {
        if (held >= target && capturing.add(key(war))) {
            Bukkit.getScheduler().runTask(plugin, () -> safely("end a war by capture",
                    () -> winByCapture(war, captor, victim, held)));
        }
    }

    /**
     * t139b (owner, 2026-12-05: "apply it to wars happening right now"): every second once Lands and GeoEconomy are
     * ready, a war fighting without a saved start (it began before 3.18) gets one now, so the new rules apply to it:
     * <ul>
     *   <li>its members are today's, and their 30% is of the money they have now;</li>
     *   <li>the captures already made count, by Lands' own count per side (saved as captures of unknown chunks);</li>
     *   <li>each side's start is estimated as {@link #adoptedStart};</li>
     *   <li>the offline cap counts from now; war days still from Lands' start of the war.</li>
     * </ul>
     * A side that already holds 30% wins at once, the same way as by a capture.
     */
    void adoptRunning() {
        if (!economy.get().available()) {
            return; // the members' money is not known yet
        }
        Set<String> seen = new java.util.HashSet<>();
        for (Land land : lands.getLands()) {
            War war = LandsHook.quietly(() -> land.isInWar() ? land.getWar() : null, null);
            if (war == null || !seen.add(key(war)) || started.containsKey(key(war))
                    || closed.contains(String.valueOf(war.getULID()))
                    || LandsHook.quietly(war::getState, null) != WarStatus.FIGHT) {
                continue;
            }
            safely("adopt a running war", () -> adopt(war));
        }
    }

    private void adopt(War war) {
        MemberHolder attacker = war.getAttacker();
        MemberHolder defender = war.getDefender();
        int byAttacker = Math.max(0, LandsHook.quietly(() -> war.getAttackerStats().getCaptures(), 0));
        int byDefender = Math.max(0, LandsHook.quietly(() -> war.getDefenderStats().getCaptures(), 0));
        long now = System.currentTimeMillis();
        WarStart start = new WarStart(key(war), LandsHook.quietly(() -> war.getStarted().getTime(), now),
                adoptedStart(attacker.getChunksAmount(), byDefender), adoptedStart(defender.getChunksAmount(), byAttacker));
        database.startWar(start, balances(attacker), balances(defender), byAttacker, byDefender, now);
        started.put(start.war(), start);
        int attackerTarget = target(start.defenderChunks());
        int defenderTarget = target(start.attackerChunks());
        plugin.getLogger().info("War " + attacker.getName() + " x " + defender.getName() + " (running since before 3.18)"
                + " now follows the new rules: captures so far " + byAttacker + " x " + byDefender + "; start estimated "
                + start.attackerChunks() + " x " + start.defenderChunks() + " chunks (now + captured by the enemy);"
                + " winning at once takes " + attackerTarget + " (attacker) or " + defenderTarget + " (defender).");
        if (byAttacker >= attackerTarget) {
            winIfReached(war, attacker, defender, byAttacker, attackerTarget);
        } else {
            winIfReached(war, defender, attacker, byDefender, defenderTarget);
        }
    }

    /** Ends the war with this winner, then tops the bank's share up to 30% and settles the members' part. */
    private void winByCapture(War war, MemberHolder winner, MemberHolder loser, int held) {
        String key = key(war);
        capturing.remove(key);
        if (!started.containsKey(key)) {
            return; // it ended some other way meanwhile
        }
        // Lands calls a defender's win with no kills a draw (kills are worth 0 points here)
        if (winner.getULID().equals(war.getDefender().getULID()) && war.getDefenderStats().getKills() == 0) {
            war.getDefenderStats().setKills(1);
        }
        boolean ended;
        endingByCapture = key;
        try {
            ended = LandsHook.end(war, winner);
        } finally {
            endingByCapture = null;
        }
        Ended bill = fresh.remove(key);
        if (!ended || bill == null) {
            plugin.getLogger().warning("War " + key + ": " + winner.getName() + " captured " + held
                    + " chunks, but Lands did not end the war as a win (ended: " + ended + ").");
            return;
        }
        long extra = topUp(cents(bill.bankBefore()), cents(loser.getBalance()));
        if (extra > 0 && !loser.modifyBalance(-extra / 100.0)) {
            extra = 0;
        } else if (extra > 0 && !winner.modifyBalance(extra / 100.0)) {
            loser.modifyBalance(extra / 100.0); // the winner's bank refused it: back to the loser
            extra = 0;
        }
        plugin.getLogger().info("War " + winner.getName() + " won against " + loser.getName() + " by capture ("
                + held + " chunks); the loser's bank paid " + economy.get().geos(extra) + " on top of Lands' robbery.");
        settle(bill, held);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWarEnd(WarEndEvent event) {
        safely("close a war's record", () -> {
            War war = event.getWar();
            String key = key(war);
            closed.add(String.valueOf(war.getULID()));
            if (started.remove(key) == null) {
                return; // not started on this version: the old rules
            }
            MemberHolder winner = event.getWinner();
            MemberHolder loser = event.getLoser();
            WarResult result = event.getResult();
            boolean surrender = result == WarResult.SURRENDERED;
            // a fought end is END in Lands 9.3.0 (NORMAL in the API this is compiled against): compared by elimination
            boolean fought = result != null && !surrender && result != WarResult.DRAW && result != WarResult.ADMIN;
            boolean pays = winner != null && loser != null && (surrender || fought && key.equals(endingByCapture));
            List<WarDebt> debts = new ArrayList<>();
            if (pays) {
                String side = loser.getULID().equals(war.getAttacker().getULID()) ? "A" : "D";
                for (Map.Entry<UUID, Long> member : database.warMembers(key, side).entrySet()) {
                    long due = share(member.getValue());
                    if (due > 0) {
                        debts.add(new WarDebt(0, member.getKey(), UUID.randomUUID().toString(), winner.getULID().toString(),
                                winner.getName(), loser.getName(), due, 0, 0, 0, false));
                    }
                }
            }
            List<Long> ids = database.endWar(key, debts);
            if (!pays) {
                return;
            }
            // Lands robs the bank after this event, in the same call
            Ended bill = new Ended(ids, winner, loser, loser.getBalance(), surrender);
            fresh.put(key, bill);
            if (surrender) {
                Bukkit.getScheduler().runTask(plugin, () -> safely("settle a surrender", () -> {
                    if (fresh.remove(key, bill)) {
                        settle(bill, 0);
                    }
                }));
            }
        });
    }

    /** Takes the members' part now (what they have), tells those online, and tells everyone the result. */
    private void settle(Ended bill, int captured) {
        long paid = 0;
        long owing = 0;
        for (long id : bill.debts()) {
            WarDebt debt = database.warDebt(id).map(this::collect).orElse(null);
            if (debt == null) {
                continue;
            }
            paid += debt.taken();
            owing += debt.owed();
            Player member = Bukkit.getPlayer(debt.player());
            if (member != null) {
                tell(member, debt);
            }
        }
        long bank = Math.max(0, cents(bill.bankBefore()) - cents(bill.loser().getBalance()));
        Messages texts = messages.get();
        Economy money = economy.get();
        Component line = texts.game(bill.surrender() ? "war-won-surrender" : "war-won-capture",
                "winner", bill.winner().getName(), "loser", bill.loser().getName(), "captured", String.valueOf(captured),
                "bank", money.geos(bank), "members", money.geos(paid));
        if (owing > 0) {
            line = line.append(texts.game("war-won-owing", "debt", money.geos(owing)));
        }
        if (!PlainTextComponentSerializer.plainText().serialize(line).isBlank()) {
            Bukkit.broadcast(line);
        }
        plugin.getLogger().info("War bill: " + bill.loser().getName() + " to " + bill.winner().getName() + ": bank "
                + money.geos(bank) + ", members paid " + money.geos(paid) + ", members owe " + money.geos(owing) + ".");
    }

    // ---- The members' debts ----

    /**
     * Takes what a member can pay of a debt now, into the winner's bank. A take saved as in flight when the server
     * stopped is finished first (GeoEconomy knows whether it went through). @return the debt now, null if it is gone
     */
    private WarDebt collect(WarDebt debt) {
        Economy money = economy.get();
        MemberHolder winner = holder(debt.winner());
        if (winner == null) {
            database.deleteDebt(debt.id());
            plugin.getLogger().info("War debt of " + debt.player() + " to " + debt.winnerName() + " dropped: that country is gone.");
            return null;
        }
        if (!money.available()) {
            return debt;
        }
        if (debt.pending() > 0) {
            String key = takeKey(debt.nonce(), debt.attempt());
            if (money.paid(key)) {
                deposit(winner, debt, key, debt.pending());
            } else {
                database.debtNotPaid(debt.id());
            }
            debt = database.warDebt(debt.id()).orElse(null);
            if (debt == null) {
                return null;
            }
        }
        long take = takeNow(debt.owed(), money.geoBalance(debt.player()));
        if (take > 0) {
            int attempt = debt.attempt() + 1;
            String key = takeKey(debt.nonce(), attempt);
            database.debtAttempt(debt.id(), attempt, take);
            if (money.takeOnce(key, debt.player(), take, "Guerra: " + debt.loserName() + " perdeu para " + debt.winnerName())) {
                deposit(winner, debt, key, take);
            } else {
                database.debtNotPaid(debt.id());
            }
            debt = database.warDebt(debt.id()).orElse(null);
        }
        return debt;
    }

    /** Money taken from a member goes into the winner's bank; if the bank refuses it, it goes back to the member. */
    private void deposit(MemberHolder winner, WarDebt debt, String key, long cents) {
        if (winner.modifyBalance(cents / 100.0)) {
            database.debtPaid(debt.id());
        } else if (economy.get().giveOnce(key + ":back", debt.player(), cents, "Guerra: devolvido")) {
            database.debtNotPaid(debt.id());
        } else {
            database.debtPaid(debt.id()); // taken and not returnable: counted as paid, never taken twice
            plugin.getLogger().warning("War debt " + debt.id() + ": " + cents + " cents taken from " + debt.player()
                    + " could not go into " + winner.getName() + "'s bank nor back to them.");
        }
    }

    /**
     * Tells a member once what the war took, then what they still owe, or that they finished paying (then the debt
     * goes).
     */
    private void tell(Player member, WarDebt debt) {
        Messages texts = messages.get();
        Economy money = economy.get();
        if (!debt.told()) {
            texts.send(member, "war-member-lost", "loser", debt.loserName(), "winner", debt.winnerName(),
                    "paid", money.geos(debt.taken()));
            database.debtTold(debt.id());
        } else if (debt.owed() <= 0) {
            texts.send(member, "war-debt-paid", "winner", debt.winnerName());
        }
        if (debt.owed() > 0) {
            texts.send(member, "war-member-debt", "winner", debt.winnerName(), "debt", money.geos(debt.owed()));
        } else {
            database.deleteDebt(debt.id());
        }
    }

    /** Right after a player logs in: their debts are collected, and they hear what they lost and still owe. */
    void join(Player player) {
        for (WarDebt debt : database.warDebts(player.getUniqueId())) {
            WarDebt now = collect(debt);
            if (now != null) {
                tell(player, now);
            }
        }
    }

    /** Every five minutes: every debt, online or not. Someone online who just paid it off is told. */
    void collectAll() {
        for (WarDebt debt : database.warDebts()) {
            if (debt.owed() <= 0 && debt.pending() == 0) {
                continue; // paid; told at the next login
            }
            WarDebt now = collect(debt);
            Player member = Bukkit.getPlayer(debt.player());
            if (now != null && member != null && (!now.told() || now.owed() <= 0)) {
                tell(member, now);
            }
        }
    }

    /** The country or nation with this id, if it still exists. */
    private MemberHolder holder(String id) {
        ULID ulid;
        try {
            ulid = ULID.fromString(id);
        } catch (RuntimeException notAnId) {
            return null;
        }
        MemberHolder holder = LandsHook.quietly(() -> lands.getLandByULID(ulid), null);
        if (holder == null) {
            holder = LandsHook.quietly(() -> lands.getNationByULID(ulid), null);
        }
        MemberHolder found = holder;
        return found != null && LandsHook.quietly(found::exists, true) ? found : null;
    }

    // ---- The offline capture cap ----

    /**
     * A capture flag placed in a country of a war with a saved start, while nobody of that country is online: refused
     * once this war day's captures made so (and the enemy's flags standing) reach wars.offline-capture-cap-percent of
     * its chunks at the start. Lands has made its own checks (HIGH comes after them); cancelling keeps the flag item.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFlagPlaced(LandBlockPlaceEvent event) {
        safely("check a capture flag", () -> {
            int percent = settings.get().warOfflineCapPercent();
            LandBlock block = event.getLandBlock();
            if (percent <= 0 || block == null || block.getLandBlockType() != LandBlockType.CAPTURE_FLAG) {
                return;
            }
            var center = block.getCenter();
            Land land = center == null || center.getWorld() == null ? null
                    : lands.getLandByChunk(center.getWorld(), center.getChunkX(), center.getChunkZ());
            War war = land == null ? null : LandsHook.quietly(() -> land.isInWar() ? land.getWar() : null, null);
            WarStart start = war == null ? null : started.get(key(war));
            if (start == null) {
                return;
            }
            boolean defenderLand = owns(war.getDefender(), land);
            if (!defenderLand && !owns(war.getAttacker(), land)) {
                return;
            }
            MemberHolder victim = defenderLand ? war.getDefender() : war.getAttacker();
            if (!victim.getOnlinePlayers().isEmpty()) {
                return;
            }
            int cap = cap(defenderLand ? start.defenderChunks() : start.attackerChunks(), percent);
            long now = System.currentTimeMillis();
            long day = dayStart(start.started(), now);
            WarTeam enemy = defenderLand ? WarTeam.ATTACKER : WarTeam.DEFENDER;
            int standing = LandsHook.quietly(() -> war.getPlacedByTeam(enemy).size(), 0);
            int taken = database.offlineCaptures(start.war(), defenderLand ? "A" : "D", day);
            if (taken + standing < cap) {
                return;
            }
            event.setCancelled(true);
            Player placer = Bukkit.getPlayer(event.getPlayerUID());
            if (placer != null) {
                messages.get().send(placer, "war-offline-cap", "country", victim.getName(), "cap", String.valueOf(cap),
                        "percent", String.valueOf(percent), "next", until(day + DAY - now));
            }
        });
    }

    /** The land is this side's: the country itself, or a country of the nation that is. */
    static boolean owns(MemberHolder side, Land land) {
        Nation nation = land.getNation();
        return land.getULID().equals(side.getULID()) || nation != null && nation.getULID().equals(side.getULID());
    }

    private void safely(String what, Runnable work) {
        try {
            work.run();
        } catch (Throwable error) {
            plugin.getLogger().log(Level.WARNING, "War stakes: could not " + what + ".", error);
        }
    }
}
