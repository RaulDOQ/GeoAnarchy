package me.rauldoq.geoAnarchy.storage;

import me.rauldoq.geoAnarchy.storage.Database.LogLine;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Discord log: what a player did through Discord, shown to them at their next login. */
class DatabaseTest {

    private static final UUID STEVE = UUID.randomUUID();
    private static final UUID ALEX = UUID.randomUUID();

    @TempDir
    Path folder;
    private Database database;

    @BeforeEach
    void open() throws Exception {
        database = new Database(folder.resolve("test.db"));
    }

    @Test
    void interruptedAttemptSurvivesRestartAndOnlyRefusedCreditIsRefundable() throws Exception {
        long uncertain = database.startDeposit(STEVE, "country-a", 500);
        long refused = database.startDeposit(ALEX, "country-b", 300);
        database.bankRefused(refused);
        database.finishDeposit(refused);
        database.close();
        database = new Database(folder.resolve("test.db"));
        assertEquals(List.of(refused), database.owed().stream().map(Database.Owed::id).toList());
        try (var inspect = DriverManager.getConnection("jdbc:sqlite:" + folder.resolve("test.db"));
             var statement = inspect.prepareStatement("SELECT minecraft,cents,country FROM country_deposits WHERE id=?")) {
            statement.setLong(1, uncertain);
            try (var rows = statement.executeQuery()) {
                assertTrue(rows.next());
                assertEquals(STEVE.toString(), rows.getString(1));
                assertEquals(500, rows.getLong(2));
                assertEquals("country-a", rows.getString(3));
            }
        }
    }

    @Test
    void receiptDeliveryOnlyAcknowledgesThisPlayersDeliveredRows() throws Exception {
        database.log(STEVE, "first", 1);
        database.log(ALEX, "other", 2);
        database.log(STEVE, "second", 3);
        var unread = database.unseen(STEVE);
        assertEquals(unread, database.unseen(STEVE));
        database.acknowledgeThrough(STEVE, unread.getFirst().id());
        assertEquals(List.of(unread.getLast()), database.unseen(STEVE));
        assertEquals("other", database.unseen(ALEX).getFirst().text());
        try (var db = java.sql.DriverManager.getConnection("jdbc:sqlite:" + folder.resolve("test.db"));
             var stmt = db.createStatement();
             var rows = stmt.executeQuery("EXPLAIN QUERY PLAN SELECT id,text FROM discord_log "
                     + "WHERE minecraft = 'synthetic' AND seen = 0 ORDER BY id LIMIT 20")) {
            assertTrue(rows.next());
            assertTrue(rows.getString("detail").contains("discord_log_unseen"));
        }
    }

    @Test
    void moneyOwedStaysUntilItIsGivenBackEvenAcrossARestart() throws Exception {
        database.addOwed(STEVE, 2500, "discord:/depositar devolvido", 1000);
        database.addOwed(STEVE, 100, "discord:/depositar devolvido", 2000);
        database.close();
        database = new Database(folder.resolve("test.db"));
        List<Database.Owed> owed = database.owed();
        assertEquals(List.of(2500L, 100L), owed.stream().map(Database.Owed::cents).toList());
        assertEquals(STEVE, owed.get(0).player());
        database.deleteOwed(owed.get(0).id());
        assertEquals(List.of(100L), database.owed().stream().map(Database.Owed::cents).toList());
    }

    @AfterEach
    void close() {
        database.close();
    }

    /** Counts the lines not shown yet, through a connection of its own, so it reads what is really in the file. */
    private int unseen(UUID player) throws Exception {
        try (Connection own = DriverManager.getConnection("jdbc:sqlite:" + folder.resolve("test.db").toAbsolutePath());
             PreparedStatement statement = own.prepareStatement("SELECT COUNT(*) FROM discord_log WHERE minecraft = ? AND seen = 0")) {
            statement.setString(1, player.toString());
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getInt(1);
            }
        }
    }

    /** What a login does (JoinListener.deliver): read the lines not shown yet, then mark those as shown. */
    private List<LogLine> take(UUID player) {
        List<LogLine> lines = database.unseen(player);
        if (!lines.isEmpty()) {
            database.acknowledgeThrough(player, lines.getLast().id());
        }
        return lines;
    }

    private List<String> takeTexts(UUID player) {
        return take(player).stream().map(LogLine::text).toList();
    }

    /** 25 lines for Steve, with Alex's lines in between: 1 to 25 for Steve, and one for Alex after each even one. */
    private void logTwentyFiveForSteveAndTwelveForAlex() {
        for (int i = 1; i <= 25; i++) {
            database.log(STEVE, "Steve " + i, i);
            if (i % 2 == 0) {
                database.log(ALEX, "Alex " + i, i);
            }
        }
    }

    @Test
    void aLoginShowsTwentyLinesAndOnlyThoseAreMarkedTheRestComeNextTime() throws Exception {
        logTwentyFiveForSteveAndTwelveForAlex();
        assertEquals(25, unseen(STEVE));
        assertEquals(12, unseen(ALEX));

        List<LogLine> first = take(STEVE);
        assertEquals(20, first.size());
        assertEquals(5, unseen(STEVE), "only the 20 lines shown may be marked");
        assertEquals(12, unseen(ALEX), "Steve's login must not touch Alex's lines");

        List<LogLine> second = take(STEVE);
        assertEquals(5, second.size());
        assertEquals(0, unseen(STEVE));

        List<LogLine> third = take(STEVE);
        assertEquals(List.of(), third);
        assertEquals(12, unseen(ALEX));

        List<LogLine> all = new ArrayList<>(first);
        all.addAll(second);
        assertEquals(IntStream.rangeClosed(1, 25).mapToObj(i -> "Steve " + i).toList(), all.stream().map(LogLine::text).toList(),
                "every line once, oldest first");
        Set<Long> ids = new HashSet<>();
        for (int i = 0; i < all.size(); i++) {
            assertTrue(ids.add(all.get(i).id()), "line " + all.get(i) + " came twice");
            if (i > 0) {
                assertTrue(all.get(i - 1).id() < all.get(i).id(), "out of order at " + all.get(i));
            }
        }

        // Alex still gets all of his, in order, at his own login.
        assertEquals(IntStream.rangeClosed(1, 12).mapToObj(i -> "Alex " + (2 * i)).toList(), takeTexts(ALEX));
        assertEquals(0, unseen(ALEX));
        assertEquals(List.of(), takeTexts(ALEX));
    }

    @Test
    void theLinesThatDidNotFitAreStillThereAfterARestart() throws Exception {
        logTwentyFiveForSteveAndTwelveForAlex();
        assertEquals(IntStream.rangeClosed(1, 20).mapToObj(i -> "Steve " + i).toList(), takeTexts(STEVE));

        database.close();
        database = new Database(folder.resolve("test.db"));
        assertEquals(List.of("Steve 21", "Steve 22", "Steve 23", "Steve 24", "Steve 25"), takeTexts(STEVE));
        assertEquals(List.of(), takeTexts(STEVE));

        // A line written after that login waits for the next one (read through a connection of its own).
        database.log(STEVE, "Steve 26", 26);
        assertEquals(1, unseen(STEVE));
    }
}
