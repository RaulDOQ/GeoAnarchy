package me.rauldoq.geoAnarchy.economy;

import me.rauldoq.geoeconomy.GeoEconomy;
import me.rauldoq.geoeconomy.account.Account;
import me.rauldoq.geoeconomy.ledger.Result;
import me.rauldoq.geoeconomy.market.MarketItem;
import me.rauldoq.geoeconomy.money.Money;
import me.rauldoq.geoeconomy.storage.TransactionType;
import me.rauldoq.geoeconomy.util.Text;
import org.bukkit.Material;
import org.bukkit.plugin.Plugin;

import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;

/**
 * The economy, answered by our GeoEconomy plugin (1.0.0 or newer: Geo only, one market that buys, /shop that
 * sells). Every reference to GeoEconomy's classes is in this file, so the rest of the plugin still loads on a
 * server without it.
 */
public final class GeoEconomyBridge implements Economy {

    private final GeoEconomy geo;

    private GeoEconomyBridge(GeoEconomy geo) {
        this.geo = geo;
    }

    /**
     * @return the bridge, or {@link Economy#NONE} if that plugin is not GeoEconomy
     * @throws LinkageError if it is a GeoEconomy older than 1.0.0, which has no /shop
     */
    public static Economy connect(Plugin plugin) {
        if (!(plugin instanceof GeoEconomy economy)) {
            return Economy.NONE;
        }
        // Asked here once, so an older GeoEconomy is refused when connecting instead of failing at the first /preco.
        economy.shop();
        return new GeoEconomyBridge(economy);
    }

    @Override
    public boolean available() {
        return geo.isEnabled() && geo.isReady();
    }

    @Override
    public OptionalLong parse(String typed) {
        return Money.parse(typed);
    }

    @Override
    public String geos(long cents) {
        return geo.settings().format(cents);
    }

    @Override
    public long geoBalance(UUID player) {
        return geo.accounts().get(player).map(Account::balance).orElse(0L);
    }

    @Override
    public boolean take(UUID player, long cents, String reason) {
        Optional<Account> account = geo.accounts().get(player);
        return account.isPresent()
                && geo.ledger().withdraw(account.get().wallet(), Money.GEO, cents, reason).success();
    }

    @Override
    public boolean give(UUID player, long cents, String reason) {
        Optional<Account> account = geo.accounts().get(player);
        return account.isPresent()
                && geo.ledger().deposit(account.get().wallet(), Money.GEO, cents, reason).success();
    }

    @Override
    public boolean takeOnce(String key, UUID player, long cents, String reason) {
        return available() && geo.accounts().get(player).map(account -> geo.ledger()
                .withdrawOnce(key, account.wallet(), Money.GEO, cents, reason).success()).orElse(false);
    }

    @Override
    public boolean giveOnce(String id, UUID player, long cents, String reason) {
        if (!available()) {
            return false;
        }
        return geo.accounts().get(player).map(account -> {
            var result = geo.ledger().depositOnce(id, account.wallet(), Money.GEO, cents, reason);
            return result.success() || result.status() == Result.Status.ALREADY_DONE;
        }).orElse(false);
    }

    @Override
    public Optional<String> accountName(String typedName) {
        return geo.accounts().findByName(typedName).map(Account::name);
    }

    @Override
    public Pay pay(UUID from, String toName, long cents) {
        return pay(null, from, toName, cents);
    }

    @Override
    public Pay payOnce(String paymentId, UUID from, String toName, long cents) {
        return pay(paymentId, from, toName, cents);
    }

    @Override
    public boolean paid(String paymentId) {
        return geo.ledger().isDone(paymentId);
    }

    /** @param paymentId when not null, the money moves at most once for it (GeoEconomy saves it with the transfer) */
    private Pay pay(String paymentId, UUID from, String toName, long cents) {
        Optional<Account> payer = geo.accounts().get(from);
        Optional<Account> receiver = geo.accounts().findByName(toName);
        if (receiver.isEmpty()) {
            return new Pay(PayStatus.NO_SUCH_PLAYER, toName, null);
        }
        String name = receiver.get().name();
        UUID id = receiver.get().uuid();
        if (payer.isEmpty()) {
            return new Pay(PayStatus.NOT_ENOUGH, name, id);
        }
        if (id.equals(from)) {
            return new Pay(PayStatus.SAME_PLAYER, name, id);
        }
        Result result = paymentId == null
                ? geo.ledger().transfer(payer.get().wallet(), receiver.get().wallet(), Money.GEO, cents,
                        TransactionType.TRANSFER, "discord:/pagar")
                : geo.ledger().transferOnce(paymentId, payer.get().wallet(), receiver.get().wallet(), Money.GEO, cents,
                        TransactionType.TRANSFER, "discord:/pagar " + paymentId);
        PayStatus status = switch (result.status()) {
            case SUCCESS -> PayStatus.PAID;
            case ALREADY_DONE -> PayStatus.ALREADY_PAID;
            case INSUFFICIENT_FUNDS -> PayStatus.NOT_ENOUGH;
            case BALANCE_LIMIT -> PayStatus.RECEIVER_FULL;
            default -> PayStatus.FAILED;
        };
        return new Pay(status, name, id);
    }

    @Override
    public java.util.concurrent.CompletableFuture<Boolean> soldAtMarket(UUID player) {
        return geo.markets().hasSold(player);
    }

    @Override
    public void listenForSales(Plugin plugin, java.util.function.Consumer<UUID> sale) {
        plugin.getServer().getPluginManager().registerEvents(new org.bukkit.event.Listener() {
            @org.bukkit.event.EventHandler
            public void onSale(me.rauldoq.geoeconomy.market.MarketSaleEvent event) {
                sale.accept(event.getPlayerId());
            }
        }, plugin);
    }

    /** From GeoEconomy's record of every market sale (market_trades, the same table as {@link #soldAtMarket}). */
    @Override
    public java.util.concurrent.CompletableFuture<java.util.Map<UUID, Long>> soldSince(long millis) {
        if (!available()) {
            return java.util.concurrent.CompletableFuture.failedFuture(new IllegalStateException("GeoEconomy is not ready"));
        }
        return geo.database().query(connection -> {
            java.util.Map<UUID, Long> sold = new java.util.HashMap<>();
            try (var query = connection.prepareStatement(
                    "SELECT player, SUM(total) FROM market_trades WHERE side = 'SELL' AND time >= ? GROUP BY player")) {
                query.setLong(1, millis);
                try (var rows = query.executeQuery()) {
                    while (rows.next()) {
                        sold.put(UUID.fromString(rows.getString(1)), rows.getLong(2));
                    }
                }
            }
            return sold;
        });
    }

    @Override
    public Optional<Price> price(String item) {
        Material material = Material.matchMaterial(item.trim().replace(' ', '_'));
        if (material == null) {
            return Optional.empty();
        }
        Long inShop = geo.shop().prices().get(material);
        if (inShop != null) {
            return Optional.of(new Price(true, Money.toDouble(inShop)));
        }
        Optional<MarketItem> bought = geo.markets().catalog().get(material);
        return bought.map(marketItem -> new Price(false,
                geo.markets().capacity(marketItem) > 0 ? geo.markets().sellPrice(marketItem) : -1));
    }

    /** t182: the market's side is what its tooltips show (worth: -1 while full or blocked). */
    @Override
    public Optional<Quote> quote(String item) {
        Material material = Material.matchMaterial(item.trim().replace(' ', '_'));
        if (material == null) {
            return Optional.empty();
        }
        Long inShop = geo.shop().prices().get(material);
        boolean bought = geo.markets().catalog().get(material).isPresent();
        if (inShop == null && !bought) {
            return Optional.empty();
        }
        return Optional.of(new Quote(material.getKey().getKey(), Text.formName(material),
                bought ? geo.markets().worth(material) : Double.NaN, inShop == null ? Double.NaN : Money.toDouble(inShop)));
    }

    @Override
    public java.util.Map<String, String> items() {
        java.util.Map<String, String> names = new java.util.TreeMap<>();
        geo.markets().catalog().items().forEach(item -> names.put(item.material().getKey().getKey(), Text.formName(item.material())));
        geo.shop().prices().keySet().forEach(material -> names.put(material.getKey().getKey(), Text.formName(material)));
        return names;
    }
}
