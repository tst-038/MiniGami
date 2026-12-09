package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.core.result.MatchResult;
import io.github.tst_038.minigami.core.roster.MatchTeam;
import io.github.tst_038.minigami.core.roster.Participant;
import io.github.tst_038.minigami.core.roster.Roster;
import io.github.tst_038.minigami.core.score.Scores;
import io.github.tst_038.minigami.core.win.WinCondition;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;

/**
 * The fastest run each racer finished in a match where they may go as often as they like, and the racers placed by it:
 * the fastest first, and a run set earlier ahead of one as fast set later. A team places by its fastest racer; racers who
 * left place after those still in.
 *
 * <p>The time decides when it is over; this ends the match early once nobody is left in it, or every racer still in has
 * finished every attempt they get.
 */
final class FastestRuns implements WinCondition {

    /** The run of a racer without one, ranking after every real run. */
    private static final Run LAST = new Run(Long.MAX_VALUE, Long.MAX_VALUE);

    /**
     * Keeps a finished run if it is the racer's fastest, or as fast as it and set earlier.
     *
     * @return whether it is
     */
    boolean record(UUID racer, long millis, long tick) {
        var run = new Run(millis, tick);
        var before = fastest.get(racer);
        if (before != null && before.compareTo(run) <= 0) {
            return false;
        }
        fastest.put(racer, run);
        return true;
    }

    OptionalLong of(UUID racer) {
        var run = fastest.get(racer);
        return run == null ? OptionalLong.empty() : OptionalLong.of(run.millis());
    }

    /** Whether this is the fastest run of all, as fast as another's or faster. */
    boolean leads(long millis) {
        return fastest.values().stream().allMatch(other -> millis <= other);
    }

    /** Where the racer stands among these racers, from 1, by their fastest run. */
    int place(UUID racer, Collection<UUID> racers) {
        var mine = orLast(racer);
        return 1 + (int) racers.stream().filter(other -> orLast(other).compareTo(mine) < 0).count();
    }

    @Override
    public Optional<MatchResult> check(Roster roster, Scores scores) {
        return roster.alive().isEmpty() ? Optional.of(finalResult(roster, scores)) : Optional.empty();
    }

    @Override
    public MatchResult finalResult(Roster roster, Scores scores) {
        return Placings.of(roster, Comparator.comparing(this::fastestOf));
    }

    private Run fastestOf(MatchTeam team) {
        return team.ids().stream().map(this::orLast).min(Comparator.naturalOrder()).orElse(LAST);
    }

    /** The racer's fastest run, or past every run for one without. */
    private Run orLast(UUID racer) {
        return fastest.getOrDefault(racer, LAST);
    }
}
