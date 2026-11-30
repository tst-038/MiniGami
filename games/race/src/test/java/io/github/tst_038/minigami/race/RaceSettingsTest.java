package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.api.config.ConfigReader;
import io.github.tst_038.minigami.api.config.InvalidConfigException;
import io.github.tst_038.minigami.api.config.setting.Setting;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class RaceSettingsTest {

    private static final Set<String> KEYS = Set.of("mode", "laps", "eliminate-per-lap", "play-seconds", "finish-seconds", "vehicle", "missed-checkpoints", "reset-drop",
            "reset-on-landing", "reset-item");

    private static ConfigReader strict(String text) throws Exception {
        var yaml = new YamlConfiguration();
        yaml.loadFromString(text);
        return ConfigReader.strict("race.yml", yaml, RaceSettings.ALL);
    }

    @Test
    void declaresEveryKeyItReads() {
        assertTrue(Setting.keys(new Race().settings(), false).keySet().containsAll(KEYS));
    }

    @Test
    void readsAFullConfigStrictly() throws Exception {
        var config = strict("""
                mode: time-trial
                laps: 3
                eliminate-per-lap: 2
                play-seconds: 900
                finish-seconds: 0
                vehicle: boat
                missed-checkpoints: 2
                reset-drop: 12
                reset-on-landing: true
                reset-item: red_dye
                live-bar: false
                """);
        var settings = RaceSettings.read(config);
        config.check();

        assertEquals(new RaceSettings(RaceSettings.Mode.TIME_TRIAL, OptionalInt.of(3), 2, 900, 0, RaceSettings.Vehicle.BOAT, 2, Optional.of(12), true, Optional.of(Material.RED_DYE), false), settings);
    }

    @Test
    void anEmptyConfigIsTheDefaults() throws Exception {
        var config = strict("");
        var settings = RaceSettings.read(config);
        config.check();

        assertEquals(RaceSettings.defaults(), settings);
        assertEquals(new RaceSettings(RaceSettings.Mode.RACE, OptionalInt.of(1), 1, 600, 60, RaceSettings.Vehicle.NONE, 1, Optional.empty(), false, Optional.empty(), true), settings);
    }

    @Test
    void anEliminationRaceOfOneLapIsAConfigProblemAsNobodyWouldBeOut() throws Exception {
        var config = strict("mode: elimination\nlaps: 1\n");
        RaceSettings.read(config);

        assertThrows(InvalidConfigException.class, config::check);
    }

    @Test
    void anEliminationRaceOfTwoLapsIsFine() throws Exception {
        var config = strict("mode: elimination\nlaps: 2\n");
        RaceSettings.read(config);

        config.check();
    }

    @Test
    void anEliminationRaceMayHaveInfiniteLaps() throws Exception {
        var config = strict("mode: elimination\nlaps: infinite\neliminate-per-lap: 3\n");
        var settings = RaceSettings.read(config);
        config.check();

        assertEquals(OptionalInt.empty(), settings.laps());
        assertEquals(3, settings.eliminatePerLap());
    }

    @Test
    void aRaceOrTimeTrialWithInfiniteLapsIsAConfigProblemAsItWouldNeverEnd() throws Exception {
        for (var mode : new String[] {"race", "time-trial"}) {
            var config = strict("mode: " + mode + "\nlaps: infinite\n");
            RaceSettings.read(config);

            var problems = assertThrows(InvalidConfigException.class, config::check).problems();
            assertEquals(1, problems.size());
            assertTrue(problems.getFirst().toString().contains("only an elimination race can have infinite laps"), problems.getFirst().toString());
        }
    }

    @Test
    void lapsAreANumberFromOneToAHundredOrInfinite() throws Exception {
        assertEquals(OptionalInt.of(100), RaceSettings.read(strict("laps: 100\n")).laps());
        for (var bad : new String[] {"0", "101", "-1", "forever", "Infinite", "2.5", "true"}) {
            var config = strict("mode: elimination\nlaps: " + bad + "\n");
            RaceSettings.read(config);

            assertThrows(InvalidConfigException.class, config::check, bad);
        }
    }

    @Test
    void theNumberOfRacersOutEveryLapIsAtLeastOneAndDefaultsToOne() throws Exception {
        assertEquals(1, RaceSettings.read(strict("mode: elimination\nlaps: infinite\n")).eliminatePerLap());
        for (var bad : new String[] {"0", "-2", "101", "many"}) {
            var config = strict("mode: elimination\nlaps: infinite\neliminate-per-lap: " + bad + "\n");
            RaceSettings.read(config);

            assertThrows(InvalidConfigException.class, config::check, bad);
        }
    }

    @Test
    void aRaceWithoutLapsIsAConfigProblem() throws Exception {
        var config = strict("laps: 0\n");
        RaceSettings.read(config);

        assertThrows(InvalidConfigException.class, config::check);
    }
}
