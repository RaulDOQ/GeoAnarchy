package me.rauldoq.geoAnarchy.onboarding;

import me.rauldoq.geoAnarchy.config.Messages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** /passos (t199): the first night's three steps on the left, the rest on the right, and the bar below. */
class StepsMenuTest {

    @Test
    void theStepsSitInTwoGroupsOfThreeAroundTheMiddle() {
        int[] slots = new int[Step.values().length];
        Arrays.setAll(slots, StepsMenu::slot);
        assertArrayEquals(new int[]{10, 11, 12, 14, 15, 16}, slots);
        assertEquals(4, StepsMenu.INFO_SLOT);
        assertEquals(18, StepsMenu.CLOSE_SLOT);
        assertEquals(22, StepsMenu.TOGGLE_SLOT);
    }

    @Test
    void theHowTextsComeInShortGreyLines() {
        Messages messages = new Messages(YamlConfiguration.loadConfiguration(new File("src/main/resources/messages.yml")), null);
        List<Component> lines = messages.lines("step-mercado-how", 30);
        String whole = String.join(" ", lines.stream().map(line -> PlainTextComponentSerializer.plainText().serialize(line)).toList());
        assertEquals("Venda itens ao mercado com /vender, de onde você estiver. Os preços estão em /mercado.", whole);
        assertTrue(lines.size() > 1);
        for (Component line : lines) {
            assertTrue(PlainTextComponentSerializer.plainText().serialize(line).length() <= 30);
            assertEquals(NamedTextColor.GRAY, line.color());
        }
    }
}
