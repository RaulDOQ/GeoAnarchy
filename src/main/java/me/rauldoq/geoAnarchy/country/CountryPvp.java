package me.rauldoq.geoAnarchy.country;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * t135: /pais pvp. Members of the same country can hurt each other (where anyone can) unless their country switched it
 * off. country-pvp.yml lists the ids of the countries with it off; a deleted country's id is simply never asked about.
 */
final class CountryPvp {

    private final File file;
    private final Set<String> off = ConcurrentHashMap.newKeySet();

    CountryPvp(File file) {
        this.file = file;
        off.addAll(YamlConfiguration.loadConfiguration(file).getStringList("off"));
    }

    boolean on(String country) {
        return !off.contains(country);
    }

    /** Some country has it off (else a hit needs no look at anyone's countries). */
    boolean anyOff() {
        return !off.isEmpty();
    }

    /** Switches it and saves the file. @return false when it already was so (nothing saved) */
    boolean set(String country, boolean on) throws IOException {
        if (on ? !off.remove(country) : !off.add(country)) {
            return false;
        }
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("off", off.stream().sorted().toList());
        yaml.save(file);
        return true;
    }

    /** The founder always may; anyone else needs the role flag that edits the country's settings. */
    static boolean maySwitch(UUID player, UUID founder, boolean editsSettings) {
        return player.equals(founder) || editsSettings;
    }

    /** True when the victim is in one of the attacker's countries and that country has it off: the hit is stopped. */
    boolean stops(Collection<Country> attackers, UUID victim) {
        return attackers.stream().anyMatch(c -> !on(c.id()) && c.members().contains(victim));
    }
}
