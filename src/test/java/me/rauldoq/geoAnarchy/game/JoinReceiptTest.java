package me.rauldoq.geoAnarchy.game;

import me.rauldoq.geoAnarchy.storage.Database;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import static org.junit.jupiter.api.Assertions.*;

class JoinReceiptTest {
    @Test
    void lateDeliveryAcknowledgesOnlyTheLinesActuallyShown(@TempDir Path folder) throws Exception {
        UUID player = UUID.randomUUID();
        try (Database db = new Database(folder.resolve("receipts.db"))) {
            db.log(player, "first", 1);
            var sent = new CompletableFuture<Long>();
            long last = db.unseen(player).getFirst().id();
            var delivery = JoinListener.deliver(db, Runnable::run, player, lines -> sent);
            assertFalse(delivery.isDone());
            db.log(player, "later", 2);
            sent.complete(last);
            delivery.join();
            assertEquals("later", db.unseen(player).getFirst().text());
            JoinListener.deliver(db, Runnable::run, player, lines -> CompletableFuture.completedFuture(0L)).join();
            assertEquals(1, db.unseen(player).size(), "lost session leaves the undelivered receipt pending");
        }
    }
}
