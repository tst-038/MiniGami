package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.api.config.ConfigReader;
import io.github.tst_038.minigami.api.config.InvalidConfigException;
import io.github.tst_038.minigami.api.config.setting.Setting;
import java.util.Arrays;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class RaceSettingsTest {

    private static final Set<String> KEYS = Set.of("mode", "laps", "attempts", "eliminate-per-lap", "play-seconds", "finish-seconds", "vehicles", "missed-checkpoints",
            "reset-drop", "reset-on-landing", "reset-item", "live-bar", "announce", "standings-lines", "regroup");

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
                attempts: 4
                eliminate-per-lap: 2
                regroup: false
                play-seconds: 900
                finish-seconds: 0
                vehicles: [oak-boat, birch-boat]
                missed-checkpoints: 2
                reset-drop: 12
                reset-on-landing: true
                reset-item: red_dye
                live-bar: false
                announce: [laps, finish]
                standings-lines: 8
                """);
        var settings = RaceSettings.read(config);
        config.check();

        assertEquals(new RaceSettings(RaceSettings.Mode.TIME_TRIAL, OptionalInt.of(3), OptionalInt.of(4), 2, false, 900, 0, Set.of(VehicleType.OAK_BOAT, VehicleType.BIRCH_BOAT), 2,
                Optional.of(12), true, Optional.of(Material.RED_DYE), false,
                Set.of(RaceSettings.Announcement.LAPS, RaceSettings.Announcement.FINISH), 8), settings);
    }

    @Test
    void anEmptyConfigIsTheDefaults() throws Exception {
        var config = strict("");
        var settings = RaceSettings.read(config);
        config.check();

        assertEquals(RaceSettings.defaults(), settings);
        assertEquals(new RaceSettings(RaceSettings.Mode.RACE, OptionalInt.of(1), OptionalInt.empty(), 1, false, 600, 60, Set.of(), 1, Optional.empty(), false, Optional.empty(), true,
                Set.of(RaceSettings.Announcement.LEAD, RaceSettings.Announcement.FINAL_LAP, RaceSettings.Announcement.FINISH), 5), settings);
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
    void attemptsAreFinishedRunsFromOneToAHundredOrInfiniteAndDefaultToInfinite() throws Exception {
        assertEquals(OptionalInt.empty(), RaceSettings.read(strict("mode: time-trial\n")).attempts());
        assertEquals(OptionalInt.empty(), RaceSettings.read(strict("mode: time-trial\nattempts: infinite\n")).attempts());
        assertEquals(OptionalInt.of(100), RaceSettings.read(strict("mode: time-trial\nattempts: 100\n")).attempts());
        for (var bad : new String[] {"0", "101", "-1", "forever", "Infinite", "2.5", "true"}) {
            var config = strict("mode: time-trial\nattempts: " + bad + "\n");
            RaceSettings.read(config);

            assertThrows(InvalidConfigException.class, config::check, bad);
        }
    }

    @Test
    void attemptsOutsideATimeTrialAreAConfigProblem() throws Exception {
        for (var mode : new String[] {"mode: race\nlaps: 1\n", "mode: elimination\nlaps: 2\n"}) {
            var config = strict(mode + "attempts: 3\n");
            RaceSettings.read(config);

            var problems = assertThrows(InvalidConfigException.class, config::check).problems();
            assertEquals(1, problems.size());
            assertTrue(problems.getFirst().toString().contains("only a time trial has attempts"), problems.getFirst().toString());
        }
        var config = strict("mode: time-trial\nattempts: 3\n");
        RaceSettings.read(config);
        config.check();
    }

    @Test
    void regroupIsAnEliminationOnlySettingThatDefaultsToFalse() throws Exception {
        assertFalse(RaceSettings.read(strict("mode: elimination\nlaps: 2\n")).regroup());
        assertTrue(RaceSettings.read(strict("mode: elimination\nlaps: 2\nregroup: true\n")).regroup());

        for (var mode : new String[] {"mode: race\nlaps: 1\n", "mode: time-trial\nlaps: 1\n"}) {
            var config = strict(mode + "regroup: true\n");
            RaceSettings.read(config);

            var problems = assertThrows(InvalidConfigException.class, config::check).problems();
            assertEquals(1, problems.size());
            assertTrue(problems.getFirst().toString().contains("only an elimination race regroups"), problems.getFirst().toString());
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

    @Test
    void anEmptyAnnounceListAnnouncesNothing() throws Exception {
        var config = strict("announce: []\n");
        var settings = RaceSettings.read(config);
        config.check();

        assertTrue(Arrays.stream(RaceSettings.Announcement.values()).noneMatch(settings::announces));
    }

    @Test
    void anUnknownAnnouncementIsAConfigProblem() throws Exception {
        var config = strict("announce: [lead, overtakes]\n");
        RaceSettings.read(config);

        assertThrows(InvalidConfigException.class, config::check);
    }

    @Test
    void theOldBoatVehicleReadsAsAnOakBoatWithAWarning() throws Exception {
        var config = strict("vehicle: boat\n");
        var settings = RaceSettings.read(config);
        config.check();

        assertEquals(Set.of(VehicleType.OAK_BOAT), settings.vehicles());
        assertEquals(1, config.deprecations().size());
        assertEquals("vehicle", config.deprecations().getFirst().key());
        assertTrue(config.deprecations().getFirst().message().contains("vehicles"), config.deprecations().getFirst().message());
    }

    @Test
    void theOldNoneVehicleReadsAsNoVehicles() throws Exception {
        var config = strict("vehicle: none\n");
        var settings = RaceSettings.read(config);
        config.check();

        assertEquals(Set.of(), settings.vehicles());
        assertEquals(1, config.deprecations().size());
    }

    @Test
    void theOldVehicleAndTheNewVehiclesTogetherAreAConfigProblem() throws Exception {
        var config = strict("vehicle: boat\nvehicles: [birch-boat]\n");
        var settings = RaceSettings.read(config);

        assertThrows(InvalidConfigException.class, config::check);
        assertEquals(Set.of(VehicleType.BIRCH_BOAT), settings.vehicles());
    }

    @Test
    void theOldVehicleKeyIsNotOfferedForCompletion() {
        assertFalse(Setting.keys(new Race().settings(), false).containsKey("vehicle"));
    }
}
