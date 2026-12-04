package me.rauldoq.geoAnarchy.country;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The shipped comandos.yml turns the Portuguese words into Lands' commands; anything else goes through as typed. */
class PaisCommandsTest {

    private static final PaisCommands.Table TABLE = PaisCommands.read(
            YamlConfiguration.loadConfiguration(new File("src/main/resources/comandos.yml")).getConfigurationSection("pais"));

    private static String lands(String typed) {
        return String.join(" ", TABLE.lands(typed.isEmpty() ? List.of() : Arrays.asList(typed.split(" "))));
    }

    @Test
    void theLongestPhraseWinsAndTheRestStays() {
        assertEquals("bank deposit 100", lands("banco depositar 100"));
        assertEquals("bank balance", lands("banco"));
        assertEquals("claim radius 3", lands("Anexar RAIO 3"));
        assertEquals("claim", lands("anexar"));
        assertEquals("relation ally remove Portugal", lands("aliado remover Portugal"));
        assertEquals("relation ally add Portugal", lands("aliado Portugal"));
        assertEquals("trust Maria", lands("convidar Maria"));
        assertEquals("war info captureflag", lands("guerra info captureflag"));
        assertEquals("view disable", lands("bordas desligar"));
        assertEquals("menu land level", lands("nivel"));
        assertEquals("info land Bravia", lands("info Bravia"));
        assertEquals("list", lands("ranking"));
    }

    @Test
    void englishAndUnknownWordsGoThroughAsTyped() {
        assertEquals("create Brasil", lands("create Brasil"));
        assertEquals("bank deposit 5", lands("bank deposit 5"));
        assertEquals("spawn", lands("spawn"));
        assertEquals("", lands(""));
    }
}
