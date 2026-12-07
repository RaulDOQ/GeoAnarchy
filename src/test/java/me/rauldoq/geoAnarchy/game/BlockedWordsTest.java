package me.rauldoq.geoAnarchy.game;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** t146: the blocked words (palavras-bloqueadas.txt) as the war cry and GeoUltra's /bio read them. */
class BlockedWordsTest {

    private static final BlockedWords SHIPPED = new BlockedWords(new File("src/main/resources/palavras-bloqueadas.txt"),
            Logger.getAnonymousLogger());

    @Test
    void textIsReadWithoutCaseAccentsTricksOrRepeats() {
        assertEquals("pora", BlockedWords.normalize("PÓRRA!!"));
        assertEquals("pora", BlockedWords.normalize("p o r r a"), "single letters join, then repeats count once");
        assertEquals("pora", BlockedWords.normalize("p.o.r.r.a"));
        assertEquals("pora", BlockedWords.normalize("p0rr4aaa"));
        assertEquals("cu", BlockedWords.normalize("c-u"));
        assertEquals("sas", BlockedWords.normalize("$@$"));
        assertEquals("pelo sol e pela soja", BlockedWords.normalize("  Pelo sol e pela soja! "), "a lone 'e' between words stays");
        assertEquals("", BlockedWords.normalize(" ?! "));
    }

    @Test
    void theShippedListBlocksSwearsAndSlursInTheirDisguises() {
        assertTrue(SHIPPED.size() >= 40 && SHIPPED.size() <= 80, "entries: " + SHIPPED.size());
        for (String bad : List.of("porra", "PORRA!", "p o r r a", "p0rr4", "porraaaa", "vai tomar no cu", "c u", "caralhooo",
                "filho da puta", "putaria", "fodase", "foda-se", "VTNC", "seu viado", "arrombado", "Retardado",
                "fuck you", "f u c k", "motherfucker", "Bitch")) {
            assertTrue(SHIPPED.blocks(bad), bad);
        }
    }

    @Test
    void ordinaryWordsPass() {
        for (String fine : List.of("custo", "computador", "Pernambuco", "cultura", "cuidado", "Curitiba", "Cuba", "disputa",
                "reputação", "putz", "viaduto", "porão", "porre", "porrada", "retardar", "pica-pau", "bosque", "Níger",
                "Pelo sol e pela soja!", "Avante, Ilha Azul!", "Pela pátria e a honra", "Ninguém passa, nem o Zé",
                "Biscoito", "vadio", "sapato", "maricá", "chinchila")) {
            assertFalse(SHIPPED.blocks(fine), fine);
        }
    }

    @Test
    void entriesExactOrByTheirStartAndTheFileReadAgainWhenItChanges(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("palavras-bloqueadas.txt");
        Files.writeString(file, "﻿# comentário\n\nbobo\nchat*\nduas palavras\n", StandardCharsets.UTF_8);
        BlockedWords list = new BlockedWords(file.toFile(), Logger.getAnonymousLogger());
        assertTrue(list.blocks("Seu BÔBO"));
        assertFalse(list.blocks("bobos"), "without * only the word itself");
        assertTrue(list.blocks("chatice"), "with * every word that starts so");
        assertEquals(2, list.size(), "the comment, the blank line and the two-word line are skipped");

        Files.writeString(file, "bobos\n", StandardCharsets.UTF_8);
        assertTrue(file.toFile().setLastModified(file.toFile().lastModified() + 5_000));
        assertTrue(list.blocks("bobos"));
        assertFalse(list.blocks("bobo"), "the new file replaced the old list");
        assertTrue(file.toFile().delete());
        assertFalse(list.blocks("bobos"), "no file, no list");
        assertEquals(0, BlockedWords.of(List.of()).size());
    }
}
