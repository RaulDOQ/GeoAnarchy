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

/**
 * A few seconds after a player joins, tells them what concerns their Discord link:
 * what they did through Discord while away, that the bot can't reach them, or that linking is worth it.
 */
public final class JoinListener implements Listener {

    /** Long enough for the login plugin to finish and for the join messages to scroll by. */
    private static final long DELAY_TICKS = 160L;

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

    private void awaitLogin(Player player) {
        UUID id = player.getUniqueId();
        if (!player.isOnline() || Bukkit.getPlayer(id) != player) return;
        if (!authenticated(player)) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> awaitLogin(player), 20);
            return;
        }
        deliver(plugin.database(), id, lines -> {
            if (!lines.isEmpty()) plugin.messages().send(player, "login-log-header");
            for (var line : lines) plugin.messages().send(player, "login-log-line", "text", line.text());
        });
        greet(player);
        if (plugin.missions() != null) {
            plugin.missions().joinNote(player);
        }
    }

    private static boolean authenticated(Player player) {
        if (Bukkit.getPluginManager().getPlugin("AuthMe") == null) return Bukkit.getOnlineMode();
        try {
            return Bukkit.getPluginManager().isPluginEnabled("AuthMe")
                    && fr.xephi.authme.api.v3.AuthMeApi.getInstance().isAuthenticated(player);
        } catch (RuntimeException | LinkageError unavailable) {
            return false;
        }
    }

    static void deliver(Database db, UUID id, java.util.function.Consumer<List<Database.LogLine>> send) {
        var lines = db.unseen(id);
        send.accept(lines);
        if (!lines.isEmpty()) db.acknowledgeThrough(id, lines.getLast().id());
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
