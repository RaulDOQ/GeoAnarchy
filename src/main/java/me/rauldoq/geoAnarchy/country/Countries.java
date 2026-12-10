package me.rauldoq.geoAnarchy.country;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * What the rest of the plugin needs to know about countries. The real answers come from the GeoCountries plugin
 * ({@code GeoCountriesHook}); without it, {@link #NONE} answers that there are no countries.
 * Call these from the server thread.
 */
public interface Countries {

    /** A war a country is in: declared (it starts at startsAt) or started (it ends by itself at endsAt at the latest). */
    record WarInfo(String enemy, boolean attacking, boolean started, long startsAt, long endsAt) {
    }

    /** A country's numbers, for the Discord /pais and /guerra commands. */
    record Status(Country country, long bankCents, long upkeepCents, int chunks, String level, int citizens,
                  List<String> online, List<WarInfo> wars) {
    }

    /**
     * t182: a country's card for the Discord /pais: its numbers, and what the game's card (/pais ver) adds.
     * @param government "Monarquia", "Presidencialista"...
     * @param leaderTitle the leader's title: "Rei", "Presidente"...
     * @param foundedAt milliseconds since 1970
     */
    record Card(Status status, String government, String leaderTitle, String leader, long foundedAt) {
    }

    /**
     * A country's place in the weekly rankings.
     * @param level   its level as a number, 1 for the first
     * @param warsWon wars won since it was founded
     */
    record Standing(String id, String name, int level, String levelName, int chunks, int warsWon) {
    }

    boolean available();

    /** Every country's level, chunks and wars won. */
    default List<Standing> standings() {
        return List.of();
    }

    /** The player's country: a list of none or one. */
    List<Country> of(UUID player);

    Optional<Status> status(String countryId);

    /** t182: a country's card, by its id or by its name (case and accents ignored). */
    default Optional<Card> card(String idOrName) {
        return Optional.empty();
    }

    /** May this player put money into the country's bank? */
    boolean canDeposit(String countryId, UUID player);

    /** Adds Geos to the country's bank. @return false if the country is gone or the bank refused */
    boolean addToBank(String countryId, double amount);

    /** The name of the player's country with its colours and gradient (MiniMessage). */
    Optional<String> coloredName(UUID player);

    /** t188: the same for chat, where a colour too dark for its black background is lightened just enough to read. */
    default Optional<String> chatName(UUID player) {
        return coloredName(player);
    }

    /**
     * True when a country owns a chunk within this many chunks of the block (x, z). Used to land new players away
     * from countries. Without countries, never.
     */
    default boolean claimedNear(org.bukkit.World world, int x, int z, int radiusChunks) {
        return false;
    }

    /** Every country. */
    default List<Country> all() {
        return List.of();
    }

    /** The country that owns the chunk at this spot. */
    default Optional<Country> at(org.bukkit.Location where) {
        return Optional.empty();
    }

    /** Where a country is, as block {x, z} in this world: its capital. Empty if the capital is not in this world. */
    default Optional<int[]> home(String countryId, org.bukkit.World world) {
        return Optional.empty();
    }

    /** On the "Países recrutando" list (the continent selector counts it). */
    default boolean recruiting(String countryId) {
        return false;
    }

    /** t146: the name of the enemy country (in a started war of the player's) whose land they stand on; else empty. */
    default Optional<String> enemyLand(org.bukkit.entity.Player player) {
        return Optional.empty();
    }

    /** t61: two players are on the same side: the same country, or countries of the same alliance. */
    default boolean friends(UUID one, UUID other) {
        return false;
    }

    Countries NONE = new Countries() {
        @Override
        public boolean available() {
            return false;
        }

        @Override
        public List<Country> of(UUID player) {
            return List.of();
        }

        @Override
        public Optional<Status> status(String countryId) {
            return Optional.empty();
        }

        @Override
        public boolean canDeposit(String countryId, UUID player) {
            return false;
        }

        @Override
        public boolean addToBank(String countryId, double amount) {
            return false;
        }

        @Override
        public Optional<String> coloredName(UUID player) {
            return Optional.empty();
        }
    };
}
