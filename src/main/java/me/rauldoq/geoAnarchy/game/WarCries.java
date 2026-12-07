package me.rauldoq.geoAnarchy.game;

import me.rauldoq.geoAnarchy.config.Messages;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.StringTokenizer;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * t146 p34: /gritodeguerra (or /grito) &lt;texto&gt;. A Geo Ultra+ player's battle cry, up to 40 letters; when they
 * declare a war, its announcement in chat and in Discord's war channel ends with it. Only letters, digits, spaces and
 * ! ? . , ' - (no links, codes or Discord marks), checked through VentureChat's chat filter (its config.yml
 * "filters") and the server's blocked words (palavras-bloqueadas.txt, {@link BlockedWords}). Staff clear one with /grito limpar &lt;jogador&gt;. war-cries.yml keeps them
 * by player id; a cry stays when the plan ends and counts again when it comes back.
 */
public final class WarCries implements TabExecutor {

    static final int MAX = 40;
    static final String PLAN = "geoultra.rank.ultraplus";
    static final String STAFF = "geoanarchy.grito.limpar";
    private static final Pattern ALLOWED = Pattern.compile("[\\p{L}\\p{N} !?.,'-]+");

    private final File file;
    private final Supplier<Messages> messages;
    private final Logger logger;
    private final BlockedWords blocked;
    private final Map<UUID, String> cries = new ConcurrentHashMap<>();

    public WarCries(File file, Supplier<Messages> messages, Logger logger, BlockedWords blocked) {
        this.file = file;
        this.messages = messages;
        this.logger = logger;
        this.blocked = blocked;
        ConfigurationSection saved = YamlConfiguration.loadConfiguration(file).getConfigurationSection("cries");
        if (saved != null) {
            for (String id : saved.getKeys(false)) {
                try {
                    cries.put(UUID.fromString(id), saved.getString(id, ""));
                } catch (IllegalArgumentException notAnId) {
                    logger.warning("war-cries.yml: " + id + " is not a player id; left out.");
                }
            }
        }
    }

    /** The cry that ends this player's war declarations: only while they have Geo Ultra+. Null for none. */
    public String of(Player player) {
        return player != null && player.hasPermission(PLAN) ? cries.get(player.getUniqueId()) : null;
    }

    String get(UUID player) {
        return cries.get(player);
    }

    void set(UUID player, String cry) throws IOException {
        if (cry == null ? cries.remove(player) != null : !cry.equals(cries.put(player, cry))) {
            YamlConfiguration yaml = new YamlConfiguration();
            cries.forEach((id, text) -> yaml.set("cries." + id, text));
            yaml.save(file);
        }
    }

    /** Spaces trimmed and squeezed, the way a cry is kept. */
    static String tidy(String typed) {
        return typed.trim().replaceAll("\\s+", " ");
    }

    /** The messages.yml key that says why this can't be a cry, or null when it can. */
    static String problem(String cry, List<String> filters) {
        if (cry.codePointCount(0, cry.length()) > MAX) {
            return "war-cry-too-long";
        }
        if (!ALLOWED.matcher(cry).matches()) {
            return "war-cry-letters";
        }
        return filtered(cry, filters) ? "war-cry-filtered" : null;
    }

    /**
     * VentureChat's own rule for its filter lines, "pattern,replacement": the part before the first comma is a regular
     * expression matched anywhere, ignoring case. A line VentureChat would change counts as found; a broken one is skipped.
     */
    static boolean filtered(String text, List<String> filters) {
        for (String line : filters) {
            StringTokenizer parts = new StringTokenizer(line, ",");
            if (!parts.hasMoreTokens()) {
                continue;
            }
            try {
                if (Pattern.compile("(?i)" + parts.nextToken()).matcher(text).find()) {
                    return true;
                }
            } catch (PatternSyntaxException broken) {
                // VentureChat itself would fail on it too
            }
        }
        return false;
    }

    /** VentureChat's filter lines as it has them loaded (its /venturechat reload included); none without VentureChat. */
    private static List<String> ventureChatFilters() {
        Plugin chat = Bukkit.getPluginManager().getPlugin("VentureChat");
        return chat == null ? List.of() : chat.getConfig().getStringList("filters");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        Messages texts = messages.get();
        boolean clear = args.length > 0 && args[0].equalsIgnoreCase("limpar");
        if (clear && args.length == 2 && sender.hasPermission(STAFF)) {
            OfflinePlayer target = Bukkit.getOfflinePlayerIfCached(args[1]);
            if (target == null || get(target.getUniqueId()) == null) {
                texts.send(sender, "war-cry-none-other", "player", args[1]);
                return true;
            }
            save(sender, target.getUniqueId(), null);
            texts.send(sender, "war-cry-cleared-other", "player", target.getName());
            logger.info(sender.getName() + " cleared the war cry of " + target.getName() + ".");
            return true;
        }
        if (!(sender instanceof Player player)) {
            texts.send(sender, "players-only");
            return true;
        }
        if (clear && args.length == 1) {
            if (get(player.getUniqueId()) == null) {
                texts.send(player, "war-cry-none");
            } else if (save(player, player.getUniqueId(), null)) {
                texts.send(player, "war-cry-cleared");
            }
            return true;
        }
        if (!player.hasPermission(PLAN)) {
            texts.send(player, "war-cry-not-vip");
            return true;
        }
        String max = String.valueOf(MAX);
        if (args.length == 0) {
            String cry = get(player.getUniqueId());
            texts.send(player, cry == null ? "war-cry-none" : "war-cry-current", "cry", cry);
            texts.send(player, "war-cry-help", "max", max);
            return true;
        }
        String cry = tidy(String.join(" ", args));
        String problem = problem(cry, ventureChatFilters());
        if (problem == null && blocked.blocks(cry)) {
            problem = "war-cry-filtered";
        }
        if (problem != null) {
            texts.send(player, problem, "max", max);
            return true;
        }
        if (save(player, player.getUniqueId(), cry)) {
            texts.send(player, "war-cry-set", "cry", cry);
            logger.info(player.getName() + " set the war cry \"" + cry + "\".");
        }
        return true;
    }

    private boolean save(CommandSender sender, UUID player, String cry) {
        try {
            set(player, cry);
            return true;
        } catch (IOException error) {
            logger.log(Level.WARNING, "Could not save war-cries.yml.", error);
            messages.get().send(sender, "war-cry-not-saved");
            return false;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1 && "limpar".startsWith(args[0].toLowerCase(java.util.Locale.ROOT))) {
            return List.of("limpar");
        }
        // a staff member's /grito limpar <jogador>: the names of the players online
        return args.length == 2 && args[0].equalsIgnoreCase("limpar") && sender.hasPermission(STAFF) ? null : List.of();
    }
}
