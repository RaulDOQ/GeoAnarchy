package me.rauldoq.geoAnarchy.bot;

import net.dv8tion.jda.api.interactions.commands.Command;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * t182: the suggestions of /preco and /pais. Expected, written before the code ran:
 * <ul>
 *   <li>fold("Lingote_de_Ferro ") = fold("lingote de ferro") = "lingote de ferro"; accents go: "Japão" = "japao".</li>
 *   <li>"tri" finds Trigo (wheat) and Sementes de Trigo (wheat_seeds), Trigo first (it starts with "tri").</li>
 *   <li>"iron_ingot" finds Lingote de Ferro by its English name; "" offers everything, alphabetically, at most 25.</li>
 * </ul>
 */
class InfoCommandsTest {

    private final Map<String, String> items = new LinkedHashMap<>(Map.of(
            "wheat_seeds", "Sementes de Trigo (wheat_seeds)", "iron_ingot", "Lingote de Ferro (iron_ingot)",
            "wheat", "Trigo (wheat)"));

    private static List<String> values(List<Command.Choice> choices) {
        return choices.stream().map(Command.Choice::getAsString).toList();
    }

    @Test
    void namesReadAlike() {
        assertEquals("lingote de ferro", InfoCommands.fold("Lingote_de_Ferro "));
        assertEquals(InfoCommands.fold("lingote de ferro"), InfoCommands.fold("Lingote_de_Ferro"));
        assertEquals("japao", InfoCommands.fold("Japão"));
    }

    @Test
    void suggestions() {
        assertEquals(List.of("wheat", "wheat_seeds"), values(InfoCommands.choices(items, "tri")));
        assertEquals("Trigo (wheat)", InfoCommands.choices(items, "TRI").get(0).getName());
        assertEquals(List.of("iron_ingot"), values(InfoCommands.choices(items, "iron_ingot")));
        assertEquals(List.of("iron_ingot", "wheat_seeds", "wheat"), values(InfoCommands.choices(items, "")));
        Map<String, String> many = new LinkedHashMap<>();
        for (int i = 0; i < 40; i++) {
            many.put("c" + i, "País " + i);
        }
        assertEquals(25, InfoCommands.choices(many, "pais").size());
    }
}
