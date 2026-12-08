package me.rauldoq.geoAnarchy.country;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * What the rest of the plugin needs to know about countries. The real answers come from the Lands plugin
 * ({@code LandsHook}); without Lands, {@link #NONE} answers that there are no countries.
 * Call these from the server thread.
 */
public interface Countries {

    /** A war a country is in, or one that was declared and has not started. */
    record WarInfo(String enemy, boolean attacking, boolean started, long startsAt, int points, int enemyPoints) {
    }

    /** A country's numbers, for the /pais and /guerra commands. */
    record Status(Country country, double bank, double upkeep, int chunks, String level, int citizens,
                  List<String> online, WarInfo war) {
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

    /** The countries a player founded or is a citizen of, founded ones first. */
    List<Country> of(UUID player);

    Optional<Status> status(String countryId);

    /** May this player put money into the country's bank? The founder always may. */
    boolean canDeposit(String countryId, UUID player);

    /** Adds Geos to the country's bank. @return false if the country is gone or Lands refused */
    boolean addToBank(String countryId, double amount);

    /** The name of the country a player founded or lives in (founded first), with its colors as Lands keeps them. */
    Optional<String> coloredName(UUID player);

    /**
     * True when a country owns a chunk within this many chunks of the block (x, z). Used to land new players away
     * from countries. Without Lands there are no countries, so never.
     */
    default boolean claimedNear(org.bukkit.World world, int x, int z, int radiusChunks) {
        return false;
    }

    /** Every country. */
    default List<Country> all() {
        return List.of();
    }

    /**
     * The countries this player leads: the ones they founded, and the ones where their role (in Lands) is one of
     * {@code leaderRoles}, compared without colours or case.
     */
    default List<Country> led(UUID player, java.util.Collection<String> leaderRoles) {
        return List.of();
    }

    /** A country's founder and every citizen whose role is one of {@code leaderRoles}. */
    default List<UUID> leaders(String countryId, java.util.Collection<String> leaderRoles) {
        return List.of();
    }

    /** The country that owns the chunk at this spot (a loaded chunk, such as where a player stands). */
    default Optional<Country> at(org.bukkit.Location where) {
        return Optional.empty();
    }

    /**
     * Roughly where a country is, as block {x, z} in this world: its spawn, or else one of its chunks.
     * Empty if it has no land in this world.
     */
    default Optional<int[]> home(String countryId, org.bukkit.World world) {
        return Optional.empty();
    }

    /** /paz: offers a white peace to a country at war with one of the player's, or accepts its offer. */
    default void peace(org.bukkit.entity.Player player, String enemy) {
    }

    /** /pais pvp: shows (no word) or switches ("ligar", "desligar") PvP between the members of the player's country. */
    default void countryPvp(org.bukkit.entity.Player player, String choice) {
    }

    /** Lowers a country this many levels: Lands runs it when a country loses or surrenders a war to the winner. */
    default void lowerLevel(String country, int levels, String winner) {
    }

    /** t139: a player just logged in: what they lost in a war while away, and what they still owe. */
    default void afterLogin(org.bukkit.entity.Player player) {
    }

    /** t146: the name of the enemy country (in a started war of the player's) whose land they stand on; else empty. */
    default Optional<String> enemyLand(org.bukkit.entity.Player player) {
        return Optional.empty();
    }

    /**
     * t61: two players are on the same side: a country of one is a country of the other, in the same nation, or allied
     * to it (Lands' alliances, a nation's included). Without Lands, never.
     */
    default boolean friends(UUID one, UUID other) {
        return false;
    }

    /**
     * t140: runs the player's /lands create or rename; once Lands has given one of their countries this plain name,
     * that country keeps the gradient ({@code baked}), or loses the one it had when {@code baked} is null (then
     * {@code plain} is null too and any new name counts).
     */
    default void named(org.bukkit.entity.Player player, String plain, String baked, Runnable command) {
        command.run();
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
