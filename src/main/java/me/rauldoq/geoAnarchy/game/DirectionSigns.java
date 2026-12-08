package me.rauldoq.geoAnarchy.game;

import me.rauldoq.geoAnarchy.config.Messages;
import me.rauldoq.geoAnarchy.country.Countries;
import me.rauldoq.geoAnarchy.country.Country;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.sign.Side;
import org.bukkit.block.sign.SignSide;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/**
 * t179: road signs. "[Lisboa]" on a sign's first line (front side) gets the way there on line 2 ("↗ nordeste") and
 * the straight-line distance from the sign on line 3 ("1.240 blocos"). Known places: the 62 capitals of lugares.txt
 * and every player country (its spawn, through the country hook); a country wins over a capital of the same name.
 * Names compare without case, accents, spaces or colours. Right-clicking such a sign works it out again (a country's
 * spawn can move). Nothing is stored and nothing runs on a timer.
 */
public final class DirectionSigns implements Listener {

    private static final String[] WORDS = {"norte", "nordeste", "leste", "sudeste", "sul", "sudoeste", "oeste", "noroeste"};
    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    private final Supplier<Messages> messages;
    private final Supplier<Countries> countries;
    private final Map<String, int[]> places;

    public DirectionSigns(Supplier<Messages> messages, Supplier<Countries> countries, InputStream lugares) throws IOException {
        this.messages = messages;
        this.countries = countries;
        this.places = read(lugares);
    }

    /** lugares.txt: one "name;x;z" a line, "#" lines are notes. */
    static Map<String, int[]> read(InputStream in) throws IOException {
        Map<String, int[]> out = new HashMap<>();
        try (BufferedReader lines = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            for (String line; (line = lines.readLine()) != null; ) {
                String[] part = line.split(";");
                if (part.length == 3 && !line.startsWith("#")) {
                    out.put(key(part[0]), new int[]{Integer.parseInt(part[1].strip()), Integer.parseInt(part[2].strip())});
                }
            }
        }
        return out;
    }

    /** A name as compared: colours, accents, case, spaces and signs taken out ("São  Paulo" -> "saopaulo"). */
    static String key(String name) {
        String plain = name.replaceAll("<[^>]*>", "").replaceAll("[&§][0-9a-fk-orx]", "");
        return Normalizer.normalize(plain, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    /** The name inside "[...]" filling the whole line, or null. */
    static String bracketed(String line) {
        String text = line == null ? "" : line.strip();
        return text.length() > 2 && text.startsWith("[") && text.endsWith("]") ? text.substring(1, text.length() - 1) : null;
    }

    /** Lines 2 and 3 for a place dx, dz blocks away (north is -z): "↗ nordeste", "1.240 blocos". */
    static String[] lines(double dx, double dz) {
        int eighth = Math.floorMod(Math.round(Math.toDegrees(Math.atan2(dx, -dz)) / 45), 8);
        long tens = Math.max(1, Math.round(Math.hypot(dx, dz) / 10));
        return new String[]{ARROWS[eighth] + " " + WORDS[eighth],
                String.format(Locale.forLanguageTag("pt-BR"), "%,d blocos", tens * 10)};
    }

    /** Where a name points in this world: a player country first (its spawn), then a capital; null if unknown. */
    int[] find(String name, World world) {
        String wanted = key(name);
        if (wanted.isEmpty()) {
            return null;
        }
        Countries hook = countries.get();
        for (Country country : hook.all()) {
            if (key(country.name()).equals(wanted)) {
                int[] home = hook.home(country.id(), world).orElse(null);
                if (home != null) {
                    return home;
                }
            }
        }
        return places.get(wanted);
    }

    /** Lines 2 and 3 for a sign at this block whose first line is "[name]", or null if the name is unknown. */
    private String[] linesFor(String name, Block sign) {
        int[] at = find(name, sign.getWorld());
        return at == null ? null : lines(at[0] + 0.5 - (sign.getX() + 0.5), at[1] + 0.5 - (sign.getZ() + 0.5));
    }

    private static String plain(Component line) {
        return line == null ? null : PlainTextComponentSerializer.plainText().serialize(line);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onWrite(SignChangeEvent event) {
        String name = event.getSide() == Side.FRONT ? bracketed(plain(event.line(0))) : null;
        if (name == null) {
            return;
        }
        String[] lines = linesFor(name, event.getBlock());
        if (lines == null) {
            messages.get().send(event.getPlayer(), "placa-desconhecida", "lugar", name);
            return;
        }
        event.line(1, Component.text(lines[0]));
        event.line(2, Component.text(lines[1]));
    }

    /** A right click on a direction sign works it out again instead of opening the sign's editor. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onClick(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND || block == null
                || !Tag.ALL_SIGNS.isTagged(block.getType()) || !(block.getState() instanceof Sign sign)) {
            return;
        }
        SignSide front = sign.getSide(Side.FRONT);
        String name = bracketed(plain(front.line(0)));
        String[] lines = name == null ? null : linesFor(name, block);
        if (lines == null) {
            return;
        }
        event.setCancelled(true);
        front.line(1, Component.text(lines[0]));
        front.line(2, Component.text(lines[1]));
        sign.update();
    }
}
