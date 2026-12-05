package me.rauldoq.geoAnarchy.country;

import me.angeschossen.lands.api.LandsIntegration;
import me.angeschossen.lands.api.flags.type.RoleFlag;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Level;

/**
 * t138, a workaround for a Lands 9.3.0 bug: the actions wars.yml gives enemies in a war
 * ({@code in-land.actions.role-flags_list}: BLOCK_BREAK, INTERACT_CONTAINER...) never reach the war check. While
 * loading wars.yml, Lands checks that list and rewrites it in place into menu text ("  <dark_gray>- ..."), then builds
 * the war action set from the rewritten list, so no name matches and the set stays empty: in a war, enemies could only
 * break the blocks of block-break_list and open no chest.
 * <p>
 * Every minute (the first time a second after the start, when Lands has loaded wars.yml and the running wars, and again
 * after a /lands reload), if that set is empty, the flags wars.yml lists are put into it. Lands then makes all its own
 * war checks (only a running war, only the two sides, capture flags, allies) and no other plugin's refusal is
 * undone. A Lands that fills the set itself (bug fixed) is left alone. If Lands changes inside, one warning and
 * nothing else.
 */
final class LandsWarActions {

    /** How the action set's record shows itself in Lands 9.3.0: "&lt;name&gt;[flags=[...], blockBreak=[...], ...". */
    private static final String PARTS = "[flags=";

    private final Plugin plugin;
    private final LandsIntegration lands;
    private final File warsFile;
    private boolean warned;

    LandsWarActions(Plugin plugin, LandsIntegration lands, File landsFolder) {
        this.plugin = plugin;
        this.lands = lands;
        this.warsFile = new File(landsFolder, "Modules/Wars/wars.yml");
    }

    /** The flag names wars.yml gives enemies in a war, upper case, without repeats or blanks. */
    static List<String> configured(ConfigurationSection wars) {
        List<String> names = wars.getStringList("in-land.actions.role-flags_list");
        if (names.isEmpty()) {
            names = wars.getStringList("in-land.actions.role-flags");
        }
        List<String> out = new ArrayList<>();
        for (String name : names) {
            String flag = name == null ? "" : name.trim().toUpperCase(Locale.ROOT);
            if (!flag.isEmpty() && !out.contains(flag)) {
                out.add(flag);
            }
        }
        return out;
    }

    /** What to put in Lands' set: nothing when it already holds something (Lands filled it, or we did). */
    static List<String> toAdd(Collection<?> current, List<String> configured) {
        return current.isEmpty() ? configured : List.of();
    }

    void check() {
        try {
            Set<Object> flags = landsFlags();
            if (flags == null) {
                warnOnce("Lands war actions: Lands' action set was not found (another Lands version?); nothing changed.", null);
                return;
            }
            List<String> wanted = toAdd(flags, configured(YamlConfiguration.loadConfiguration(warsFile)));
            List<String> added = new ArrayList<>();
            List<Object> found = new ArrayList<>();
            for (String name : wanted) {
                RoleFlag flag = lands.getFlagRegistry().getRole(name);
                if (flag != null) {
                    found.add(flag);
                    added.add(name);
                }
            }
            if (!found.isEmpty()) {
                flags.addAll(found);
                plugin.getLogger().info("Lands war actions refilled: " + String.join(", ", added));
            }
        } catch (Throwable error) {
            warnOnce("Lands war actions could not be refilled; nothing changed.", error);
        }
    }

    /**
     * Lands' live set of the role flags enemies have in a war, or null if it isn't where Lands 9.3.0 keeps it: a static
     * field of the wars config holding a record "[flags=..., blockBreak=..., blockPlace=...]" (its toString keeps the
     * names; the obfuscation strips the rest), whose first field is the flags set.
     */
    @SuppressWarnings("unchecked")
    private Set<Object> landsFlags() throws ReflectiveOperationException {
        Object config = lands.getConfiguration().getWarsModuleConfig();
        for (Field field : config.getClass().getDeclaredFields()) {
            Class<?> type = field.getType();
            if (!Modifier.isStatic(field.getModifiers()) || type.getSuperclass() != Record.class) {
                continue;
            }
            field.setAccessible(true);
            Object actions = field.get(null);
            List<Field> sets = Arrays.stream(type.getDeclaredFields())
                    .filter(part -> !Modifier.isStatic(part.getModifiers())).toList();
            if (actions == null || !String.valueOf(actions).startsWith(type.getSimpleName() + PARTS)
                    || sets.size() != 3 || sets.stream().anyMatch(part -> part.getType() != Set.class)) {
                continue;
            }
            sets.get(0).setAccessible(true);
            Set<Object> flags = (Set<Object>) sets.get(0).get(actions);
            return flags.stream().allMatch(flag -> flag instanceof RoleFlag) ? flags : null;
        }
        return null;
    }

    private void warnOnce(String text, Throwable error) {
        if (!warned) {
            warned = true;
            plugin.getLogger().log(Level.WARNING, text, error);
        }
    }
}
