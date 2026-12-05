package me.rauldoq.geoAnarchy.country;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StyledNamesTest {

    @Test
    void aSolidNameIsLeftToLands() {
        assertNull(StyledNames.parse("<dark_red><b>Terra Nova"));
        assertNull(StyledNames.parse("<gold>Terra <aqua>Nova"));
        assertNull(StyledNames.parse("Terra Nova"));
    }

    @Test
    void aGradientGoesToLandsInItsFirstColourWithItsStyles() {
        StyledNames.Name name = StyledNames.parse("<gradient:#aa0000:red><b>Terra Nova");
        assertEquals("Terra Nova", name.plain());
        assertEquals("<#aa0000><b>Terra Nova", name.lands());
        // every letter its own colour, bold again after each one (a colour code ends the styles)
        assertTrue(name.baked().startsWith("&x&a&a&0&0&0&0&lT&x&"), name.baked());
        assertTrue(name.baked().endsWith("&x&f&f&5&5&5&5&la"), name.baked());
    }

    @Test
    void severalPartsEachKeepTheirOwnColourAndStyles() {
        // as the website's tool writes it: closed tags between parts, the last part's left open
        StyledNames.Name name = StyledNames.parse("<gradient:gold:#123456><i>Terra</i></gradient><aqua> Nova");
        assertEquals("Terra Nova", name.plain());
        assertEquals("<gold><i>Terra</i><aqua> Nova", name.lands());
        assertTrue(name.baked().startsWith("&x&f&f&a&a&0&0&oT"), name.baked());
        assertTrue(name.baked().contains("&x&1&2&3&4&5&6&oa"), name.baked());
        assertTrue(name.baked().endsWith("&b Nova"), name.baked());

        StyledNames.Name rainbow = StyledNames.parse("<white>Rei <rainbow><b>Arco</b></rainbow><gradient:green:blue>Íris");
        assertEquals("Rei ArcoÍris", rainbow.plain());
        assertEquals("<white>Rei <#ff0000><b>Arco</b><green>Íris", rainbow.lands());
        assertTrue(rainbow.baked().startsWith("&fRei &x&f&f&0&0&0&0&lA"), rainbow.baked());
    }

    @Test
    void aGradientCountsOnlyWhileLandsKeepsTheSameName(@TempDir File dir) {
        File file = new File(dir, "country-names.yml");
        StyledNames names = new StyledNames(file, Logger.getAnonymousLogger());
        names.keep("01ABC", "Terra Nova", "&x&a&a&0&0&0&0T");
        assertEquals("&x&a&a&0&0&0&0T", new StyledNames(file, Logger.getAnonymousLogger()).get("01ABC", "Terra Nova"));
        assertNull(names.get("01ABC", "Terra Velha"));
        assertNull(names.get("01ABC", "Terra Nova"));
        assertNull(new StyledNames(file, Logger.getAnonymousLogger()).get("01ABC", "Terra Nova"));
    }
}
