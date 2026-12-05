package me.rauldoq.geoAnarchy.country;

import me.rauldoq.geoAnarchy.chat.LegacyColors;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * t140: country names with a gradient or a rainbow. Lands can't keep a gradient, so it gets the name with each
 * gradient in its first colour, and GeoAnarchy keeps the gradient itself, for the chat tag and (through the player's
 * metadata) GeoRoster's tab list and sidebar. country-names.yml maps a country's id to its plain name and the gradient;
 * the gradient counts only while Lands' name is still that plain name, so a later /lands rename simply drops it.
 */
final class StyledNames {

    /**
     * A name as the website's colour tool writes it, e.g. {@code <gradient:dark_red:red><b>Terra</b></gradient><aqua>Nova}.
     *
     * @param plain the letters alone, as Lands will name the country
     * @param lands what Lands gets: each gradient in its first colour, the styles as typed
     * @param baked every letter in its own colour, in "&" codes
     */
    record Name(String plain, String lands, String baked) {
    }

    private static final Pattern STYLED = Pattern.compile("(?i)<(?:gradient|rainbow)[:>]");
    private static final Pattern GRADIENT = Pattern.compile("(?i)<gradient:([^:>]+)[^>]*>");
    private static final Pattern RAINBOW = Pattern.compile("(?i)<rainbow(?::[^>]*)?>");
    private static final Pattern CLOSE = Pattern.compile("(?i)</(?:gradient|rainbow)>");
    private static final Pattern CODES = Pattern.compile("(?i)&x(?:&[0-9a-f]){6}|&[0-9a-fk-or]");

    /** The name's three forms, or null when it has no gradient or rainbow: Lands keeps such a name as typed. */
    static Name parse(String typed) {
        if (typed == null || !STYLED.matcher(typed).find()) {
            return null;
        }
        String baked = LegacyColors.toLegacy(typed);
        String plain = CODES.matcher(baked).replaceAll("").strip();
        // every part of the website's tool starts with its own colour, so a closed gradient needs no closing colour
        String lands = GRADIENT.matcher(typed).replaceAll("<$1>");
        lands = CLOSE.matcher(RAINBOW.matcher(lands).replaceAll("<#ff0000>")).replaceAll("");
        return plain.isEmpty() ? null : new Name(plain, lands, baked);
    }

    private final File file;
    private final Logger log;
    private final YamlConfiguration yaml;

    StyledNames(File file, Logger log) {
        this.file = file;
        this.log = log;
        this.yaml = YamlConfiguration.loadConfiguration(file);
    }

    /** The gradient kept for this country while Lands still calls it {@code plain}; else null, and it is forgotten. */
    String get(String id, String plain) {
        String kept = yaml.getString(id + ".plain");
        if (kept == null) {
            return null;
        }
        if (kept.equals(plain)) {
            return yaml.getString(id + ".baked");
        }
        forget(id);
        return null;
    }

    void keep(String id, String plain, String baked) {
        yaml.set(id + ".plain", plain);
        yaml.set(id + ".baked", baked);
        save();
    }

    void forget(String id) {
        if (yaml.contains(id)) {
            yaml.set(id, null);
            save();
        }
    }

    private void save() {
        try {
            yaml.save(file);
        } catch (IOException error) {
            log.log(Level.WARNING, "Could not save " + file.getName() + ".", error);
        }
    }
}
