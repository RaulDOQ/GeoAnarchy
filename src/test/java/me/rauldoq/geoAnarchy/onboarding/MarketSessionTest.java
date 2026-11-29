package me.rauldoq.geoAnarchy.onboarding;

import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.assertEquals;

class MarketSessionTest {
    @Test void successfulReadIsUsedOnlyOncePerSession() {
        var seen = new HashSet<UUID>();
        var player = UUID.randomUUID();
        var calls = new AtomicInteger();
        var completed = new AtomicInteger();
        Runnable check = () -> Newcomers.checkSaleOnce(seen, player, () -> {
            calls.incrementAndGet();
            return CompletableFuture.completedFuture(true);
        }, Runnable::run, () -> true, completed::incrementAndGet);
        check.run();
        check.run();
        assertEquals(1, calls.get());
        assertEquals(1, completed.get());
        seen.remove(player);
        check.run();
        assertEquals(2, calls.get());
    }
}
