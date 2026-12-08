package me.rauldoq.geoAnarchy.game;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import me.rauldoq.geoAnarchy.GeoAnarchy;
import me.rauldoq.geoAnarchy.config.Messages;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Chest;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.LongSupplier;
import java.util.logging.Level;

/**
 * t77: supply drops. Every few hours, while enough players are online, a chest falls in open land: a spot 300 to 1,500
 * blocks from a random player who is outside every country, itself outside every country (Lands), inside the world
 * border, on dry ground and in air (never in place of a block). It is announced, with its x and z and a marker on the
 * live map (Dynmap's own /dmarker), some minutes before it falls; it holds a small loot from suprimentos.yml and
 * vanishes, items and all, after half an hour or once emptied. The chest is marked as ours, so only that chest is
 * ever removed. Staff: /geoanarchy suprimento agora.
 * <p>
 * One drop at a time. Its chunk keeps a plugin ticket while it lasts (one chunk), so the chest is always loaded; a
 * stop removes it, and after a crash suprimento-ativo.yml lets the next start remove it.
 */
public final class SupplyDrops {

    private static final String MAP_MARKER = "geo-suprimento";
    /** At most this many chunks are loaded to find one spot. */
    private static final int CHUNK_TRIES = 6;
    /** A search that found nothing waits this long before the next one. */
    private static final long RETRY_MILLIS = 10 * 60_000L;

    /** One line of the loot: one of these items (picked at random), between min and max of it. */
    record Pick(String item, int min, int max) {
    }

    private record Drop(World world, int x, int z, long fallsAt, long endsAt, int y) {
        Drop placed(int y, long endsAt) {
            return new Drop(world, x, z, fallsAt, endsAt, y);
        }
    }

    private final GeoAnarchy plugin;
    private final LongSupplier clock;
    private final Random random = new Random();
    private final NamespacedKey key;
    private final File file;
    private final File leftover;
    private YamlConfiguration settings;
    private long loadedAt = -1;
    private long nextAt;
    private boolean searching;
    private Drop drop;

    public SupplyDrops(GeoAnarchy plugin, LongSupplier clock) {
        this.plugin = plugin;
        this.clock = clock;
        this.key = new NamespacedKey(plugin, "suprimento");
        this.file = new File(plugin.getDataFolder(), "suprimentos.yml");
        this.leftover = new File(plugin.getDataFolder(), "suprimento-ativo.yml");
        if (!file.exists()) {
            plugin.saveResource(file.getName(), false);
        }
        load();
        nextAt = clock.getAsLong() + hours(settings.getDouble("a-cada-horas", 3));
        removeLeftover();
    }

    // ---- The rules (no server needed) ----

    /** A spot at a random distance between min and max blocks, in a random direction, from (x, z): {x, z}. */
    static int[] spot(Random random, int x, int z, int min, int max) {
        double angle = random.nextDouble() * 2 * Math.PI;
        int distance = min + random.nextInt(Math.max(1, max - min + 1));
        return new int[]{x + (int) Math.round(Math.cos(angle) * distance), z + (int) Math.round(Math.sin(angle) * distance)};
    }

    /** A loot line, "BREAD 8-16 / COOKED_BEEF 6-12": its items, one of which is given. Bad parts are left out. */
    static List<Pick> picks(String line) {
        List<Pick> out = new ArrayList<>();
        for (String part : line.split("/")) {
            String[] words = part.trim().split("\\s+");
            if (words[0].isEmpty()) {
                continue;
            }
            try {
                String[] range = (words.length > 1 ? words[1] : "1").split("-");
                int min = Math.max(1, Integer.parseInt(range[0].trim()));
                int max = range.length > 1 ? Math.max(min, Integer.parseInt(range[1].trim())) : min;
                out.add(new Pick(words[0].toUpperCase(Locale.ROOT), min, max));
            } catch (NumberFormatException bad) {
                // left out
            }
        }
        return out;
    }

    /** One item and amount from a loot line, or null for a line with nothing usable. */
    static Pick roll(Random random, String line) {
        List<Pick> picks = picks(line);
        if (picks.isEmpty()) {
            return null;
        }
        Pick pick = picks.get(random.nextInt(picks.size()));
        int amount = pick.min() + random.nextInt(pick.max() - pick.min() + 1);
        return new Pick(pick.item(), amount, amount);
    }

    private static long hours(double hours) {
        return Math.max(60_000L, Math.round(hours * 3_600_000L));
    }

    // ---- The server side ----

    private void load() {
        if (file.lastModified() != loadedAt) {
            loadedAt = file.lastModified();
            settings = YamlConfiguration.loadConfiguration(file);
        }
    }

    /** Every two seconds: starts a drop when it is time, lets it fall, and removes it when its time is up or it is empty. */
    public void tick() {
        try {
            load();
            long now = clock.getAsLong();
            if (drop == null) {
                if (!searching && now >= nextAt && settings.getBoolean("ligado", true)
                        && Bukkit.getOnlinePlayers().size() >= settings.getInt("minimo-jogadores", 5)) {
                    start(null);
                }
            } else if (drop.y() == Integer.MIN_VALUE) {
                if (now >= drop.fallsAt()) {
                    fall();
                }
            } else {
                Chest chest = chest();
                if (now >= drop.endsAt() || chest == null || chest.getBlockInventory().isEmpty()) {
                    finish();
                }
            }
        } catch (RuntimeException error) {
            plugin.getLogger().log(Level.WARNING, "Supply drops: the check failed; this drop is dropped.", error);
            stop();
        }
    }

    /** Starts a search near a random player outside every country. @param staff who asked (/geoanarchy suprimento agora), or null */
    public void start(CommandSender staff) {
        Messages texts = plugin.messages();
        if (drop != null || searching) {
            if (staff != null) {
                texts.send(staff, "supply-busy");
            }
            return;
        }
        nextAt = clock.getAsLong() + hours(settings.getDouble("a-cada-horas", 3));
        List<Player> outside = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            Location at = player.getLocation();
            if (player.getGameMode() == GameMode.SURVIVAL && at.getWorld().getEnvironment() == World.Environment.NORMAL
                    && !plugin.countries().claimedNear(at.getWorld(), at.getBlockX(), at.getBlockZ(), 0)) {
                outside.add(player);
            }
        }
        if (outside.isEmpty()) {
            nextAt = clock.getAsLong() + RETRY_MILLIS;
            if (staff != null) {
                texts.send(staff, "supply-no-player");
            }
            return;
        }
        Player player = outside.get(random.nextInt(outside.size()));
        if (staff != null) {
            texts.send(staff, "supply-searching", "player", player.getName());
        }
        searching = true;
        search(player.getWorld(), player.getLocation().getBlockX(), player.getLocation().getBlockZ(), CHUNK_TRIES, staff, player.getName());
    }

    /** Tries random spots; each one that passes the map checks costs one chunk load (in the background). */
    private void search(World world, int fromX, int fromZ, int chunksLeft, CommandSender staff, String name) {
        int min = Math.max(0, settings.getInt("distancia-minima", 300));
        int max = Math.max(min, settings.getInt("distancia-maxima", 1500));
        for (int pick = 0; pick < 20 && chunksLeft > 0; pick++) {
            int[] at = spot(random, fromX, fromZ, min, max);
            if (!world.getWorldBorder().isInside(new Location(world, at[0] + 0.5, 64, at[1] + 0.5))
                    || plugin.countries().claimedNear(world, at[0], at[1], 1)) {
                continue;
            }
            // Paper completes this on the server thread
            world.getChunkAtAsync(at[0] >> 4, at[1] >> 4).whenComplete((chunk, error) -> {
                if (!plugin.isEnabled()) {
                    return;
                }
                if (error == null && ground(world, at[0], at[1]) != null) {
                    announce(world, at[0], at[1]);
                } else {
                    search(world, fromX, fromZ, chunksLeft - 1, staff, name);
                }
            });
            return;
        }
        searching = false;
        nextAt = clock.getAsLong() + RETRY_MILLIS;
        plugin.getLogger().info("Supply drops: no dry, free spot found near " + name + "; trying again in 10 minutes.");
        if (staff != null) {
            plugin.messages().send(staff, "supply-no-spot", "player", name);
        }
    }

    /** The top block at (x, z) when it is dry, solid ground with two blocks of air above it; else null. */
    private static Block ground(World world, int x, int z) {
        Block ground = world.getHighestBlockAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
        Block above = ground.getRelative(BlockFace.UP);
        boolean dry = ground.getType().isSolid() && !ground.isLiquid() && above.getType().isAir()
                && above.getRelative(BlockFace.UP).getType().isAir() && ground.getY() + 2 < world.getMaxHeight();
        return dry ? ground : null;
    }

    private void announce(World world, int x, int z) {
        searching = false;
        long now = clock.getAsLong();
        int warn = Math.max(0, settings.getInt("aviso-minutos", 5));
        drop = new Drop(world, x, z, now + warn * 60_000L, 0, Integer.MIN_VALUE);
        world.getChunkAt(x >> 4, z >> 4).addPluginChunkTicket(plugin);
        saveLeftover();
        int y = world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES) + 1;
        String label = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(plugin.messages().game("supply-chest"));
        dynmap("dmarker add id:" + MAP_MARKER + " \"" + label + "\" icon:chest x:" + x
                + " y:" + y + " z:" + z + " world:" + world.getName());
        Bukkit.getServer().sendMessage(plugin.messages().game("supply-soon", "x", String.valueOf(x), "z", String.valueOf(z),
                "minutes", String.valueOf(warn)));
        plugin.getLogger().info("Supply drop announced at " + x + ", " + z + " in " + world.getName() + ".");
    }

    /** It falls: a chest in the air above the ground, if the spot is still dry and free. */
    private void fall() {
        Block ground = ground(drop.world(), drop.x(), drop.z());
        if (ground == null) {
            Bukkit.getServer().sendMessage(plugin.messages().game("supply-cancelled", "x", String.valueOf(drop.x()), "z", String.valueOf(drop.z())));
            finish();
            return;
        }
        Block block = ground.getRelative(BlockFace.UP);
        block.setType(Material.CHEST, false);
        Chest chest = (Chest) block.getState();
        chest.customName(plugin.messages().game("supply-chest"));
        chest.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        chest.update(true, false);
        var inventory = ((Chest) block.getState()).getBlockInventory();
        List<Integer> slots = new ArrayList<>();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            slots.add(slot);
        }
        Collections.shuffle(slots, random);
        int next = 0;
        for (String line : settings.getStringList("itens")) {
            ItemStack item = item(roll(random, line));
            if (item != null && next < slots.size()) {
                inventory.setItem(slots.get(next++), item);
            }
        }
        int lasts = Math.max(1, settings.getInt("dura-minutos", 30));
        drop = drop.placed(block.getY(), clock.getAsLong() + lasts * 60_000L);
        saveLeftover();
        Bukkit.getServer().sendMessage(plugin.messages().game("supply-fell", "x", String.valueOf(drop.x()),
                "y", String.valueOf(drop.y()), "z", String.valueOf(drop.z()), "minutes", String.valueOf(lasts)));
    }

    /** The item of a rolled loot line; an enchanted book gets one plain game enchantment at level 1 or 2. */
    private ItemStack item(Pick pick) {
        Material material = pick == null ? null : Material.matchMaterial(pick.item());
        if (material == null || !material.isItem() || material.isAir()) {
            if (pick != null) {
                plugin.getLogger().warning("suprimentos.yml: \"" + pick.item() + "\" is not a Minecraft item; left out.");
            }
            return null;
        }
        ItemStack item = new ItemStack(material, Math.min(pick.min(), material.getMaxStackSize()));
        if (material == Material.ENCHANTED_BOOK && item.getItemMeta() instanceof EnchantmentStorageMeta meta) {
            List<Enchantment> plain = RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT).stream()
                    .filter(each -> each.getKey().getNamespace().equals("minecraft") && !each.isTreasure() && !each.isCursed())
                    .toList();
            if (!plain.isEmpty()) {
                Enchantment enchantment = plain.get(random.nextInt(plain.size()));
                meta.addStoredEnchant(enchantment, 1 + random.nextInt(Math.min(2, enchantment.getMaxLevel())), false);
                item.setItemMeta(meta);
            }
        }
        return item;
    }

    /** Our chest at the drop, or null once it is gone (broken, burnt, replaced). Its chunk is held loaded. */
    private Chest chest() {
        Block block = drop.world().getBlockAt(drop.x(), drop.y(), drop.z());
        return block.getState() instanceof Chest chest && chest.getPersistentDataContainer().has(key) ? chest : null;
    }

    /** The drop is over: its chest (only ours) goes with what is left in it, then the map marker and the chunk ticket. */
    private void finish() {
        if (drop != null) {
            if (drop.y() != Integer.MIN_VALUE) {
                Chest chest = chest();
                if (chest != null) {
                    chest.getBlockInventory().clear();
                    chest.getBlock().setType(Material.AIR, false);
                }
            }
            drop.world().removePluginChunkTicket(drop.x() >> 4, drop.z() >> 4, plugin);
            dynmap("dmarker delete id:" + MAP_MARKER);
        }
        drop = null;
        searching = false;
        if (leftover.exists() && !leftover.delete()) {
            plugin.getLogger().warning("Could not delete suprimento-ativo.yml.");
        }
    }

    /** The plugin stops (a restart): the drop goes now, so no chest is left behind. */
    public void stop() {
        try {
            finish();
        } catch (RuntimeException error) {
            plugin.getLogger().log(Level.WARNING, "Supply drops: could not remove the drop; the next start does.", error);
        }
    }

    private void saveLeftover() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("mundo", drop.world().getName());
        yaml.set("x", drop.x());
        yaml.set("y", drop.y());
        yaml.set("z", drop.z());
        try {
            yaml.save(leftover);
        } catch (IOException error) {
            plugin.getLogger().log(Level.WARNING, "Could not save suprimento-ativo.yml (only needed after a crash).", error);
        }
    }

    /** After a crash: the drop the last run left (its chest, only if still ours, and its map marker) goes. */
    private void removeLeftover() {
        // Dynmap does not save a marker removed while the server stops: an old one would stay on the map
        Bukkit.getScheduler().runTaskLater(plugin, () -> dynmap("dmarker delete id:" + MAP_MARKER), 100L);
        if (!leftover.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(leftover);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            World world = Bukkit.getWorld(yaml.getString("mundo", ""));
            int x = yaml.getInt("x"), y = yaml.getInt("y", Integer.MIN_VALUE), z = yaml.getInt("z");
            if (world == null) {
                finish();
                return;
            }
            world.getChunkAtAsync(x >> 4, z >> 4).thenRun(() -> {
                if (drop == null) {
                    drop = new Drop(world, x, z, 0, 0, y);
                    finish();
                    plugin.getLogger().info("Supply drops: removed the drop a crash left at " + x + ", " + z + ".");
                }
            });
        }, 100L);
    }

    private void dynmap(String command) {
        if (Bukkit.getPluginManager().isPluginEnabled("dynmap")) {
            try {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
            } catch (RuntimeException error) {
                plugin.getLogger().log(Level.WARNING, "Supply drops: /" + command + " failed.", error);
            }
        }
    }

    /** /geoanarchy suprimento agora: a drop now, whatever the time and the players online. */
    public void command(CommandSender sender, String[] args) {
        if (args.length == 2 && args[1].equalsIgnoreCase("agora")) {
            start(sender);
        } else {
            plugin.messages().send(sender, "supply-usage");
        }
    }
}
