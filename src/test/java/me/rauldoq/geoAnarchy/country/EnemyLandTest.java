package me.rauldoq.geoAnarchy.country;

import me.angeschossen.lands.api.applicationframework.util.ULID;
import me.angeschossen.lands.api.land.Land;
import me.angeschossen.lands.api.memberholder.MemberHolder;
import me.angeschossen.lands.api.nation.Nation;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** t146 /ec: whose land is a war side's own ground (the side itself, or a country of the nation that is the side). */
class EnemyLandTest {

    private static <T> T fake(Class<T> type, ULID id, Nation nation) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) ->
                switch (method.getName()) {
                    case "getULID" -> id;
                    case "getNation" -> nation;
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    default -> null;
                }));
    }

    private static ULID id() {
        return fake(ULID.class, null, null);
    }

    @Test
    void aSidesOwnCountryOrANationsCountry() {
        ULID brasil = id();
        ULID chile = id();
        ULID andes = id();
        MemberHolder brasilSide = fake(MemberHolder.class, brasil, null);
        assertTrue(LandsHook.belongs(brasilSide, fake(Land.class, brasil, null)), "the enemy country itself");
        assertFalse(LandsHook.belongs(brasilSide, fake(Land.class, chile, null)), "another country (an ally's too)");
        Nation nation = fake(Nation.class, andes, null);
        MemberHolder andesSide = fake(MemberHolder.class, andes, null);
        assertTrue(LandsHook.belongs(andesSide, fake(Land.class, chile, nation)), "a country of the enemy nation");
        assertFalse(LandsHook.belongs(brasilSide, fake(Land.class, chile, nation)));
    }
}
