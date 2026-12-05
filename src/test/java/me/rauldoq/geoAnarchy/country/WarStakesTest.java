package me.rauldoq.geoAnarchy.country;

import me.rauldoq.geoAnarchy.config.Settings;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** t139: the arithmetic of what a war costs, and the defender's advantage. */
class WarStakesTest {

    private static final long DAY = WarStakes.DAY;

    @Test
    void winningAtOnceTakesThirtyPercentOfTheEnemysChunksRoundedUpAndAtLeastThree() {
        assertEquals(3, WarStakes.target(9), "a new country (9 chunks): 2.7 rounds up to 3");
        assertEquals(3, WarStakes.target(10), "exactly 3");
        assertEquals(4, WarStakes.target(11), "3.3 rounds up to 4");
        assertEquals(6, WarStakes.target(20));
        assertEquals(30, WarStakes.target(100));
        assertEquals(31, WarStakes.target(101));
        assertEquals(3, WarStakes.target(1), "never fewer than 3");
        assertEquals(3, WarStakes.target(0));
    }

    @Test
    void anAdoptedWarsStartIsTheChunksNowPlusWhatTheEnemyCaptured() {
        assertEquals(18, WarStakes.adoptedStart(9, 9), "half of 18 chunks captured: 9 left");
        assertEquals(11, WarStakes.adoptedStart(11, 0));
        assertEquals(0, WarStakes.adoptedStart(-1, -2), "never negative");
        // the owner's case: half the defender captured wins at once on adoption
        assertTrue(9 >= WarStakes.target(WarStakes.adoptedStart(9, 9)), "9 captured of an estimated 18: 6 needed");
        // 2 captures of 13 (11 now + 2) are not 30% yet: 4 needed
        assertEquals(4, WarStakes.target(WarStakes.adoptedStart(11, 2)));
        // a side kept at the minimum size: captures that did not move a chunk still raise the estimate (never easier)
        assertEquals(14, WarStakes.adoptedStart(9, 5), "12 at the start, 3 moved, 2 kept: estimated 14");
        assertTrue(5 >= WarStakes.target(WarStakes.adoptedStart(9, 5)), "still a win: 5 of 14 needs 5");
    }

    @Test
    void thirtyPercentOfMoneyIsRoundedDownAndNeverNegative() {
        assertEquals(300, WarStakes.share(1_000));
        assertEquals(299, WarStakes.share(999), "299.7 cents: 299");
        assertEquals(0, WarStakes.share(0));
        assertEquals(0, WarStakes.share(-500), "a negative balance owes nothing");
    }

    @Test
    void theBankIsToppedUpToThirtyPercentAfterLandsRobbery() {
        // 100,00 in the bank; Lands robbed its 20% (20,00): 10,00 more makes 30%
        assertEquals(1_000, WarStakes.topUp(10_000, 8_000));
        assertEquals(0, WarStakes.topUp(10_000, 5_000), "Lands already took more than 30% (a surrender's 50%)");
        assertEquals(0, WarStakes.topUp(0, 0), "an empty bank");
        assertEquals(3_000, WarStakes.topUp(10_000, 10_000), "Lands took nothing: all 30% here");
        assertEquals(3_000, WarStakes.topUp(10_000, 12_000), "money came in meanwhile: still 30% of the bank before");
        assertEquals(0, WarStakes.topUp(9, 7), "30% of 9 cents is 2 (rounded down), and Lands robbed 2");
    }

    @Test
    void aMemberPaysWhatTheyOweUpToWhatTheyHave() {
        assertEquals(300, WarStakes.takeNow(300, 1_000));
        assertEquals(120, WarStakes.takeNow(300, 120), "the rest stays a debt");
        assertEquals(0, WarStakes.takeNow(300, 0));
        assertEquals(0, WarStakes.takeNow(300, -50));
        assertEquals(0, WarStakes.takeNow(0, 1_000), "nothing owed");
    }

    @Test
    void theOfflineCapIsAPercentOfTheStartChunksAtLeastOne() {
        assertEquals(1, WarStakes.cap(9, 10), "0.9 chunk: at least 1");
        assertEquals(2, WarStakes.cap(25, 10), "2.5 chunks: 2");
        assertEquals(10, WarStakes.cap(100, 10));
        assertEquals(0, WarStakes.cap(100, 0), "0 = no limit");
    }

    @Test
    void warDaysAre24HourBlocksFromTheStart() {
        long start = 1_000_000L;
        assertEquals(start, WarStakes.dayStart(start, start));
        assertEquals(start, WarStakes.dayStart(start, start + DAY - 1), "still the first day");
        assertEquals(start + DAY, WarStakes.dayStart(start, start + DAY), "the second day");
        assertEquals(start + 2 * DAY, WarStakes.dayStart(start, start + 2 * DAY + 5_000));
        assertEquals(start, WarStakes.dayStart(start, start - 10), "a clock behind the start");
    }

    @Test
    void timeUntilTheNextWarDayReadsShort() {
        assertEquals("1 min", WarStakes.until(5_000));
        assertEquals("12 min", WarStakes.until(12 * 60_000));
        assertEquals("5h07", WarStakes.until((5 * 60 + 7) * 60_000L));
    }

    @Test
    void eachDebtAttemptHasItsOwnKey() {
        assertEquals("geoanarchy:war-debt:n1:1", WarStakes.takeKey("n1", 1));
        assertFalse(WarStakes.takeKey("n1", 1).equals(WarStakes.takeKey("n1", 2)));
    }

    @Test
    void theAdvantageNeedsTheDefenderOutnumberedTwoToOne() {
        assertTrue(DefenseAdvantage.applies(1, 2), "1 against 2");
        assertTrue(DefenseAdvantage.applies(2, 4));
        assertTrue(DefenseAdvantage.applies(0, 1), "nobody to receive it, but the numbers hold");
        assertFalse(DefenseAdvantage.applies(1, 1), "even");
        assertFalse(DefenseAdvantage.applies(2, 3), "2 is more than half of 3");
        assertFalse(DefenseAdvantage.applies(0, 0), "no attacker online");
        assertFalse(DefenseAdvantage.applies(1, 0));
    }

    @Test
    void aDefenderWhoLoggedOffCountsAsOnlineDuringTheGrace() {
        UUID ana = UUID.randomUUID();
        UUID bia = UUID.randomUUID();
        UUID caio = UUID.randomUUID();
        Set<UUID> members = Set.of(ana, bia, caio);
        long now = 10_000_000L;
        long grace = 10 * 60_000L;
        assertEquals(1, DefenseAdvantage.defenders(members, List.of(ana), Map.of(), now, grace));
        assertEquals(2, DefenseAdvantage.defenders(members, List.of(ana), Map.of(bia, now - 60_000), now, grace),
                "Bia left a minute ago");
        assertEquals(1, DefenseAdvantage.defenders(members, List.of(ana), Map.of(bia, now - grace), now, grace),
                "Bia left 10 minutes ago: no more");
        assertEquals(1, DefenseAdvantage.defenders(members, List.of(ana), Map.of(bia, now - 1), now, 0),
                "grace 0: only who is online");
        assertEquals(0, DefenseAdvantage.defenders(members, List.of(UUID.randomUUID()), Map.of(), now, grace),
                "someone online who is not a defender");
    }

    @Test
    void settingsDefaultToTenPercentAndTenMinutes() {
        Settings shipped = Settings.load(YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml")));
        assertEquals(10, shipped.warOfflineCapPercent());
        assertEquals(10, shipped.warAdvantageGraceMinutes());
        Settings old = Settings.load(new YamlConfiguration());
        assertEquals(10, old.warOfflineCapPercent(), "an old config.yml gets 10%");
        assertEquals(10, old.warAdvantageGraceMinutes(), "and 10 minutes");
        YamlConfiguration odd = new YamlConfiguration();
        odd.set("wars.offline-capture-cap-percent", 150);
        odd.set("wars.advantage-offline-grace-minutes", -5);
        assertEquals(100, Settings.load(odd).warOfflineCapPercent());
        assertEquals(0, Settings.load(odd).warAdvantageGraceMinutes());
    }
}
