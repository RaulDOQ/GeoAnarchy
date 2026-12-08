package me.rauldoq.geoAnarchy.storage;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Everything the plugin remembers, in one SQLite file (plugins/GeoAnarchy/geoanarchy.db).
 * Every method is safe to call from the server thread and from Discord's threads: one at a time.
 * The amounts of data are tiny (a row per linked player), so each call finishes at once.
 */
public final class Database implements AutoCloseable {

    /** A Minecraft account linked to a Discord account. */
    public record Link(UUID minecraft, String name, String discord, long linkedAt) {
    }

    private final Connection connection;

    public Database(Path file) throws SQLException {
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
        } catch (java.io.IOException error) {
            throw new SQLException("Could not create the folder for " + file, error);
        }
        connection = DriverManager.getConnection("jdbc:sqlite:" + file.toAbsolutePath());
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA journal_mode = WAL");
            statement.execute("CREATE TABLE IF NOT EXISTS links (minecraft TEXT PRIMARY KEY, name TEXT NOT NULL, "
                    + "discord TEXT NOT NULL UNIQUE, linked_at INTEGER NOT NULL)");
            statement.execute("CREATE TABLE IF NOT EXISTS settings (minecraft TEXT NOT NULL, key TEXT NOT NULL, "
                    + "value TEXT NOT NULL, PRIMARY KEY (minecraft, key))");
            statement.execute("CREATE TABLE IF NOT EXISTS discord_log (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "minecraft TEXT NOT NULL, text TEXT NOT NULL, at INTEGER NOT NULL, seen INTEGER NOT NULL DEFAULT 0)");
            statement.execute("CREATE INDEX IF NOT EXISTS discord_log_unseen ON discord_log(minecraft,id) WHERE seen = 0");
            statement.execute("CREATE TABLE IF NOT EXISTS spending (minecraft TEXT NOT NULL, day TEXT NOT NULL, "
                    + "cents INTEGER NOT NULL, PRIMARY KEY (minecraft, day))");
            // A /pagar from the moment it waits for its Confirmar button until it is booked or refused.
            statement.execute("CREATE TABLE IF NOT EXISTS payments (id TEXT PRIMARY KEY, discord TEXT NOT NULL, "
                    + "minecraft TEXT NOT NULL, name TEXT NOT NULL, target TEXT NOT NULL, cents INTEGER NOT NULL, "
                    + "created INTEGER NOT NULL, expires INTEGER NOT NULL, day TEXT, receiver TEXT, "
                    + "state TEXT NOT NULL, result TEXT)");
            // Money to give back because a refund failed (see OwedRefunds). Deleted once given back.
            statement.execute("CREATE TABLE IF NOT EXISTS owed (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "minecraft TEXT NOT NULL, cents INTEGER NOT NULL, reason TEXT NOT NULL, at INTEGER NOT NULL)");
            statement.execute("CREATE TABLE IF NOT EXISTS country_deposits (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "minecraft TEXT NOT NULL, country TEXT NOT NULL, cents INTEGER NOT NULL, refused INTEGER NOT NULL DEFAULT 0)");
            // Countries on the /recrutando list, with their leader's message.
            statement.execute("CREATE TABLE IF NOT EXISTS recruiting (country TEXT PRIMARY KEY, message TEXT NOT NULL, "
                    + "set_by TEXT NOT NULL, at INTEGER NOT NULL)");
            // "I want to join": kept until the player joins a country, a leader dismisses it, or it gets old.
            statement.execute("CREATE TABLE IF NOT EXISTS join_requests (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "player TEXT NOT NULL, name TEXT NOT NULL, country TEXT NOT NULL, at INTEGER NOT NULL)");
            // The weekly rankings (game/Weekly): when the week began, everyone's numbers then, the week's tags.
            statement.execute("CREATE TABLE IF NOT EXISTS weekly (key TEXT PRIMARY KEY, value INTEGER NOT NULL)");
            // t139 war stakes (country/WarStakes): each running war's start (sides' chunks, members and their money),
            // the chunks captured in it, and what members of a beaten country still owe the winner's bank.
            statement.execute("CREATE TABLE IF NOT EXISTS war_starts (war TEXT PRIMARY KEY, started INTEGER NOT NULL, "
                    + "attacker_chunks INTEGER NOT NULL, defender_chunks INTEGER NOT NULL)");
            statement.execute("CREATE TABLE IF NOT EXISTS war_members (war TEXT NOT NULL, side TEXT NOT NULL, "
                    + "player TEXT NOT NULL, balance INTEGER NOT NULL, PRIMARY KEY (war, side, player))");
            statement.execute("CREATE TABLE IF NOT EXISTS war_captures (war TEXT NOT NULL, chunk TEXT NOT NULL, "
                    + "captor TEXT NOT NULL, at INTEGER NOT NULL, offline INTEGER NOT NULL, PRIMARY KEY (war, chunk))");
            statement.execute("CREATE TABLE IF NOT EXISTS war_debts (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "player TEXT NOT NULL, nonce TEXT NOT NULL, winner TEXT NOT NULL, winner_name TEXT NOT NULL, "
                    + "loser_name TEXT NOT NULL, owed INTEGER NOT NULL, taken INTEGER NOT NULL DEFAULT 0, "
                    + "attempt INTEGER NOT NULL DEFAULT 0, pending INTEGER NOT NULL DEFAULT 0, told INTEGER NOT NULL DEFAULT 0)");
            // t61 bounties (game/Bounties): one row per post. open = 0 while its money is being taken, 1 once it is.
            statement.execute("CREATE TABLE IF NOT EXISTS bounties (id INTEGER PRIMARY KEY AUTOINCREMENT, target TEXT NOT NULL, "
                    + "target_name TEXT NOT NULL, poster TEXT NOT NULL, cents INTEGER NOT NULL, at INTEGER NOT NULL, "
                    + "open INTEGER NOT NULL DEFAULT 0)");
        }
    }

    // ---- t61: bounties ----

    /** One post of a bounty: {@code cents} from {@code poster} on {@code target}'s head, since {@code at}. */
    public record Bounty(long id, UUID target, String targetName, UUID poster, long cents, long at, boolean open) {
    }

    /** A target and the sum of the bounties on them, for the top list. */
    public record BountyTotal(UUID target, String name, long cents) {
    }

    /** A new post, saved before its money is taken (not open yet). @return its id */
    public synchronized long addBounty(UUID target, String targetName, UUID poster, long cents, long at) {
        update("INSERT INTO bounties (target, target_name, poster, cents, at) VALUES (?, ?, ?, ?, ?)",
                target.toString(), targetName, poster.toString(), cents, at);
        long[] id = {0};
        read("SELECT last_insert_rowid()", rows -> id[0] = rows.getLong(1));
        return id[0];
    }

    /** Its money was taken: it is on the target's head now. */
    public synchronized void openBounty(long id) {
        update("UPDATE bounties SET open = 1 WHERE id = ?", id);
    }

    /** A post whose money was never taken. */
    public synchronized void dropBounty(long id) {
        update("DELETE FROM bounties WHERE id = ? AND open = 0", id);
    }

    /** Posts whose money may still be on its way (a failure or a restart in between). */
    public synchronized List<Bounty> unopenedBounties() {
        return bounties("WHERE open = 0", new Object[0]);
    }

    /** Open posts on a target. */
    public synchronized List<Bounty> bountiesOn(UUID target) {
        return bounties("WHERE open = 1 AND target = ?", new Object[]{target.toString()});
    }

    /** Open posts made before this moment. */
    public synchronized List<Bounty> bountiesBefore(long at) {
        return bounties("WHERE open = 1 AND at < ?", new Object[]{at});
    }

    private List<Bounty> bounties(String where, Object[] values) {
        List<Bounty> out = new ArrayList<>();
        read("SELECT id, target, target_name, poster, cents, at, open FROM bounties " + where + " ORDER BY id", rows ->
                out.add(new Bounty(rows.getLong(1), UUID.fromString(rows.getString(2)), rows.getString(3),
                        UUID.fromString(rows.getString(4)), rows.getLong(5), rows.getLong(6), rows.getInt(7) == 1)), values);
        return out;
    }

    /** The targets with the most on their heads, the biggest first. */
    public synchronized List<BountyTotal> bountyTop(int limit) {
        List<BountyTotal> out = new ArrayList<>();
        read("SELECT target, MAX(target_name), SUM(cents) FROM bounties WHERE open = 1 GROUP BY target ORDER BY 3 DESC, 2 LIMIT ?",
                rows -> out.add(new BountyTotal(UUID.fromString(rows.getString(1)), rows.getString(2), rows.getLong(3))), limit);
        return out;
    }

    /**
     * Open posts leave the table and their money becomes owed (the owed table, which {@code OwedRefunds} pays), all at
     * once: the killer gets the sum, or each poster gets back {@code percent} of their own. @return the cents moved
     */
    public synchronized long settleBounties(List<Bounty> posts, UUID to, int percent, String reason, long at) {
        long[] moved = {0};
        transaction(() -> {
            long sum = 0;
            for (Bounty post : posts) {
                if (count("SELECT COUNT(*) FROM bounties WHERE id = ? AND open = 1", post.id()) == 1) {
                    update("DELETE FROM bounties WHERE id = ?", post.id());
                    long back = post.cents() * percent / 100;
                    if (to == null && back > 0) {
                        update("INSERT INTO owed (minecraft, cents, reason, at) VALUES (?, ?, ?, ?)", post.poster().toString(), back, reason, at);
                    }
                    sum += back;
                }
            }
            if (to != null && sum > 0) {
                update("INSERT INTO owed (minecraft, cents, reason, at) VALUES (?, ?, ?, ?)", to.toString(), sum, reason, at);
            }
            moved[0] = sum;
        });
        return moved[0];
    }

    // ---- t139: war stakes ----

    /** A war's start: "attackerId>defenderId", when it began, and each side's chunks then. */
    public record WarStart(String war, long started, int attackerChunks, int defenderChunks) {
    }

    /**
     * Money a member of a beaten country still owes the winner's bank. {@code pending} is a take in flight (saved
     * before the money moves, with its {@code attempt} number), so a restart can tell whether it went through.
     */
    public record WarDebt(long id, UUID player, String nonce, String winner, String winnerName, String loserName,
                          long owed, long taken, int attempt, long pending, boolean told) {
    }

    /** Saves a war's start, with each member's balance (cents) by side ("A" attacker, "D" defender). Replaces an old one. */
    public synchronized void startWar(WarStart start, java.util.Map<UUID, Long> attackers, java.util.Map<UUID, Long> defenders) {
        startWar(start, attackers, defenders, 0, 0, start.started());
    }

    /**
     * t139b: the same for a war adopted while running, with the captures each side already made (Lands counts them,
     * not which chunks): saved as captures of unknown chunks ("before:A:1"...), none made with nobody online.
     */
    public synchronized void startWar(WarStart start, java.util.Map<UUID, Long> attackers, java.util.Map<UUID, Long> defenders,
                                      int attackerCaptures, int defenderCaptures, long at) {
        transaction(() -> {
            forgetWar(start.war());
            for (var side : java.util.Map.of("A", attackerCaptures, "D", defenderCaptures).entrySet()) {
                for (int i = 1; i <= side.getValue(); i++) {
                    update("INSERT INTO war_captures (war, chunk, captor, at, offline) VALUES (?, ?, ?, ?, 0)",
                            start.war(), "before:" + side.getKey() + ":" + i, side.getKey(), at);
                }
            }
            update("INSERT INTO war_starts (war, started, attacker_chunks, defender_chunks) VALUES (?, ?, ?, ?)",
                    start.war(), start.started(), start.attackerChunks(), start.defenderChunks());
            for (var side : java.util.Map.of("A", attackers, "D", defenders).entrySet()) {
                for (var member : side.getValue().entrySet()) {
                    update("INSERT OR REPLACE INTO war_members (war, side, player, balance) VALUES (?, ?, ?, ?)",
                            start.war(), side.getKey(), member.getKey().toString(), member.getValue());
                }
            }
        });
    }

    public synchronized List<WarStart> warStarts() {
        List<WarStart> out = new ArrayList<>();
        read("SELECT war, started, attacker_chunks, defender_chunks FROM war_starts", rows ->
                out.add(new WarStart(rows.getString(1), rows.getLong(2), rows.getInt(3), rows.getInt(4))));
        return out;
    }

    /**
     * A chunk captured in a war by a side ("A" or "D"). Taking back a chunk the enemy captured in this war cancels
     * that capture; a chunk counts once. @return how many chunks that side holds captured now
     */
    public synchronized int capture(String war, String chunk, String captor, long at, boolean offline) {
        transaction(() -> {
            if (count("SELECT COUNT(*) FROM war_captures WHERE war = ? AND chunk = ? AND captor <> ?", war, chunk, captor) > 0) {
                update("DELETE FROM war_captures WHERE war = ? AND chunk = ?", war, chunk);
            } else {
                update("INSERT OR IGNORE INTO war_captures (war, chunk, captor, at, offline) VALUES (?, ?, ?, ?, ?)",
                        war, chunk, captor, at, offline ? 1 : 0);
            }
        });
        return count("SELECT COUNT(*) FROM war_captures WHERE war = ? AND captor = ?", war, captor);
    }

    /** Captures by a side since a moment made while nobody of the other side was online. */
    public synchronized int offlineCaptures(String war, String captor, long since) {
        return count("SELECT COUNT(*) FROM war_captures WHERE war = ? AND captor = ? AND offline = 1 AND at >= ?", war, captor, since);
    }

    /** Each member of one side at the war's start, with their balance then (cents). */
    public synchronized java.util.Map<UUID, Long> warMembers(String war, String side) {
        java.util.Map<UUID, Long> out = new java.util.HashMap<>();
        read("SELECT player, balance FROM war_members WHERE war = ? AND side = ?",
                rows -> out.put(UUID.fromString(rows.getString(1)), rows.getLong(2)), war, side);
        return out;
    }

    /** The war is over: its debts (if it had a loser who pays) are saved and its records go, all at once. @return the new debts' ids */
    public synchronized List<Long> endWar(String war, List<WarDebt> debts) {
        List<Long> ids = new ArrayList<>();
        transaction(() -> {
            for (WarDebt debt : debts) {
                update("INSERT INTO war_debts (player, nonce, winner, winner_name, loser_name, owed) VALUES (?, ?, ?, ?, ?, ?)",
                        debt.player().toString(), debt.nonce(), debt.winner(), debt.winnerName(), debt.loserName(), debt.owed());
                long[] id = {0};
                read("SELECT last_insert_rowid()", rows -> id[0] = rows.getLong(1));
                ids.add(id[0]);
            }
            forgetWar(war);
        });
        return ids;
    }

    private void forgetWar(String war) {
        for (String table : List.of("war_starts", "war_members", "war_captures")) {
            update("DELETE FROM " + table + " WHERE war = ?", war);
        }
    }

    /** Wars started before this moment that never ended here (a war Lands deleted quietly): forgotten. */
    public synchronized void forgetWars(long before) {
        for (WarStart start : warStarts()) {
            if (start.started() < before) {
                forgetWar(start.war());
            }
        }
    }

    public synchronized List<WarDebt> warDebts() {
        return debts("", new Object[0]);
    }

    public synchronized List<WarDebt> warDebts(UUID player) {
        return debts(" WHERE player = ?", new Object[]{player.toString()});
    }

    public synchronized Optional<WarDebt> warDebt(long id) {
        return debts(" WHERE id = ?", new Object[]{id}).stream().findFirst();
    }

    private List<WarDebt> debts(String where, Object[] values) {
        List<WarDebt> out = new ArrayList<>();
        read("SELECT id, player, nonce, winner, winner_name, loser_name, owed, taken, attempt, pending, told FROM war_debts"
                + where + " ORDER BY id", rows -> out.add(new WarDebt(rows.getLong(1), UUID.fromString(rows.getString(2)),
                rows.getString(3), rows.getString(4), rows.getString(5), rows.getString(6), rows.getLong(7), rows.getLong(8),
                rows.getInt(9), rows.getLong(10), rows.getInt(11) == 1)), values);
        return out;
    }

    /** About to take {@code cents} under this attempt number. Saved before the money moves. */
    public synchronized void debtAttempt(long id, int attempt, long cents) {
        update("UPDATE war_debts SET attempt = ?, pending = ? WHERE id = ?", attempt, cents, id);
    }

    /** The pending take went through: it leaves the debt. */
    public synchronized void debtPaid(long id) {
        update("UPDATE war_debts SET owed = owed - pending, taken = taken + pending, pending = 0 WHERE id = ?", id);
    }

    /** The pending take did not go through. */
    public synchronized void debtNotPaid(long id) {
        update("UPDATE war_debts SET pending = 0 WHERE id = ?", id);
    }

    public synchronized void debtTold(long id) {
        update("UPDATE war_debts SET told = 1 WHERE id = ?", id);
    }

    public synchronized void deleteDebt(long id) {
        update("DELETE FROM war_debts WHERE id = ?", id);
    }

    private interface Work {
        void run() throws SQLException;
    }

    private interface Row {
        void read(ResultSet rows) throws SQLException;
    }

    private void transaction(Work work) {
        try {
            connection.setAutoCommit(false);
            try {
                work.run();
                connection.commit();
            } catch (SQLException | RuntimeException error) {
                connection.rollback();
                throw error;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException error) {
            throw new IllegalStateException(error);
        }
    }

    private void read(String sql, Row row, Object... values) {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    row.read(rows);
                }
            }
        } catch (SQLException error) {
            throw new IllegalStateException(error);
        }
    }

    private int count(String sql, Object... values) {
        int[] out = {0};
        read(sql, rows -> out[0] = rows.getInt(1), values);
        return out[0];
    }

    // ---- The weekly rankings ----

    public synchronized java.util.Map<String, Long> weekly() {
        java.util.Map<String, Long> out = new java.util.HashMap<>();
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT key, value FROM weekly")) {
            while (rows.next()) {
                out.put(rows.getString(1), rows.getLong(2));
            }
        } catch (SQLException error) {
            throw new IllegalStateException(error);
        }
        return out;
    }

    /** Adds or changes these rows; with {@code replace}, everything else goes (a new week). All or nothing. */
    public synchronized void saveWeekly(java.util.Map<String, Long> rows, boolean replace) {
        try {
            connection.setAutoCommit(false);
            try (PreparedStatement put = connection.prepareStatement("INSERT OR REPLACE INTO weekly (key, value) VALUES (?, ?)")) {
                if (replace) {
                    update("DELETE FROM weekly");
                }
                for (java.util.Map.Entry<String, Long> row : rows.entrySet()) {
                    put.setString(1, row.getKey());
                    put.setLong(2, row.getValue());
                    put.addBatch();
                }
                put.executeBatch();
                connection.commit();
            } catch (SQLException | RuntimeException error) {
                connection.rollback();
                throw error;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException error) {
            throw new IllegalStateException(error);
        }
    }

    // ---- Recruiting: the countries looking for people, and the requests to join them ----

    /** Country id to its recruiting message. */
    public synchronized java.util.Map<String, String> recruiting() {
        java.util.Map<String, String> out = new java.util.LinkedHashMap<>();
        try (PreparedStatement statement = connection.prepareStatement("SELECT country, message FROM recruiting ORDER BY at");
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                out.put(rows.getString(1), rows.getString(2));
            }
        } catch (SQLException error) {
            throw new IllegalStateException(error);
        }
        return out;
    }

    public synchronized void setRecruiting(String country, String message, UUID by, long at) {
        update("INSERT OR REPLACE INTO recruiting (country, message, set_by, at) VALUES (?, ?, ?, ?)", country, message, by.toString(), at);
    }

    public synchronized void stopRecruiting(String country) {
        update("DELETE FROM recruiting WHERE country = ?", country);
    }

    public record JoinRequest(long id, UUID player, String name, String country, long at) {
    }

    public synchronized void addRequest(UUID player, String name, String country, long at) {
        update("INSERT INTO join_requests (player, name, country, at) VALUES (?, ?, ?, ?)", player.toString(), name, country, at);
    }

    /** Requests to join this country made after {@code since}, oldest first. */
    public synchronized List<JoinRequest> requests(String country, long since) {
        return readRequests("SELECT id, player, name, country, at FROM join_requests WHERE country = ? AND at >= ? ORDER BY at",
                country, since);
    }

    /** This player's requests made after {@code since}. */
    public synchronized List<JoinRequest> requestsBy(UUID player, long since) {
        return readRequests("SELECT id, player, name, country, at FROM join_requests WHERE player = ? AND at >= ? ORDER BY at",
                player.toString(), since);
    }

    private List<JoinRequest> readRequests(String sql, Object... values) {
        List<JoinRequest> out = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    out.add(new JoinRequest(rows.getLong(1), UUID.fromString(rows.getString(2)), rows.getString(3),
                            rows.getString(4), rows.getLong(5)));
                }
            }
        } catch (SQLException error) {
            throw new IllegalStateException(error);
        }
        return out;
    }

    public synchronized void deleteRequest(String country, UUID player) {
        update("DELETE FROM join_requests WHERE country = ? AND player = ?", country, player.toString());
    }

    /** A player who joined a country needs no more introductions. */
    public synchronized void deleteRequestsBy(UUID player) {
        update("DELETE FROM join_requests WHERE player = ?", player.toString());
    }

    public synchronized void forgetRequests(long before) {
        update("DELETE FROM join_requests WHERE at < ?", before);
    }

    // ---- Money owed because a refund failed ----

    /** Persist the attempt before the debit. An unresolved attempt remains intact across restarts. */
    public synchronized long startDeposit(UUID player, String country, long cents) {
        update("INSERT INTO country_deposits(minecraft,country,cents) VALUES (?,?,?)", player.toString(), country, cents);
        try (var query = connection.createStatement(); var row = query.executeQuery("SELECT last_insert_rowid()")) {
            row.next();
            return row.getLong(1);
        } catch (SQLException error) {
            throw new IllegalStateException(error);
        }
    }

    public synchronized void bankRefused(long id) {
        update("UPDATE country_deposits SET refused = 1 WHERE id = ?", id);
    }

    /** Called only after the live action returned a confirmed outcome. */
    public synchronized void finishDeposit(long id) {
        update("DELETE FROM country_deposits WHERE id = ? AND refused = 0", id);
    }

    /** One amount still to give back to a player. */
    public record Owed(long id, UUID player, long cents, String reason, long at, boolean bankRefund) {
    }

    public synchronized void addOwed(UUID player, long cents, String reason, long at) {
        update("INSERT INTO owed (minecraft, cents, reason, at) VALUES (?, ?, ?, ?)", player.toString(), cents, reason, at);
    }

    /** Everything still owed, oldest first. */
    public synchronized List<Owed> owed() {
        List<Owed> result = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement("SELECT id, minecraft, cents, reason, at, 0 FROM owed "
                + "UNION ALL SELECT id, minecraft, cents, 'discord:/depositar devolvido', 0, 1 FROM country_deposits WHERE refused = 1 ORDER BY id");
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                result.add(new Owed(rows.getLong(1), UUID.fromString(rows.getString(2)), rows.getLong(3), rows.getString(4), rows.getLong(5), rows.getBoolean(6)));
            }
        } catch (SQLException error) {
            throw new IllegalStateException(error);
        }
        return result;
    }

    public synchronized void deleteOwed(Owed row) {
        if (row.bankRefund()) update("DELETE FROM country_deposits WHERE id = ? AND refused = 1", row.id());
        else deleteOwed(row.id());
    }

    public synchronized void deleteOwed(long id) {
        update("DELETE FROM owed WHERE id = ?", id);
    }

    // ---- Links ----

    public synchronized List<Link> links() {
        List<Link> result = new ArrayList<>();
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT minecraft, name, discord, linked_at FROM links")) {
            while (rows.next()) {
                result.add(new Link(UUID.fromString(rows.getString(1)), rows.getString(2), rows.getString(3), rows.getLong(4)));
            }
        } catch (SQLException error) {
            throw new IllegalStateException(error);
        }
        return result;
    }

    public synchronized void saveLink(Link link) {
        update("INSERT OR REPLACE INTO links (minecraft, name, discord, linked_at) VALUES (?, ?, ?, ?)",
                link.minecraft().toString(), link.name(), link.discord(), link.linkedAt());
    }

    public synchronized void deleteLink(UUID minecraft) {
        update("DELETE FROM links WHERE minecraft = ?", minecraft.toString());
    }

    // ---- One setting per player and name (alert switches, Discord actions on or off) ----

    public synchronized Optional<String> setting(UUID player, String key) {
        try (PreparedStatement statement = connection.prepareStatement("SELECT value FROM settings WHERE minecraft = ? AND key = ?")) {
            statement.setString(1, player.toString());
            statement.setString(2, key);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(rows.getString(1)) : Optional.empty();
            }
        } catch (SQLException error) {
            throw new IllegalStateException(error);
        }
    }

    /** A null value forgets the setting, which puts it back to its default. */
    public synchronized void setSetting(UUID player, String key, String value) {
        if (value == null) {
            update("DELETE FROM settings WHERE minecraft = ? AND key = ?", player.toString(), key);
        } else {
            update("INSERT OR REPLACE INTO settings (minecraft, key, value) VALUES (?, ?, ?)", player.toString(), key, value);
        }
    }

    // ---- What a player did through Discord, to show them at their next login ----

    public synchronized void log(UUID player, String text, long at) {
        update("INSERT INTO discord_log (minecraft, text, at) VALUES (?, ?, ?)", player.toString(), text, at);
    }

    /** At most this many lines are shown at one login. The rest wait, in order, for the next login. */
    static final int LOG_PER_LOGIN = 20;

    /** One line of the Discord log: its row in the table and its text. */
    public record LogLine(long id, String text) {
    }

    /** The oldest lines not shown yet, at most {@link #LOG_PER_LOGIN}; marked as shown by {@link #acknowledgeThrough}. */
    public synchronized List<LogLine> unseen(UUID player) {
        List<LogLine> result = new ArrayList<>();
        try (var query = connection.prepareStatement("SELECT id, text FROM discord_log WHERE minecraft = ? AND seen = 0 ORDER BY id LIMIT ?")) {
            query.setString(1, player.toString());
            query.setInt(2, LOG_PER_LOGIN);
            try (var rows = query.executeQuery()) {
                while (rows.next()) result.add(new LogLine(rows.getLong(1), rows.getString(2)));
            }
        } catch (SQLException error) {
            throw new IllegalStateException(error);
        }
        return result;
    }

    public synchronized void acknowledgeThrough(UUID player, long lastDelivered) {
        update("UPDATE discord_log SET seen = 1 WHERE minecraft = ? AND seen = 0 AND id <= ?", player.toString(), lastDelivered);
    }

    // ---- How much a player has paid through Discord on a given day ----

    public synchronized long spent(UUID player, String day) {
        try (PreparedStatement statement = connection.prepareStatement("SELECT cents FROM spending WHERE minecraft = ? AND day = ?")) {
            statement.setString(1, player.toString());
            statement.setString(2, day);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? rows.getLong(1) : 0;
            }
        } catch (SQLException error) {
            throw new IllegalStateException(error);
        }
    }

    public synchronized void addSpent(UUID player, String day, long cents) {
        update("INSERT INTO spending (minecraft, day, cents) VALUES (?, ?, ?) "
                + "ON CONFLICT (minecraft, day) DO UPDATE SET cents = cents + excluded.cents", player.toString(), day, cents);
    }

    // ---- Payments confirmed on Discord (/pagar) ----

    /**
     * One /pagar. Its id is the id of its Confirmar button.
     * @param day   the day its money counts against the daily limit, fixed when the money is first sent
     * @param state {@link #WAITING}, {@link #PAYING}, {@link #BOOKED} or {@link #REFUSED}
     * @param result what Discord was told, once it is booked or refused, so a repeated click gets the same answer
     */
    public record Payment(String id, String discord, UUID minecraft, String name, String target, long cents,
                          long created, long expiresAt, String day, String receiver, String state, String result) {
    }

    /** Waiting for its Confirmar button. */
    public static final String WAITING = "waiting";
    /** Its money is being sent, or was sent and not booked yet (the server or the bookkeeping failed in between). */
    public static final String PAYING = "paying";
    /** Sent, added to the day's spending and given its receipt. Final. */
    public static final String BOOKED = "booked";
    /** Never sent: expired, blocked, over the limit or refused by the economy. Final. */
    public static final String REFUSED = "refused";

    /** Tests only: the steps of {@link #bookPayment} at which to fail as if the disk refused. */
    private volatile java.util.function.Predicate<String> failAt = step -> false;

    /** Tests only: makes {@link #bookPayment} fail at the named step ("start", "after-spending"). */
    public void failAt(java.util.function.Predicate<String> steps) {
        failAt = steps;
    }

    private void step(String name) throws SQLException {
        if (failAt.test(name)) {
            throw new SQLException("failed on purpose at " + name + " (test)");
        }
    }

    public synchronized void addPayment(Payment payment) {
        update("INSERT INTO payments (id, discord, minecraft, name, target, cents, created, expires, state) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)", payment.id(), payment.discord(), payment.minecraft().toString(),
                payment.name(), payment.target(), payment.cents(), payment.created(), payment.expiresAt(), WAITING);
    }

    public synchronized Optional<Payment> payment(String id) {
        List<Payment> found = payments("WHERE id = ?", id);
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    /** Every payment in one state, oldest first. */
    public synchronized List<Payment> paymentsIn(String state) {
        return payments("WHERE state = ? ORDER BY created", state);
    }

    private List<Payment> payments(String where, Object... values) {
        List<Payment> result = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement("SELECT id, discord, minecraft, name, target, cents, "
                + "created, expires, day, receiver, state, result FROM payments " + where)) {
            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    result.add(new Payment(rows.getString(1), rows.getString(2), UUID.fromString(rows.getString(3)),
                            rows.getString(4), rows.getString(5), rows.getLong(6), rows.getLong(7), rows.getLong(8),
                            rows.getString(9), rows.getString(10), rows.getString(11), rows.getString(12)));
                }
            }
        } catch (SQLException error) {
            throw new IllegalStateException(error);
        }
        return result;
    }

    /** The money is about to be sent. The first time, this also fixes the day the payment counts against. */
    public synchronized void startPayment(String id, String day) {
        update("UPDATE payments SET state = ?, day = COALESCE(day, ?) WHERE id = ? AND state IN (?, ?)",
                PAYING, day, id, WAITING, PAYING);
    }

    /** The payment will never be sent. A booked payment is never changed. */
    public synchronized void refusePayment(String id, String result) {
        update("UPDATE payments SET state = ?, result = ? WHERE id = ? AND state <> ?", REFUSED, result, id, BOOKED);
    }

    /** A newer /pagar of the same Discord user replaces their payments still waiting for a click. */
    public synchronized void replaceWaitingPayments(String discord, String result) {
        update("UPDATE payments SET state = ?, result = ? WHERE discord = ? AND state = ?", REFUSED, result, discord, WAITING);
    }

    /** Forgets finished payments older than this, so the table stays small. */
    public synchronized void forgetPayments(long before) {
        update("DELETE FROM payments WHERE created < ? AND state IN (?, ?)", before, BOOKED, REFUSED);
    }

    /**
     * Books a payment whose money was sent: adds it to the spending of its day, writes the receipt shown at the
     * next login, stores what Discord is told and marks it booked. All in one transaction, so either all of it is
     * saved or none, and a payment already booked is left alone: retrying never counts or receipts twice.
     *
     * @param fallbackDay the day to count against if the payment never got one (it always does when it is started)
     * @return true if it was booked now, false if it already was
     */
    public synchronized boolean bookPayment(String id, String receiver, String receipt, String result, long at, String fallbackDay) {
        try {
            connection.setAutoCommit(false);
            try {
                step("start");
                Payment payment = payments("WHERE id = ?", id).stream().findFirst()
                        .orElseThrow(() -> new SQLException("no payment " + id));
                if (BOOKED.equals(payment.state())) {
                    connection.rollback();
                    return false;
                }
                String day = payment.day() != null ? payment.day() : fallbackDay;
                update("INSERT INTO spending (minecraft, day, cents) VALUES (?, ?, ?) "
                        + "ON CONFLICT (minecraft, day) DO UPDATE SET cents = cents + excluded.cents",
                        payment.minecraft().toString(), day, payment.cents());
                step("after-spending");
                update("INSERT INTO discord_log (minecraft, text, at) VALUES (?, ?, ?)", payment.minecraft().toString(), receipt, at);
                update("UPDATE payments SET state = ?, day = ?, receiver = ?, result = ? WHERE id = ?",
                        BOOKED, day, receiver, result, id);
                connection.commit();
                return true;
            } catch (SQLException | RuntimeException error) {
                connection.rollback();
                throw error instanceof RuntimeException runtime ? runtime : new IllegalStateException(error);
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException error) {
            throw new IllegalStateException(error);
        }
    }

    private void update(String sql, Object... values) {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            statement.executeUpdate();
        } catch (SQLException error) {
            throw new IllegalStateException(error);
        }
    }

    @Override
    public synchronized void close() {
        try {
            connection.close();
        } catch (SQLException ignored) {
            // nothing left to do
        }
    }
}
