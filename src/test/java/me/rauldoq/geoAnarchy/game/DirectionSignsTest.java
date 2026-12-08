package me.rauldoq.geoAnarchy.game;

import me.rauldoq.geoAnarchy.country.Countries;
import me.rauldoq.geoAnarchy.country.Country;
import org.junit.jupiter.api.Test;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** t179: the direction and distance maths, the "[name]" line and the name lookup of the direction signs. */
class DirectionSignsTest {

    private static DirectionSigns signs(Countries countries) throws IOException {
        return new DirectionSigns(() -> null, () -> countries,
                new FileInputStream("src/main/resources/lugares.txt"));
    }

    @Test
    void eightDirectionsNorthIsMinusZ() {
        assertEquals("↑ norte", DirectionSigns.lines(0, -100)[0]);
        assertEquals("↗ nordeste", DirectionSigns.lines(100, -100)[0]);
        assertEquals("→ leste", DirectionSigns.lines(100, 0)[0]);
        assertEquals("↘ sudeste", DirectionSigns.lines(100, 100)[0]);
        assertEquals("↓ sul", DirectionSigns.lines(0, 100)[0]);
        assertEquals("↙ sudoeste", DirectionSigns.lines(-100, 100)[0]);
        assertEquals("← oeste", DirectionSigns.lines(-100, 0)[0]);
        assertEquals("↖ noroeste", DirectionSigns.lines(-100, -100)[0]);
        // the edges between two words: 22.4° east of north is still north, 22.6° is north-east
        assertEquals("↑ norte", DirectionSigns.lines(Math.tan(Math.toRadians(22.4)) * 1000, -1000)[0]);
        assertEquals("↗ nordeste", DirectionSigns.lines(Math.tan(Math.toRadians(22.6)) * 1000, -1000)[0]);
        assertEquals("↑ norte", DirectionSigns.lines(-Math.tan(Math.toRadians(22.4)) * 1000, -1000)[0]);
    }

    @Test
    void distanceStraightRoundedToTenWithBrazilianDots() {
        assertEquals("1.240 blocos", DirectionSigns.lines(1000, 733)[1]);     // 1239,8
        assertEquals("500 blocos", DirectionSigns.lines(300, 400)[1]);
        assertEquals("10 blocos", DirectionSigns.lines(1, 1)[1]);              // never "0 blocos"
        assertEquals("20.600 blocos", DirectionSigns.lines(-20600, 0)[1]);
        assertEquals("1.000.000 blocos", DirectionSigns.lines(0, 1_000_000)[1]);
    }

    @Test
    void onlyAWholeBracketedLineCounts() {
        assertEquals("Lisboa", DirectionSigns.bracketed("[Lisboa]"));
        assertEquals("Lisboa", DirectionSigns.bracketed("  [Lisboa] "));
        assertNull(DirectionSigns.bracketed("Lisboa"));
        assertNull(DirectionSigns.bracketed("[Lisboa"));
        assertNull(DirectionSigns.bracketed("[]"));
        assertNull(DirectionSigns.bracketed(null));
    }

    @Test
    void namesCompareWithoutCaseAccentsSpacesOrColours() {
        assertEquals("saopaulo", DirectionSigns.key("São Paulo"));
        assertEquals("saopaulo", DirectionSigns.key("SAO PAULO"));
        assertEquals("cidadedomexico", DirectionSigns.key("CidadeDoMéxico"));
        assertEquals("terranova", DirectionSigns.key("&4Terra §bNova"));
        assertEquals("terranova", DirectionSigns.key("<gradient:red:blue>Terra</gradient> Nova"));
    }

    @Test
    void theSixtyTwoCapitalsAreKnown() throws IOException {
        DirectionSigns signs = signs(Countries.NONE);
        assertArrayEquals(new int[]{-936, -3965}, signs.find("lisboa", null));
        assertArrayEquals(new int[]{-936, -3965}, signs.find("LISBOA", null));
        assertArrayEquals(new int[]{-4775, 2412}, signs.find("Sao Paulo", null));
        assertArrayEquals(new int[]{-10151, -1990}, signs.find("Cidade do México", null));
        assertNull(signs.find("Atlântida", null));
        assertNull(signs.find("!!", null));
        assertEquals(62, DirectionSigns.read(new FileInputStream("src/main/resources/lugares.txt")).size());
    }

    @Test
    void aPlayerCountryWinsOverACapitalOfTheSameName() throws IOException {
        Country lisboa = new Country("c1", "&6Lisboa", UUID.randomUUID(), Set.of());
        Country noLand = new Country("c2", "Paris", UUID.randomUUID(), Set.of());
        Countries hook = new Countries() {
            public boolean available() { return true; }
            public List<Country> of(UUID player) { return List.of(); }
            public Optional<Status> status(String countryId) { return Optional.empty(); }
            public boolean canDeposit(String countryId, UUID player) { return false; }
            public boolean addToBank(String countryId, double amount) { return false; }
            public Optional<String> coloredName(UUID player) { return Optional.empty(); }
            public List<Country> all() { return List.of(lisboa, noLand); }
            public Optional<int[]> home(String id, org.bukkit.World world) {
                return id.equals("c1") ? Optional.of(new int[]{100, 200}) : Optional.empty();
            }
        };
        DirectionSigns signs = signs(hook);
        assertArrayEquals(new int[]{100, 200}, signs.find("[lisboa]".substring(1, 7), null));
        // a country with no land in this world doesn't hide the capital
        assertArrayEquals(new int[]{241, -5003}, signs.find("Paris", null));
    }
}
