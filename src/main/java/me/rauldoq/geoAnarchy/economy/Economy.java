package me.rauldoq.geoAnarchy.economy;

import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;

/**
 * What the plugin needs from the economy. The real answers come from our GeoEconomy plugin
 * ({@code GeoEconomyBridge}); without it, {@link #NONE} says the economy is not there.
 * Amounts are whole cents. Call these from the server thread.
 */
public interface Economy {

    enum PayStatus {
        PAID,
        /** {@link #payOnce} with an id that was already paid: nothing moved this time. */
        ALREADY_PAID,
        NO_SUCH_PLAYER, SAME_PLAYER, NOT_ENOUGH, RECEIVER_FULL, FAILED
    }

    /** @param receiver the receiving player's name as the economy knows it */
    record Pay(PayStatus status, String receiver, UUID receiverId) {
    }

    /**
     * The server's price for one of an item, in Geos. With {@code shop} false it is what the market pays for it
     * right now (/vender), below zero while the market is full and not buying it. With {@code shop} true it is
     * the fixed price /shop sells it for.
     */
    record Price(boolean shop, double geos) {
    }

    /**
     * t182: an item's prices for the Discord /preco, in Geos.
     * @param id   its Minecraft name: "wheat"
     * @param name the game's pt-BR name: "Trigo"
     * @param sell what the market pays for one now; below zero while it is full or blocked; NaN when it never buys it
     * @param buy  what /shop sells one for; NaN when /shop doesn't sell it
     */
    record Quote(String id, String name, double sell, double buy) {
    }

    boolean available();

    /** Reads an amount a player typed, such as "250", "12,5" or "3k". Empty if it is not a valid amount. */
    OptionalLong parse(String typed);

    /** "₲ 1.234,50" */
    String geos(long cents);

    long geoBalance(UUID player);

    /** Takes Geos out of a player's wallet. @return false if they don't have that much */
    boolean take(UUID player, long cents, String reason);

    /**
     * Puts Geos into a player's wallet. Used to give money back when something else failed.
     * @return false if it could not be saved (then the caller keeps it owed, see {@link OwedRefunds})
     */
    boolean give(UUID player, long cents, String reason);

    /** A fresh debit authorizes one external bank call. */
    default boolean takeOnce(String key, UUID player, long cents, String reason) { return false; }

    /** Durable credit. Both a new credit and an acknowledged replay return true. */
    default boolean giveOnce(String id, UUID player, long cents, String reason) {
        return false;
    }

    /** The account's exact name, if a player with that name has ever joined. */
    Optional<String> accountName(String typedName);

    Pay pay(UUID from, String toName, long cents);

    /**
     * {@link #pay}, at most once for this payment id, even across restarts: the economy saves the id together with
     * the money. Paying again with the same id moves nothing and answers ALREADY_PAID.
     */
    Pay payOnce(String paymentId, UUID from, String toName, long cents);

    /** True once a payment with this id was paid by {@link #payOnce}. */
    boolean paid(String paymentId);

    /** The server's price for an item, or empty if it neither buys nor sells it. The item is its Minecraft name. */
    Optional<Price> price(String item);

    /** t182: an item's prices by its Minecraft name ("wheat", "iron ingot"); empty if the server neither buys nor sells it. */
    default Optional<Quote> quote(String item) {
        return Optional.empty();
    }

    /** t182: every item the market buys or /shop sells: Minecraft name to pt-BR name, for /preco's suggestions. */
    default java.util.Map<String, String> items() {
        return java.util.Map.of();
    }

    /**
     * True once this player has sold anything to the market. Read from the economy's history in the background:
     * the answer arrives on another thread.
     */
    default java.util.concurrent.CompletableFuture<Boolean> soldAtMarket(UUID player) {
        return java.util.concurrent.CompletableFuture.completedFuture(false);
    }

    default void listenForSales(org.bukkit.plugin.Plugin plugin, java.util.function.Consumer<UUID> sale) {}

    /** What each player has sold to the market since this moment, in cents. Read in the background, like {@link #soldAtMarket}. */
    default java.util.concurrent.CompletableFuture<java.util.Map<UUID, Long>> soldSince(long millis) {
        return java.util.concurrent.CompletableFuture.completedFuture(java.util.Map.of());
    }

    Economy NONE = new Economy() {
        @Override
        public boolean available() {
            return false;
        }

        @Override
        public OptionalLong parse(String typed) {
            return OptionalLong.empty();
        }

        @Override
        public String geos(long cents) {
            return String.format(java.util.Locale.forLanguageTag("pt-BR"), "₲ %,.2f", cents / 100.0);
        }

        @Override
        public long geoBalance(UUID player) {
            return 0;
        }

        @Override
        public boolean take(UUID player, long cents, String reason) {
            return false;
        }

        @Override
        public boolean give(UUID player, long cents, String reason) {
            return false;
        }

        @Override
        public Optional<String> accountName(String typedName) {
            return Optional.empty();
        }

        @Override
        public Pay pay(UUID from, String toName, long cents) {
            return new Pay(PayStatus.FAILED, toName, null);
        }

        @Override
        public Pay payOnce(String paymentId, UUID from, String toName, long cents) {
            return new Pay(PayStatus.FAILED, toName, null);
        }

        @Override
        public boolean paid(String paymentId) {
            return false;
        }

        @Override
        public Optional<Price> price(String item) {
            return Optional.empty();
        }
    };
}
