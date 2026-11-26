package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.config.ConfigReader;
import io.github.tst_038.minigami.api.config.setting.Setting;
import io.github.tst_038.minigami.api.feature.Feature;
import io.github.tst_038.minigami.api.game.AnnounceWinner;
import io.github.tst_038.minigami.api.game.GameType;
import io.github.tst_038.minigami.core.phase.Phase;
import io.github.tst_038.minigami.core.stat.Stat;
import io.github.tst_038.minigami.core.win.WinCondition;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Racers go round a course of checkpoints to the finish, for one lap or more, on foot, in a boat, or flying with what
 * the game's kit gives them. Whoever finishes first wins; those who don't finish rank by how far they got.
 *
 * <p>The arena needs a region {@code finish} and the checkpoints in order as regions {@code checkpoint-1},
 * {@code checkpoint-2} and so on. Racers start at the spawns; the finish also ends each lap.
 *
 * <p>Game settings, all optional: see {@link RaceSettings}.
 */
public final class Race implements GameType {

    static final String RACING = "racing";

    static final Stat FASTEST_LAP = Stat.lowest("fastest-lap", Stat.Unit.MILLIS);
    static final Stat BEST_TIME = Stat.lowest("best-time", Stat.Unit.MILLIS);
    static final Stat TOP_SPEED = Stat.highest("top-speed", Stat.Unit.HUNDREDTHS);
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

    @Override
    public Map<String, List<Feature>> features() {
        var run = new RaceRun(settings);
        return Map.of(
                RACING, List.of(run::begin, new Laps(run), new Vehicles(run), new SendBack(run)),
                "ending", List.of(new AnnounceWinner()));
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
    public WinCondition winCondition() {
        return new FinishOrder();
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
