package me.rauldoq.geoAnarchy.game;

import fr.xephi.authme.api.v3.AuthMeApi;
import org.bukkit.entity.Player;

/** FastLoginPlus (including Floodgate auto-login) completes the same AuthMe session as a manual login. */
final class AuthMeSession {
    private AuthMeSession() {}

    static boolean authenticated(Player player) {
        try {
            return AuthMeApi.getInstance().isAuthenticated(player);
        } catch (RuntimeException | LinkageError unavailable) {
            return false;
        }
    }
}
