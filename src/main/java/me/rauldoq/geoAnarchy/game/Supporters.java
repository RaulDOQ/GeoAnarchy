package me.rauldoq.geoAnarchy.game;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * t143: everyone who bought something in the store (plugins/GeoAnarchy/supporters.yml, by UUID). Every CentralCart
 * delivery marks its buyer (StoreDelivery), and /geoanarchy apoiador marks past buyers by hand. A supporter's linked
 * Discord gets the supporter role: at once, or when they link later (Bot.markLinked). Unlinking leaves the role, as it
 * is for the purchase, not for the link.
 */
public final class Supporters {

    /**
     * @param name      the nick as the server knows it
     * @param added     false when they were a supporter already
     * @param linked    their Discord is linked
     * @param roleGiven the role was handed to Discord (false: bot off, no role set, or a problem with the role)
     */
    public record Marked(String name, boolean added, boolean linked, boolean roleGiven) {
    }

    private final Path file;
    private final Function<UUID, Optional<String>> discordOf;
    private final Predicate<String> giveRole;
    private final Logger log;

    /**
     * @param discordOf the linked Discord id of a player
     * @param giveRole  gives the supporter role to a Discord id; false when it could not be handed to Discord
     */
    public Supporters(Path file, Function<UUID, Optional<String>> discordOf, Predicate<String> giveRole, Logger log) {
        this.file = file;
        this.discordOf = discordOf;
        this.giveRole = giveRole;
        this.log = log;
    }

    /**
     * Marks a player by nick (a Bedrock nick with its prefix, as the server knows it). Only the server's own cache is
     * read, never Mojang, so it is a player who has joined before. @return null when nobody by that nick has joined
     * @throws IOException when supporters.yml can't be read or written; then nothing changed
     */
    public Marked mark(String nick) throws IOException {
        OfflinePlayer player = Bukkit.getOfflinePlayerIfCached(nick);
        return player == null || player.getName() == null ? null : mark(player.getUniqueId(), player.getName());
    }

    /**
     * Saves the player at once, then gives the role if their Discord is linked. The role is given again even to a
     * supporter already marked (adding it twice changes nothing), so a role missed while the bot was off comes back.
     */
    public Marked mark(UUID player, String name) throws IOException {
        boolean added = add(player, name);
        Optional<String> discord = discordOf.apply(player);
        return new Marked(name, added, discord.isPresent(), discord.isPresent() && giveRole.test(discord.get()));
    }

    /** False also when supporters.yml can't be read (with a warning). */
    public boolean has(UUID player) {
        try {
            return read().contains(player.toString());
        } catch (IOException error) {
            log.log(Level.WARNING, "Could not read " + file + ", so the supporter role was not checked.", error);
            return false;
        }
    }

    /** @return false when the player was there already (the file is left as it is) */
    synchronized boolean add(UUID player, String name) throws IOException {
        YamlConfiguration all = read();
        if (all.contains(player.toString())) return false;
        all.set(player.toString(), name + " " + LocalDate.now());
        all.options().setHeader(List.of("Apoiadores: quem comprou na loja (UUID: nick e dia). /geoanarchy apoiador <jogador> marca à mão."));
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temp, all.saveToString(), StandardCharsets.UTF_8);
        Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        return true;
    }

    private synchronized YamlConfiguration read() throws IOException {
        YamlConfiguration all = new YamlConfiguration();
        try {
            if (Files.exists(file)) all.loadFromString(Files.readString(file, StandardCharsets.UTF_8));
        } catch (InvalidConfigurationException broken) {
            throw new IOException("Could not read " + file, broken);
        }
        return all;
    }
}
