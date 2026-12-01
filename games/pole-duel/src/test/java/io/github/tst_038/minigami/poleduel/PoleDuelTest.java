package io.github.tst_038.minigami.poleduel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.api.config.ConfigReader;
import io.github.tst_038.minigami.api.config.InvalidConfigException;
import io.github.tst_038.minigami.api.feature.ArenaLayout;
import io.github.tst_038.minigami.api.region.Region;
import io.github.tst_038.minigami.core.diagnosis.Diagnosis;
import io.github.tst_038.minigami.core.diagnosis.Finding;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class PoleDuelTest {

    private static ConfigReader yaml(String text) throws Exception {
        var yaml = new YamlConfiguration();
        yaml.loadFromString(text);
        return ConfigReader.of("pole-duel.yml", yaml);
    }

    @Test
    void playersStartOnPolesDuringTheCountdownNotAtSpawns() {
        var game = new PoleDuel();

        assertTrue(game.startsDuringCountdown());
        assertFalse(game.usesSpawns());
        assertEquals(1, game.lives());
    }

    @Test
    void settingsHaveDefaultsAndReadOverrides() throws Exception {
        assertEquals(new PoleSettings(6, 4, Material.OAK_LOG, Material.OAK_SLAB, 64, 5), PoleSettings.defaults());

        var settings = PoleSettings.read(yaml("pole-height: 8\nmin-distance: 5\nslab-material: stone_slab"));

        assertEquals(8, settings.height());
        assertEquals(5, settings.minDistance());
        assertEquals(Material.STONE_SLAB, settings.slab());
    }

    @Test
    void settingsOutOfRangeAreProblems() throws Exception {
        var config = yaml("min-distance: 1\npole-material: nonsense");
        PoleSettings.read(config);

        assertThrows(InvalidConfigException.class, config::check);
    }

    @Test
    void checksTheArenaAgainstTheGamesMaxPlayersWhateverTheirNumber() {
        var region = new Region("poles", null, 0, 0, 0, 39, 20, 39);
        var arena = new ArenaLayout() {
            @Override
            public List<Region> regions(String group) {
                return List.of(region);
            }

            @Override
            public List<Location> spawnPoints() {
                return List.of();
            }
        };
        var build = new PoleBuild(PoleSettings.defaults());

        assertEquals(List.of(), findings(build, arena, 8));
        assertEquals(List.of("pole-duel-too-small"), findings(build, arena, 5000));
    }

    private static List<String> findings(PoleBuild build, ArenaLayout arena, int maxPlayers) {
        return Diagnosis.run("g", "a", arena, List.of((subject, diagnosis) -> build.diagnose(subject, maxPlayers, diagnosis)))
                .findings().stream().map(Finding::code).toList();
    }
}
