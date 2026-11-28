package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.core.result.MatchResult;
import io.github.tst_038.minigami.core.roster.MatchTeam;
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
 * the fastest first, racers as fast sharing a place, and those without a run after everyone with one. A team places by its
 * fastest racer; racers who left place after those still in.
 *
 * <p>The time decides when it is over; this ends the match early only when nobody is left in it.
 */
final class FastestRuns implements WinCondition {

    private final Map<UUID, Long> fastest = new HashMap<>();

    /**
     * Keeps a finished run if it is the racer's fastest.
     *
     * @return whether it is
     */
    boolean record(UUID racer, long millis) {
        var before = fastest.get(racer);
        if (before != null && before <= millis) {
            return false;
        }
        fastest.put(racer, millis);
        return true;
    }

    OptionalLong of(UUID racer) {
        var millis = fastest.get(racer);
        return millis == null ? OptionalLong.empty() : OptionalLong.of(millis);
    }

    /** Whether this is the fastest run of all, as fast as another's or faster. */
    boolean leads(long millis) {
        return fastest.values().stream().allMatch(other -> millis <= other);
    }

    /** Where the racer stands among these racers, from 1, by their fastest run. */
    int place(UUID racer, Collection<UUID> racers) {
        long mine = orLast(racer);
        return 1 + (int) racers.stream().filter(other -> orLast(other) < mine).count();
    }

    @Override
    public Optional<MatchResult> check(Roster roster, Scores scores) {
        return roster.alive().isEmpty() ? Optional.of(finalResult(roster, scores)) : Optional.empty();
    }

    @Override
    public MatchResult finalResult(Roster roster, Scores scores) {
        return Placings.of(roster, Comparator.comparingLong(this::fastestOf));
    }

    private long fastestOf(MatchTeam team) {
        return team.ids().stream().mapToLong(this::orLast).min().orElse(Long.MAX_VALUE);
    }

    /** The racer's fastest run, or past every run for one without. */
    private long orLast(UUID racer) {
        return fastest.getOrDefault(racer, Long.MAX_VALUE);
    }
}
