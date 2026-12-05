package me.rauldoq.geoAnarchy.game;

import me.rauldoq.geoAnarchy.config.Settings;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SupportersTest {

    private static final UUID ANA = UUID.randomUUID();
    private static final UUID BIA = UUID.randomUUID();
    private static final Logger LOG = Logger.getLogger("test");

    /** Ana's Discord is linked, Bia's is not; every role handed to Discord is noted down. */
    private final Map<UUID, String> links = Map.of(ANA, "111");
    private final List<String> roles = new ArrayList<>();

    private Supporters supporters(Path file, boolean botOn) {
        return new Supporters(file, player -> Optional.ofNullable(links.get(player)), discord -> {
            roles.add(discord);
            return botOn;
        }, LOG);
    }

    @Test
    void aBuyerIsSavedAtOnceAndKeptAfterARestart(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("GeoAnarchy").resolve("supporters.yml");
        Supporters supporters = supporters(file, true);
        assertFalse(supporters.has(ANA), "nobody before a purchase");

        assertEquals(new Supporters.Marked("Ana", true, true, true), supporters.mark(ANA, "Ana"));
        assertEquals(List.of("111"), roles, "linked: the role at once");
        assertTrue(Files.readString(file).contains(ANA.toString()));

        // the other lines of the same order: nothing new is saved, and the role again is harmless
        assertEquals(new Supporters.Marked("Ana", false, true, true), supporters.mark(ANA, "Ana"));
        assertEquals(List.of("111", "111"), roles);

        Supporters afterRestart = supporters(file, true);
        assertTrue(afterRestart.has(ANA));
        assertFalse(afterRestart.has(BIA));
    }

    @Test
    void aBuyerWithNoLinkGetsTheRoleLater(@TempDir Path folder) throws IOException {
        Supporters supporters = supporters(folder.resolve("supporters.yml"), true);
        assertEquals(new Supporters.Marked(".Bia", true, false, false), supporters.mark(BIA, ".Bia"));
        assertTrue(roles.isEmpty(), "no Discord to give it to yet");
        assertTrue(supporters.has(BIA), "Bot.markLinked asks this when she links");
    }

    @Test
    void theBotOffStillSavesTheBuyer(@TempDir Path folder) throws IOException {
        Supporters supporters = supporters(folder.resolve("supporters.yml"), false);
        assertEquals(new Supporters.Marked("Ana", true, true, false), supporters.mark(ANA, "Ana"));
        assertTrue(supporters.has(ANA));
    }

    @Test
    void anUnreadableFileIsLeftAsItIs(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("supporters.yml");
        Files.writeString(file, "x: [broken\n");
        Supporters supporters = supporters(file, true);
        assertThrows(IOException.class, () -> supporters.mark(ANA, "Ana"));
        assertEquals("x: [broken\n", Files.readString(file), "never written over");
        assertFalse(supporters.has(ANA));
        assertTrue(roles.isEmpty());
    }

    @Test
    void theRoleIsBuiltInWhenTheServerFileLacksIt() {
        YamlConfiguration shipped = YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml"));
        assertEquals(1578671005126107206L, Settings.load(shipped).supporterRole());
        assertEquals(1578671005126107206L, Settings.load(new YamlConfiguration()).supporterRole(), "the live config.yml");
        YamlConfiguration live = new YamlConfiguration();
        live.set("discord.supporter-role-id", "");
        assertEquals(0, Settings.load(live).supporterRole(), "\"\" = off");
        live.set("discord.supporter-role-id", 42L);
        assertEquals(42, Settings.load(live).supporterRole());
    }
}
