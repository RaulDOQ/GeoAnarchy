package me.rauldoq.geoAnarchy.game;

import me.rauldoq.geoAnarchy.storage.Database;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class JoinReceiptTest {
    @Test
    void lateDeliveryAcknowledgesOnlyTheLinesActuallyShown(@TempDir Path folder) throws Exception {
        UUID player = UUID.randomUUID();
        try (Database db = new Database(folder.resolve("receipts.db"))) {
            db.log(player, "first", 1);
            assertThrows(IllegalStateException.class, () -> JoinListener.deliver(db, player, lines -> {
                throw new IllegalStateException("delivery failed");
            }));
            assertEquals(1, db.unseen(player).size());
            JoinListener.deliver(db, player, lines -> {
                assertEquals(lines, db.unseen(player), "receipts are unread until delivered");
                db.log(player, "later", 2);
            });
            assertEquals("later", db.unseen(player).getFirst().text());
        }
    }
}
