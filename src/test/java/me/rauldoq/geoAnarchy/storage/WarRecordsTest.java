package me.rauldoq.geoAnarchy.storage;

import me.rauldoq.geoAnarchy.storage.Database.WarDebt;
import me.rauldoq.geoAnarchy.storage.Database.WarStart;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** t139: a war's start, its captures and the members' debts survive a restart, and each counts once. */
class WarRecordsTest {

    private static final UUID ANA = UUID.randomUUID();
    private static final UUID ELI = UUID.randomUUID();
    private static final UUID DORA = UUID.randomUUID();
    private static final String WAR = "attacker>defender";

    @TempDir
    Path folder;
    private Database database;

    @BeforeEach
    void open() throws Exception {
        database = new Database(folder.resolve("test.db"));
    }

    @AfterEach
    void close() {
        database.close();
    }

    private void restart() throws Exception {
        database.close();
        database = new Database(folder.resolve("test.db"));
    }

    @Test
    void aWarsStartAndMembersSurviveARestart() throws Exception {
        database.startWar(new WarStart(WAR, 1_000, 12, 9), Map.of(ANA, 50_000L), Map.of(ELI, 10_000L, DORA, 0L));
        restart();
        assertEquals(List.of(new WarStart(WAR, 1_000, 12, 9)), database.warStarts());
        assertEquals(Map.of(ANA, 50_000L), database.warMembers(WAR, "A"));
        assertEquals(Map.of(ELI, 10_000L, DORA, 0L), database.warMembers(WAR, "D"));
    }

    @Test
    void aChunkCountsOnceAndTakingItBackCancelsTheCapture() {
        database.startWar(new WarStart(WAR, 1_000, 12, 9), Map.of(), Map.of());
        assertEquals(1, database.capture(WAR, "earth:0:0", "A", 2_000, false));
        assertEquals(1, database.capture(WAR, "earth:0:0", "A", 2_500, false), "the same chunk again (kept at the minimum size)");
        assertEquals(2, database.capture(WAR, "earth:1:0", "A", 3_000, true));
        assertEquals(0, database.capture(WAR, "earth:1:0", "D", 4_000, false), "the defender took it back: the defender holds none");
        assertEquals(2, database.capture(WAR, "earth:2:0", "A", 5_000, false), "earth:0:0 and earth:2:0");
        assertEquals(3, database.capture(WAR, "earth:3:0", "A", 5_000, true));
        assertEquals(1, database.offlineCaptures(WAR, "A", 0), "only the capture made with nobody online and still held");
        assertEquals(0, database.offlineCaptures(WAR, "A", 6_000), "none on a later war day");
        assertEquals(0, database.offlineCaptures(WAR, "D", 0));
    }

    @Test
    void anAdoptedWarKeepsTheCapturesAlreadyMadeAsUnknownChunks() throws Exception {
        database.startWar(new WarStart(WAR, 1_000, 3, 18), Map.of(ANA, 100L), Map.of(ELI, 200L), 4, 1, 50_000);
        restart();
        assertEquals(List.of(new WarStart(WAR, 1_000, 3, 18)), database.warStarts());
        assertEquals(Map.of(ELI, 200L), database.warMembers(WAR, "D"));
        assertEquals(0, database.offlineCaptures(WAR, "A", 0), "the earlier captures never count for the offline cap");
        assertEquals(5, database.capture(WAR, "earth:0:0", "A", 60_000, true), "4 earlier + 1 now");
        assertEquals(1, database.offlineCaptures(WAR, "A", 0));
        assertEquals(2, database.capture(WAR, "earth:1:0", "D", 61_000, false), "the defender's earlier one + 1");
        assertEquals(0, database.endWar(WAR, List.of()).size());
        database.startWar(new WarStart(WAR, 2_000, 3, 18), Map.of(), Map.of());
        assertEquals(1, database.capture(WAR, "earth:0:0", "A", 70_000, false), "a new start forgets the earlier captures");
    }

    @Test
    void aNewStartOfTheSameWarForgetsTheOldOne() {
        database.startWar(new WarStart(WAR, 1_000, 12, 9), Map.of(ANA, 5L), Map.of());
        database.capture(WAR, "earth:0:0", "A", 2_000, false);
        database.startWar(new WarStart(WAR, 9_000, 14, 9), Map.of(ELI, 7L), Map.of());
        assertEquals(List.of(new WarStart(WAR, 9_000, 14, 9)), database.warStarts());
        assertEquals(Map.of(ELI, 7L), database.warMembers(WAR, "A"));
        assertEquals(1, database.capture(WAR, "earth:5:5", "A", 9_500, false), "the old capture is gone");
    }

    @Test
    void endingAWarSavesItsDebtsAndForgetsItsRecords() throws Exception {
        database.startWar(new WarStart(WAR, 1_000, 12, 9), Map.of(ANA, 50_000L), Map.of(ELI, 10_000L));
        database.capture(WAR, "earth:0:0", "A", 2_000, false);
        List<Long> ids = database.endWar(WAR, List.of(debt(ELI, 3_000), debt(DORA, 1_500)));
        assertEquals(2, ids.size());
        assertTrue(database.warStarts().isEmpty());
        assertTrue(database.warMembers(WAR, "D").isEmpty());
        assertEquals(1, database.capture(WAR, "earth:0:0", "A", 3_000, false), "the old captures are gone");
        restart();
        assertEquals(3_000, database.warDebt(ids.get(0)).orElseThrow().owed());
        assertEquals(List.of(ids.get(1)), database.warDebts(DORA).stream().map(WarDebt::id).toList());
        assertEquals(2, database.warDebts().size());
    }

    @Test
    void aTakeInFlightSurvivesARestartAndMovesTheDebtOnlyWhenItWentThrough() throws Exception {
        long id = database.endWar(WAR, List.of(debt(ELI, 3_000))).get(0);
        database.debtAttempt(id, 1, 1_000);
        restart();
        WarDebt inFlight = database.warDebt(id).orElseThrow();
        assertEquals(1, inFlight.attempt());
        assertEquals(1_000, inFlight.pending());
        assertEquals(3_000, inFlight.owed(), "nothing moves until it is known to have gone through");
        database.debtPaid(id);
        WarDebt paid = database.warDebt(id).orElseThrow();
        assertEquals(2_000, paid.owed());
        assertEquals(1_000, paid.taken());
        assertEquals(0, paid.pending());
        database.debtAttempt(id, 2, 2_000);
        database.debtNotPaid(id);
        WarDebt refused = database.warDebt(id).orElseThrow();
        assertEquals(2_000, refused.owed(), "a refused take leaves the debt as it was");
        assertEquals(2, refused.attempt(), "and the next try gets a new attempt number");
        assertFalse(refused.told());
        database.debtTold(id);
        assertTrue(database.warDebt(id).orElseThrow().told());
        database.deleteDebt(id);
        assertTrue(database.warDebt(id).isEmpty());
    }

    @Test
    void oldWarsThatNeverEndedAreForgotten() {
        database.startWar(new WarStart("old", 1_000, 1, 1), Map.of(), Map.of());
        database.startWar(new WarStart("new", 9_000, 1, 1), Map.of(), Map.of());
        database.forgetWars(5_000);
        assertEquals(List.of("new"), database.warStarts().stream().map(WarStart::war).toList());
    }

    private static WarDebt debt(UUID player, long owed) {
        return new WarDebt(0, player, UUID.randomUUID().toString(), "winner-id", "Lusitania", "Elilandia", owed, 0, 0, 0, false);
    }
}
