package me.rauldoq.geoAnarchy.bot;

import me.rauldoq.geoAnarchy.config.Messages;
import me.rauldoq.geoAnarchy.config.Settings;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** t136 /feedback: the score and the text, the Discord post, its channel, and that it pings nobody. */
class FeedbackTest {

    private static final Messages TEXTS =
            new Messages(YamlConfiguration.loadConfiguration(new File("src/main/resources/messages.yml")), null);

    private static void refused(String typed, String problem) {
        assertEquals(problem, Feedback.parse(typed).problem(), "\"" + typed + "\"");
    }

    @Test
    void aScoreFrom0To10ComesFirstOrNothingIsSent() {
        for (String typed : new String[]{"", "   ", "abc", "abc gostei", "11 gostei", "-1 ruim", "8.5 bom", "8,5 bom",
                "100 top", "010 top", "dez muito bom", "8/10 bom"}) {
            refused(typed, "feedback-usage");
            assertEquals(-1, Feedback.parse(typed).score(), typed);
        }
    }

    @Test
    void aScoreWithoutTextAsksForTheComment() {
        refused("8", "feedback-no-text");
        refused(" 0   ", "feedback-no-text");
        assertEquals(8, Feedback.parse("8").score());
    }

    @Test
    void everythingAfterTheScoreIsTheText() {
        Feedback.Note note = Feedback.parse("3 nao gostei do servidor");
        assertEquals(new Feedback.Note(3, "nao gostei do servidor", null), note);
        assertEquals(new Feedback.Note(10, "muito  bom", null), Feedback.parse("  10  muito  bom "));
        assertEquals(new Feedback.Note(0, "ruim", null), Feedback.parse("0 ruim"));
        assertEquals(new Feedback.Note(5, "ok", null), Feedback.parse("05 ok"));
    }

    @Test
    void aTextOverTheLimitIsRefusedNotCut() {
        assertEquals(null, Feedback.parse("7 " + "a".repeat(Feedback.MAX_LENGTH)).problem());
        Feedback.Note tooLong = Feedback.parse("7 " + "a".repeat(Feedback.MAX_LENGTH + 1));
        assertEquals("feedback-too-long", tooLong.problem());
        assertEquals(Feedback.MAX_LENGTH + 1, tooLong.text().length(), "kept whole, only refused");
    }

    @Test
    void theDiscordPostHasTheNameTimeScoreAndText() {
        // 03:30 UTC = 00:30 in São Paulo
        String post = Feedback.post(TEXTS, "TestAna", Instant.parse("2026-12-05T03:30:00Z"),
                Feedback.parse("3 nao gostei do servidor"));
        assertEquals("⭐ **Avaliação** de **TestAna** · 05/12 00:30\nNota: **3/10**\nComentário: nao gostei do servidor", post);
        System.out.println("t136 Discord post for \"/feedback 3 nao gostei do servidor\" by TestAna at 05/12 00:30:\n" + post);
    }

    @Test
    void playerTextCannotFormatOrFillInOtherValues() {
        String post = Feedback.post(TEXTS, "_Ana_", Instant.parse("2026-12-05T03:30:00Z"),
                Feedback.parse("1 **lixo** @everyone {player} {score}"));
        assertTrue(post.contains("**\\_Ana\\_**"), post);
        assertTrue(post.endsWith("Comentário: \\*\\*lixo\\*\\* @everyone {player} {score}"), post);
    }

    @Test
    void everyGameTextIsShipped() {
        for (String key : new String[]{"usage", "no-text", "too-long", "wait", "sent", "not-sent"}) {
            assertTrue(TEXTS.has("game.feedback-" + key), key);
        }
        String comandos = YamlConfiguration.loadConfiguration(new File("src/main/resources/messages.yml")).getString("game.comandos");
        assertTrue(comandos.contains("<click:suggest_command:'/feedback '>") && comandos.contains("<click:suggest_command:'/avaliar '>"));
    }

    @Test
    void theChannelIsBuiltInWhenTheServerFileLacksIt() {
        YamlConfiguration shipped = YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml"));
        YamlConfiguration live = new YamlConfiguration();
        live.set("discord.channels.reports", 1L);
        live.setDefaults(shipped);
        assertEquals(1578608100422717500L, Settings.load(live).feedbackChannel());
        assertEquals(1578608100422717500L, Settings.load(new YamlConfiguration()).feedbackChannel());
        live.set("discord.channels.feedback", 0);
        assertEquals(0, Settings.load(live).feedbackChannel(), "0 = off");
        live.set("discord.channels.feedback", "1234");
        assertEquals(1234, Settings.load(live).feedbackChannel());
    }

    @Test
    void thePostAllowsNoMentions() {
        List<Object> allowed = new ArrayList<>();
        MessageCreateAction action = (MessageCreateAction) Proxy.newProxyInstance(MessageCreateAction.class.getClassLoader(),
                new Class<?>[]{MessageCreateAction.class}, (proxy, method, args) -> {
                    if (method.getName().equals("setAllowedMentions")) {
                        allowed.add(args[0]);
                        return proxy;
                    }
                    return null;
                });
        TextChannel channel = (TextChannel) Proxy.newProxyInstance(TextChannel.class.getClassLoader(),
                new Class<?>[]{TextChannel.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "sendMessage" -> action;
                    case "getId" -> "1";
                    default -> null;
                });
        assertTrue(Bot.post(channel, "@everyone", Logger.getAnonymousLogger()));
        assertEquals(1, allowed.size());
        assertTrue(((Collection<?>) allowed.get(0)).isEmpty(), "no @everyone, @here, role or user pings");
    }
}
