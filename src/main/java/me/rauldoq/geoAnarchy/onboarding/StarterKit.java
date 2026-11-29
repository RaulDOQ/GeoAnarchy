package me.rauldoq.geoAnarchy.onboarding;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * The kit a new player gets once, when they land: the hotbar in a fixed order (sword, pickaxe, axe, shovel, hoe,
 * bread, torches, boat), the guide in the last hotbar slot and leather armour worn. Whatever was already on the
 * hotbar (Lands' first-join tools) moves into the inventory, so the hotbar is the kit and nothing else.
 */
final class StarterKit {

    static final List<String> HOTBAR = List.of("WOODEN_SWORD", "WOODEN_PICKAXE", "WOODEN_AXE", "WOODEN_SHOVEL",
            "WOODEN_HOE", "BREAD 16", "TORCH 8", "OAK_BOAT");
    static final List<String> ARMOR = List.of("LEATHER_HELMET", "LEATHER_CHESTPLATE", "LEATHER_LEGGINGS", "LEATHER_BOOTS");
    /** Where the guide goes: the last slot of the hotbar. */
    static final int GUIDE_SLOT = 8;

    private StarterKit() {
    }

    /** One line of the kit list: "BREAD 16" is 16 bread, "OAK_BOAT" one boat. Null (and a warning) if unknown. */
    static ItemStack parse(String entry, Consumer<String> warn) {
        String[] parts = entry.trim().split("\\s+");
        Material material = Material.matchMaterial(parts[0].toUpperCase(Locale.ROOT));
        if (material == null || !material.isItem() || material.isAir()) {
            warn.accept("starter-kit: no item called " + parts[0]);
            return null;
        }
        int amount = 1;
        if (parts.length > 1) {
            try {
                amount = Integer.parseInt(parts[1]);
            } catch (NumberFormatException notANumber) {
                warn.accept("starter-kit: \"" + entry + "\" has no valid amount; giving 1");
            }
        }
        return new ItemStack(material, Math.max(1, Math.min(amount, material.getMaxStackSize())));
    }

    static List<ItemStack> parseAll(List<String> entries, Consumer<String> warn) {
        List<ItemStack> out = new ArrayList<>();
        for (String entry : entries) {
            ItemStack item = parse(entry, warn);
            if (item != null) {
                out.add(item);
            }
        }
        return out;
    }

    /**
     * Lays the kit out. {@code guide} may be null (already given, or switched off). Nothing is ever lost: what has
     * no room goes into the inventory, and what still has no room drops at the player's feet.
     */
    static void give(Player player, List<ItemStack> hotbar, List<ItemStack> armor, ItemStack guide) {
        PlayerInventory inventory = player.getInventory();
        List<ItemStack> toInventory = new ArrayList<>();
        // 1. the hotbar is emptied into the inventory (Lands' selection, info and camp tools)
        for (int slot = 0; slot < 9; slot++) {
            ItemStack there = inventory.getItem(slot);
            if (there != null && !there.getType().isAir()) {
                toInventory.add(there);
                inventory.setItem(slot, null);
            }
        }
        // 2. the kit, in order, then the guide in the last slot
        int slot = 0;
        for (ItemStack item : hotbar) {
            if (slot == GUIDE_SLOT && guide != null) {
                slot++;
            }
            if (slot < 9) {
                inventory.setItem(slot++, item);
            } else {
                toInventory.add(item);
            }
        }
        if (guide != null) {
            if (isEmpty(inventory.getItem(GUIDE_SLOT))) {
                inventory.setItem(GUIDE_SLOT, guide);
            } else {
                toInventory.add(guide);
            }
        }
        // 3. the armour, worn
        for (ItemStack piece : armor) {
            if (!wear(inventory, piece)) {
                toInventory.add(piece);
            }
        }
        // 4. everything moved goes into the inventory above the hotbar
        for (ItemStack item : toInventory) {
            int free = -1;
            for (int s = 9; s < 36; s++) {
                if (isEmpty(inventory.getItem(s))) {
                    free = s;
                    break;
                }
            }
            if (free >= 0) {
                inventory.setItem(free, item);
            } else {
                player.getWorld().dropItem(player.getLocation(), item);
            }
        }
    }

    private static boolean isEmpty(ItemStack item) {
        return item == null || item.getType().isAir();
    }

    /** Puts a piece of armour on, if that slot is free. */
    private static boolean wear(PlayerInventory inventory, ItemStack piece) {
        String name = piece.getType().name();
        if (name.endsWith("_HELMET") && isEmpty(inventory.getHelmet())) {
            inventory.setHelmet(piece);
        } else if (name.endsWith("_CHESTPLATE") && isEmpty(inventory.getChestplate())) {
            inventory.setChestplate(piece);
        } else if (name.endsWith("_LEGGINGS") && isEmpty(inventory.getLeggings())) {
            inventory.setLeggings(piece);
        } else if (name.endsWith("_BOOTS") && isEmpty(inventory.getBoots())) {
            inventory.setBoots(piece);
        } else {
            return false;
        }
        return true;
    }
}
