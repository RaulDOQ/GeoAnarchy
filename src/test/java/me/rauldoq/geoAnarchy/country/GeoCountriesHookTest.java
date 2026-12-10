package me.rauldoq.geoAnarchy.country;

import me.rauldoq.geocountries.api.CountriesApi;
import me.rauldoq.geocountries.api.Standing;
import me.rauldoq.geocountries.api.War;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * t156: the hook's answers from GeoCountries, with a fixed cast. Japão (leader Ana, member Bruno, online: Ana) is at
 * war with Coreia (Carla); neither is in an alliance. Davi is a visitor with no country.
 * Expected, written before the code ran:
 * <ul>
 *   <li>of(Ana) = [Japão, plain name, founder Ana, members Ana + Bruno]; of(Davi) = [].</li>
 *   <li>coloredName(Ana) = the MiniMessage gradient; coloredName(Davi) = empty.</li>
 *   <li>status(jp) = bank 150000 cents, upkeep 2000, 12 chunks, "Vila", 2 citizens, online [Ana], one war against
 *       "Coreia", attacking, started, ending 72 hours after it started (GeoCountries' default).</li>
 *   <li>friends(Ana, Bruno) = true, friends(Ana, Carla) = false (GeoCountries' sameSide decides).</li>
 *   <li>standings = GeoCountries' list with the plain names and real wars won.</li>
 *   <li>home(jp, earth) = the capital's block x, z (100, -201); home(kr) = empty (its world is not loaded).</li>
 *   <li>canDeposit(jp, Bruno) = true, canDeposit(jp, Davi) = false; recruiting(jp) = true, recruiting(kr) = false.</li>
 *   <li>enemyLand(Ana), standing in Coreia = "Coreia" (plain name).</li>
 *   <li>t182: card("japao") (by name) = card("jp") = status(jp), "Monarquia", "Rainha", leader "Ana" (online), founded a
 *       day before the war started; card("Atlântida") = empty.</li>
 * </ul>
 */
class GeoCountriesHookTest {

    private static final UUID ANA = UUID.randomUUID();
    private static final UUID BRUNO = UUID.randomUUID();
    private static final UUID CARLA = UUID.randomUUID();
    private static final UUID DAVI = UUID.randomUUID();
    private static final long STARTED = 1_800_000_000_000L;

    @SuppressWarnings("unchecked")
    private static <T> T fake(Class<T> type, Map<String, Object> answers) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> switch (method.getName()) {
            case "equals" -> proxy == args[0];
            case "hashCode" -> System.identityHashCode(proxy);
            default -> answers.get(method.getName());
        });
    }

    private final World earth = fake(World.class, Map.of());
    private final me.rauldoq.geocountries.api.Country japao = fake(me.rauldoq.geocountries.api.Country.class, Map.ofEntries(
            Map.entry("id", "jp"), Map.entry("plainName", "Japão"),
            Map.entry("nameMiniMessage", "<gradient:#ff0000:#ffffff>Japão</gradient>"), Map.entry("leader", ANA),
            Map.entry("members", Set.of(ANA, BRUNO)), Map.entry("bankCents", 150_000L), Map.entry("upkeepCents", 2_000L),
            Map.entry("chunks", 12), Map.entry("levelName", "Vila"), Map.entry("recruiting", true),
            Map.entry("wars", List.of(new War("kr", true, true, STARTED))),
            Map.entry("capital", new Location(earth, 100.5, 64, -200.5)), Map.entry("branchName", "Monarquia"),
            Map.entry("leaderTitle", "Rainha"), Map.entry("createdAt", STARTED - 86_400_000L)));
    private final me.rauldoq.geocountries.api.Country coreia = fake(me.rauldoq.geocountries.api.Country.class, Map.of(
            "id", "kr", "plainName", "Coreia", "nameMiniMessage", "<red>Coreia", "leader", CARLA, "members", Set.of(CARLA),
            "recruiting", false, "wars", List.of()));
    private final CountriesApi api = (CountriesApi) Proxy.newProxyInstance(CountriesApi.class.getClassLoader(),
            new Class<?>[]{CountriesApi.class}, (proxy, method, args) -> switch (method.getName()) {
                case "countryOf" -> args[0].equals(ANA) || args[0].equals(BRUNO) ? Optional.of(japao)
                        : args[0].equals(CARLA) ? Optional.of(coreia) : Optional.empty();
                case "byId" -> Optional.ofNullable(Map.of("jp", japao, "kr", coreia).get((String) args[0]));
                case "byName" -> args[0].equals("japao") ? Optional.of(japao) : Optional.empty();
                case "all" -> List.of(japao, coreia);
                case "sameSide" -> japao.members().containsAll(List.of(args[0], args[1]))
                        || coreia.members().containsAll(List.of(args[0], args[1]));
                case "standings" -> List.of(new Standing("jp", "Japão", 2, "Vila", 12, 1), new Standing("kr", "Coreia", 1, "Acampamento", 9, 0));
                case "mayDeposit" -> args[0].equals("jp") && japao.members().contains(args[1]);
                case "enemyLand" -> Optional.of(coreia);
                default -> null;
            });
    private final Player anaOnline = fake(Player.class, Map.of("getName", "Ana"));
    private final GeoCountriesHook hook = new GeoCountriesHook(api, id -> id.equals(ANA) ? anaOnline : null,
            null, null, null, null, null, null, null);

    @Test
    void countryOfAPlayer() {
        assertEquals(List.of(new Country("jp", "Japão", ANA, Set.of(ANA, BRUNO))), hook.of(BRUNO));
        assertEquals(List.of(), hook.of(DAVI));
        assertEquals(Optional.of("<gradient:#ff0000:#ffffff>Japão</gradient>"), hook.coloredName(ANA));
        assertEquals(Optional.empty(), hook.coloredName(DAVI));
    }

    @Test
    void aPlainNameTakesTheCountryColour() {
        var pink = net.kyori.adventure.text.format.TextColor.color(0xFF69B4);
        var plain = fake(me.rauldoq.geocountries.api.Country.class, Map.of("nameMiniMessage", "Japão", "color", pink));
        assertEquals("<color:#FF69B4>Japão", GeoCountriesHook.styledName(plain));
        assertTrue(me.rauldoq.geoAnarchy.chat.LegacyColors.hasColor(me.rauldoq.geoAnarchy.chat.LegacyColors.toLegacy("<color:#ff69b4>Japão")));
        var styled = fake(me.rauldoq.geocountries.api.Country.class, Map.of("nameMiniMessage", "<red>Coreia", "color", pink));
        assertEquals("<red>Coreia", GeoCountriesHook.styledName(styled));
        assertEquals("<gradient:#ff0000:#ffffff>Japão</gradient>", GeoCountriesHook.styledName(japao));
    }

    @Test
    void chatTakesTheReadableColourTheTabTheRealOne() {
        var preto = net.kyori.adventure.text.format.TextColor.color(0x3F3F46);
        var country = fake(me.rauldoq.geocountries.api.Country.class, Map.of("nameMiniMessage", "Brasil", "color", preto));
        assertEquals("<color:#3F3F46>Brasil", GeoCountriesHook.styledName(country));
        var readable = me.rauldoq.geocountries.api.Colors.readable(preto);
        assertEquals("<color:" + readable.asHexString() + ">Brasil", GeoCountriesHook.styledName(country, readable));
        assertFalse(preto.equals(readable));
    }

    @Test
    void statusForDiscord() {
        Countries.Status status = hook.status("jp").orElseThrow();
        assertEquals(new Countries.Status(new Country("jp", "Japão", ANA, Set.of(ANA, BRUNO)), 150_000, 2_000, 12, "Vila", 2,
                List.of("Ana"), List.of(new Countries.WarInfo("Coreia", true, true, STARTED, STARTED + 72 * 3_600_000L))), status);
        assertEquals(Optional.empty(), hook.status("gone"));
    }

    @Test
    void cardForDiscord() {
        Countries.Card card = hook.card("japao").orElseThrow();
        assertEquals(new Countries.Card(hook.status("jp").orElseThrow(), "Monarquia", "Rainha", "Ana", STARTED - 86_400_000L), card);
        assertEquals(Optional.of(card), hook.card("jp"));
        assertEquals(Optional.empty(), hook.card("Atlântida"));
    }

    @Test
    void sidesStandingsAndPlaces() {
        assertTrue(hook.friends(ANA, BRUNO));
        assertFalse(hook.friends(ANA, CARLA));
        assertEquals(List.of(new Countries.Standing("jp", "Japão", 2, "Vila", 12, 1),
                new Countries.Standing("kr", "Coreia", 1, "Acampamento", 9, 0)), hook.standings());
        assertArrayEquals(new int[]{100, -201}, hook.home("jp", earth).orElseThrow());
        assertEquals(Optional.empty(), hook.home("kr", earth));
        assertEquals(List.of("jp", "kr"), hook.all().stream().map(Country::id).toList());
        assertTrue(hook.canDeposit("jp", BRUNO));
        assertFalse(hook.canDeposit("jp", DAVI));
        assertTrue(hook.recruiting("jp"));
        assertFalse(hook.recruiting("kr"));
        assertEquals(Optional.of("Coreia"), hook.enemyLand(anaOnline));
    }
}
