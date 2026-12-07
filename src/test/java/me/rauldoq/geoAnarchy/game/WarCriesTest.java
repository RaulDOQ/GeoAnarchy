package me.rauldoq.geoAnarchy.game;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** t146 p34, the war cry: what may be one, VentureChat's filter lines, and keeping them across restarts. */
class WarCriesTest {

    /** The live server's VentureChat filter list (only the IP hider) and a word someone could add. */
    private static final List<String> FILTERS = List.of("((\\d+\\.){3}\\d+),[IP oculto]", "(b+o+b+o+),***");

    @TempDir
    Path folder;

    @Test
    void lettersDigitsSpacesAndAFewMarksUpToForty() {
        assertNull(WarCries.problem("Pelo sol e pela soja!", FILTERS));
        assertNull(WarCries.problem("Ninguém passa, nem o Zé d'Água - 1922?", FILTERS), "accents, digits, ' and -");
        assertNull(WarCries.problem("a".repeat(40), FILTERS));
        assertEquals("war-cry-too-long", WarCries.problem("a".repeat(41), FILTERS));
        for (String bad : List.of("<red>Fogo", "**Fogo**", "@everyone", "geoanarchy.net/loja", "&cFogo", "§cFogo", "Fogo 🔥")) {
            assertEquals("war-cry-letters", WarCries.problem(bad, FILTERS), bad);
        }
    }

    @Test
    void theChatFilterAsVentureChatReadsIt() {
        assertEquals("war-cry-filtered", WarCries.problem("Vem pro 192.168.0.1", FILTERS), "an IP, VentureChat's own line");
        assertEquals("war-cry-filtered", WarCries.problem("Fora BOBOOO", FILTERS), "ignoring case, anywhere");
        assertFalse(WarCries.filtered("Pelo sol", FILTERS));
        assertFalse(WarCries.filtered("Pelo sol", List.of("(unclosed,x", "", ",")), "broken or empty lines are skipped");
        assertFalse(WarCries.filtered("Pelo sol", List.of()), "no VentureChat: nothing filtered");
    }

    @Test
    void spacesAreTidied() {
        assertEquals("Pelo sol e pela soja!", WarCries.tidy("  Pelo   sol e  pela soja!  "));
    }

    @Test
    void keptAcrossRestartsAndCleared() throws Exception {
        File file = new File(folder.toFile(), "war-cries.yml");
        UUID ana = UUID.randomUUID();
        UUID bia = UUID.randomUUID();
        WarCries cries = new WarCries(file, () -> null, Logger.getAnonymousLogger(), BlockedWords.of(List.of()));
        cries.set(ana, "Pelo sol e pela soja!");
        cries.set(bia, "Avante");
        WarCries again = new WarCries(file, () -> null, Logger.getAnonymousLogger(), BlockedWords.of(List.of()));
        assertEquals("Pelo sol e pela soja!", again.get(ana));
        again.set(bia, null);
        WarCries third = new WarCries(file, () -> null, Logger.getAnonymousLogger(), BlockedWords.of(List.of()));
        assertNull(third.get(bia), "cleared for good");
        assertEquals("Pelo sol e pela soja!", third.get(ana));
        assertTrue(file.exists());
        assertNull(third.of(null), "nobody declared (the console): no cry");
    }
}
