package me.rauldoq.geoAnarchy.game;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VipOrdersTest {

    @Test
    void aDeliveryIsGivenOnceAndTheRecordSurvivesARestart(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("GeoAnarchy").resolve("vip-orders.yml");
        VipOrders orders = new VipOrders(file);

        assertTrue(orders.claim("cc1813415", "Ana ultra 1"), "the first time it is given");
        assertFalse(orders.claim("cc1813415", "Ana ultra 1"), "the same delivery again gives nothing");
        assertTrue(orders.claim("cc1813416", "Ana ultra 1"), "a second purchase has its own ID and adds up");

        VipOrders afterRestart = new VipOrders(file);
        assertFalse(afterRestart.claim("cc1813415", "Ana ultra 1"), "still made after a restart");
        assertFalse(afterRestart.claim("cc1813416", "Ana ultra 1"));
        assertTrue(afterRestart.claim("cc-teste-1", "Ana geoplus 1"));
    }

    @Test
    void anUnreadableFileGivesNothing(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("vip-orders.yml");
        Files.writeString(file, "cc1: [broken\n");
        assertThrows(IOException.class, () -> new VipOrders(file).claim("cc2", "Ana ultra 1"));
    }

    @Test
    void idsAreShortPlainWords() {
        assertTrue(VipOrders.validId("cc1813415"));
        assertTrue(VipOrders.validId("cc-teste_1"));
        assertFalse(VipOrders.validId("cc1.2"), "a dot would be a path in the file");
        assertFalse(VipOrders.validId(""));
        assertFalse(VipOrders.validId(null));
        assertFalse(VipOrders.validId("x".repeat(65)));
    }
}
