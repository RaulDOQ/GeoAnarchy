package me.rauldoq.geoAnarchy.bot;

import me.rauldoq.geoAnarchy.config.Messages;
import me.rauldoq.geoAnarchy.config.Settings;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The "server on" message: its own channel (built in) and the yellow text under maintenance. */
class ServerOnlineTest {

    @Test
    void theServerOnMessageHasItsOwnChannelEvenWithoutTheKeyInTheLiveFile() {
        YamlConfiguration shipped = YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml"));
        assertEquals(1579363347764088832L, Settings.load(shipped).onlineChannel());
        assertEquals(1254199563888099448L, Settings.load(shipped).statusChannel(), "the events' fallback stays");
        assertEquals(1579363347764088832L, Settings.load(new YamlConfiguration()).onlineChannel(), "the live config.yml");
        YamlConfiguration off = new YamlConfiguration();
        off.set("discord.channels.online", 0);
        assertEquals(0, Settings.load(off).onlineChannel());
    }

    @Test
    void underMaintenanceTheMessageIsTheYellowOne() {
        Messages messages = new Messages(null,
                YamlConfiguration.loadConfiguration(new File("src/main/resources/messages.yml")));
        assertEquals("🟡 Servidor ligado - Minecraft 1.21.11 - Servidor em manutenção, voltaremos em breve!",
                messages.text("status.maintenance", "version", "1.21.11"));
        assertEquals("🟢 Servidor ligado · Minecraft 1.21.11 · 3 jogador(es) online",
                messages.text("status.online", "version", "1.21.11", "players", "3"));    }
}
