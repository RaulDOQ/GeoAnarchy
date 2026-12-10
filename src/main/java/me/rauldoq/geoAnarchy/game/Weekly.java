package me.rauldoq.geoAnarchy.game;

import me.rauldoq.geoAnarchy.GeoAnarchy;
import me.rauldoq.geoAnarchy.config.Messages;
import me.rauldoq.geoAnarchy.country.Countries;
import me.rauldoq.geoAnarchy.game.Week.Place;
import me.rauldoq.geoAnarchy.game.Week.Score;
import net.dv8tion.jda.api.utils.MarkdownSanitizer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.LongSupplier;
import java.util.logging.Level;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * The weekly rankings of /ranks: this week's skill XP, sales to the market, time played and kills, and the
 * countries' level, chunks and wars won this week. On Monday at 00:00 (São Paulo) the week ends: the bot posts the
 * result in the rankings channel, everyone in the first three places of a player ranking gets that ranking's tag in
 * GeoUltra ("top-semana-xp"...) until the next Monday, and a new week begins.
 * <p>
 * A week's gain is the number now minus the number when the week began. Those numbers, when the week began and the
 * tags given are kept in geoanarchy.db (table weekly), so the daily restart changes nothing. Where the numbers come
 * from: GeoSkills' own skills.db (it saves every two minutes), GeoEconomy's record of every sale, {@link Ranks} for
 * time and kills, GeoCountries for the countries. Server thread only, except reading the two files.
 */
public final class Weekly {

    /** The player rankings, in the order shown. */
    static final List<String> PLAYERS = List.of("xp", "vendas", "tempo", "kills");
    /** The country rankings. They give no tag. */
    static final List<String> COUNTRIES = List.of("nivel", "chunks", "guerras");
    /** Counted from each one's number when the week began. Sales count from their own dates; levels and chunks are as they are now. */
    private static final List<String> FROM_START = List.of("xp", "tempo", "kills", "guerras");
    /** GeoUltra's tag for a player ranking is this plus its name: "top-semana-xp". */
    static final String TAG = "top-semana-";
    private static final Pattern MILESTONE = Pattern.compile("skill-([a-z]+)-(\\d{1,6})");
    private static final Locale BRAZIL = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM").withZone(Week.ZONE);
    private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(Week.ZONE);
    private static final String[] MEDALS = {"🥇", "🥈", "🥉"};
    /** After a start, the week does not end before this: the bot needs a moment to connect. */
    private static final long SETTLE_MILLIS = 120_000L;
    /** After a failed read, wait this long before trying again. */
    private static final long RETRY_MILLIS = 300_000L;

    /** What /ranks shows: each ranking's podium, and when the week ends. */
    private record View(Map<String, List<Place>> places, long end) {
    }

    private record Read(Map<UUID, Long> xp, Map<UUID, Long> sold) {
    }

    private final GeoAnarchy plugin;
    private final Ranks ranks;
    private final LongSupplier clock;
    private final long enabledAt;

    // The week, as it is saved in geoanarchy.db.
    private long start;
    /** False only on a new database until the first read: its numbers are then where the week starts. */
    private boolean seeded;
    /** Ranking to id to the number it had when the week began. */
    private final Map<String, Map<String, Long>> atStart = new HashMap<>();
    /** The tags given when the week began, as "ranking.uuid". */
    private Set<String> tags = new HashSet<>();

    private boolean busy;
    private boolean endNow;
    private long nextRefresh;
    private long quietUntil;
    private volatile View view;

    public Weekly(GeoAnarchy plugin, Ranks ranks, LongSupplier clock) {
        this.plugin = plugin;
        this.ranks = ranks;
        this.clock = clock;
        this.enabledAt = clock.getAsLong();
        Map<String, Long> rows = plugin.database().weekly();
        rows.forEach((key, value) -> {
            String[] part = key.split("\\.", 3);
            if (part.length == 3 && part[0].equals("base")) {
                atStart.computeIfAbsent(part[1], ranking -> new HashMap<>()).put(part[2], value);
            } else if (part.length == 3 && part[0].equals("tag")) {
                tags.add(part[1] + "." + part[2]);
            }
        });
        seeded = rows.containsKey("seeded");
        if (rows.containsKey("start")) {
            start = rows.get("start");
        } else {
            // the first week (a new database): it starts now
            start = enabledAt;
            plugin.database().saveWeekly(Map.of("start", start), false);
        }
        long channel = plugin.settings().rankingsChannel();
        plugin.getLogger().info("Weekly rankings: this week began " + MOMENT.format(java.time.Instant.ofEpochMilli(start))
                + " and ends " + MOMENT.format(java.time.Instant.ofEpochMilli(Week.end(start))) + " (São Paulo). Discord channel: "
                + (channel == 0 ? "none (discord.channels.rankings is 0)" : channel) + ".");
    }

    /** Every minute: ends the week when it is time, and every few minutes works the rankings out again for /ranks. */
    public void tick() {
        long now = clock.getAsLong();
        boolean end = (endNow || now >= Week.end(start)) && now - enabledAt >= SETTLE_MILLIS;
        // nothing before everyone who ever joined has been read once: the week's numbers need all of them
        if (busy || now < quietUntil || !ranks.get().complete() || (!end && now < nextRefresh)) {
            return;
        }
        busy = true;
        nextRefresh = now + plugin.settings().ranksRefreshMinutes() * 60_000L;
        try {
            ranks.readOnline();
            Map<UUID, Ranks.Stats> vanilla = ranks.snapshot();
            List<Countries.Standing> countries = plugin.countries().standings();
            Plugin skills = Bukkit.getPluginManager().getPlugin("GeoSkills");
            Path file = skills == null ? null : skills.getDataFolder().toPath().resolve("skills.db");
            CompletableFuture.supplyAsync(() -> readSkills(file), task -> Bukkit.getScheduler().runTaskAsynchronously(plugin, task))
                    .thenCombine(plugin.economy().soldSince(start), Read::new)
                    .whenComplete((read, error) -> plugin.onMain(() -> {
                        if (error != null) {
                            failed(error);
                        } else {
                            finish(read, vanilla, countries, end);
                        }
                        return null;
                    }));
        } catch (RuntimeException error) {
            failed(error);
        }
    }

    private void failed(Throwable error) {
        plugin.getLogger().log(Level.WARNING, "Could not work out the weekly rankings; trying again in 5 minutes.", error);
        quietUntil = clock.getAsLong() + RETRY_MILLIS;
        busy = false;
    }

    /** /geoanarchy semana: ends the week now (the next minute, once everyone is counted). */
    public void endNow() {
        endNow = true;
        quietUntil = 0;
        tick();
    }

    private void finish(Read read, Map<UUID, Ranks.Stats> vanilla, List<Countries.Standing> countries, boolean end) {
        try {
            Map<String, Map<String, Long>> numbers = new HashMap<>();
            Stream.concat(PLAYERS.stream(), COUNTRIES.stream()).forEach(ranking -> numbers.put(ranking, new HashMap<>()));
            Map<String, String> names = new HashMap<>();
            Map<String, String> levels = new HashMap<>();
            vanilla.forEach((id, stats) -> {
                names.put(id.toString(), stats.name());
                numbers.get("tempo").put(id.toString(), stats.playTicks());
                numbers.get("kills").put(id.toString(), stats.kills());
            });
            read.xp().forEach((id, xp) -> numbers.get("xp").put(id.toString(), xp));
            read.sold().forEach((id, cents) -> numbers.get("vendas").put(id.toString(), cents));
            for (Countries.Standing country : countries) {
                names.put(country.id(), country.name());
                levels.put(country.id(), (country.levelName().isEmpty() ? "nível " + country.level() : country.levelName())
                        + ", " + number(country.chunks()) + " chunks");
                // the level first, then the chunks: countries of the same level are told apart by their size
                numbers.get("nivel").put(country.id(), country.level() * 1_000_000L + Math.min(country.chunks(), 999_999));
                numbers.get("chunks").put(country.id(), (long) country.chunks());
                numbers.get("guerras").put(country.id(), (long) country.warsWon());
            }

            boolean ending = end;
            if (!seeded) {
                // A new database: the numbers now are where this first week starts. It can end from the next read.
                plugin.database().saveWeekly(startRows(numbers), false);
                atStart.clear();
                FROM_START.forEach(ranking -> atStart.put(ranking, new HashMap<>(numbers.get(ranking))));
                seeded = true;
                ending = false;
            }
            Map<String, List<Place>> places = new LinkedHashMap<>();
            for (String ranking : numbers.keySet()) {
                Map<String, Long> values = numbers.get(ranking);
                Map<String, Long> counted = FROM_START.contains(ranking)
                        ? Week.gains(values, atStart.getOrDefault(ranking, Map.of())) : values;
                List<Score> scores = new ArrayList<>();
                counted.forEach((id, value) -> {
                    String name = value > 0 ? names.computeIfAbsent(id, Weekly::playerName) : null;
                    if (name != null) {
                        scores.add(new Score(id, name, value, shown(ranking, value, levels.get(id))));
                    }
                });
                places.put(ranking, Week.podium(scores));
            }
            if (ending) {
                endWeek(places, numbers);
                view = new View(Map.of(), Week.end(start));
                nextRefresh = 0;
            } else {
                view = new View(places, Week.end(start));
            }
            busy = false;
        } catch (RuntimeException error) {
            failed(error);
        }
    }

    private void endWeek(Map<String, List<Place>> places, Map<String, Map<String, Long>> numbers) {
        long now = clock.getAsLong();
        long began = start;
        Set<String> won = new LinkedHashSet<>();
        for (String ranking : PLAYERS) {
            Week.winners(places.get(ranking)).forEach(id -> won.add(ranking + "." + id));
        }
        // The new week is saved first: if that fails, nothing was posted or changed, and it is tried again later.
        Map<String, Long> rows = startRows(numbers);
        rows.put("start", now);
        won.forEach(tag -> rows.put("tag." + tag, 1L));
        plugin.database().saveWeekly(rows, true);
        Set<String> had = tags;
        start = now;
        tags = won;
        endNow = false;
        atStart.clear();
        for (String ranking : FROM_START) {
            atStart.put(ranking, new HashMap<>(numbers.get(ranking)));
        }

        // Last week's tags come off, this week's go on; whoever keeps a tag keeps it untouched.
        had.stream().filter(tag -> !won.contains(tag)).forEach(tag -> tag("tirar", tag));
        won.stream().filter(tag -> !had.contains(tag)).forEach(tag -> tag("dar", tag));
        String result = post(places, began, now);
        long channel = plugin.settings().rankingsChannel();
        plugin.bot().announce(channel, result);
        Messages texts = plugin.messages();
        Bukkit.getServer().sendMessage(texts.game("week-ended"));
        for (String ranking : PLAYERS) {
            for (Place place : places.get(ranking)) {
                for (Score score : place.who()) {
                    Player player = Bukkit.getPlayer(UUID.fromString(score.id()));
                    if (player != null) {
                        texts.send(player, "week-won", "rank", String.valueOf(place.rank()),
                                "ranking", texts.text("rankings.name." + ranking));
                    }
                }
            }
        }
        // the result stays in the console log too, posted or not
        plugin.getLogger().info("Weekly rankings: the week that began " + MOMENT.format(java.time.Instant.ofEpochMilli(began))
                + " ended (" + (channel == 0 ? "no Discord channel" : plugin.bot().online() ? "posted in Discord channel " + channel
                : "the Discord bot is off: not posted") + "). Tags: " + won.size() + " given or kept, "
                + had.stream().filter(tag -> !won.contains(tag)).count() + " taken off.\n" + result);
    }

    /** The rows that start a week from these numbers: everyone's number now. Anyone not in them is new and starts from 0. */
    private static Map<String, Long> startRows(Map<String, Map<String, Long>> numbers) {
        Map<String, Long> rows = new HashMap<>();
        rows.put("seeded", 1L);
        for (String ranking : FROM_START) {
            numbers.get(ranking).forEach((id, value) -> rows.put("base." + ranking + "." + id, value));
        }
        return rows;
    }

    /** /geoultra tag dar|tirar (player) top-semana-(ranking), for a "ranking.uuid". */
    private void tag(String action, String tag) {
        int dot = tag.indexOf('.');
        String name = playerName(tag.substring(dot + 1));
        String command = "geoultra tag " + action + " " + name + " " + TAG + tag.substring(0, dot);
        if (name != null && Bukkit.getPluginManager().isPluginEnabled("GeoUltra")) {
            try {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
            } catch (RuntimeException error) {
                // one tag that fails must not stop the others, the post or the messages
                plugin.getLogger().log(Level.WARNING, "Weekly rankings: /" + command + " failed.", error);
            }
        }
    }

    /** The week's result for Discord, at most Discord's 2000 characters. */
    private String post(Map<String, List<Place>> places, long began, long ended) {
        Messages texts = plugin.messages();
        StringBuilder out = new StringBuilder(texts.text("rankings.title",
                "from", DAY.format(java.time.Instant.ofEpochMilli(began)), "to", DAY.format(java.time.Instant.ofEpochMilli(ended - 1))));
        for (String ranking : Stream.concat(PLAYERS.stream(), COUNTRIES.stream()).toList()) {
            if (ranking.equals(COUNTRIES.get(0))) {
                out.append("\n\n").append(texts.text("rankings.countries"));
            }
            List<String> shown = new ArrayList<>();
            for (Place place : places.get(ranking)) {
                shown.add(texts.text("rankings.place", "medal", MEDALS[place.rank() - 1],
                        "who", MarkdownSanitizer.escape(who(place)), "value", MarkdownSanitizer.escape(place.shown())));
            }
            out.append('\n').append(texts.text("rankings.line", "ranking", texts.text("rankings.name." + ranking),
                    "places", shown.isEmpty() ? texts.text("rankings.nobody") : String.join(texts.text("rankings.separator"), shown)));
        }
        out.append("\n\n").append(texts.text("rankings.footer"));
        return out.length() <= 2000 ? out.toString() : out.substring(0, 1997) + "...";
    }

    /** /ranks: this week's podiums. */
    public void show(CommandSender to) {
        Messages texts = plugin.messages();
        View current = view;
        if (current == null) {
            texts.send(to, "week-loading");
            return;
        }
        texts.send(to, "week-header", "left", left(current.end() - clock.getAsLong()));
        for (String ranking : Stream.concat(PLAYERS.stream(), COUNTRIES.stream()).toList()) {
            if (ranking.equals(COUNTRIES.get(0))) {
                texts.send(to, "week-countries");
            }
            Component line = texts.game("week-line", "ranking", texts.text("rankings.name." + ranking));
            List<Place> places = current.places().getOrDefault(ranking, List.of());
            if (places.isEmpty()) {
                line = line.append(texts.game("week-nobody"));
            }
            for (int i = 0; i < places.size(); i++) {
                Place place = places.get(i);
                line = line.append(texts.game(i == 0 ? "week-first" : "week-place", "rank", String.valueOf(place.rank()),
                        "who", who(place), "value", place.shown()));
            }
            to.sendMessage(line);
        }
        texts.send(to, "week-footer");
    }

    /**
     * /geoanarchy marco (player) (tag): GeoSkills runs it (its milestone-commands) when someone reaches level 500,
     * 1000 or 1500 of a skill, with that milestone's tag, "skill-mineracao-500". Posted in the rankings channel.
     * @return false if the tag is not a skill milestone
     */
    public boolean milestone(String player, String tag) {
        Matcher milestone = MILESTONE.matcher(tag);
        if (!milestone.matches()) {
            return false;
        }
        Messages texts = plugin.messages();
        String skill = milestone.group(1);
        String text = texts.text("rankings.milestone", "player", MarkdownSanitizer.escape(player),
                "level", number(Long.parseLong(milestone.group(2))),
                "skill", texts.has("discord.rankings.skill." + skill) ? texts.text("rankings.skill." + skill) : skill);
        long channel = plugin.settings().rankingsChannel();
        plugin.bot().announce(channel, text);
        plugin.getLogger().info("Skill milestone" + (channel != 0 && plugin.bot().online() ? " posted in Discord: " : " (not posted): ") + text);
        return true;
    }

    /**
     * Everyone's skill XP, all skills together, from GeoSkills' own file. Opened read only: this never writes to it.
     * Empty without GeoSkills.
     */
    static Map<UUID, Long> readSkills(Path file) {
        Map<UUID, Long> xp = new HashMap<>();
        if (file == null || !Files.exists(file)) {
            return xp;
        }
        Properties readOnly = new Properties();
        readOnly.setProperty("open_mode", "1");
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file.toAbsolutePath(), readOnly);
             Statement query = connection.createStatement();
             ResultSet rows = query.executeQuery("SELECT player, SUM(xp) FROM xp GROUP BY player")) {
            while (rows.next()) {
                xp.put(UUID.fromString(rows.getString(1)), rows.getLong(2));
            }
        } catch (SQLException error) {
            throw new IllegalStateException("Could not read " + file, error);
        }
        return xp;
    }

    private String shown(String ranking, long value, String level) {
        return switch (ranking) {
            case "xp" -> number(value) + " XP";
            case "vendas" -> plugin.economy().geos(value);
            case "tempo" -> (value >= 72_000 ? value / 72_000 + "h " : "") + value / 1_200 % 60 + "min";   // ticks: 20 a second
            case "nivel" -> level;
            default -> number(value);
        };
    }

    /** The names in a place: up to five, then "+3". */
    private static String who(Place place) {
        List<String> names = place.who().stream().map(Score::name).toList();
        return names.size() <= 5 ? String.join(", ", names) : String.join(", ", names.subList(0, 5)) + " +" + (names.size() - 5);
    }

    static String number(long value) {
        return String.format(BRAZIL, "%,d", value);
    }

    /** How long until the week ends: "3d 4h", "5h 12min", "12min". */
    static String left(long millis) {
        long minutes = Math.max(1, (millis + 59_999) / 60_000);
        long hours = minutes / 60;
        if (hours >= 24) {
            return hours / 24 + "d " + hours % 24 + "h";
        }
        return hours > 0 ? hours + "h " + minutes % 60 + "min" : minutes + "min";
    }

    private static String playerName(String id) {
        try {
            return Bukkit.getOfflinePlayer(UUID.fromString(id)).getName();
        } catch (IllegalArgumentException notAPlayer) {
            return null;
        }
    }
}
