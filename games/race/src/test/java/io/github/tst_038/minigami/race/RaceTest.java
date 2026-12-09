package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

import io.github.tst_038.minigami.api.config.ConfigReader;
import io.github.tst_038.minigami.api.game.GameType;
import io.github.tst_038.minigami.core.stat.Stat;
import java.util.List;
import java.util.Set;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class RaceTest {

    @Test
    void theRaceLastsAsLongAsConfiguredAndNeedsAFinishAndCheckpoints() throws Exception {
        var yaml = new YamlConfiguration();
        yaml.loadFromString("play-seconds: 120\nvehicles: [oak-boat]\n");
        var config = ConfigReader.of("race.yml", yaml);
        var game = new Race().configure(config);
        config.check();

        assertEquals(List.of("finish"), game.regions());
        assertEquals(List.of("checkpoint"), game.regionGroups());
        assertEquals(120 * 20L, game.phases().get(1).durationTicks());
        assertEquals(6, game.features().get(Race.RACING).size(), "every race's four, the finish line and the standings");
    }

    @Test
    void eachModeDecidesTheWinnerItsOwnWayAndATimeTrialNeedsNoFinishLine() throws Exception {
        assertEquals(FinishOrder.class, mode("race").winCondition().getClass());
        assertEquals(FinishOrder.class, mode("elimination\nlaps: 3").winCondition().getClass());
        assertEquals(FastestRuns.class, mode("time-trial").winCondition().getClass());
        assertEquals(5, mode("time-trial").features().get(Race.RACING).size(), "every race's four and the time trial's HUD");
    }

    @Test
    void theFeaturesAndWinConditionOfAMatchAreMadeTogetherAndFreshForEveryMatch() throws Exception {
        var game = mode("time-trial");

        assertNotSame(game.rules().winCondition(), game.rules().winCondition());
    }

    private static GameType mode(String mode) throws Exception {
        var yaml = new YamlConfiguration();
        yaml.loadFromString("mode: " + mode + "\n");
        var config = ConfigReader.of("race.yml", yaml);
        var game = new Race().configure(config);
        config.check();
        return game;
    }

    @Test
    void keepsItsOwnStatsAndNoPoints() {
        var game = new Race();

        assertEquals(Set.of(Race.FASTEST_LAP, Race.BEST_TIME, Race.TOP_SPEED, Race.FINISHES, Race.LAPS), game.stats());
        assertEquals(java.util.Optional.empty(), game.pointsStat());
        assertEquals(Set.of(Race.SECTIONS), game.statFamilies());
    }

    @Test
    void timesSpeedsAndSectionsAreKeptPerCourseAndCountsOverTheGame() {
        for (var stat : List.of(Race.FASTEST_LAP, Race.BEST_TIME, Race.TOP_SPEED, Race.SECTIONS.member(1))) {
            assertEquals(Stat.Scope.COURSE, stat.scope(), stat.id());
        }
        assertEquals(Stat.Scope.GAME, Race.FINISHES.scope());
        assertEquals(Stat.Scope.GAME, Race.LAPS.scope());
    }
}
