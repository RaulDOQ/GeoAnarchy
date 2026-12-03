package me.rauldoq.geoAnarchy.onboarding;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What the GeoAnarchy interface pack holds for the continent selector: the continents (outlines, pin slots,
 * colours), the menu's pictures and the moving characters. ui.json is written by the same build that makes the
 * pack (GeoRoster's art/geoart.py), so the menu always matches the pack the players have.
 */
public final class StartUi {

    static final Key FONT = Key.key("geoanarchy", "menu");
    static final TextColor TEXT = TextColor.color(0xEEF0F3);
    /** The selector's own inks: its heading on the wooden sign, its two lines on the parchment. */
    static final TextColor SIGN = TextColor.color(0xF5E9DA);
    static final TextColor MUTED = TextColor.color(0x63412D);

    private final Map<String, String> glyphs = new HashMap<>();
    private final Map<String, Integer> advances = new HashMap<>();
    private final Map<Integer, String> spaces = new HashMap<>();
    private final Map<Integer, Integer> widths = new HashMap<>();
    private final List<Continent> continents = new ArrayList<>();
    private final List<Key> textFonts = new ArrayList<>();
    private final Map<String, JsonObject> tabs = new HashMap<>();
    private final int rows;
    private final int randomSlot;

    private StartUi(JsonObject data) {
        data.getAsJsonObject("menu").entrySet().forEach(e -> glyphs.put(e.getKey(), e.getValue().getAsString()));
        data.getAsJsonObject("menu_adv").entrySet().forEach(e -> advances.put(e.getKey(), e.getValue().getAsInt()));
        data.getAsJsonObject("menu_space").entrySet().forEach(e -> spaces.put(Integer.parseInt(e.getKey()), e.getValue().getAsString()));
        data.getAsJsonObject("widths").entrySet().forEach(e -> widths.put(e.getKey().codePointAt(0), e.getValue().getAsInt()));
        JsonObject start = data.getAsJsonObject("start");
        rows = start.get("rows").getAsInt();
        randomSlot = start.get("random_slot").getAsInt();
        start.getAsJsonArray("text_fonts").forEach(e -> textFonts.add(Key.key(e.getAsString())));
        start.getAsJsonObject("tabs").entrySet().forEach(e -> tabs.put(e.getKey(), e.getValue().getAsJsonObject()));
        for (var element : start.getAsJsonArray("continents")) {
            JsonObject c = element.getAsJsonObject();
            List<double[][]> polygons = new ArrayList<>();
            for (var poly : c.getAsJsonArray("polygons")) {
                JsonArray points = poly.getAsJsonArray();
                double[][] out = new double[points.size()][];
                for (int i = 0; i < points.size(); i++) {
                    JsonArray p = points.get(i).getAsJsonArray();
                    out[i] = new double[]{p.get(0).getAsDouble(), p.get(1).getAsDouble()};
                }
                polygons.add(out);
            }
            JsonArray lon = c.getAsJsonArray("lon");
            JsonArray lat = c.getAsJsonArray("lat");
            continents.add(new Continent(c.get("id").getAsString(), c.get("name").getAsString(), c.get("slot").getAsInt(),
                    TextColor.fromHexString("#" + c.get("colour").getAsString()),
                    lon.get(0).getAsDouble(), lon.get(1).getAsDouble(), lat.get(0).getAsDouble(), lat.get(1).getAsDouble(), polygons));
        }
    }

    public static StartUi load(InputStream in) throws IOException {
        try (var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return new StartUi(JsonParser.parseReader(reader).getAsJsonObject());
        }
    }

    public List<Continent> continents() {
        return continents;
    }

    public int rows() {
        return rows;
    }

    public int randomSlot() {
        return randomSlot;
    }

    int width(String plain) {
        int total = 0;
        for (int i = 0; i < plain.length(); ) {
            int cp = plain.codePointAt(i);
            total += widths.getOrDefault(cp, 6);
            i += Character.charCount(cp);
        }
        return total;
    }

    int width(Component text) {
        return width(PlainTextComponentSerializer.plainText().serialize(text));
    }

    private Component space(int n) {
        if (n == 0) {
            return Component.empty();
        }
        StringBuilder out = new StringBuilder();
        int sign = n < 0 ? -1 : 1;
        int left = Math.abs(n);
        for (int p = 8; p >= 0; p--) {
            int v = 1 << p;
            while (left >= v) {
                out.append(spaces.get(sign * v));
                left -= v;
            }
        }
        return Component.text(out.toString()).font(FONT);
    }

    /**
     * The frame of a list screen with this many rows (1 to 6) and its title, the same picture the GeoMenu's lists
     * use. Without that frame in the pack, just the title.
     */
    Component listTitle(int rows, Component title) {
        return listTitle(rows, title, List.of());
    }

    /** The same, with the GeoMenu's green "chosen" frame around each of these slots (things already done). */
    Component listTitle(int rows, Component title, java.util.Collection<Integer> chosen) {
        String frame = glyphs.get("list_" + rows);
        if (frame == null) {
            return title;
        }
        TextComponent.Builder out = Component.text();
        // the game starts a chest title 8 px in
        int pen = 0;
        out.append(space(-8));
        out.append(Component.text(frame, NamedTextColor.WHITE).font(FONT));
        pen += advances.get("list_" + rows);
        out.append(space(22 - pen));
        pen = 22;
        out.append(Component.text().color(TEXT).append(title).build());
        pen += width(title);
        for (int slot : chosen) {
            String glyph = glyphs.get("chosen_r" + slot / 9);
            if (glyph == null || slot < 0 || slot >= rows * 9) {
                continue;
            }
            // slots start 8 px in; the frame starts 1 px before its slot (as in the GeoMenu)
            int x = 8 + (slot % 9) * 18 - 1;
            out.append(space(x - pen));
            out.append(Component.text(glyph, NamedTextColor.WHITE).font(FONT));
            pen = x + advances.get("chosen_r" + slot / 9);
        }
        return out.build();
    }

    /**
     * The menu title that draws the whole selector: its page with the map (as big as the main menu's: it starts
     * 12 px left of the window), the heading on its sign, the explanation under the map and, like the main menu, the
     * tab under the game's own inventory word in the player's game language (other languages get none). The game
     * writes a chest title 8 px in, so the pen starts there.
     */
    Component title(Component heading, List<Component> lines, String language) {
        TextComponent.Builder out = Component.text();
        int[] pen = {8};
        java.util.function.IntConsumer to = x -> {
            out.append(space(x - pen[0]));
            pen[0] = x;
        };
        to.accept(-12);
        out.append(Component.text(glyphs.get("start_bg"), NamedTextColor.WHITE).font(FONT));
        pen[0] += advances.get("start_bg");
        to.accept(23);
        out.append(Component.text().color(SIGN).append(heading).build());
        pen[0] += width(heading);
        for (int i = 0; i < lines.size() && i < textFonts.size(); i++) {
            to.accept(8);
            out.append(Component.text().color(MUTED).font(textFonts.get(i)).append(lines.get(i)).build());
            pen[0] += width(lines.get(i));
        }
        JsonObject tab = tabs.get(language);
        if (tab != null) {
            String picture = tab.get("char").getAsString();
            to.accept(tab.get("x").getAsInt());
            out.append(Component.text(picture, NamedTextColor.WHITE).font(FONT));
        }
        return out.build();
    }
}
