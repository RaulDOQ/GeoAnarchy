package me.rauldoq.geoAnarchy.game;

import me.rauldoq.geoAnarchy.GeoAnarchy;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.Node;
import net.luckperms.api.node.NodeBuilder;
import net.luckperms.api.node.NodeEqualityPredicate;
import net.luckperms.api.node.NodeType;
import net.luckperms.api.node.types.InheritanceNode;
import net.luckperms.api.node.types.PrefixNode;
import net.luckperms.api.query.QueryOptions;
import net.luckperms.api.util.Tristate;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandSendEvent;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

/**
 * /geoanarchy playermode (or modojogador): staff play as regular players (t128). Turning it on puts aside every
 * LuckPerms group given straight to the player that lets them use player mode (the staff groups; VIP groups stay, so
 * VIP and skins keep working) and op, and leaves them in survival without flight, vanish or god mode. The staff tag
 * stays: the LuckPerms prefix they showed is given to the player alone, and so is geoultra.tag.staff (GeoUltra puts the
 * prefix before the chosen tag only for holders). Turning it off gives back exactly what was put aside (groups with
 * their time left and contexts, op) and removes only what player mode added. playermode.yml says what to give back,
 * and LuckPerms saves its side, so quits and restarts change nothing.
 */
public final class PlayerMode implements Listener {

    public static final String PERMISSION = "geoanarchy.playermode";
    /** GeoUltra's Cosmetics.STAFF: its holders keep the LuckPerms prefix before their chosen tag. */
    private static final String STAFF_TAG = "geoultra.tag.staff";
    /** The copied prefix outweighs every group's, so it is the one shown. */
    private static final int PREFIX_WEIGHT = 1_000_000;

    private final GeoAnarchy plugin;
    private final File file;
    private final YamlConfiguration saved;

    public PlayerMode(GeoAnarchy plugin) {
        this.plugin = plugin;
        file = new File(plugin.getDataFolder(), "playermode.yml");
        saved = YamlConfiguration.loadConfiguration(file);
    }

    public boolean active(Player player) {
        return saved.isConfigurationSection(player.getUniqueId().toString());
    }

    /** Staff may use it, and so may whoever is in player mode (to leave it). */
    public boolean allowed(Player player) {
        return player.hasPermission(PERMISSION) || active(player);
    }

    /** /geoanarchy is left out of the command list of players who can use none of it. */
    @EventHandler
    public void onCommandList(PlayerCommandSendEvent event) {
        Player player = event.getPlayer();
        if (!player.hasPermission("geoanarchy.admin") && !allowed(player)) {
            event.getCommands().removeAll(List.of("geoanarchy", "geoanarchy:geoanarchy"));
        }
    }

    public void toggle(Player player) {
        if (!Bukkit.getPluginManager().isPluginEnabled("LuckPerms")) {
            plugin.messages().send(player, "playermode.unavailable");
            return;
        }
        try {
            if (active(player)) {
                Lp.off(this, player);
                plugin.messages().send(player, "playermode.disabled");
            } else {
                Lp.on(this, player);
                plugin.messages().send(player, "playermode.enabled");
                // a permission given to the player alone (not through a group) is not put aside
                if (player.hasPermission(PERMISSION)) {
                    plugin.messages().send(player, "playermode.still-staff");
                }
            }
        } catch (IOException | RuntimeException error) {
            plugin.getLogger().log(Level.WARNING, "Player mode: could not switch it for " + player.getName(), error);
            plugin.messages().send(player, "playermode.error");
        }
    }

    private void save() throws IOException {
        saved.save(file);
    }

    /** Everything that touches LuckPerms, in its own class so the plugin still loads without LuckPerms. */
    private static final class Lp {

        static void on(PlayerMode mode, Player player) throws IOException {
            LuckPerms luckPerms = LuckPermsProvider.get();
            User user = user(luckPerms, player);
            // the player's contexts only: their own query options also carry op, which would make every group grant all
            QueryOptions query = QueryOptions.contextual(user.getQueryOptions().context());
            List<InheritanceNode> staff = user.getNodes(NodeType.INHERITANCE).stream()
                    .filter(node -> node.getValue() && !node.hasExpired())
                    .filter(node -> {
                        Group group = luckPerms.getGroupManager().getGroup(node.getGroupName());
                        return group != null && group.getCachedData().getPermissionData(query).checkPermission(PERMISSION).asBoolean();
                    })
                    .toList();
            List<Node> added = new ArrayList<>();
            String prefix = user.getCachedData().getMetaData(query).getPrefix();
            if (prefix != null && !prefix.isEmpty()) {
                added.add(PrefixNode.builder(prefix, PREFIX_WEIGHT).build());
            }
            if (player.hasPermission(STAFF_TAG)) {
                added.add(Node.builder(STAFF_TAG).build());
            }
            added.removeIf(node -> user.data().contains(node, NodeEqualityPredicate.IGNORE_EXPIRY_TIME_AND_VALUE) != Tristate.UNDEFINED);

            // Written down first, so whatever happens next, turning it off knows what to give back.
            String id = player.getUniqueId().toString();
            ConfigurationSection entry = mode.saved.createSection(id);
            entry.set("name", player.getName());
            entry.set("op", player.isOp());
            entry.set("groups", staff.stream().map(Lp::write).toList());
            entry.set("added", added.stream().map(Node::getKey).toList());
            try {
                mode.save();
            } catch (IOException error) {
                mode.saved.set(id, null);
                throw error;
            }
            essentialsOff(mode, player); // while still staff: Essentials removes vanish's invisibility only for them
            staff.forEach(node -> user.data().remove(node));
            added.forEach(node -> user.data().add(node));
            save(mode, luckPerms, user);
            player.setOp(false);
            player.setGameMode(GameMode.SURVIVAL);
            player.setFlying(false);
            player.setAllowFlight(false);
        }

        static void off(PlayerMode mode, Player player) throws IOException {
            LuckPerms luckPerms = LuckPermsProvider.get();
            User user = user(luckPerms, player);
            String id = player.getUniqueId().toString();
            ConfigurationSection entry = mode.saved.getConfigurationSection(id);
            long now = Instant.now().getEpochSecond();
            for (Map<?, ?> group : entry.getMapList("groups")) {
                NodeBuilder<?, ?> node = Node.builder(String.valueOf(group.get("node")));
                long expiry = group.get("expiry") instanceof Number number ? number.longValue() : 0;
                if (expiry > 0 && expiry <= now) {
                    mode.plugin.getLogger().info("Player mode: " + group.get("node") + " of " + player.getName()
                            + " ran out meanwhile, so it was not given back.");
                    continue;
                }
                if (expiry > 0) {
                    node = node.expiry(expiry);
                }
                if (group.get("contexts") instanceof List<?> contexts) {
                    for (Object context : contexts) {
                        String[] pair = String.valueOf(context).split("=", 2);
                        node = node.withContext(pair[0], pair[1]);
                    }
                }
                user.data().add(node.build());
            }
            Set<String> added = Set.copyOf(entry.getStringList("added"));
            user.data().clear(node -> added.contains(node.getKey()) && !node.hasExpiry() && node.getContexts().isEmpty());
            save(mode, luckPerms, user);
            if (entry.getBoolean("op")) {
                player.setOp(true);
            }
            mode.saved.set(id, null);
            mode.save();
        }

        private static User user(LuckPerms luckPerms, Player player) {
            User user = luckPerms.getUserManager().getUser(player.getUniqueId());
            if (user == null) {
                throw new IllegalStateException("LuckPerms has not loaded the player");
            }
            return user;
        }

        /** A group as playermode.yml keeps it: the node, when it runs out (0 = never) and its contexts. */
        private static Map<String, Object> write(Node node) {
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("node", node.getKey());
            out.put("expiry", node.getExpiry() == null ? 0L : node.getExpiry().getEpochSecond());
            out.put("contexts", node.getContexts().toSet().stream().map(c -> c.getKey() + "=" + c.getValue()).toList());
            return out;
        }

        private static void save(PlayerMode mode, LuckPerms luckPerms, User user) {
            luckPerms.getUserManager().saveUser(user).exceptionally(error -> {
                mode.plugin.getLogger().log(Level.WARNING, "Player mode: LuckPerms could not save a player", error);
                return null;
            });
        }

        /** Essentials' vanish and god mode off, through its own User (looked up by name: Essentials is optional). */
        private static void essentialsOff(PlayerMode mode, Player player) {
            Plugin essentials = Bukkit.getPluginManager().getPlugin("Essentials");
            if (essentials == null) {
                return;
            }
            try {
                Object user = essentials.getClass().getMethod("getUser", UUID.class).invoke(essentials, player.getUniqueId());
                if (user == null) {
                    return;
                }
                if (Boolean.TRUE.equals(user.getClass().getMethod("isVanished").invoke(user))) {
                    user.getClass().getMethod("setVanished", boolean.class).invoke(user, false);
                }
                user.getClass().getMethod("setGodModeEnabled", boolean.class).invoke(user, false);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                mode.plugin.getLogger().log(Level.WARNING, "Player mode: could not turn off Essentials' vanish or god mode", error);
            }
        }
    }
}
