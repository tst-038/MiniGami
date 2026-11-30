package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.config.ConfigReader;
import io.github.tst_038.minigami.api.config.setting.Setting;
import io.github.tst_038.minigami.api.feature.Feature;
import io.github.tst_038.minigami.api.game.AnnounceWinner;
import io.github.tst_038.minigami.api.game.GameType;
import io.github.tst_038.minigami.api.game.MatchRules;
import io.github.tst_038.minigami.core.phase.Phase;
import io.github.tst_038.minigami.core.stat.Stat;
import io.github.tst_038.minigami.core.stat.StatFamily;
import io.github.tst_038.minigami.core.win.WinCondition;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Racers go round a course of checkpoints to the finish, for one lap or more, on foot, in a boat, or flying with what
 * the game's kit gives them. How it is won depends on its {@code mode}: the first to finish, the last left as the last racer
 * is out every lap, or the fastest of as many runs as racers like.
 *
 * <p>The arena needs a region {@code finish} and the checkpoints in order as regions {@code checkpoint-1},
 * {@code checkpoint-2} and so on. Racers start at the spawns; the finish also ends each lap. Track points
 * ({@code track-point-<section>-<number>}, see {@link Course}) are optional and only tell the race order between checkpoints.
 *
 * <p>Game settings, all optional: see {@link RaceSettings}.
 */
public final class Race implements GameType {

    static final String RACING = "racing";

    // Times and speeds only compare on the same course raced the same way, so they are kept per variant on an arena: a time trial's
    // run of one lap is no race of three, and an elimination race is ridden differently again.
    static final Stat FASTEST_LAP = Stat.lowest("fastest-lap", Stat.Unit.MILLIS).perCourse();
    static final Stat BEST_TIME = Stat.lowest("best-time", Stat.Unit.MILLIS).perCourse();
    static final Stat TOP_SPEED = Stat.highest("top-speed", Stat.Unit.HUNDREDTHS).perCourse();
    /** The fastest time through each section of a lap ({@link Progress.Section}): {@code section-1}, {@code section-2}, ... as the arena has them. */
    static final StatFamily SECTIONS = new StatFamily(Stat.lowest("section", Stat.Unit.MILLIS).perCourse());
    static final Stat FINISHES = new Stat("finishes");
    static final Stat LAPS = new Stat("laps");

    private final RaceSettings settings;

    public Race() {
        this(RaceSettings.defaults());
    }

    private Race(RaceSettings settings) {
        this.settings = settings;
    }

    @Override
    public String id() {
        return "race";
    }

    @Override
    public List<Phase> phases() {
        return List.of(Phase.untimed("waiting"), Phase.timed(RACING, settings.playSeconds() * 20L), Phase.timed("ending", 10 * 20));
    }

    /** Every kind of race follows the racers round the course the same way; its mode adds what it needs and decides the winner. */
    @Override
    public MatchRules rules() {
        var run = new RaceRun(settings);
        var mode = settings.mode().start(run);
        var racing = new ArrayList<Feature>(List.of(run::begin, new Laps(run, mode), new Vehicles(run), new SendBack(run)));
        racing.addAll(mode.features());
        return new MatchRules(Map.of(RACING, racing, "ending", List.of(new AnnounceWinner())), mode.winCondition());
    }

    @Override
    public Map<String, List<Feature>> features() {
        return rules().features();
    }

    @Override
    public List<String> regions() {
        return List.of(Course.FINISH);
    }

    @Override
    public List<String> regionGroups() {
        return List.of(Course.CHECKPOINT);
    }

    @Override
    public Optional<Stat> pointsStat() {
        // Points are the gates passed, which tells nothing over more matches than one.
        return Optional.empty();
    }

    @Override
    public Set<Stat> stats() {
        return Set.of(FASTEST_LAP, BEST_TIME, TOP_SPEED, FINISHES, LAPS);
    }

    @Override
    public Set<StatFamily> statFamilies() {
        return Set.of(SECTIONS);
    }

    @Override
    public WinCondition winCondition() {
        return rules().winCondition();
    }

    @Override
    public List<Setting<?>> settings() {
        return RaceSettings.ALL;
    }

    @Override
    public GameType configure(ConfigReader config) {
        return new Race(RaceSettings.read(config));
    }
}
