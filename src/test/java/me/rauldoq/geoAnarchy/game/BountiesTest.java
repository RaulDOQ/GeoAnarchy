package me.rauldoq.geoAnarchy.game;

import me.rauldoq.geoAnarchy.country.Countries;
import me.rauldoq.geoAnarchy.country.Country;
import me.rauldoq.geoAnarchy.economy.Economy;
import me.rauldoq.geoAnarchy.economy.OwedRefunds;
import me.rauldoq.geoAnarchy.game.Bounties.Result;
import me.rauldoq.geoAnarchy.game.Bounties.Rules;
import me.rauldoq.geoAnarchy.storage.Database;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** t61: a bounty's money is taken once, paid once, and never lost or made from nothing, whatever fails. */
class BountiesTest {

    private static final Logger QUIET = Logger.getLogger("BountiesTest");
    private static final UUID ANA = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID BETO = UUID.fromString("00000000-0000-0000-0000-00000000000b");
    private static final UUID CAIO = UUID.fromString("00000000-0000-0000-0000-00000000000c");
    private static final UUID DUDA = UUID.fromString("00000000-0000-0000-0000-00000000000d");
    private static final long DAY = 86_400_000L;

    static {
        QUIET.setUseParentHandlers(false);
    }

    @TempDir
    Path folder;

    private final long[] now = {1_800_000_000_000L};
    private final FakeEconomy economy = new FakeEconomy();
    /** Who is in which country; and pairs of countries allied. */
    private final Map<UUID, String> countryOf = new HashMap<>();
    private final Set<String> allied = new HashSet<>();
    private Database database;
    private Bounties bounties;

    @BeforeEach
    void open() throws Exception {
        economy.balances.put(ANA, 1_000_000L);   // ₲ 10.000
        economy.balances.put(BETO, 30_000L);     // ₲ 300
        database = new Database(folder.resolve("geoanarchy.db"));
        OwedRefunds owed = new OwedRefunds(database, () -> economy, QUIET);
        bounties = new Bounties(null, database, () -> economy, () -> countries, () -> now[0], owed,
                () -> new Rules(50_000, 100_000, 7, 10));
    }

    @AfterEach
    void close() {
        database.close();
    }

    private final Countries countries = new Countries() {
        @Override public boolean available() { return true; }
        @Override public List<Country> of(UUID player) {
            String id = countryOf.get(player);
            return id == null ? List.of() : List.of(new Country(id, id, player, Set.of(player)));
        }
        @Override public Optional<Status> status(String countryId) { return Optional.empty(); }
        @Override public boolean canDeposit(String countryId, UUID player) { return false; }
        @Override public boolean addToBank(String countryId, double amount) { return false; }
        @Override public Optional<String> coloredName(UUID player) { return Optional.empty(); }
        @Override public boolean friends(UUID one, UUID other) {
            String a = countryOf.get(one), b = countryOf.get(other);
            return a != null && b != null && (a.equals(b) || allied.contains(a + "+" + b) || allied.contains(b + "+" + a));
        }
    };

    @Test
    void aPostTakesTheMoneyNowAndPostsAddUp() {
        assertEquals(Result.POSTED, bounties.post(ANA, CAIO, "Caio", 60_000));
        assertEquals(Result.POSTED, bounties.post(ANA, CAIO, "Caio", 50_000));
        assertEquals(1_000_000 - 110_000, economy.geoBalance(ANA));
        assertEquals(110_000, bounties.total(CAIO));
        assertEquals("Caio", database.bountyTop(10).get(0).name());
        assertEquals(110_000, database.bountyTop(10).get(0).cents());
    }

    @Test
    void refusedPostsTakeNothing() {
        countryOf.put(ANA, "brasil");
        countryOf.put(DUDA, "brasil");
        assertEquals(Result.TOO_LOW, bounties.post(ANA, CAIO, "Caio", 49_999));
        assertEquals(Result.SELF, bounties.post(ANA, ANA, "Ana", 60_000));
        assertEquals(Result.OWN_COUNTRY, bounties.post(ANA, DUDA, "Duda", 60_000));
        assertEquals(Result.NOT_ENOUGH, bounties.post(BETO, CAIO, "Caio", 50_000));
        economy.available = false;
        assertEquals(Result.NO_ECONOMY, bounties.post(ANA, CAIO, "Caio", 60_000));
        assertEquals(1_000_000, economy.geoBalance(ANA));
        assertEquals(30_000, economy.geoBalance(BETO));
        assertTrue(database.bountyTop(10).isEmpty());
    }

    @Test
    void theKillerGetsEverythingOnceAndTheHeadIsClean() {
        bounties.post(ANA, CAIO, "Caio", 60_000);
        bounties.post(ANA, CAIO, "Caio", 70_000);
        assertEquals(130_000, bounties.claim(CAIO, BETO, "Caio"));
        assertEquals(30_000 + 130_000, economy.geoBalance(BETO));
        assertEquals(0, bounties.total(CAIO));
        assertEquals(0, bounties.claim(CAIO, BETO, "Caio"), "a second kill pays nothing");
        assertEquals(160_000, economy.geoBalance(BETO));
        assertTrue(database.owed().isEmpty());
    }

    @Test
    void theTargetsCountryAndItsAlliesDoNotCollect() {
        countryOf.put(CAIO, "chile");
        countryOf.put(DUDA, "chile");
        countryOf.put(BETO, "peru");
        allied.add("peru+chile");
        bounties.post(ANA, CAIO, "Caio", 60_000);
        assertEquals(-60_000, bounties.claim(CAIO, DUDA, "Caio"), "same country: it stays");
        assertEquals(-60_000, bounties.claim(CAIO, BETO, "Caio"), "allied country: it stays");
        assertEquals(60_000, bounties.total(CAIO));
        countryOf.remove(BETO);
        assertEquals(60_000, bounties.claim(CAIO, BETO, "Caio"), "out of the alliance: he collects");
    }

    @Test
    void aPayoutTheEconomyRefusesIsOwedAndPaidLater() {
        bounties.post(ANA, CAIO, "Caio", 60_000);
        economy.refuseGive = true;
        assertEquals(60_000, bounties.claim(CAIO, BETO, "Caio"));
        assertEquals(30_000, economy.geoBalance(BETO), "not paid yet");
        assertEquals(0, bounties.total(CAIO), "but no longer on the head");
        assertEquals(1, database.owed().size());
        economy.refuseGive = false;
        new OwedRefunds(database, () -> economy, QUIET).run();
        assertEquals(90_000, economy.geoBalance(BETO));
        assertTrue(database.owed().isEmpty());
    }

    @Test
    void aPostNobodyCollectedGoesBackMinusTheFee() {
        bounties.post(ANA, CAIO, "Caio", 100_000);
        now[0] += 6 * DAY;
        bounties.post(ANA, CAIO, "Caio", 50_000);
        assertTrue(bounties.tidy().isEmpty(), "6 days: still on the head");
        now[0] += DAY + 1;
        List<Database.Bounty> back = bounties.tidy();
        assertEquals(1, back.size());
        assertEquals(1_000_000 - 150_000 + 90_000, economy.geoBalance(ANA), "the first post came back minus 10 %");
        assertEquals(50_000, bounties.total(CAIO), "the second is still there");
        assertTrue(bounties.tidy().isEmpty(), "and nothing comes back twice");
    }

    @Test
    void staffRemovalGivesEverythingBack() {
        bounties.post(ANA, CAIO, "Caio", 100_000);
        economy.balances.put(BETO, 100_000L);
        bounties.post(BETO, CAIO, "Caio", 60_000);
        assertEquals(160_000, bounties.remove(CAIO));
        assertEquals(1_000_000, economy.geoBalance(ANA));
        assertEquals(100_000, economy.geoBalance(BETO));
        assertEquals(0, bounties.total(CAIO));
    }

    @Test
    void aPostWhoseSavingFailedAfterTheMoneyLeftIsFinishedByTheCheck() {
        // as if the server stopped between taking the money and opening the post
        long id = database.addBounty(CAIO, "Caio", ANA, 60_000, now[0]);
        economy.takeOnce("geoanarchy:bounty:" + id, ANA, 60_000, "test");
        long never = database.addBounty(CAIO, "Caio", ANA, 70_000, now[0]);
        assertEquals(0, bounties.total(CAIO));
        bounties.tidy();
        assertEquals(60_000, bounties.total(CAIO), "the paid one is on the head");
        assertTrue(database.unopenedBounties().isEmpty(), "the unpaid one (" + never + ") is gone");
        assertEquals(1_000_000 - 60_000, economy.geoBalance(ANA));
    }

    /** Balances in memory; takeOnce and giveOnce at most once per key, like GeoEconomy's ledger. */
    private static final class FakeEconomy implements Economy {
        final Map<UUID, Long> balances = new HashMap<>();
        final Set<String> done = new HashSet<>();
        boolean available = true;
        boolean refuseGive;

        @Override public boolean available() { return available; }
        @Override public OptionalLong parse(String typed) { return OptionalLong.empty(); }
        @Override public String geos(long cents) { return Economy.NONE.geos(cents); }
        @Override public long geoBalance(UUID player) { return balances.getOrDefault(player, 0L); }
        @Override public boolean take(UUID player, long cents, String reason) { throw new AssertionError("takeOnce only"); }
        @Override public boolean give(UUID player, long cents, String reason) { throw new AssertionError("giveOnce only"); }

        @Override
        public boolean takeOnce(String key, UUID player, long cents, String reason) {
            if (!available || done.contains(key) || geoBalance(player) < cents) {
                return false;
            }
            done.add(key);
            balances.merge(player, -cents, Long::sum);
            return true;
        }

        @Override
        public boolean giveOnce(String key, UUID player, long cents, String reason) {
            if (!available || refuseGive) {
                return false;
            }
            if (done.add(key)) {
                balances.merge(player, cents, Long::sum);
            }
            return true;
        }

        @Override public Optional<String> accountName(String typedName) { return Optional.empty(); }
        @Override public Pay pay(UUID from, String toName, long cents) { throw new AssertionError(); }
        @Override public Pay payOnce(String paymentId, UUID from, String toName, long cents) { throw new AssertionError(); }
        @Override public boolean paid(String key) { return done.contains(key); }
        @Override public Optional<Price> price(String item) { return Optional.empty(); }
    }
}
