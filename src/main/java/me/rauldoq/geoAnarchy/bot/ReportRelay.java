package me.rauldoq.geoAnarchy.bot;

import me.rauldoq.geoAnarchy.GeoAnarchy;
import net.dv8tion.jda.api.utils.MarkdownSanitizer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.lang.reflect.Method;
import java.util.function.Function;

/**
 * /reportar (Essentials' /helpop under its Portuguese alias) relayed to the staff's Discord channel: who reported, who
 * was reported (the first word, when it is a player's name), the reason, and where the reporter stands. No IPs.
 * One report per player a minute goes to Discord; the staff online in game still get every one from Essentials.
 * Off while discord.channels.reports is 0, so /reportar then works exactly as before.
 */
public final class ReportRelay {

    /** Essentials' event, called after a /helpop was sent. Looked up by name: Essentials is optional. */
    private static final String EVENT = "net.essentialsx.api.v2.events.HelpopMessageSendEvent";
    private static final long GAP_MILLIS = 60_000;

    private ReportRelay() {
    }

    public static void listen(GeoAnarchy plugin) {
        try {
            Class<? extends Event> type = Class.forName(EVENT).asSubclass(Event.class);
            Method sender = type.getMethod("getSender");
            Method name = sender.getReturnType().getMethod("getName");
            Method message = type.getMethod("getMessage");
            Bukkit.getPluginManager().registerEvent(type, new Listener() { }, EventPriority.MONITOR, (listener, event) -> {
                if (!type.isInstance(event) || plugin.settings().reportsChannel() == 0) {
                    return;
                }
                try {
                    Player reporter = Bukkit.getPlayerExact(String.valueOf(name.invoke(sender.invoke(event))));
                    if (reporter != null) {
                        relay(plugin, reporter, String.valueOf(message.invoke(event)));
                    }
                } catch (Exception error) {
                    plugin.getLogger().warning("Could not relay a /reportar to Discord: " + error);
                }
            }, plugin);
        } catch (ReflectiveOperationException | LinkageError | ClassCastException missing) {
            plugin.getLogger().info("Essentials' HelpopMessageSendEvent is not here: /reportar is not relayed to Discord.");
        }
    }

    private static void relay(GeoAnarchy plugin, Player reporter, String message) {
        if (!plugin.alerts().allow("report:" + reporter.getUniqueId(), GAP_MILLIS)) {
            plugin.messages().send(reporter, "report-wait");
            return;
        }
        String[] parts = split(message, ReportRelay::knownName);
        Location at = reporter.getLocation();
        plugin.bot().announce(plugin.settings().reportsChannel(), plugin.messages().text("report",
                "reporter", MarkdownSanitizer.escape(reporter.getName()),
                "reported", parts[0] == null ? "não informado" : MarkdownSanitizer.escape(parts[0]),
                "reason", parts[1].isEmpty() ? "(sem motivo)" : MarkdownSanitizer.escape(parts[1]),
                "world", at.getWorld().getName(),
                "x", String.valueOf(at.getBlockX()), "y", String.valueOf(at.getBlockY()), "z", String.valueOf(at.getBlockZ())));
        plugin.getLogger().info("Relayed a /reportar from " + reporter.getName() + " to Discord.");
    }

    /**
     * "Fulano voando" = reported Fulano, reason "voando", when the first word is a player's name (the name as the
     * server knows it); otherwise nobody named and the whole text is the reason.
     */
    static String[] split(String message, Function<String, String> knownName) {
        String text = message.strip();
        int space = text.indexOf(' ');
        String first = space < 0 ? text : text.substring(0, space);
        String name = first.isEmpty() ? null : knownName.apply(first);
        return name == null ? new String[]{null, text} : new String[]{name, space < 0 ? "" : text.substring(space + 1).strip()};
    }

    private static String knownName(String word) {
        Player online = Bukkit.getPlayerExact(word);
        if (online != null) {
            return online.getName();
        }
        OfflinePlayer known = Bukkit.getOfflinePlayerIfCached(word);
        return known != null && known.hasPlayedBefore() ? known.getName() : null;
    }
}
