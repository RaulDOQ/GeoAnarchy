package me.rauldoq.geoAnarchy.game;

import me.rauldoq.geoAnarchy.game.SupplyDrops.Pick;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** t77: where a supply drop may fall, and what its loot lines give. */
class SupplyDropsTest {

    @Test
    void theSpotIsAlwaysBetweenTheTwoDistances() {
        Random random = new Random(7);
        for (int i = 0; i < 5_000; i++) {
            int[] at = SupplyDrops.spot(random, 1_000, -2_000, 300, 1_500);
            double distance = Math.hypot(at[0] - 1_000, at[1] + 2_000);
            assertTrue(distance >= 299 && distance <= 1_501, "distance " + distance);
        }
    }

    @Test
    void aLootLineGivesOneOfItsItemsWithinItsRange() {
        assertEquals(List.of(new Pick("BREAD", 8, 16), new Pick("COOKED_BEEF", 6, 12)), SupplyDrops.picks("BREAD 8-16 / cooked_beef 6-12"));
        assertEquals(List.of(new Pick("GOLDEN_APPLE", 1, 1)), SupplyDrops.picks("GOLDEN_APPLE"));
        assertEquals(List.of(new Pick("ARROW", 5, 5)), SupplyDrops.picks("ARROW 5-2"), "a range backwards is its minimum");
        assertEquals(List.of(new Pick("IRON_INGOT", 4, 4)), SupplyDrops.picks("IRON_INGOT x-y / IRON_INGOT 4"), "a bad part is left out");
        assertNull(SupplyDrops.roll(new Random(), " "));
        Random random = new Random(3);
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 500; i++) {
            Pick pick = SupplyDrops.roll(random, "BREAD 8-16 / COOKED_BEEF 6-12");
            seen.add(pick.item());
            int low = pick.item().equals("BREAD") ? 8 : 6, high = pick.item().equals("BREAD") ? 16 : 12;
            assertTrue(pick.min() >= low && pick.min() <= high, pick.toString());
        }
        assertEquals(Set.of("BREAD", "COOKED_BEEF"), seen);
    }

    @Test
    void theShippedLootHasNoGeosNetheriteOrPluginItems() {
        YamlConfiguration file = YamlConfiguration.loadConfiguration(new File("src/main/resources/suprimentos.yml"));
        List<String> lines = file.getStringList("itens");
        assertEquals(6, lines.size());
        for (String line : lines) {
            for (Pick pick : SupplyDrops.picks(line)) {
                assertFalse(pick.item().contains("NETHERITE") || pick.item().contains(":"), pick.item());
            }
        }
        assertEquals(3, file.getInt("a-cada-horas"));
        assertEquals(5, file.getInt("minimo-jogadores"));
        assertEquals(300, file.getInt("distancia-minima"));
        assertEquals(1500, file.getInt("distancia-maxima"));
    }
}
