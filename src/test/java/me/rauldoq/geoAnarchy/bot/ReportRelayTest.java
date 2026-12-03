package me.rauldoq.geoAnarchy.bot;

import me.rauldoq.geoAnarchy.config.Messages;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** /reportar to Discord: who was reported, and a channel the bot may not write in. */
class ReportRelayTest {

    private static String known(String word) {
        return word.equalsIgnoreCase("fulano") ? "Fulano" : null;
    }

    @Test
    void theFirstWordIsTheReportedPlayerWhenItIsAName() {
        assertArrayEquals(new String[]{"Fulano", "está voando"}, ReportRelay.split(" fulano  está voando ", ReportRelayTest::known));
        assertArrayEquals(new String[]{"Fulano", ""}, ReportRelay.split("Fulano", ReportRelayTest::known));
        assertArrayEquals(new String[]{null, "alguém está voando"}, ReportRelay.split("alguém está voando", ReportRelayTest::known));
    }

    @Test
    void theShippedDiscordTextHasEveryPart() {
        Messages texts = new Messages(YamlConfiguration.loadConfiguration(new File("src/main/resources/messages.yml")), null);
        String post = texts.text("report", "reporter", "Ana", "reported", "Beto", "reason", "voando",
                "world", "earth", "x", "1", "y", "64", "z", "-2");
        assertTrue(post.contains("Ana") && post.contains("Beto") && post.contains("voando") && post.contains("earth 1, 64, -2")
                && !post.contains("{"), post);
        assertTrue(texts.has("game.report-wait"));
    }

    /** A text channel that refuses: before sending (JDA's permission check) or after (Discord's answer). */
    private static TextChannel refusing(boolean before) {
        Object[] action = new Object[1];
        action[0] = Proxy.newProxyInstance(loader(TextChannel.class), new Class<?>[]{
                net.dv8tion.jda.api.requests.restaction.MessageCreateAction.class}, (proxy, method, args) -> switch (method.getName()) {
            case "setAllowedMentions" -> proxy;
            case "queue" -> {
                @SuppressWarnings("unchecked") Consumer<Throwable> failure = (Consumer<Throwable>) args[1];
                failure.accept(new IllegalStateException("Missing Permissions"));
                yield null;
            }
            default -> null;
        });
        return (TextChannel) Proxy.newProxyInstance(loader(TextChannel.class), new Class<?>[]{TextChannel.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "sendMessage" -> {
                        if (before) {
                            throw new IllegalStateException("Cannot perform action due to a lack of Permission. Missing permission: MESSAGE_SEND");
                        }
                        yield action[0];
                    }
                    case "getId" -> "123456789012345678";
                    case "getIdLong" -> 123456789012345678L;
                    default -> null;
                });
    }

    private static ClassLoader loader(Class<?> type) {
        return type.getClassLoader();
    }

    @Test
    void aChannelTheBotMayNotWriteInGivesOneWarningAndNoError() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        List<String> warnings = new ArrayList<>();
        log.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                warnings.add(record.getMessage());
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });
        Bot.post(refusing(true), "denúncia", log);
        Bot.post(refusing(false), "denúncia", log);
        assertEquals(2, warnings.size(), "one line each");
        assertTrue(warnings.get(0).contains("123456789012345678") && warnings.get(0).contains("Send Messages"), warnings.get(0));
    }
}
