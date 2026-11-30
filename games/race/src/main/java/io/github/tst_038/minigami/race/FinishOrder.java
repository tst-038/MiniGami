package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.core.result.MatchResult;
import io.github.tst_038.minigami.core.roster.MatchTeam;
import io.github.tst_038.minigami.core.roster.Roster;
import io.github.tst_038.minigami.core.score.Scores;
import io.github.tst_038.minigami.core.win.WinCondition;
import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/**
 * Places racers by how far they got, their {@link TrackPosition}: those who finished passed every gate, so they place first,
 * in the order they finished, and of the others, those further along the course place higher. Racers who left place after
 * those still in, and racers who passed nothing share a place. A team places by its best racer; a racer without a team is a
 * team of one.
 *
 * <p>The race decides when it is over (when everyone finished or the time is up); this only places the racers, and ends
 * the match early only when nobody is left in it.
 */
final class FinishOrder implements WinCondition {

    private final Function<UUID, TrackPosition> positions;

    /** @param positions where each racer is on the course */
    FinishOrder(Function<UUID, TrackPosition> positions) {
        this.positions = positions;
    }

    @Override
    public Optional<MatchResult> check(Roster roster, Scores scores) {
        return roster.alive().isEmpty() ? Optional.of(finalResult(roster, scores)) : Optional.empty();
    }

    @Override
    public MatchResult finalResult(Roster roster, Scores scores) {
        return Placings.of(roster, Comparator.comparing(this::best, TrackPosition.AHEAD_FIRST));
    }

    /** A team as far as its best racer got. */
    private TrackPosition best(MatchTeam team) {
        return team.ids().stream().map(positions).min(TrackPosition.AHEAD_FIRST).orElseThrow();
    }
}
