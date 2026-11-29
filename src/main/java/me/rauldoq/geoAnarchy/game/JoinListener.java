package me.rauldoq.geoAnarchy.game;

import me.rauldoq.geoAnarchy.GeoAnarchy;
import me.rauldoq.geoAnarchy.config.Messages;
import me.rauldoq.geoAnarchy.country.Country;
import me.rauldoq.geoAnarchy.storage.Database;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Function;

/**
 * A few seconds after a player joins, tells them what concerns their Discord link:
 * what they did through Discord while away, that the bot can't reach them, or that linking is worth it.
 */
public final class JoinListener implements Listener {

    /** Long enough for the login plugin to finish and for the join messages to scroll by. */
    private static final long DELAY_TICKS = 160L;

    private final java.util.Set<UUID> delivering = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final GeoAnarchy plugin;

    public JoinListener(GeoAnarchy plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        plugin.links().rename(id, event.getPlayer().getName());
        Player session = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> awaitLogin(session), DELAY_TICKS);
    }

    private boolean authenticated(Player player) {
        if (Bukkit.getPlayer(player.getUniqueId()) != player || !player.isOnline()) return false;
        if (Bukkit.getPluginManager().getPlugin("AuthMe") == null) return Bukkit.getOnlineMode();
        return Bukkit.getPluginManager().isPluginEnabled("AuthMe") && AuthMeSession.authenticated(player);
    }

    private void awaitLogin(Player player) {
        if (!player.isOnline() || Bukkit.getPlayer(player.getUniqueId()) != player) return;
        UUID id = player.getUniqueId();
        if (!authenticated(player) || !delivering.add(id)) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> awaitLogin(player), 20);
            return;
        }
        deliver(plugin.database(), task -> Bukkit.getScheduler().runTaskAsynchronously(plugin, task), id, lines -> plugin.onMain(() -> {
            if (!authenticated(player)) return 0L;
            long last = 0;
            if (!lines.isEmpty()) plugin.messages().send(player, "login-log-header");
            for (var line : lines) {
                plugin.messages().send(player, "login-log-line", "text", line.text());
                last = line.id();
            }
            return last;
        })).whenComplete((unused, error) -> {
            delivering.remove(id);
            if (error == null) plugin.onMain(() -> {
                if (authenticated(player)) greet(player);
                return null;
            });
            if (error != null && plugin.isEnabled()) plugin.getLogger().log(java.util.logging.Level.WARNING,
                    "Discord receipt delivery was interrupted", error);
        });
    }

    static CompletableFuture<Void> deliver(Database db, Executor writer, UUID id,
                                           Function<List<Database.LogLine>, CompletableFuture<Long>> send) {
        return CompletableFuture.supplyAsync(() -> db.unseen(id), writer).thenCompose(send)
                .thenAcceptAsync(last -> {
                    if (last != 0) db.acknowledgeThrough(id, last);
                }, writer);
    }

    private void greet(Player player) {
        Messages texts = plugin.messages();
        UUID id = player.getUniqueId();
        if (plugin.links().byMinecraft(id).isPresent()) {
            if (plugin.prefs().dmClosed(id)) {
                texts.send(player, "dm-closed");
            }
            return;
        }
        // Not linked: the reminder only goes to founders, who have the most to lose, and only while the bot
        // is online, since linking can't be finished without it.
        if (!plugin.bot().online()) {
            return;
        }
        for (Country country : plugin.countries().of(id)) {
            if (id.equals(country.founder())) {
                texts.send(player, "link-tip");
                return;
            }
        }
    }
}
