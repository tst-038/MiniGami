package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.config.ConfigReader;
import io.github.tst_038.minigami.api.config.setting.Kind;
import io.github.tst_038.minigami.api.config.setting.Setting;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Function;
import org.bukkit.Material;
import org.bukkit.configuration.MemoryConfiguration;

/**
 * The top-level settings of a race game file; every one is optional.
 *
 * @param mode the kind of race
 * @param laps how many times the course is gone round; empty for as long as it takes, which only an elimination race may have
 * @param eliminatePerLap how many racers an elimination race puts out every time the leader completes a lap
 * @param missable how many checkpoints in a row a racer may miss before being sent back to the last one they passed
 * @param resetDrop how far below the checkpoint they last passed a racer may get before being sent back; empty for no limit
 * @param resetOnLanding whether a racer who lands after flying with an elytra is sent back
 * @param resetItem the item a racer right clicks to send themselves back, such as when their boat is stuck; empty for none
 * @param liveBar whether racers see their times, lap and checkpoint in the action bar all the time
 */
record RaceSettings(Mode mode, OptionalInt laps, int eliminatePerLap, int playSeconds, int finishSeconds, Vehicle vehicle, int missable, Optional<Integer> resetDrop,
                    boolean resetOnLanding, Optional<Material> resetItem, boolean liveBar) {

    /** The kinds of race, each making what one match of it plays by. */
    enum Mode {
        /** Everyone goes once; the first over the finish wins. */
        RACE(FirstToFinish::new),
        /** The last racers are out every time the leader completes a lap. */
        ELIMINATION(Elimination::new),
        /** Everyone goes as often as they like until the time is up; the fastest run wins. */
        TIME_TRIAL(TimeTrial::new);

        private final Function<RaceRun, RaceMode> start;

        Mode(Function<RaceRun, RaceMode> start) {
            this.start = start;
        }

        /** The rules of this kind of race for one match, sharing its run. */
        RaceMode start(RaceRun run) {
            return start.apply(run);
        }
    }

    /** What racers ride, given to them when the race starts. */
    enum Vehicle {
        /** Nothing: they run, or fly with what the kit gives them, such as an elytra. */
        NONE,
        /** A boat each, which they can't leave until the race is over. */
        BOAT
    }

    private static final String INFINITE = "infinite";

    private static final Setting<Mode> MODE = Setting.of("mode", Kind.choice(Mode.class),
            "race: everyone goes once and the first to finish wins; elimination: the last racers are out every time the leader "
                    + "completes a lap (needs 2 laps or more, or infinite laps); time-trial: racers go as often as they like until play-seconds is up "
                    + "and the fastest run wins").orElse(Mode.RACE);
    private static final Setting<OptionalInt> LAPS = Setting.of("laps", Kind.integerOr(INFINITE, 1, 100),
            "how many times the course is gone round; 1 for a course from the start to the finish; infinite, for an elimination "
                    + "race only, goes on until one racer is left or the time is up").orElse(OptionalInt.of(1));
    private static final Setting<Integer> ELIMINATE_PER_LAP = Setting.of("eliminate-per-lap", Kind.integer(1, 100),
            "elimination only: how many of the last racers are out every time the leader completes a lap; someone always stays in").orElse(1);
    private static final Setting<Integer> PLAY_SECONDS = Setting.of("play-seconds", Kind.integer(30, 86400),
            "how long the race lasts at most").orElse(600);
    private static final Setting<Integer> FINISH_SECONDS = Setting.of("finish-seconds", Kind.integer(0, 3600),
            "how long the others have left once the first racer finishes; 0 waits for everyone").orElse(60);
    private static final Setting<Vehicle> VEHICLE = Setting.of("vehicle", Kind.choice(Vehicle.class), "what the racers ride: none or boat")
            .orElse(Vehicle.NONE);
    private static final Setting<Integer> MISSED_CHECKPOINTS = Setting.of("missed-checkpoints", Kind.integer(1, 100),
            "how many checkpoints in a row a racer may miss before being sent back to the last one they passed").orElse(1);
    private static final Setting<Optional<Integer>> RESET_DROP = Setting.of("reset-drop", Kind.optional(Kind.integer(1, 4096)),
            "how many blocks below the checkpoint they last passed a racer may drop before being sent back; left out, any").orElse(Optional.empty());
    private static final Setting<Boolean> RESET_ON_LANDING = Setting.of("reset-on-landing", Kind.bool(),
            "send a racer back when they land after flying with an elytra").orElse(false);
    private static final Setting<Optional<Material>> RESET_ITEM = Setting.of("reset-item", Kind.optional(Kind.material()),
            "an item racers get to right click to go back to the checkpoint they last passed; left out, none").orElse(Optional.empty());

    private static final Setting<Boolean> LIVE_BAR = Setting.of("live-bar", Kind.bool(),
            "show racers their race time, lap time, lap and checkpoint in the action bar all the time (message race.bar)").orElse(true);

    static final List<Setting<?>> ALL = List.of(MODE, LAPS, ELIMINATE_PER_LAP, PLAY_SECONDS, FINISH_SECONDS, VEHICLE, MISSED_CHECKPOINTS, RESET_DROP, RESET_ON_LANDING,
            RESET_ITEM, LIVE_BAR);

    static RaceSettings defaults() {
        return read(ConfigReader.of("", new MemoryConfiguration()));
    }

    static RaceSettings read(ConfigReader config) {
        var settings = new RaceSettings(config.read(MODE), config.read(LAPS), config.read(ELIMINATE_PER_LAP), config.read(PLAY_SECONDS), config.read(FINISH_SECONDS),
                config.read(VEHICLE), config.read(MISSED_CHECKPOINTS), config.read(RESET_DROP), config.read(RESET_ON_LANDING), config.read(RESET_ITEM),
                config.read(LIVE_BAR));
        if (settings.laps().isEmpty() && settings.mode() != Mode.ELIMINATION) {
            config.problem(LAPS.key(), "only an elimination race can have infinite laps: " + settings.mode().name().toLowerCase(Locale.ROOT).replace('_', '-')
                    + " ends when its laps are done, so it needs a number of laps");
        }
        if (settings.mode() == Mode.ELIMINATION && settings.laps().orElse(2) < 2) {
            config.problem(LAPS.key(), "an elimination race puts racers out as laps are completed, so it needs 2 laps or more, or infinite");
        }
        return settings;
    }
}
