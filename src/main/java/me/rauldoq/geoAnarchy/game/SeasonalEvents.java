package me.rauldoq.geoAnarchy.game;

import me.rauldoq.geoAnarchy.GeoAnarchy;
import me.rauldoq.geoAnarchy.config.Messages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.LongSupplier;
import java.util.logging.Level;

/**
 * t73: the seasonal events of eventos.yml (Natal, Carnaval, Festa Junina). While one runs: a line to everyone at its
 * start and end (and to whoever joins), a post in Discord, skill XP up through GeoSkills' own
 * {@code /skills admin boost <minutos> <porcentagem>}, and that year's event tag for everyone online during it through
 * GeoUltra's {@code geoultra tag dar <jogador> <tag>} (silent when the player already has it). The drink is only
 * named: its BreweryX recipe is brewable all year.
 * <p>
 * Checked every minute. The running event is saved in eventos-estado.yml, so the daily restart neither repeats nor
 * misses an announcement. Staff: /geoanarchy evento [nome iniciar|parar].
 */
public final class SeasonalEvents implements Listener {

    static final ZoneId ZONE = Week.ZONE;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM").withZone(ZONE);

    /** One event of eventos.yml. start and end: "12-20" (month-day) or "pascoa-51" (days from Easter); end inclusive. */
    record Event(String key, String name, String start, String end, String drink, String tag) {
    }

    /** One year's run of an event, from {@code start} (inclusive) to {@code end} (exclusive). */
    record Run(Event event, int year, long start, long end) {
        String id() {
            return event.key() + "-" + year;
        }
    }

    private final GeoAnarchy plugin;
    private final LongSupplier clock;
    private final File file;
    private final File stateFile;
    private long loadedAt = -1;
    private boolean enabled;
    private int bonus;
    private long channel;
    private List<Event> events = List.of();

    // What runs now, as saved in eventos-estado.yml.
    private String active;
    private int activeYear;
    private long activeEnd;
    /** The run staff stopped ("natal-2026"): it does not start again by itself in the same window. */
    private String stopped;

    public SeasonalEvents(GeoAnarchy plugin, LongSupplier clock) {
        this.plugin = plugin;
        this.clock = clock;
        this.file = new File(plugin.getDataFolder(), "eventos.yml");
        this.stateFile = new File(plugin.getDataFolder(), "eventos-estado.yml");
        if (!file.exists()) {
            plugin.saveResource(file.getName(), false);
        }
        YamlConfiguration state = YamlConfiguration.loadConfiguration(stateFile);
        active = state.getString("ativo");
        activeYear = state.getInt("ano");
        activeEnd = state.getLong("fim");
        stopped = state.getString("parado");
        load();
    }

    // ---- The calendar (no server needed) ----

    /** Easter Sunday of a year (the Gregorian computus). */
    static LocalDate easter(int year) {
        int a = year % 19, b = year / 100, c = year % 100, d = b / 4, e = b % 4, f = (b + 8) / 25, g = (b - f + 1) / 3;
        int h = (19 * a + b - d - g + 15) % 30, i = c / 4, k = c % 4, l = (32 + 2 * e + 2 * i - h - k) % 7;
        int m = (a + 11 * h + 22 * l) / 451, month = (h + l - 7 * m + 114) / 31, day = (h + l - 7 * m + 114) % 31 + 1;
        return LocalDate.of(year, month, day);
    }

    /** A date of eventos.yml in a year: "12-20" or "pascoa-51" / "pascoa+3". */
    static LocalDate day(String spec, int year) {
        String text = spec.trim().toLowerCase(Locale.ROOT);
        if (text.startsWith("pascoa")) {
            String offset = text.substring("pascoa".length()).replace("+", "").trim();
            return easter(year).plusDays(offset.isEmpty() ? 0 : Integer.parseInt(offset));
        }
        String[] monthDay = text.split("-");
        return LocalDate.of(year, Integer.parseInt(monthDay[0].trim()), Integer.parseInt(monthDay[1].trim()));
    }

    /** The event's run that starts in this year: from 00:00 of its first day to 24:00 of its last (São Paulo). */
    static Run run(Event event, int year) {
        LocalDate from = day(event.start(), year);
        LocalDate to = day(event.end(), year);
        if (to.isBefore(from)) {
            to = to.plusYears(1); // across New Year
        }
        return new Run(event, year, from.atStartOfDay(ZONE).toInstant().toEpochMilli(),
                to.plusDays(1).atStartOfDay(ZONE).toInstant().toEpochMilli());
    }

    /** The run going on at this moment (this year's, or last year's across New Year), or null. */
    static Run due(List<Event> events, long now) {
        int year = Instant.ofEpochMilli(now).atZone(ZONE).getYear();
        for (Event event : events) {
            for (int each : new int[]{year, year - 1}) {
                Run run = run(event, each);
                if (run.start() <= now && now < run.end()) {
                    return run;
                }
            }
        }
        return null;
    }

    /** This year's run, or next year's once this year's is over: what /geoanarchy evento shows. */
    static Run next(Event event, long now) {
        int year = Instant.ofEpochMilli(now).atZone(ZONE).getYear();
        Run run = run(event, year);
        return now < run.end() ? run : run(event, year + 1);
    }

    /** The GeoUltra tag of an event in a year: "natal-{ano}" becomes "natal-2026". */
    static String tag(Event event, int year) {
        return event.tag().replace("{ano}", String.valueOf(year));
    }

    /** Minutes from now to the end, rounded up, for /skills admin boost. */
    static long minutesLeft(long now, long end) {
        return Math.max(1, (end - now + 59_999) / 60_000);
    }

    // ---- The server side ----

    /** Reads eventos.yml again when it changed. A date that can't be read leaves that event out, with a warning. */
    private void load() {
        if (file.lastModified() == loadedAt) {
            return;
        }
        loadedAt = file.lastModified();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        enabled = yaml.getBoolean("ligado", true);
        bonus = Math.max(0, yaml.getInt("bonus-xp", 25));
        channel = yaml.getLong("discord-canal", 0);
        List<Event> read = new ArrayList<>();
        ConfigurationSection section = yaml.getConfigurationSection("eventos");
        for (String key : section == null ? List.<String>of() : section.getKeys(false)) {
            ConfigurationSection one = section.getConfigurationSection(key);
            if (one == null) {
                continue;
            }
            Event event = new Event(key.toLowerCase(Locale.ROOT), one.getString("nome", key), one.getString("inicio", ""),
                    one.getString("fim", ""), one.getString("bebida", ""), one.getString("tag", key + "-{ano}"));
            try {
                run(event, 2027);
                read.add(event);
            } catch (RuntimeException bad) {
                plugin.getLogger().warning("eventos.yml: the dates of " + key + " can't be read (\"" + event.start()
                        + "\" to \"" + event.end() + "\"); that event is off.");
            }
        }
        events = List.copyOf(read);
    }

    private Event find(String key) {
        return events.stream().filter(event -> event.key().equalsIgnoreCase(key)).findFirst().orElse(null);
    }

    /** Every minute: ends the running event when its time is up, and starts the one the calendar says. */
    public void tick() {
        try {
            load();
            long now = clock.getAsLong();
            Event running = active == null ? null : find(active);
            if (active != null && (running == null || now >= activeEnd)) {
                finish(running, false);
                running = null;
            }
            if (running != null) {
                keepBoost(now);
                return;
            }
            Run due = enabled ? due(events, now) : null;
            if (due != null && !due.id().equals(stopped)) {
                begin(due.event(), due.year(), due.end());
            }
        } catch (RuntimeException error) {
            plugin.getLogger().log(Level.WARNING, "Seasonal events: the minute's check failed.", error);
        }
    }

    private void begin(Event event, int year, long end) {
        active = event.key();
        activeYear = year;
        activeEnd = end;
        if ((event.key() + "-" + year).equals(stopped)) {
            stopped = null;
        }
        save();
        String[] values = values(event, year, end);
        Bukkit.getServer().sendMessage(plugin.messages().game("event-start", values));
        plugin.bot().announce(discordChannel(), plugin.messages().text("event.start", values));
        if (bonus > 0) {
            console("GeoSkills", "skills admin boost " + minutesLeft(clock.getAsLong(), end) + " " + bonus);
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            console("GeoUltra", "geoultra tag dar " + player.getName() + " " + tag(event, year));
        }
        plugin.getLogger().info("Seasonal event " + event.key() + "-" + year + " started; it ends "
                + DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(ZONE).format(Instant.ofEpochMilli(end)) + " (São Paulo).");
    }

    /** @param early staff stopped it: the boost stops too (at the natural end it runs out by itself) */
    private void finish(Event event, boolean early) {
        if (event != null) {
            String[] values = values(event, activeYear, activeEnd);
            Bukkit.getServer().sendMessage(plugin.messages().game("event-end", values));
            plugin.bot().announce(discordChannel(), plugin.messages().text("event.end", values));
        }
        if (early && bonus > 0) {
            console("GeoSkills", "skills admin boost parar");
        }
        plugin.getLogger().info("Seasonal event " + active + "-" + activeYear + " ended" + (early ? " (stopped by staff)." : "."));
        active = null;
        save();
    }

    /**
     * The boost lives in GeoSkills' boost.yml, which keeps it across restarts. Another boost (a store's) replaces it;
     * once that one is over, the event's is started again for the time left.
     */
    private void keepBoost(long now) {
        Plugin skills = Bukkit.getPluginManager().getPlugin("GeoSkills");
        if (bonus <= 0 || skills == null || !skills.isEnabled() || activeEnd - now < 120_000) {
            return;
        }
        long until = YamlConfiguration.loadConfiguration(new File(skills.getDataFolder(), "boost.yml")).getLong("until", 0);
        if (until < now) {
            console("GeoSkills", "skills admin boost " + minutesLeft(now, activeEnd) + " " + bonus);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Event running = active == null ? null : find(active);
            if (running == null || !player.isOnline()) {
                return;
            }
            console("GeoUltra", "geoultra tag dar " + player.getName() + " " + tag(running, activeYear));
            Component line = plugin.messages().game("event-join", values(running, activeYear, activeEnd));
            if (!PlainTextComponentSerializer.plainText().serialize(line).isBlank()) {
                player.sendMessage(line);
            }
        }, 200L);
    }

    /** /geoanarchy evento [nome iniciar|parar]: the list with the dates, or a start or stop by hand. */
    public void command(CommandSender sender, String[] args) {
        load();
        Messages texts = plugin.messages();
        long now = clock.getAsLong();
        if (args.length < 3) {
            texts.send(sender, "event-list-head");
            for (Event event : events) {
                Run run = next(event, now);
                boolean on = event.key().equals(active);
                texts.send(sender, "event-list-line", "key", event.key(), "event", event.name(),
                        "from", DAY.format(Instant.ofEpochMilli(run.start())), "to", DAY.format(Instant.ofEpochMilli(run.end() - 1)),
                        "year", String.valueOf(run.year()), "state", on ? PlainTextComponentSerializer.plainText()
                                .serialize(texts.game("event-list-on", "end", DAY.format(Instant.ofEpochMilli(activeEnd - 1)))) : "");
            }
            if (!enabled) {
                texts.send(sender, "event-off");
            }
            texts.send(sender, "event-usage");
            return;
        }
        Event event = find(args[1]);
        if (event == null) {
            texts.send(sender, "event-unknown", "key", args[1],
                    "keys", String.join(", ", events.stream().map(Event::key).toList()));
            return;
        }
        switch (args[2].toLowerCase(Locale.ROOT)) {
            case "iniciar" -> {
                if (active != null) {
                    finish(find(active), true);
                }
                // inside its dates: until their end; outside: as long as the event lasts, from now
                Run due = due(List.of(event), now);
                Run usual = run(event, Instant.ofEpochMilli(now).atZone(ZONE).getYear());
                long end = due != null ? due.end() : now + (usual.end() - usual.start());
                begin(event, due != null ? due.year() : usual.year(), end);
                texts.send(sender, "event-started", "event", event.name(), "end", DAY.format(Instant.ofEpochMilli(end - 1)));
            }
            case "parar" -> {
                if (!event.key().equals(active)) {
                    texts.send(sender, "event-not-running", "event", event.name());
                    return;
                }
                Run due = due(List.of(event), now);
                if (due != null && due.year() == activeYear) {   // a test outside the dates never blocks the real ones
                    stopped = event.key() + "-" + activeYear;
                }
                finish(event, true);
                texts.send(sender, "event-stopped", "event", event.name());
            }
            default -> texts.send(sender, "event-usage");
        }
    }

    /** The event keys, for tab completion. */
    public List<String> keys() {
        load();
        return events.stream().map(Event::key).toList();
    }

    private String[] values(Event event, int year, long end) {
        return new String[]{"event", event.name(), "end", DAY.format(Instant.ofEpochMilli(end - 1)),
                "xp", String.valueOf(bonus), "tag", event.name() + " " + year, "drink", event.drink()};
    }

    private long discordChannel() {
        return channel != 0 ? channel : plugin.settings().statusChannel();
    }

    /** A console command of another plugin, only while that plugin runs; one that fails never stops the rest. */
    private void console(String pluginName, String command) {
        if (!Bukkit.getPluginManager().isPluginEnabled(pluginName)) {
            return;
        }
        try {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
        } catch (RuntimeException error) {
            plugin.getLogger().log(Level.WARNING, "Seasonal events: /" + command + " failed.", error);
        }
    }

    private void save() {
        YamlConfiguration state = new YamlConfiguration();
        state.set("ativo", active);
        state.set("ano", activeYear);
        state.set("fim", activeEnd);
        state.set("parado", stopped);
        try {
            state.save(stateFile);
        } catch (IOException error) {
            plugin.getLogger().log(Level.WARNING, "Could not save eventos-estado.yml: a restart may announce the event again.", error);
        }
    }
}
