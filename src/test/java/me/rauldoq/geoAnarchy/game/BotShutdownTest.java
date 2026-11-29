package me.rauldoq.geoAnarchy.game;

import me.rauldoq.geoAnarchy.bot.Bot;
import net.dv8tion.jda.api.JDA;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;

class BotShutdownTest {
    @Test
    void slowShutdownIsForcedAndWaitedForAgain() {
        List<String> calls = new ArrayList<>();
        JDA client = (JDA) Proxy.newProxyInstance(JDA.class.getClassLoader(), new Class<?>[]{JDA.class},
                (proxy, method, args) -> {
                    calls.add(method.getName());
                    return method.getName().equals("awaitShutdown") ? calls.size() == 4 : null;
                });
        Bot.stopClient(client, java.util.logging.Logger.getAnonymousLogger());
        assertEquals(List.of("shutdown", "awaitShutdown", "shutdownNow", "awaitShutdown"), calls);
    }
}
