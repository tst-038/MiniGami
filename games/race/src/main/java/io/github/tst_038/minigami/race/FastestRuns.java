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
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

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

    /** A finished run: how long it took and when it was set, the earlier of two as fast ranking ahead. */
    private record Run(long millis, long tick) implements Comparable<Run> {
        @Override
        public int compareTo(Run other) {
            int byTime = Long.compare(millis, other.millis);
            return byTime != 0 ? byTime : Long.compare(tick, other.tick);
        }
    }

    private final Attempts attempts;
    /** The racers who lined up for this run; a participant who never did cannot finish an attempt. */
    private final Supplier<Set<UUID>> racers;
    private final Map<UUID, Run> fastest = new HashMap<>();

    FastestRuns(Attempts attempts, Supplier<Set<UUID>> racers) {
        this.attempts = attempts;
        this.racers = racers;
    }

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

    /** Whether the racer's fastest run is level with or ahead of every other, by the order runs are placed in. */
    boolean leads(UUID racer) {
        var mine = fastest.get(racer);
        return mine != null && fastest.values().stream().allMatch(other -> mine.compareTo(other) <= 0);
    }

    /** Where the racer stands among these racers, from 1, by their fastest run. */
    int place(UUID racer, Collection<UUID> racers) {
        var mine = orLast(racer);
        return 1 + (int) racers.stream().filter(other -> orLast(other).compareTo(mine) < 0).count();
    }

    /** Whether every racer of this run still in the match has finished every attempt they get. */
    boolean allDone(Roster roster) {
        var entered = racers.get();
        return roster.alive().stream().map(Participant::id).filter(entered::contains).allMatch(attempts::done);
    }

    @Override
    public Optional<MatchResult> check(Roster roster, Scores scores) {
        return allDone(roster) ? Optional.of(finalResult(roster, scores)) : Optional.empty();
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
