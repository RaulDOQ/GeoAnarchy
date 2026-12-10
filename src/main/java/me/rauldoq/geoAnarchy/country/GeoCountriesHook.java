package me.rauldoq.geoAnarchy.country;

import me.rauldoq.geoAnarchy.alerts.AlertKind;
import me.rauldoq.geoAnarchy.alerts.AlertService;
import me.rauldoq.geoAnarchy.alerts.AlertService.Alert;
import me.rauldoq.geoAnarchy.chat.LegacyColors;
import me.rauldoq.geoAnarchy.config.Messages;
import me.rauldoq.geoAnarchy.config.Settings;
import me.rauldoq.geoAnarchy.economy.Economy;
import me.rauldoq.geocountries.api.CountriesApi;
import me.rauldoq.geocountries.api.War;
import me.rauldoq.geocountries.api.event.AllianceInviteEvent;
import me.rauldoq.geocountries.api.event.ChunkReleasedEvent;
import me.rauldoq.geocountries.api.event.FlagPlacedEvent;
import me.rauldoq.geocountries.api.event.InviteEvent;
import me.rauldoq.geocountries.api.event.UpkeepShortEvent;
import me.rauldoq.geocountries.api.event.UpkeepUnpaidEvent;
import me.rauldoq.geocountries.api.event.WarDeclaredEvent;
import me.rauldoq.geocountries.api.event.WarEndedEvent;
import me.rauldoq.geocountries.api.event.WarStartedEvent;
import me.rauldoq.geoeconomy.api.CountryBank;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Everything that touches the GeoCountries plugin (t156): its answers behind {@link Countries}, its events turned
 * into Discord alerts (and the Ultra+ war cry), and the respawn at the capital (t124). Every reference to
 * GeoCountries is in this file, so the plugin still loads on a server without it. GeoCountries tells the server of
 * its wars in chat itself, so the war events here only go to Discord. Server thread only (GeoCountries fires there).
 */
public final class GeoCountriesHook implements Countries, Listener {

    private final CountriesApi api;
    /** The online player with this id, or null. */
    private final Function<UUID, Player> players;
    /** GeoAnarchy; null in tests. */
    private final Plugin plugin;
    private final AlertService alerts;
    private final Supplier<Settings> settings;
    private final Supplier<Messages> messages;
    private final Supplier<Economy> economy;
    /** Posts a text in the public war channel. */
    private final Consumer<String> announce;
    /** t146: the declarer's war cry (Geo Ultra+), or null. */
    private final Function<Player, String> warCry;

    GeoCountriesHook(CountriesApi api, Function<UUID, Player> players, Plugin plugin, AlertService alerts,
                     Supplier<Settings> settings, Supplier<Messages> messages, Supplier<Economy> economy,
                     Consumer<String> announce, Function<Player, String> warCry) {
        this.api = api;
        this.players = players;
        this.plugin = plugin;
        this.alerts = alerts;
        this.settings = settings;
        this.messages = messages;
        this.economy = economy;
        this.announce = announce;
        this.warCry = warCry;
    }

    /** Connects to GeoCountries and listens to it. @return the hook, or null when GeoCountries offers no API */
    public static GeoCountriesHook connect(Plugin plugin, AlertService alerts, Supplier<Settings> settings,
                                           Supplier<Messages> messages, Supplier<Economy> economy,
                                           Consumer<String> announce, Function<Player, String> warCry) {
        CountriesApi api = Bukkit.getServicesManager().load(CountriesApi.class);
        if (api == null) {
            return null;
        }
        GeoCountriesHook hook = new GeoCountriesHook(api, Bukkit::getPlayer, plugin, alerts, settings, messages,
                economy, announce, warCry);
        Bukkit.getPluginManager().registerEvents(hook, plugin);
        return hook;
    }

    // ---- Answers ----

    /** The plain name, since it goes into Discord and tips, where colour tags would show; the leader gets the alerts. */
    static Country country(me.rauldoq.geocountries.api.Country country) {
        return new Country(country.id(), country.plainName(), country.leader(), Set.copyOf(country.members()));
    }

    @Override
    public boolean available() {
        return Bukkit.getPluginManager().isPluginEnabled("GeoCountries");
    }

    @Override
    public List<Standing> standings() {
        return api.standings().stream().map(s -> new Standing(s.id(), s.plainName(), s.level(), s.levelName(),
                s.chunks(), s.warsWon())).toList();
    }

    @Override
    public List<Country> of(UUID player) {
        return api.countryOf(player).map(country -> List.of(country(country))).orElse(List.of());
    }

    @Override
    public Optional<Status> status(String countryId) {
        return api.byId(countryId).map(country -> {
            List<String> online = country.members().stream().map(players).filter(Objects::nonNull).map(Player::getName)
                    .sorted(String.CASE_INSENSITIVE_ORDER).toList();
            List<WarInfo> wars = country.wars().stream().map(war -> new WarInfo(api.byId(war.enemyId())
                    .map(enemy -> enemy.plainName()).orElse(""), war.attacking(), war.started(), war.startsAtMillis(),
                    endsAt(war))).toList();
            return new Status(country(country), country.bankCents(), country.upkeepCents(), country.chunks(),
                    country.levelName(), country.members().size(), online, wars);
        });
    }

    /** t182: the leader's name comes from the game: online, or the name they last played with. */
    @Override
    public Optional<Card> card(String idOrName) {
        return api.byId(idOrName).or(() -> api.byName(idOrName)).flatMap(country -> status(country.id()).map(status -> {
            Player online = players.apply(country.leader());
            String leader = online != null ? online.getName() : plugin == null ? null : Bukkit.getOfflinePlayer(country.leader()).getName();
            return new Card(status, country.branchName(), country.leaderTitle(country.leader()), leader == null ? "?" : leader,
                    country.createdAt());
        }));
    }

    /** A number of GeoCountries' config.yml (its defaults in tests). */
    private long rule(String key, long fallback) {
        Plugin geoCountries = plugin == null ? null : Bukkit.getPluginManager().getPlugin("GeoCountries");
        return geoCountries == null ? fallback : geoCountries.getConfig().getLong(key, fallback);
    }

    /** The latest a war ends by itself: guerra.horas-maximas after it starts, or revolucao.dias-da-guerra if civil. */
    private long endsAt(War war) {
        long hours = war.civil() ? 24 * rule("revolucao.dias-da-guerra", 4) : rule("guerra.horas-maximas", 72);
        return war.startsAtMillis() + hours * 3_600_000L;
    }

    @Override
    public boolean canDeposit(String countryId, UUID player) {
        return api.mayDeposit(countryId, player);
    }

    /** Discord /depositar: the money was already taken from the player. /pais historico shows "depósito pelo Discord". */
    @Override
    public boolean addToBank(String countryId, double amount) {
        CountryBank bank = Bukkit.getServicesManager().load(CountryBank.class);
        long cents = Math.round(amount * 100);
        if (bank == null || cents <= 0 || api.byId(countryId).isEmpty()) {
            return false;
        }
        try {
            bank.credit(countryId, cents, "deposit:pelo Discord");
            return true;
        } catch (CountryBank.NotSaved nothingChanged) {
            return false;
        }
    }

    @Override
    public Optional<String> coloredName(UUID player) {
        return api.countryOf(player).map(GeoCountriesHook::styledName);
    }

    /** t188: for chat, a dark country colour comes lightened (GeoCountries 1.0.2's chatColor); the tab keeps coloredName. */
    @Override
    public Optional<String> chatName(UUID player) {
        return api.countryOf(player).map(country -> styledName(country, country.chatColor()));
    }

    /** The name as the country styled it; a name with no colour of its own takes the country's colour, as the tab and map show it. */
    static String styledName(me.rauldoq.geocountries.api.Country country) {
        return styledName(country, country.color());
    }

    static String styledName(me.rauldoq.geocountries.api.Country country, net.kyori.adventure.text.format.TextColor color) {
        String name = country.nameMiniMessage();
        return color == null || LegacyColors.hasColor(LegacyColors.toLegacy(name)) ? name : "<color:" + color.asHexString() + ">" + name;
    }

    @Override
    public boolean claimedNear(org.bukkit.World world, int x, int z, int radiusChunks) {
        return api.claimedNear(world, x, z, radiusChunks);
    }

    @Override
    public List<Country> all() {
        return api.all().stream().map(GeoCountriesHook::country).toList();
    }

    @Override
    public Optional<Country> at(Location where) {
        return api.at(where).map(GeoCountriesHook::country);
    }

    @Override
    public Optional<int[]> home(String countryId, org.bukkit.World world) {
        return api.byId(countryId).map(country -> country.capital()).filter(at -> Objects.equals(at.getWorld(), world))
                .map(at -> new int[]{at.getBlockX(), at.getBlockZ()});
    }

    @Override
    public boolean recruiting(String countryId) {
        return api.byId(countryId).map(country -> country.recruiting()).orElse(false);
    }

    @Override
    public Optional<String> enemyLand(Player player) {
        return api.enemyLand(player).map(country -> country.plainName());
    }

    @Override
    public boolean friends(UUID one, UUID other) {
        return api.sameSide(one, other);
    }

    // ---- Respawn ----

    /**
     * t124: a member who dies without a bed or a respawn anchor comes back at the country's capital (while it is
     * captured, the nearest chunk the country still holds). A bed or an anchor always wins, and the landing spot of a
     * new player (t120) gives way.
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRespawn(PlayerRespawnEvent event) {
        if (event.isBedSpawn() || event.isAnchorSpawn()
                || event.getRespawnReason() != PlayerRespawnEvent.RespawnReason.DEATH) {
            return;
        }
        Location capital = api.countryOf(event.getPlayer().getUniqueId()).map(country -> country.capital()).orElse(null);
        if (capital != null && capital.getWorld() != null) {
            // t197: the capital's own spot, inside a house too, when a player fits there with a floor under them;
            // otherwise (a block built on it, no floor) on top of what is there now
            Block feet = capital.getBlock();
            if (!feet.isPassable() || feet.isLiquid() || !feet.getRelative(BlockFace.UP).isPassable()
                    || feet.getRelative(BlockFace.DOWN).isPassable()) {
                capital.setY(capital.getWorld().getHighestBlockYAt(capital.getBlockX(), capital.getBlockZ()) + 1);
            }
            event.setRespawnLocation(capital);
        }
    }

    // ---- Alerts ----

    private Alert alert(String key, String... values) {
        Messages texts = messages.get();
        return new Alert(texts.text("alert." + key.substring(0, key.indexOf('.')) + ".title"), texts.text("alert." + key, values));
    }

    private static String when(long epochMillis) {
        long seconds = epochMillis / 1000;
        return "<t:" + seconds + ":R> (<t:" + seconds + ":t>)";
    }

    private String geos(long cents) {
        return economy.get().geos(cents);
    }

    /** A line for everyone online, after GeoCountries' own lines. An empty text in messages.yml turns it off. */
    private void news(String key, String... values) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            var line = messages.get().game(key, values);
            if (!PlainTextComponentSerializer.plainText().serialize(line).isBlank()) {
                Bukkit.broadcast(line);
            }
        });
    }

    /** Both countries hear it, and the public war channel; an Ultra+ declarer's war cry ends it (and goes to chat). */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onWarDeclared(WarDeclaredEvent event) {
        Country attacker = country(event.getAttacker());
        Country defender = country(event.getDefender());
        String when = when(event.getStartsAtMillis());
        alerts.toCountry(defender, AlertKind.WAR, alert("war-declared.defender",
                "attacker", attacker.name(), "country", defender.name(), "when", when));
        alerts.toCountry(attacker, AlertKind.WAR, alert("war-declared.attacker",
                "defender", defender.name(), "country", attacker.name(), "when", when));
        Player declarer = event.getDeclarer() == null ? null : players.apply(event.getDeclarer());
        String cry = warCry.apply(declarer);
        String player = declarer == null ? "" : declarer.getName();
        announce.accept(messages.get().text(cry == null ? "alert.war-declared.public" : "alert.war-declared.public-cry",
                "attacker", attacker.name(), "defender", defender.name(), "when", when, "player", player, "cry", cry));
        if (cry != null) {
            news("war-cry", "player", player, "attacker", attacker.name(), "defender", defender.name(), "cry", cry);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWarStarted(WarStartedEvent event) {
        Country attacker = country(event.getAttacker());
        Country defender = country(event.getDefender());
        Alert alert = alert("war-started.text", "attacker", attacker.name(), "defender", defender.name());
        alerts.toCountry(attacker, AlertKind.WAR, alert);
        alerts.toCountry(defender, AlertKind.WAR, alert);
    }

    /**
     * With a winner (a capitulation, a surrender, or a civil war's conquest, after which the beaten country ends) each
     * side gets its own line; without one both get the same: white peace or time (a draw), staff, or a country ended.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onWarEnded(WarEndedEvent event) {
        Country attacker = country(event.getAttacker());
        Country defender = country(event.getDefender());
        WarEndedEvent.How how = event.getHow();
        if (event.getWinner() == null) {
            Alert alert = alert(how == WarEndedEvent.How.STAFF ? "war-ended.admin" : how == WarEndedEvent.How.COUNTRY_ENDED
                    ? "war-ended.gone" : "war-ended.draw", "attacker", attacker.name(), "defender", defender.name());
            alerts.toCountry(attacker, AlertKind.WAR, alert);
            alerts.toCountry(defender, AlertKind.WAR, alert);
            return;
        }
        boolean attackerWon = event.getWinner().id().equals(attacker.id());
        Country winner = attackerWon ? attacker : defender;
        Country loser = attackerWon ? defender : attacker;
        String kind = how == WarEndedEvent.How.SURRENDER ? "surrendered-" : how == WarEndedEvent.How.CONQUEST ? "conquest-" : "";
        alerts.toCountry(winner, AlertKind.WAR, alert("war-ended." + kind + "won", "country", winner.name(), "enemy", loser.name()));
        alerts.toCountry(loser, AlertKind.WAR, alert("war-ended." + kind + "lost", "country", loser.name(), "enemy", winner.name()));
    }

    /** A war flag went up in the country: its people have minutes to break it. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onFlag(FlagPlacedEvent event) {
        Country victim = country(event.getDefender());
        if (alerts.allow("flag:" + victim.id(), settings.get().flagCooldownMinutes() * 60_000L)) {
            alerts.toCountry(victim, AlertKind.WAR, alert("flag.text",
                    "enemy", event.getCapturer().plainName(), "country", victim.name()));
        }
    }

    /** At the daily run: the bank paid today but can't pay tomorrow's upkeep. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onUpkeepShort(UpkeepShortEvent event) {
        var country = event.getCountry();
        alerts.toCountry(country(country), AlertKind.UPKEEP, alert("upkeep-short.text", "country", country.plainName(),
                "bank", geos(country.bankCents()), "upkeep", geos(country.upkeepCents()), "missing", geos(event.getMissingCents())));
    }

    /** At the daily run: the bank is in debt. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onUpkeepUnpaid(UpkeepUnpaidEvent event) {
        var country = event.getCountry();
        alerts.toCountry(country(country), AlertKind.UPKEEP, alert("upkeep-unpaid.text", "country", country.plainName(),
                "bank", geos(country.bankCents()), "upkeep", geos(country.upkeepCents()), "days", String.valueOf(event.getDaysInDebt()),
                "limit", String.valueOf(rule("manutencao.dias-de-divida", 3))));
    }

    /** A chunk lost for the debt (one a day): the country hears it in Discord, everyone online in chat. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkLost(ChunkReleasedEvent event) {
        if (event.getReason() == ChunkReleasedEvent.Reason.UPKEEP) {
            api.byId(event.getCountryId()).map(GeoCountriesHook::country).ifPresent(country -> {
                alerts.toCountry(country, AlertKind.UPKEEP, alert("chunks-lost.text", "country", country.name(), "amount", "1"));
                news("news-upkeep-lost", "country", country.name(), "amount", "1");
            });
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInvite(InviteEvent event) {
        if (alerts.allow("invite:" + event.getCountry().id() + ":" + event.getInvited(), 600_000)) {
            alerts.toPlayer(event.getInvited(), AlertKind.INVITES, alert("invite.text", "country", event.getCountry().plainName()));
        }
    }

    /** S6: a country was invited into an alliance; its leader answers in game with /alianca. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onAllianceInvite(AllianceInviteEvent event) {
        Country invited = country(event.getInvited());
        if (alerts.allow("alliance:" + event.getAlliance().id() + ":" + invited.id(), 600_000)) {
            alerts.toCountry(invited, AlertKind.DIPLOMACY, alert("relation.alliance",
                    "alliance", event.getAlliance().plainName(), "country", invited.name()));
        }
    }
}
