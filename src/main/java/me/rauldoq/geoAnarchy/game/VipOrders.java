package me.rauldoq.geoAnarchy.game;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * The store deliveries /darvip has already made, by their ID (plugins/GeoAnarchy/vip-orders.yml). CentralCart can
 * send the same delivery again after a restart; with the same ID it gives nothing the second time. Two purchases
 * have two IDs, so they still add up.
 */
public final class VipOrders {

    private final Path file;

    public VipOrders(Path file) {
        this.file = file;
    }

    /** IDs are short words (letters, digits, "-" and "_"), so they are plain keys in the file. */
    public static boolean validId(String id) {
        return id != null && id.matches("[A-Za-z0-9_-]{1,64}");
    }

    /**
     * Notes the ID down, on disk, before anything is given: a crash right after can lose one delivery, never give
     * one twice. @return false when the ID was already there (that delivery was made)
     * @throws IOException when the file can't be read or written; then nothing may be given
     */
    public synchronized boolean claim(String id, String what) throws IOException {
        YamlConfiguration done = new YamlConfiguration();
        try {
            if (Files.exists(file)) done.loadFromString(Files.readString(file, StandardCharsets.UTF_8));
        } catch (InvalidConfigurationException broken) {
            throw new IOException("Could not read " + file, broken);
        }
        if (done.contains(id)) return false;
        done.set(id, what);
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temp, done.saveToString(), StandardCharsets.UTF_8);
        Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        return true;
    }
}
