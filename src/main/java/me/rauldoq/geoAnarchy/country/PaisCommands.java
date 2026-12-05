package me.rauldoq.geoAnarchy.country;

import me.rauldoq.geoAnarchy.GeoAnarchy;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;

/**
 * t127: Lands' commands in Portuguese. Lands can't rename its subcommands, so /pais (no longer one of Lands' aliases)
 * and the shortcuts below turn the Portuguese words into Lands' English ones and run /lands as the player:
 * "/pais banco depositar 100" and "/depositar 100" both run "/lands bank deposit 100". The longest phrase wins; words
 * that aren't in the table go to Lands as typed, so "/pais create" and every English command keep working.
 * The table is comandos.yml in the plugin's folder, read again whenever the file changes; the help pages
 * (/pais ajuda, /comandos) are in messages.yml.
 */
public final class PaisCommands implements TabExecutor {

    /** Each shortcut is /pais with these words in front. */
    private static final Map<String, String> SHORTCUTS = Map.ofEntries(
            Map.entry("pais", ""), Map.entry("paises", "lista"), Map.entry("banco", "banco"),
            Map.entry("depositar", "banco depositar"), Map.entry("sacar", "banco sacar"),
            Map.entry("anexar", "anexar"), Map.entry("desanexar", "desanexar"), Map.entry("convidar", "convidar"),
            Map.entry("expulsar", "expulsar"), Map.entry("bordas", "bordas"), Map.entry("impostos", "impostos"));
    /** t135: /pais pvp's words. */
    private static final List<String> PVP = List.of("desligar", "ligar");

    /** Portuguese phrase ("banco depositar") to Lands' words ("bank deposit"), and how many words the longest has. */
    record Table(Map<String, String> words, int longest) {
        static final Table EMPTY = new Table(Map.of(), 0);

        /** How many of the typed words the longest phrase at the start takes; 0 when none is in the table. */
        int matched(List<String> typed) {
            for (int n = Math.min(longest, typed.size()); n > 0; n--) {
                if (words.containsKey(String.join(" ", typed.subList(0, n)).toLowerCase(Locale.ROOT))) {
                    return n;
                }
            }
            return 0;
        }

        /** Lands' words for what was typed: that phrase becomes its English, the rest stays as typed. */
        List<String> lands(List<String> typed) {
            int n = matched(typed);
            if (n == 0) {
                return typed;
            }
            List<String> out = new ArrayList<>(Arrays.asList(words.get(String.join(" ", typed.subList(0, n))
                    .toLowerCase(Locale.ROOT)).split(" ")));
            out.addAll(typed.subList(n, typed.size()));
            return out;
        }
    }

    private final GeoAnarchy plugin;
    private final File file;
    private long loadedStamp = -1;
    private Table table = Table.EMPTY;

    private PaisCommands(GeoAnarchy plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "comandos.yml");
        if (!file.exists()) {
            plugin.saveResource("comandos.yml", false);
        }
    }

    /** Takes over /pais, the shortcuts and /comandos (all in plugin.yml). */
    public static void register(GeoAnarchy plugin) {
        PaisCommands commands = new PaisCommands(plugin);
        Set<String> names = new HashSet<>(SHORTCUTS.keySet());
        names.add("comandos");
        for (String name : names) {
            PluginCommand command = plugin.getCommand(name);
            if (command != null) {
                command.setExecutor(commands);
                command.setTabCompleter(commands);
            }
        }
    }

    /** The table, read again when comandos.yml changed (so the owner's edits count at once). */
    Table table() {
        long stamp = file.lastModified();
        if (stamp != loadedStamp) {
            loadedStamp = stamp;
            table = read(YamlConfiguration.loadConfiguration(file).getConfigurationSection("pais"));
            if (table.words().isEmpty()) {
                plugin.getLogger().warning("comandos.yml has no words under 'pais:': /pais passes everything to Lands as typed.");
            }
        }
        return table;
    }

    static Table read(ConfigurationSection section) {
        if (section == null) {
            return Table.EMPTY;
        }
        Map<String, String> words = new HashMap<>();
        int longest = 0;
        for (String key : section.getKeys(false)) {
            String phrase = String.join(" ", key.trim().toLowerCase(Locale.ROOT).split("\\s+"));
            String english = String.join(" ", String.valueOf(section.getString(key, "")).trim().split("\\s+"));
            if (!phrase.isEmpty() && !english.isEmpty()) {
                words.put(phrase, english);
                longest = Math.max(longest, phrase.split(" ").length);
            }
        }
        return new Table(Map.copyOf(words), longest);
    }

    /** What the player typed as /pais words: the shortcut's words, then theirs. */
    private static List<String> typed(String command, String[] args) {
        List<String> out = new ArrayList<>();
        String front = SHORTCUTS.getOrDefault(command, "");
        if (!front.isEmpty()) {
            out.addAll(Arrays.asList(front.split(" ")));
        }
        out.addAll(Arrays.asList(args));
        return out;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String name = command.getName().toLowerCase(Locale.ROOT);
        if (name.equals("comandos")) {
            plugin.messages().send(sender, "comandos");
            return true;
        }
        List<String> typed = typed(name, args);
        if (!typed.isEmpty() && typed.get(0).equalsIgnoreCase("ajuda")) {
            int page = 1;
            try {
                page = typed.size() > 1 ? Integer.parseInt(typed.get(1)) : 1;
            } catch (NumberFormatException ignored) {
                // not a page number: the first page
            }
            plugin.messages().send(sender, plugin.messages().has("game.pais-help-" + page) ? "pais-help-" + page : "pais-help-1");
            return true;
        }
        // t135: PvP between the members of the player's country (ours, not Lands')
        if (name.equals("pais") && sender instanceof Player player && !typed.isEmpty()
                && typed.get(0).equalsIgnoreCase("pvp") && plugin.countries().available()) {
            plugin.countries().countryPvp(player, typed.size() > 1 ? typed.get(1) : "");
            return true;
        }
        List<String> lands = table().lands(typed);
        // the bank of a country they don't have: their own money and how to get a country, instead of Lands' error
        if (sender instanceof Player player && !lands.isEmpty() && lands.get(0).equalsIgnoreCase("bank")
                && plugin.countries().available() && plugin.countries().of(player.getUniqueId()).isEmpty()) {
            plugin.messages().send(player, "bank-no-country",
                    "balance", plugin.economy().geos(plugin.economy().geoBalance(player.getUniqueId())));
            return true;
        }
        // t140: a new name with a gradient or a rainbow: Lands gets it in solid colours, GeoAnarchy keeps the gradient
        if (sender instanceof Player player && lands.size() > 1 && plugin.countries().available()
                && (lands.get(0).equalsIgnoreCase("create") || lands.get(0).equalsIgnoreCase("rename"))) {
            StyledNames.Name styled = StyledNames.parse(String.join(" ", lands.subList(1, lands.size())));
            if (styled != null || lands.get(0).equalsIgnoreCase("rename")) {
                String run = "lands " + (styled == null ? String.join(" ", lands) : lands.get(0) + " " + styled.lands());
                plugin.countries().named(player, styled == null ? null : styled.plain(),
                        styled == null ? null : styled.baked(), () -> Bukkit.dispatchCommand(sender, run));
                return true;
            }
        }
        Bukkit.dispatchCommand(sender, lands.isEmpty() ? "lands" : "lands " + String.join(" ", lands));
        return true;
    }

    /**
     * The table's next word for what is being typed, then Lands' own suggestions for what follows (player and country
     * names). After a Portuguese phrase, Lands' English words that the table translates are left out.
     */
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String name = command.getName().toLowerCase(Locale.ROOT);
        if (name.equals("comandos") || args.length == 0) {
            return List.of();
        }
        Table words = table();
        List<String> typed = typed(name, args);
        int at = typed.size() - 1;
        List<String> before = typed.subList(0, at);
        String current = typed.get(at).toLowerCase(Locale.ROOT);
        if (at > 0 && typed.get(0).equalsIgnoreCase("ajuda")) {   // /pais ajuda <página>
            List<String> pages = new ArrayList<>();
            for (int page = 1; at == 1 && plugin.messages().has("game.pais-help-" + page); page++) {
                pages.add(String.valueOf(page));
            }
            return pages.stream().filter(page -> page.startsWith(current)).toList();
        }
        if (name.equals("pais") && at > 0 && typed.get(0).equalsIgnoreCase("pvp")) {   // /pais pvp <ligar|desligar>
            return at > 1 ? List.of() : PVP.stream().filter(word -> word.startsWith(current)).toList();
        }
        Set<String> out = new LinkedHashSet<>();
        for (String own : List.of("ajuda", "pvp")) {
            if (name.equals("pais") && at == 0 && own.startsWith(current)) {
                out.add(own);
            }
        }
        List<String> next = new ArrayList<>();
        for (String phrase : words.words().keySet()) {
            String[] w = phrase.split(" ");
            if (w.length > at && w[at].startsWith(current)
                    && String.join(" ", Arrays.asList(w).subList(0, at)).equalsIgnoreCase(String.join(" ", before))) {
                next.add(w[at]);
            }
        }
        next.stream().sorted().forEach(out::add);
        if (at > 0) {
            Set<String> english = new HashSet<>();
            if (words.matched(before) > 0) {
                words.words().values().forEach(v -> english.addAll(Arrays.asList(v.split(" "))));
            }
            List<String> ask = new ArrayList<>(words.lands(before));
            ask.add(typed.get(at));
            for (String suggestion : landsSuggestions(sender, ask)) {
                if (!english.contains(suggestion.toLowerCase(Locale.ROOT))) {
                    out.add(suggestion);
                }
            }
        }
        return new ArrayList<>(out);
    }

    private List<String> landsSuggestions(CommandSender sender, List<String> args) {
        Command lands = Bukkit.getCommandMap().getCommand("lands");
        if (lands == null) {
            return List.of();
        }
        try {
            List<String> theirs = lands.tabComplete(sender, "lands", args.toArray(String[]::new));
            return theirs == null ? List.of() : theirs;
        } catch (RuntimeException error) {
            plugin.getLogger().log(Level.FINE, "Lands' tab completion failed.", error);
            return List.of();
        }
    }
}
