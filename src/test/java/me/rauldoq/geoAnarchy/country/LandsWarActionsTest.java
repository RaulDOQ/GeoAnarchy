package me.rauldoq.geoAnarchy.country;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** t138: which in-war actions are put back into Lands' set, read from wars.yml as the live server writes it. */
class LandsWarActionsTest {

    private static YamlConfiguration wars(String text) throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(text);
        return yaml;
    }

    @Test
    void readsTheLiveListUpperCasedWithoutRepeats() throws Exception {
        YamlConfiguration live = wars("""
                in-land:
                  actions:
                    role-flags_list:
                      - ITEM_PICKUP
                      - attack_player
                      - ' BLOCK_BREAK '
                      - INTERACT_CONTAINER
                      - block_break
                      - ''
                    block-break_list:
                      - LADDER
                """);
        assertEquals(List.of("ITEM_PICKUP", "ATTACK_PLAYER", "BLOCK_BREAK", "INTERACT_CONTAINER"), LandsWarActions.configured(live));
    }

    @Test
    void alsoReadsTheKeyWithoutSuffixAndNothingWhenAbsent() throws Exception {
        assertEquals(List.of("BLOCK_BREAK"), LandsWarActions.configured(wars("in-land:\n  actions:\n    role-flags:\n      - BLOCK_BREAK\n")));
        assertEquals(List.of(), LandsWarActions.configured(wars("in-land:\n  actions:\n    block-break_list:\n      - LADDER\n")));
    }

    @Test
    void fillsOnlyAnEmptySet() {
        List<String> configured = List.of("BLOCK_BREAK", "INTERACT_CONTAINER");
        assertEquals(configured, LandsWarActions.toAdd(Set.of(), configured), "Lands' bug: the set is empty, so fill it");
        assertEquals(List.of(), LandsWarActions.toAdd(Set.of("block_break"), configured),
                "already filled (by Lands itself once fixed, or by the last check): leave it as it is");
    }
}
