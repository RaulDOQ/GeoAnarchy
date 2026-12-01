package me.rauldoq.geoAnarchy.game;

import com.dre.brewery.BPlayer;
import com.dre.brewery.api.events.PlayerEffectEvent;
import dev.geco.gsit.api.GSitAPI;
import dev.geco.gsit.model.Pose;
import dev.geco.gsit.model.PoseType;
import dev.geco.gsit.model.Seat;
import dev.geco.gsit.model.StopReason;
import me.rauldoq.geoAnarchy.GeoAnarchy;
import me.rauldoq.geoAnarchy.config.Settings;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/**
 * The drunk look of BreweryX drinks. Everything follows how drunk BreweryX says a player is (0 to 100), so it
 * starts after a drink, grows with each one and fades as the player sobers up:
 * <ul>
 *   <li>the screen warps: from a level on the player keeps the game's own Nausea, without its icon or particles.
 *       The game draws the warp by itself, smoothly, and neither the aim nor the head is moved;</li>
 *   <li>now and then the player falls flat or sits down for a few seconds (GSit);</li>
 *   <li>hiccups: a sound, a few bubbles and a tiny hop.</li>
 * </ul>
 * Without BreweryX nothing runs; without GSit only the falls are off. Each of those plugins is only touched from its
 * own small class at the end of this file, so a missing one is never loaded. A player who is not drunk only has
 * their level read, once a second.
 */
public final class Drunk {

    /**
     * How long the Nausea of the warp lasts, in ticks. It is given again every second, and the game only warps the
     * screen while more than 3 seconds of it are left: so the warp never stops while drunk, even when the server
     * hangs for 2 seconds, and is gone 3 to 4 seconds after the last one.
     */
    private static final int WARP_TICKS = 120;

    /** What is kept for each drunk player. */
    private static final class State {
        final Player player;
        double share;       // how drunk, 0 to 1, read once a second
        int nextHiccup;
        Runnable getUp;     // while fallen: what gets the player up...
        int upAt;           // ...and the tick to do it at

        State(Player player) {
            this.player = player;
        }
    }

    private final GeoAnarchy plugin;
    private final boolean poses;
    private final Map<UUID, State> drunk = new HashMap<>();
    private BukkitTask task;
    private int ticks;

    private Drunk(GeoAnarchy plugin, boolean poses) {
        this.plugin = plugin;
        this.poses = poses;
    }

    /** Starts the drunk look, or says in one line why it is off. */
    public static void start(GeoAnarchy plugin) {
        PluginManager plugins = plugin.getServer().getPluginManager();
        if (!plugins.isPluginEnabled("BreweryX")) {
            plugin.getLogger().info("BreweryX not found: the drunk look is off.");
            return;
        }
        Drunk drunk = new Drunk(plugin, plugins.isPluginEnabled("GSit"));
        try {
            plugins.registerEvents(new NoNausea(plugin), plugin);
        } catch (LinkageError | RuntimeException error) {
            plugin.getLogger().log(Level.WARNING, "Could not connect to BreweryX. The drunk look is off.", error);
            return;
        }
        drunk.task = Bukkit.getScheduler().runTaskTimer(plugin, drunk::tick, 1L, 1L);
        int warp = plugin.settings().drunk().warpLevel();
        plugin.getLogger().info("Drunk look ready. Warped screen: " + (warp > 0 ? "from level " + warp : "off")
                + ". Falls: " + (drunk.poses ? "on" : "off, GSit not found") + ".");
    }

    private void tick() {
        try {
            Settings.Drunk cfg = plugin.settings().drunk();
            ticks++;
            if (ticks % 20 == 0) {
                readLevels(cfg);
            }
            drunk.values().removeIf(state -> !step(state, cfg));
        } catch (LinkageError | RuntimeException error) {
            task.cancel();
            plugin.getLogger().log(Level.WARNING, "The drunk look broke (a new BreweryX or GSit?) and is off until the next restart.", error);
        }
    }

    /** Once a second: how drunk everyone is, the warped screen, and whether somebody falls. */
    private void readLevels(Settings.Drunk cfg) {
        if (drunk.isEmpty() && !cfg.enabled()) {
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            GameMode mode = player.getGameMode();
            boolean playing = cfg.enabled() && (mode == GameMode.SURVIVAL || mode == GameMode.ADVENTURE);
            int level = playing ? Brewery.level(player) : 0;
            if (cfg.warpLevel() > 0 && level >= cfg.warpLevel()) {
                // only ever given or made longer: a longer Nausea from somewhere else (a pufferfish) stays as it is
                PotionEffect warp = new PotionEffect(PotionEffectType.NAUSEA, WARP_TICKS, 0, true, false, false);
                PotionEffect has = player.getPotionEffect(PotionEffectType.NAUSEA);
                if (has == null || has.isShorterThan(warp)) {
                    player.addPotionEffect(warp);
                }
            }
            double share = share(level, cfg.startLevel(), cfg.fullLevel());
            State state = drunk.get(player.getUniqueId());
            if (state == null) {
                if (share <= 0) {
                    continue;
                }
                state = new State(player);
                state.nextHiccup = ticks + hiccupTicks(share, cfg) / 2;
                drunk.put(player.getUniqueId(), state);
            }
            state.share = share;
            // not while fallen, nor in the 10 seconds after getting up
            if (poses && state.getUp == null && ticks - state.upAt >= 200
                    && Math.random() < fallChance(share, cfg.fallsPerMinute())
                    && standing(player) && !Poses.busy(player) && !inCombat(player)) {
                fall(state, cfg);
            }
        }
    }

    /** Every tick, for one drunk player. False once they are sober and back on their feet: they are forgotten. */
    private boolean step(State state, Settings.Drunk cfg) {
        Player player = state.player;
        if (!player.isConnected()) {
            return false; // GSit itself gets up a player who quits or dies
        }
        if (state.getUp != null && ticks >= state.upAt) {
            state.getUp.run();
            state.getUp = null;
        }
        if (state.share > 0 && cfg.hiccupMaxSeconds() > 0 && ticks >= state.nextHiccup && !player.isDead()) {
            hiccup(player, cfg);
            state.nextHiccup = ticks + hiccupTicks(state.share, cfg);
        }
        return state.share > 0 || state.getUp != null;
    }

    private void fall(State state, Settings.Drunk cfg) {
        Player player = state.player;
        Location feet = player.getLocation();
        // what the player stands on, found as GSit's own /lay does: a slab or carpet, or else the block under the feet
        Block ground = feet.getBlock().isPassable() ? feet.clone().subtract(0, 0.0625, 0).getBlock() : feet.getBlock();
        boolean sit = Math.random() < 0.35;
        state.getUp = Poses.drop(player, ground, sit, Math.random() < 0.5);
        if (state.getUp == null) {
            return; // GSit, or a plugin listening to it, said no
        }
        int seconds = cfg.fallMinSeconds() + (int) (Math.random() * (cfg.fallMaxSeconds() - cfg.fallMinSeconds() + 1));
        state.upAt = ticks + 20 * seconds;
        player.getWorld().playSound(feet, sit ? Sound.ENTITY_PLAYER_SMALL_FALL : Sound.ENTITY_PLAYER_BIG_FALL,
                SoundCategory.PLAYERS, 1f, 0.8f);
        player.sendActionBar(plugin.messages().game(sit ? "drunk-sat" : "drunk-fell"));
    }

    private void hiccup(Player player, Settings.Drunk cfg) {
        Location head = player.getEyeLocation();
        player.getWorld().playSound(head, Sound.ENTITY_PLAYER_BURP, SoundCategory.PLAYERS, 0.6f, 1.5f + (float) Math.random() * 0.4f);
        player.getWorld().spawnParticle(Particle.BUBBLE_POP, head.add(head.getDirection().multiply(0.3)), 4, 0.1, 0.1, 0.1, 0.01);
        if (cfg.hop() > 0 && standing(player)) {
            player.setVelocity(player.getVelocity().setY(cfg.hop()));
        }
    }

    /**
     * On their feet on solid ground and not sneaking: the only time a fall or a hop makes sense. The ground is
     * checked by its block, not by what the player's game says about standing on the ground.
     */
    private static boolean standing(Player player) {
        return !player.isDead() && !player.isInsideVehicle() && !player.isSleeping() && !player.isGliding()
                && !player.isSwimming() && !player.isFlying() && !player.isInWater() && !player.isInLava()
                && !player.isSneaking() && player.getLocation().subtract(0, 0.1, 0).getBlock().isSolid();
    }

    /** CombatLogX's tag, asked by name as GeoEconomy does. Without CombatLogX nobody counts as in combat. */
    private static boolean inCombat(Player player) {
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
            return false;
        }
    }

    /** How drunk for this module, 0 to 1: 0 up to the start level, 1 from the full level on. */
    static double share(int level, int start, int full) {
        return Math.max(0, Math.min(1, (level - start) / (double) Math.max(1, full - start)));
    }

    /** The chance of a fall in one second, so that a fully drunk player falls perMinute times a minute on average. */
    static double fallChance(double share, double perMinute) {
        return share * perMinute / 60;
    }

    /**
     * Seconds until the next hiccup: around max for someone barely drunk and around min for someone fully drunk,
     * from half of that to one and a half times that by luck (roll, 0 to 1).
     */
    static double hiccupSeconds(double share, int min, int max, double roll) {
        return (max - (max - min) * share) * (0.5 + roll);
    }

    private static int hiccupTicks(double share, Settings.Drunk cfg) {
        return (int) (20 * hiccupSeconds(share, cfg.hiccupMinSeconds(), cfg.hiccupMaxSeconds(), Math.random()));
    }

    /** BreweryX: how drunk a player is. */
    private static final class Brewery {

        /** 0 to 100, and 0 or less for someone sober or hung over. Costs next to nothing while nobody has drunk. */
        static int level(Player player) {
            BPlayer drinker = BPlayer.get(player);
            return drinker == null ? 0 : drinker.getDrunkeness();
        }
    }

    /**
     * BreweryX gives Nausea by itself, drink by drink, to anyone past 30, with no setting for it there. The warp of
     * this look, which follows the drunkenness instead, replaces it.
     */
    private record NoNausea(GeoAnarchy plugin) implements Listener {

        @EventHandler(ignoreCancelled = true)
        public void onEffect(PlayerEffectEvent event) {
            Settings.Drunk cfg = plugin.settings().drunk();
            if (event.getEffectType() == PlayerEffectEvent.EffectType.ALCOHOL && cfg.enabled() && !cfg.nausea()) {
                event.setCancelled(true);
            }
        }
    }

    /** GSit: the poses everyone around sees. */
    private static final class Poses {

        static boolean busy(Player player) {
            return GSitAPI.isPlayerPosing(player) || GSitAPI.isEntitySitting(player) || GSitAPI.isPlayerCrawling(player);
        }

        /**
         * Sits the player down or lays them flat (face down or on their back) right where they stand. Gives back
         * what gets them up again, which does nothing if they already got up, or null when GSit refused.
         */
        static Runnable drop(Player player, Block ground, boolean sit, boolean faceDown) {
            float yaw = player.getLocation().getYaw();
            if (sit) {
                Seat seat = GSitAPI.createSeat(ground, player, true, 0, 0, 0, yaw, false);
                return seat == null ? null : () -> {
                    if (GSitAPI.getSeatByEntity(player) == seat) {
                        GSitAPI.removeSeat(seat, StopReason.PLUGIN);
                    }
                };
            }
            Pose pose = GSitAPI.createPose(ground, player, faceDown ? PoseType.BELLYFLOP : PoseType.LAY, 0, 0, 0, yaw, false);
            return pose == null ? null : () -> {
                if (GSitAPI.getPoseByPlayer(player) == pose) {
                    GSitAPI.removePose(pose, StopReason.PLUGIN);
                }
            };
        }
    }
}
