package me.rauldoq.geoAnarchy.onboarding;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * /passos: the six steps, done ones shining, and a switch to take them off the sidebar or put them back.
 * With the interface pack it has the same frame as the GeoMenu's lists.
 * <p>
 * t199: on top what is done and earned; the first night's three steps on the left, the rest on the right; the next
 * step says so; Fechar in the corner and the sidebar switch (lime dye on, grey dye off) in the middle of the bar.
 * Without the pack, grey glass in the empty slots.
 */
final class StepsMenu implements InventoryHolder {

    static final int ROWS = 3;
    static final int INFO_SLOT = 4;
    static final int CLOSE_SLOT = 18;
    static final int TOGGLE_SLOT = 22;
    private static final NamespacedKey TOOLTIP = new NamespacedKey("geoanarchy", "geo");

    private final Inventory inventory;

    /** A step's slot: the first three at 10-12, the other three at 14-16. */
    static int slot(int step) {
        return step < 3 ? 10 + step : 11 + step;
    }

    StepsMenu(Newcomers newcomers, Player player) {
        boolean art = player.hasMetadata("geoanarchy-ui");
        int doneCount = newcomers.doneCount(player);
        Step[] steps = Step.values();
        Component heading = newcomers.game("steps-title", "done", String.valueOf(doneCount), "total", String.valueOf(steps.length));
        List<Integer> finished = new ArrayList<>();
        long earned = 0;
        for (int i = 0; i < steps.length; i++) {
            if (newcomers.done(player, steps[i])) {
                finished.add(slot(i));
                earned += newcomers.cents(steps[i]);
            }
        }
        Component title = art ? newcomers.onboarding().ui().listTitle(ROWS, heading, finished) : heading;
        inventory = Bukkit.createInventory(this, ROWS * 9, title);
        inventory.setItem(INFO_SLOT, item(Material.IRON_BOOTS,
                newcomers.game("steps-info-name", "done", String.valueOf(doneCount), "total", String.valueOf(steps.length)),
                List.of(newcomers.game("steps-info-earned", "earned", Newcomers.whole(earned), "geos", Newcomers.whole(newcomers.totalCents())),
                        newcomers.game("steps-info-left"), newcomers.game("steps-info-right")), false, art));
        boolean nextFound = false;
        for (int i = 0; i < steps.length; i++) {
            Step step = steps[i];
            boolean done = newcomers.done(player, step);
            // the key fact first (the reward), then how; the next one to do says so
            List<Component> lore = new ArrayList<>();
            lore.add(newcomers.game("steps-lore-reward", "geos", Newcomers.whole(newcomers.cents(step))));
            if (!done) {
                lore.addAll(newcomers.lines("step-" + step.id + "-how"));
                if (!nextFound) {
                    nextFound = true;
                    lore.add(Component.empty());
                    lore.add(newcomers.game("steps-lore-next"));
                }
            }
            Component name = newcomers.game(done ? "steps-name-done" : "steps-name-todo", "step", newcomers.stepName(step));
            inventory.setItem(slot(i), item(step.icon, name, lore, done, art));
        }
        inventory.setItem(CLOSE_SLOT, item(Material.BARRIER, newcomers.game("steps-close"), List.of(), false, art));
        boolean shown = !newcomers.hidden(player);
        inventory.setItem(TOGGLE_SLOT, item(shown ? Material.LIME_DYE : Material.GRAY_DYE, newcomers.game("steps-toggle-name"),
                List.of(newcomers.game("steps-toggle-lore"), Component.empty(), newcomers.game(shown ? "steps-toggle-on" : "steps-toggle-off"),
                        Component.empty(), newcomers.game(shown ? "steps-toggle-click-on" : "steps-toggle-click-off")), false, art));
        if (!art) {
            // no picture behind the chest: grey glass in the empty slots, no name, no tooltip
            ItemStack glass = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
            glass.editMeta(meta -> {
                meta.displayName(Component.text(" "));
                meta.setHideTooltip(true);
            });
            for (int slot = 0; slot < inventory.getSize(); slot++) {
                if (inventory.getItem(slot) == null) {
                    inventory.setItem(slot, glass);
                }
            }
        }
    }

    private static ItemStack item(Material material, Component name, List<Component> lore, boolean glow, boolean art) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name.decoration(TextDecoration.ITALIC, false));
        meta.lore(lore.isEmpty() ? null : lore.stream().map(line -> line.decoration(TextDecoration.ITALIC, false)).toList());
        meta.addItemFlags(ItemFlag.HIDE_ADDITIONAL_TOOLTIP, ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        if (glow) {
            meta.setEnchantmentGlintOverride(true);
        }
        if (art) {
            meta.setTooltipStyle(TOOLTIP);
        }
        item.setItemMeta(meta);
        return item;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
