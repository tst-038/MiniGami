package io.github.tst_038.minigami.paper.night;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.api.message.Messages;
import io.github.tst_038.minigami.gamenight.night.Night;
import io.github.tst_038.minigami.gamenight.template.NightTemplate;
import io.github.tst_038.minigami.gamenight.template.PlaylistEntry;
import io.github.tst_038.minigami.gamenight.template.Points;
import io.github.tst_038.minigami.gamenight.template.Teams;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Server;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class NightReportTest {

    private final Night night = new Night(new NightTemplate("n", "Night", Teams.SOLO, Points.DEFAULT,
            List.of(new PlaylistEntry("spleef", Optional.empty(), Points.DEFAULT), new PlaylistEntry("tdm", Optional.empty(), Points.DEFAULT))));
    private final NightReport report = report();

    private static NightReport report() {
        var texts = new YamlConfiguration();
        texts.set("night.sidebar.none", "none");
        texts.set("night.sidebar.players", "players %count%");
        texts.set("night.sidebar.progress", "game %number%/%total%");
        texts.set("night.sidebar.done", "done");
        var server = (Server) Proxy.newProxyInstance(Server.class.getClassLoader(), new Class<?>[] {Server.class}, (self, method, args) -> null);
        return new NightReport(server, new Messages(texts, Logger.getAnonymousLogger()), () -> null);
    }

    private List<String> sidebar() {
        return report.sidebar(night, Optional.empty()).stream().map(line -> PlainTextComponentSerializer.plainText().serialize(line)).toList();
    }

    @Test
    void sidebarShowsHowFarThePlaylistIsWhileGamesRemain() {
        night.advance();

        assertTrue(sidebar().contains("game 2/2"));
        assertFalse(sidebar().contains("done"));
    }

    @Test
    void sidebarSaysThePlaylistIsDoneAfterTheLastGame() {
        night.advance();
        night.advance();

        assertEquals("done", sidebar().getLast());
        assertFalse(sidebar().stream().anyMatch(line -> line.startsWith("game")));
    }
}
