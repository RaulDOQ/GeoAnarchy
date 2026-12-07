package me.rauldoq.geoAnarchy.country;

import me.angeschossen.lands.api.war.enums.WarTeam;
import me.rauldoq.geoAnarchy.config.Settings;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.entity.Skeleton;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.entity.Wolf;
import org.bukkit.entity.Zombie;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The war rules of LandsHook: who counts as a defender online, who is behind a hit, and who is an enemy. */
class WarRulesTest {

    private static final UUID ANA = UUID.randomUUID();
    private static final UUID BIA = UUID.randomUUID();
    private static final UUID CAIO = UUID.randomUUID();

    private static Country country(String name, UUID founder, UUID... citizens) {
        Set<UUID> members = new HashSet<>(List.of(citizens));
        members.add(founder);
        return new Country(name, name, founder, members);
    }

    /** A stand-in for a Bukkit entity: it only knows who shot it. */
    private static <T> T fake(Class<T> type, Object shooter) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) -> method.getName().equals("getShooter") || method.getName().equals("getSource")
                        ? shooter : null));
    }

    @Test
    void onlyTheDefendersOwnPeopleOnTheServerCount() {
        Country brasil = country("Brasil", ANA, BIA);
        assertEquals(0, LandsHook.membersOnline(List.of(brasil), List.of(CAIO)), "an outsider is not a defender");
        assertEquals(1, LandsHook.membersOnline(List.of(brasil), List.of(ANA, CAIO)), "the founder counts");
        assertEquals(2, LandsHook.membersOnline(List.of(brasil), List.of(ANA, BIA, CAIO)));
        // a nation: the people of all its countries, and whoever is in two of them counts once
        Country chile = country("Chile", CAIO, BIA);
        assertEquals(3, LandsHook.membersOnline(List.of(brasil, chile), List.of(ANA, BIA, CAIO)));
        assertEquals(1, LandsHook.membersOnline(List.of(brasil, chile), List.of(BIA)));
        assertEquals(0, LandsHook.membersOnline(List.of(brasil, chile), List.of()), "nobody is on the server");
    }

    @Test
    void theAttackerIsWhoeverStruckOrShot() {
        Player player = fake(Player.class, null);
        assertSame(player, LandsHook.attacker(player));
        assertSame(player, LandsHook.attacker(fake(Arrow.class, player)), "an arrow belongs to whoever shot it");
        assertSame(player, LandsHook.attacker(fake(Firework.class, player)), "and so does a crossbow's rocket");
        assertNull(LandsHook.attacker(fake(Arrow.class, fake(Skeleton.class, null))), "a skeleton's arrow");
        assertNull(LandsHook.attacker(fake(Arrow.class, null)), "a dispenser's arrow");
        assertNull(LandsHook.attacker(fake(Zombie.class, null)));
        assertSame(player, LandsHook.attacker(fake(AreaEffectCloud.class, player)), "a lingering potion's cloud");
        assertNull(LandsHook.attacker(fake(AreaEffectCloud.class, null)), "a cloud nobody threw");
        assertSame(player, LandsHook.attacker(fake(TNTPrimed.class, player)), "TNT belongs to whoever lit it");
        assertNull(LandsHook.attacker(fake(TNTPrimed.class, null)), "TNT a dispenser or redstone lit");
        assertSame(player, LandsHook.attacker(wolf(true, player)), "a tamed wolf's bite is its owner's");
        assertNull(LandsHook.attacker(wolf(false, null)), "a wild wolf");
    }

    @Test
    void shotsAndCloudsAreJudgedAtBothEnds() {
        assertTrue(LandsHook.shot(fake(Arrow.class, null)), "an arrow: where it lands and where its shooter stands");
        assertTrue(LandsHook.shot(fake(Firework.class, null)));
        assertTrue(LandsHook.shot(fake(ThrownPotion.class, null)), "a splash potion");
        assertTrue(LandsHook.shot(fake(AreaEffectCloud.class, null)), "a lingering potion's cloud");
        assertFalse(LandsHook.shot(fake(TNTPrimed.class, null)), "TNT counts where it explodes");
        assertFalse(LandsHook.shot(wolf(true, null)), "a pet where it bites");
        assertFalse(LandsHook.shot(fake(Player.class, null)), "a punch");
    }

    private static Wolf wolf(boolean tamed, Player owner) {
        return (Wolf) Proxy.newProxyInstance(Wolf.class.getClassLoader(), new Class<?>[]{Wolf.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "isTamed" -> tamed;
                    case "getOwner" -> owner;
                    default -> null;
                });
    }

    @Test
    void onlyOppositeSidesOfAWarAreEnemies() {
        assertTrue(LandsHook.enemies(WarTeam.ATTACKER, WarTeam.DEFENDER));
        assertTrue(LandsHook.enemies(WarTeam.DEFENDER, WarTeam.ATTACKER));
        assertFalse(LandsHook.enemies(WarTeam.ATTACKER, WarTeam.ATTACKER), "the same side");
        assertFalse(LandsHook.enemies(WarTeam.DEFENDER, WarTeam.NEUTRAL));
        assertFalse(LandsHook.enemies(WarTeam.NEUTRAL, WarTeam.ATTACKER));
        assertFalse(LandsHook.enemies(WarTeam.NEUTRAL, WarTeam.NEUTRAL), "two outsiders are not at war");
    }

    @Test
    void aLeadOfTheMarginOrLessIsADraw() {
        assertTrue(LandsHook.drawByMargin(5, 0, 10), "one capture");
        assertTrue(LandsHook.drawByMargin(0, 10, 10), "the defender's 10 points");
        assertFalse(LandsHook.drawByMargin(11, 0, 10), "11 points win");
        assertFalse(LandsHook.drawByMargin(15, 15, 10), "equal scores are left to Lands, which calls them a draw");
        assertFalse(LandsHook.drawByMargin(5, 0, 0), "margin 0: any lead wins");
    }

    @Test
    void aFileWithoutTheWarsSectionUsesTheShippedValues() throws Exception {
        Settings shipped = Settings.load(YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml")));
        assertEquals(2, shipped.warDeclareMinOnline());
        assertTrue(shipped.pvpOnlyInWar());
        assertEquals(10, shipped.warDrawMargin());
        assertEquals(10, Settings.load(new YamlConfiguration()).warDrawMargin(), "an old config.yml gets 10");

        YamlConfiguration old = new YamlConfiguration();
        old.loadFromString("alerts:\n  war-preparation-minutes: 60\n");
        assertEquals(2, Settings.load(old).warDeclareMinOnline());
        assertTrue(Settings.load(old).pvpOnlyInWar());

        YamlConfiguration off = new YamlConfiguration();
        off.loadFromString("wars:\n  declare-min-online: -3\n  pvp-only-in-war: false\n");
        assertEquals(0, Settings.load(off).warDeclareMinOnline(), "below zero is zero: no minimum");
        assertFalse(Settings.load(off).pvpOnlyInWar());
        assertTrue(shipped.warAllies(), "t76: allies fight by default");
        assertTrue(Settings.load(new YamlConfiguration()).warAllies(), "an old config.yml gets allies on");
        assertEquals(0, shipped.reportsChannel(), "t65: the relay is off until the channel is set");
    }
}
