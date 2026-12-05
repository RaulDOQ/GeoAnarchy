package me.rauldoq.geoAnarchy.country;

import me.angeschossen.lands.api.LandsIntegration;
import me.angeschossen.lands.api.land.Land;
import me.angeschossen.lands.api.memberholder.MemberHolder;
import me.angeschossen.lands.api.war.War;
import me.angeschossen.lands.api.war.WarState;
import me.rauldoq.geoAnarchy.config.Messages;
import me.rauldoq.geoAnarchy.config.Settings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * t139: the defender's advantage. In a war that started on this version, while the defender has online half or fewer
 * of the attacker's players online (at least one attacker online), each defender online standing in the defender's own
 * land gets Resistance I, Regeneration I, Strength I (short, refreshed, no particles) and +2 hearts. A defender who
 * logged off still counts as online for wars.advantage-offline-grace-minutes. Checked every second; it goes at once
 * when the numbers change, they leave the land, die or log off, or the war ends.
 * <p>
 * The hearts are a transient modifier (never saved), so a restart or a crash never leaves them; anyone found with
 * them who should not have them loses them. Effects of the same kind the player already has (a potion, a beacon) are
 * never touched: only ours, recognised by being level I, ambient, without particles and at most 10 s long.
 */
public final class DefenseAdvantage implements Listener {

    static final NamespacedKey KEY = new NamespacedKey("geoanarchy", "defense_advantage");
    /** Ticks added when ours runs low: a multiple of Regeneration I's 50 ticks, so it keeps healing at its pace. */
    private static final int TOP_UP = 100;
    private static final int LONGEST_OURS = 2 * TOP_UP;
    private static final double HEALTH = 4.0;
    /** The chat line (the action bar always) at most once a minute per player and kind. */
    private static final long CHAT_EVERY = 60_000L;

    private final LandsIntegration lands;
    private final Predicate<WarState> recorded;
    private final Supplier<Settings> settings;
    private final Supplier<Messages> messages;
    private final Set<UUID> on = new HashSet<>();
    /** Players who logged off, and when. */
    private final Map<UUID, Long> left = new HashMap<>();
    private final Map<String, Long> chatted = new HashMap<>();

    DefenseAdvantage(LandsIntegration lands, Predicate<WarState> recorded, Supplier<Settings> settings,
                     Supplier<Messages> messages) {
        this.lands = lands;
        this.recorded = recorded;
        this.settings = settings;
        this.messages = messages;
    }

    /** The defender is outnumbered: at most half the attacker's players, with at least one attacker. */
    static boolean applies(int defenders, int attackers) {
        return attackers >= 1 && defenders * 2 <= attackers;
    }

    /** The defenders that count as online: online now, or logged off less than the grace ago. */
    static int defenders(Collection<UUID> members, Collection<UUID> online, Map<UUID, Long> left, long now, long grace) {
        int count = 0;
        for (UUID member : members) {
            Long quit = left.get(member);
            if (online.contains(member) || quit != null && now - quit < grace) {
                count++;
            }
        }
        return count;
    }

    /** Once a second, on the server thread. */
    void tick() {
        long now = System.currentTimeMillis();
        long grace = settings.get().warAdvantageGraceMinutes() * 60_000L;
        left.values().removeIf(quit -> now - quit >= grace);
        chatted.values().removeIf(last -> now - last >= CHAT_EVERY);
        Set<UUID> online = new HashSet<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            online.add(player.getUniqueId());
        }
        Set<UUID> wanted = new HashSet<>();
        Set<War> seen = new HashSet<>();
        for (Land land : lands.getLands()) {
            War war = LandsHook.quietly(() -> land.isInWar() ? land.getWar() : null, null);
            if (war == null || !seen.add(war) || !recorded.test(war)) {
                continue;
            }
            MemberHolder defender = war.getDefender();
            Set<UUID> defenders = LandsHook.members(defender);
            int attackers = (int) LandsHook.members(war.getAttacker()).stream().filter(online::contains).count();
            if (!applies(defenders(defenders, online, left, now, grace), attackers)) {
                continue;
            }
            for (UUID id : defenders) {
                Player player = Bukkit.getPlayer(id);
                if (player != null && !player.isDead() && inOwnLand(player, defender)) {
                    wanted.add(id);
                }
            }
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID id = player.getUniqueId();
            if (wanted.contains(id)) {
                give(player);
                if (on.add(id)) {
                    tell(player, true, now);
                }
            } else if (on.remove(id)) {
                take(player);
                tell(player, false, now);
            } else if (hasHearts(player)) {
                take(player); // left over from before a reload
            }
        }
    }

    private boolean inOwnLand(Player player, MemberHolder defender) {
        Location at = player.getLocation();
        Land here = at.getWorld() == null ? null : lands.getLandByChunk(at.getWorld(), at.getBlockX() >> 4, at.getBlockZ() >> 4);
        return here != null && WarStakes.owns(defender, here);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        left.put(player.getUniqueId(), System.currentTimeMillis());
        if (on.remove(player.getUniqueId()) || hasHearts(player)) {
            take(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        if (on.remove(player.getUniqueId())) {
            take(player);
            tell(player, false, System.currentTimeMillis());
        }
    }

    /** Read when used: the effect types need a running server. */
    private static List<PotionEffectType> effects() {
        return List.of(PotionEffectType.RESISTANCE, PotionEffectType.REGENERATION, PotionEffectType.STRENGTH);
    }

    /** Ours: level I, ambient, no particles, short. A potion or a beacon's effect never looks like this. */
    static boolean ours(PotionEffect effect) {
        return effect.getAmplifier() == 0 && effect.isAmbient() && !effect.hasParticles() && effect.getDuration() <= LONGEST_OURS;
    }

    private static void give(Player player) {
        for (PotionEffectType type : effects()) {
            PotionEffect now = player.getPotionEffect(type);
            if (now == null) {
                player.addPotionEffect(new PotionEffect(type, TOP_UP, 0, true, false, true));
            } else if (ours(now) && now.getDuration() <= TOP_UP) {
                player.addPotionEffect(new PotionEffect(type, now.getDuration() + TOP_UP, 0, true, false, true));
            }
        }
        AttributeInstance health = player.getAttribute(Attribute.MAX_HEALTH);
        if (health != null && health.getModifier(KEY) == null) {
            health.addTransientModifier(new AttributeModifier(KEY, HEALTH, AttributeModifier.Operation.ADD_NUMBER));
        }
    }

    private static boolean hasHearts(Player player) {
        AttributeInstance health = player.getAttribute(Attribute.MAX_HEALTH);
        return health != null && health.getModifier(KEY) != null;
    }

    private static void take(Player player) {
        for (PotionEffectType type : effects()) {
            PotionEffect now = player.getPotionEffect(type);
            if (now != null && ours(now)) {
                player.removePotionEffect(type);
            }
        }
        AttributeInstance health = player.getAttribute(Attribute.MAX_HEALTH);
        if (health != null && health.getModifier(KEY) != null) {
            health.removeModifier(KEY);
            if (!player.isDead() && player.getHealth() > health.getValue()) {
                player.setHealth(health.getValue());
            }
        }
    }

    private void tell(Player player, boolean switchedOn, long now) {
        Component line = messages.get().game(switchedOn ? "war-advantage-on" : "war-advantage-off");
        if (PlainTextComponentSerializer.plainText().serialize(line).isBlank()) {
            return;
        }
        player.sendActionBar(line);
        String key = player.getUniqueId() + (switchedOn ? ":on" : ":off");
        Long last = chatted.get(key);
        if (last == null || now - last >= CHAT_EVERY) {
            chatted.put(key, now);
            player.sendMessage(line);
        }
    }
}
