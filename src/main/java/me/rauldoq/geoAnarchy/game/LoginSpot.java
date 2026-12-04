package me.rauldoq.geoAnarchy.game;

import io.papermc.paper.event.player.AsyncPlayerSpawnLocationEvent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * t121/t129: a player who leaves before logging in keeps their own spot. AuthMe keeps everyone who joins at the spawn
 * until they log in (so someone trying passwords never sees a base), and the game saves a player where they stand when
 * they leave: a wrong password, the login time-out or a dropped connection saved them at the spawn. The spot the game
 * loaded them at is noted before AuthMe moves them (AuthMe's own listener is HIGH) and put back when they leave not
 * logged in, and at a stop (GeoAnarchy stops before AuthMe and before the game saves everyone). A login forgets it:
 * AuthMe itself takes them back there. A brand-new player is left alone.
 */
public final class LoginSpot implements Listener {

    private final Map<UUID, Location> spots = new ConcurrentHashMap<>();

    @EventHandler(priority = EventPriority.LOWEST)
    public void onSpawnLocation(AsyncPlayerSpawnLocationEvent event) {
        if (!event.isNewPlayer() && event.getConnection().getProfile().getId() != null) {
            spots.put(event.getConnection().getProfile().getId(), event.getSpawnLocation().clone());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLogin(fr.xephi.authme.events.LoginEvent event) {
        spots.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent event) {
        putBack(event.getPlayer());
    }

    /** At a stop: everyone still at the login screen goes back to their spot before the game saves them. */
    public void putBackAll() {
        Bukkit.getOnlinePlayers().forEach(this::putBack);
    }

    private void putBack(Player player) {
        Location spot = spots.remove(player.getUniqueId());
        if (spot != null && spot.isWorldLoaded() && Bukkit.getPluginManager().isPluginEnabled("AuthMe")
                && !fr.xephi.authme.api.v3.AuthMeApi.getInstance().isAuthenticated(player)) {
            player.teleport(spot);
        }
    }
}
