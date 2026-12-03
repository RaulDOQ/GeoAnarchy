package me.rauldoq.geoAnarchy.onboarding;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The ui.json in the jar (written by GeoRoster's art build) has what the continent selector's title draws. */
class StartUiTest {

    @Test
    void theSelectorsTitleHasItsPageItsTextsAndATabForPortugueseAndEnglish() throws IOException {
        StartUi ui;
        try (var in = getClass().getResourceAsStream("/ui.json")) {
            ui = StartUi.load(in);
        }
        Component heading = Component.text("Onde você quer começar?");
        List<Component> lines = List.of(Component.text("Escolha um continente."), Component.text("Longe dos países, em paz."));
        String portuguese = plain(ui.title(heading, lines, "pt"));
        String english = plain(ui.title(heading, lines, "en"));
        String other = plain(ui.title(heading, lines, "de"));
        assertTrue(other.contains("Onde você quer começar?") && other.contains("Longe dos países, em paz."));
        assertTrue(portuguese.startsWith(other) && english.startsWith(other));   // the same page, then the tab
        assertNotEquals(portuguese, english);                                    // "Inventário" and "Inventory": two widths
        assertNotEquals(portuguese, other);
        assertEquals(6, ui.continents().size());
        assertEquals(53, ui.randomSlot());
    }

    private static String plain(Component title) {
        return PlainTextComponentSerializer.plainText().serialize(title);
    }
}
