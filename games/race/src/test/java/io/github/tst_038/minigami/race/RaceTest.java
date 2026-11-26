package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.tst_038.minigami.api.config.ConfigReader;
import java.util.List;
import java.util.Set;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class RaceTest {

    @Test
    void theRaceLastsAsLongAsConfiguredAndNeedsAFinishAndCheckpoints() throws Exception {
        var yaml = new YamlConfiguration();
        yaml.loadFromString("play-seconds: 120\nvehicle: boat\n");
        var config = ConfigReader.of("race.yml", yaml);
        var game = new Race().configure(config);
        config.check();

        assertEquals(List.of("finish"), game.regions());
        assertEquals(List.of("checkpoint"), game.regionGroups());
        assertEquals(120 * 20L, game.phases().get(1).durationTicks());
        assertEquals(4, game.features().get(Race.RACING).size());
    }

    @Test
    void keepsItsOwnStatsAndNoPoints() {
        var game = new Race();

        assertEquals(Set.of(Race.FASTEST_LAP, Race.BEST_TIME, Race.TOP_SPEED, Race.FINISHES, Race.LAPS), game.stats());
        assertEquals(java.util.Optional.empty(), game.pointsStat());
    }
}
