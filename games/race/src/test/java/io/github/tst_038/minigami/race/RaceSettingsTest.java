package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.api.config.ConfigReader;
import io.github.tst_038.minigami.api.config.InvalidConfigException;
import io.github.tst_038.minigami.api.config.setting.Setting;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class RaceSettingsTest {

    private static final Set<String> KEYS = Set.of("mode", "laps", "play-seconds", "finish-seconds", "vehicle", "missed-checkpoints", "reset-drop",
            "reset-on-landing", "reset-item", "announce", "standings-lines");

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
                play-seconds: 900
                finish-seconds: 0
                vehicle: boat
                missed-checkpoints: 2
                reset-drop: 12
                reset-on-landing: true
                reset-item: red_dye
                announce: [laps, finish]
                standings-lines: 8
                """);
        var settings = RaceSettings.read(config);
        config.check();

        assertEquals(new RaceSettings(RaceSettings.Mode.TIME_TRIAL, 3, 900, 0, RaceSettings.Vehicle.BOAT, 2, Optional.of(12), true, Optional.of(Material.RED_DYE),
                Set.of(RaceSettings.Announcement.LAPS, RaceSettings.Announcement.FINISH), 8), settings);
    }

    @Test
    void anEmptyConfigIsTheDefaults() throws Exception {
        var config = strict("");
        var settings = RaceSettings.read(config);
        config.check();

        assertEquals(RaceSettings.defaults(), settings);
        assertEquals(new RaceSettings(RaceSettings.Mode.RACE, 1, 600, 60, RaceSettings.Vehicle.NONE, 1, Optional.empty(), false, Optional.empty(),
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
}
