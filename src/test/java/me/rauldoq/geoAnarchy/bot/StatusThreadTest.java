package me.rauldoq.geoAnarchy.bot;

import org.junit.jupiter.api.Test;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import static org.junit.jupiter.api.Assertions.*;

class StatusThreadTest {
    @Test void readsOnlinePlayersOnlyWhenTheGameThreadRunsItsTask() {
        Queue<Runnable> main = new ArrayDeque<>();
        List<String> calls = new ArrayList<>();
        Bot.publishStatus(read -> {
            var future = new CompletableFuture<String>();
            main.add(() -> future.complete(read.get()));
            return future;
        }, () -> { calls.add("snapshot"); return "online"; }, calls::add);
        assertTrue(calls.isEmpty());
        main.remove().run();
        assertEquals(List.of("snapshot", "online"), calls);
    }
}
