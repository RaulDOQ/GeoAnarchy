package me.rauldoq.geoAnarchy.game;

import me.rauldoq.geoAnarchy.config.Messages;
import me.rauldoq.geoAnarchy.country.Countries;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.Plugin;

import java.util.Optional;
import java.util.function.Supplier;
import java.util.logging.Level;

/**
 * t146 p42: Geo Ultra+ opens their ender chest anywhere with EssentialsX's /ec (essentials.enderchest), but never in
 * combat (CombatLogX's tag) and never on enemy land during a war. The check is where the chest opens, not on the
 * command, so no alias (/ec, /echest, /enderchest, /essentials:ec...) and no commands.yml shortcut slips past: a chest
 * opened by a command has no block behind it. A real ender chest block stays vanilla. A chest opened before a fight
 * closes once its player is tagged, so gear can't be put away mid-fight either.
 */
public final class EnderChestRule implements Listener {

    private final Plugin plugin;
    private final Supplier<Messages> messages;
    private final Supplier<Countries> countries;
    private boolean combatWarned;

    public EnderChestRule(Plugin plugin, Supplier<Messages> messages, Supplier<Countries> countries) {
        this.plugin = plugin;
        this.messages = messages;
        this.countries = countries;
    }

    /** The player's own ender chest, opened with no block behind it: by a command. */
    static boolean remote(Inventory inventory, Player player) {
        return inventory.getType() == InventoryType.ENDER_CHEST && ownWithoutBlock(inventory, player);
    }

    /** Paper gives an ender chest a place only while a block opened it; staff opening someone else's is not checked. */
    static boolean ownWithoutBlock(Inventory inventory, Player player) {
        return inventory.getLocation() == null && inventory.equals(player.getEnderChest());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player player) || !remote(event.getInventory(), player)) {
            return;
        }
        if (inCombat(player)) {
            event.setCancelled(true);
            messages.get().send(player, "ec-in-combat");
            return;
        }
        Optional<String> enemy = countries.get().enemyLand(player);
        if (enemy.isPresent()) {
            event.setCancelled(true);
            messages.get().send(player, "ec-enemy-land", "country", enemy.get());
        }
    }

    /** Hurt with the chest open: once CombatLogX has tagged them (it tags after this event), the chest closes. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHurt(EntityDamageByEntityEvent event) {
        if (event.getEntity() instanceof Player victim && remote(victim.getOpenInventory().getTopInventory(), victim)) {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (victim.isOnline() && remote(victim.getOpenInventory().getTopInventory(), victim) && inCombat(victim)) {
                    victim.closeInventory();
                    messages.get().send(victim, "ec-in-combat");
                }
            });
        }
    }

    /**
     * Asks CombatLogX, by name like GeoEconomy does (its classes need BlueSlimeCore's to compile against). False on a
     * server without it; a CombatLogX that can't be asked is said once in the log, and then the chest opens.
     */
    private boolean inCombat(Player player) {
        Plugin combatLogX = Bukkit.getPluginManager().getPlugin("CombatLogX");
        if (combatLogX == null || !combatLogX.isEnabled()) {
            return false;
        }
        try {
            Object manager = combatLogX.getClass().getMethod("getCombatManager").invoke(combatLogX);
            Class<?> api = Class.forName("com.github.sirblobman.combatlogx.api.manager.ICombatManager", false,
                    combatLogX.getClass().getClassLoader());
            return (Boolean) api.getMethod("isInCombat", Player.class).invoke(manager, player);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            if (!combatWarned) {
                combatWarned = true;
                plugin.getLogger().log(Level.WARNING, "Could not ask CombatLogX who is in combat, so /ec opens in combat.", error);
            }
            return false;
        }
    }
}
