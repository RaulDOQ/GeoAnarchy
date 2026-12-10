package me.rauldoq.geoAnarchy.game;

import me.rauldoq.geoAnarchy.GeoAnarchy;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * A muted player can't talk in the side chats either (t48): GeoCountries' country and alliance chats (/pais chat,
 * /alianca chat) and MarriageMaster's /marry chat. Muted = Essentials' /emute, or VentureChat's /mute in any channel or
 * /muteall. Every plugin is looked up by name, so a missing one only switches its own part off. t190: Essentials'
 * /mail obeys only Essentials' own mute, so a muted player's /mail send is refused here too.
 */
public final class MutedChat {

    private final GeoAnarchy plugin;
    private final Plugin essentials;
    private final Plugin ventureChat;
    /** Essentials' /mail and its aliases. */
    private static final Set<String> MAIL = Set.of("mail", "email", "eemail", "memo", "ememo");

    private MutedChat(GeoAnarchy plugin, Plugin essentials, Plugin ventureChat) {
        this.plugin = plugin;
        this.essentials = essentials;
        this.ventureChat = ventureChat;
    }

    public static void listen(GeoAnarchy plugin) {
        Plugin essentials = Bukkit.getPluginManager().getPlugin("Essentials");
        Plugin ventureChat = Bukkit.getPluginManager().getPlugin("VentureChat");
        if (essentials == null && ventureChat == null) {
            return;
        }
        MutedChat chat = new MutedChat(plugin, essentials, ventureChat);
        chat.block("me.rauldoq.geocountries.api.event.CountryChatEvent", "getPlayer", "getUniqueId");
        chat.block("me.rauldoq.geocountries.api.event.AllianceChatEvent", "getPlayer", "getUniqueId");
        chat.block("at.pcgamingfreaks.MarriageMaster.Bukkit.API.Events.MarryChatEvent", "getSender", "getUUID");
        chat.block("at.pcgamingfreaks.MarriageMaster.Bukkit.API.Events.MarryChatMultiTargetEvent", "getSender", "getUUID");
        if (essentials != null) {
            Bukkit.getPluginManager().registerEvent(PlayerCommandPreprocessEvent.class, new Listener() { }, EventPriority.LOWEST,
                    (listener, event) -> {
                        if (event instanceof PlayerCommandPreprocessEvent command && sendsMail(command.getMessage())) {
                            try {
                                if (chat.muted(command.getPlayer())) {
                                    command.setCancelled(true);
                                    plugin.messages().send(command.getPlayer(), "muted-mail");
                                }
                            } catch (ReflectiveOperationException | RuntimeException error) {
                                plugin.getLogger().warning("Could not check a mute for /mail: " + error);
                            }
                        }
                    }, plugin, true);
        }
    }

    /** "/mail send ...", "/essentials:email sendall ...", "/memo sendtemp ...": a command that sends mail. */
    static boolean sendsMail(String command) {
        String[] words = command.strip().toLowerCase(Locale.ROOT).split("\\s+", 3);
        if (words.length < 2) {
            return false;
        }
        String name = words[0].startsWith("/") ? words[0].substring(1) : words[0];
        return MAIL.contains(name.substring(name.indexOf(':') + 1)) && words[1].startsWith("send");
    }

    /** Cancels the event when its sender is muted; the sender's UUID is reached by calling the getters in order. */
    private void block(String className, String... getters) {
        Class<? extends Event> type;
        Method[] path = new Method[getters.length];
        try {
            type = Class.forName(className).asSubclass(Event.class);
            Class<?> on = type;
            for (int i = 0; i < getters.length; i++) {
                path[i] = on.getMethod(getters[i]);
                on = path[i].getReturnType();
            }
        } catch (ReflectiveOperationException | LinkageError | ClassCastException missing) {
            return;
        }
        Bukkit.getPluginManager().registerEvent(type, new Listener() { }, EventPriority.LOWEST, (listener, event) -> {
            if (!type.isInstance(event) || !(event instanceof Cancellable cancellable)) {
                return;
            }
            try {
                Object value = event;
                for (Method getter : path) {
                    value = value == null ? null : getter.invoke(value);
                }
                Player sender = value instanceof UUID id ? Bukkit.getPlayer(id) : null;
                if (sender != null && muted(sender)) {
                    cancellable.setCancelled(true);
                    plugin.messages().send(sender, "muted-chat");
                }
            } catch (ReflectiveOperationException | RuntimeException error) {
                plugin.getLogger().warning("Could not check a mute in " + type.getSimpleName() + ": " + error);
            }
        }, plugin, true);
        plugin.getLogger().info("Muted players can't use " + type.getSimpleName() + ".");
    }

    private boolean muted(Player player) throws ReflectiveOperationException {
        if (essentials != null) {
            Object user = essentials.getClass().getMethod("getUser", UUID.class).invoke(essentials, player.getUniqueId());
            if (user != null && Boolean.TRUE.equals(user.getClass().getMethod("isMuted").invoke(user))) {
                return true;
            }
        }
        if (ventureChat != null) {
            Class<?> api = Class.forName("mineverse.Aust1n46.chat.api.MineverseChatAPI", true, ventureChat.getClass().getClassLoader());
            Object chatter = api.getMethod("getMineverseChatPlayer", UUID.class).invoke(null, player.getUniqueId());
            return chatter != null && !((Collection<?>) chatter.getClass().getMethod("getMutes").invoke(chatter)).isEmpty();
        }
        return false;
    }
}
