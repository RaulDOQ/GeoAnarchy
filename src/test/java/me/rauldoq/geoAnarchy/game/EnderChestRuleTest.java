package me.rauldoq.geoAnarchy.game;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * t146 p42: which opened ender chest is the /ec one: the player's own, with no block behind it. (The type check,
 * InventoryType.ENDER_CHEST, needs a running server; the in-game test covers it.)
 */
class EnderChestRuleTest {

    /** A stand-in inventory: the block behind it (null: none), equal only to itself. */
    private static Inventory inventory(Location block) {
        return (Inventory) Proxy.newProxyInstance(Inventory.class.getClassLoader(), new Class<?>[]{Inventory.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getLocation" -> block;
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    default -> null;
                });
    }

    private static Player owner(Inventory enderChest) {
        return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
                (proxy, method, args) -> method.getName().equals("getEnderChest") ? enderChest : null);
    }

    @Test
    void onlyTheOwnEnderChestOpenedWithoutABlock() {
        Inventory own = inventory(null);
        Player player = owner(own);
        assertTrue(EnderChestRule.ownWithoutBlock(own, player), "/ec, /echest, /enderchest...: no block behind it");
        Inventory atABlock = inventory(new Location(null, 1, 64, 1));
        assertFalse(EnderChestRule.ownWithoutBlock(atABlock, owner(atABlock)), "a real ender chest block stays vanilla");
        assertFalse(EnderChestRule.ownWithoutBlock(inventory(null), player), "staff looking into someone else's (/ec <jogador>)");
    }
}
