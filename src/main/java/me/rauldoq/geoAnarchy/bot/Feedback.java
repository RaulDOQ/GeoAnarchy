package me.rauldoq.geoAnarchy.bot;

import me.rauldoq.geoAnarchy.GeoAnarchy;
import me.rauldoq.geoAnarchy.config.Messages;
import me.rauldoq.geoAnarchy.game.Week;
import net.dv8tion.jda.api.utils.MarkdownSanitizer;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * t136 /feedback (or /avaliar) <0-10> <texto>: a player's rating of the server, posted in the staff's Discord channel
 * (discord.channels.feedback) with the name, the time in São Paulo, the score and the text. One per player every
 * 5 minutes. While the bot is off or the channel is 0 the player is told it was not sent, so nothing is lost silently.
 */
public final class Feedback {

    static final int MAX_LENGTH = 500;
    private static final long GAP_MILLIS = 5 * 60_000;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(Week.ZONE);

    /** The score (-1 = none or not 0 to 10), the text, and the game text explaining what is wrong (null = all good). */
    record Note(int score, String text, String problem) {
    }

    private Feedback() {
    }

    /** "3 nao gostei do servidor" = score 3, text "nao gostei do servidor". The score is a whole number from 0 to 10. */
    static Note parse(String typed) {
        String all = typed.strip();
        int space = all.indexOf(' ');
        String first = space < 0 ? all : all.substring(0, space);
        String text = space < 0 ? "" : all.substring(space + 1).strip();
        int score = first.matches("0?\\d|10") ? Integer.parseInt(first) : -1;
        String problem = score < 0 ? "feedback-usage" : text.isEmpty() ? "feedback-no-text"
                : text.length() > MAX_LENGTH ? "feedback-too-long" : null;
        return new Note(score, text, problem);
    }

    /** The Discord post. The text goes in last, so a "{name}" typed by the player stays as typed. */
    static String post(Messages texts, String player, Instant at, Note note) {
        return texts.text("feedback", "player", MarkdownSanitizer.escape(player), "time", TIME.format(at),
                "score", String.valueOf(note.score()), "text", MarkdownSanitizer.escape(note.text()));
    }

    public static void command(GeoAnarchy plugin, CommandSender sender, String label, String[] args) {
        Messages texts = plugin.messages();
        if (!(sender instanceof Player player)) {
            texts.send(sender, "players-only");
            return;
        }
        String command = label.toLowerCase(Locale.ROOT).endsWith("avaliar") ? "/avaliar" : "/feedback";
        Note note = parse(String.join(" ", args));
        if (note.problem() != null) {
            player.sendMessage(texts.game(note.problem(), "command", command, "score", String.valueOf(note.score()),
                            "max", String.valueOf(MAX_LENGTH), "length", String.valueOf(note.text().length()))
                    .clickEvent(ClickEvent.suggestCommand(command + " " + (note.score() < 0 ? "" : note.score() + " "))));
            return;
        }
        long channel = plugin.settings().feedbackChannel();
        if (channel == 0 || !plugin.bot().online()) {
            plugin.getLogger().warning("A /feedback from " + player.getName() + " was not sent: "
                    + (channel == 0 ? "discord.channels.feedback is 0." : "the Discord bot is off."));
            texts.send(player, "feedback-not-sent");
            return;
        }
        if (!plugin.alerts().allow("feedback:" + player.getUniqueId(), GAP_MILLIS)) {
            texts.send(player, "feedback-wait");
            return;
        }
        // false = refused before sending; Bot already logged why
        if (plugin.bot().announce(channel, post(texts, player.getName(), Instant.now(), note))) {
            texts.send(player, "feedback-sent");
            plugin.getLogger().info("Sent a /feedback from " + player.getName() + " (" + note.score() + "/10) to Discord.");
        } else {
            texts.send(player, "feedback-not-sent");
        }
    }
}
