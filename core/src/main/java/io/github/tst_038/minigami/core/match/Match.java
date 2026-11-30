package io.github.tst_038.minigami.core.match;

import io.github.tst_038.minigami.core.clock.MatchClock;
import io.github.tst_038.minigami.core.phase.Phase;
import io.github.tst_038.minigami.core.phase.PhaseListener;
import io.github.tst_038.minigami.core.phase.PhaseMachine;
import io.github.tst_038.minigami.core.result.MatchResult;
import io.github.tst_038.minigami.core.roster.Roster;
import io.github.tst_038.minigami.core.scope.Scope;
import io.github.tst_038.minigami.core.score.Scores;
import io.github.tst_038.minigami.core.stat.Tally;
import io.github.tst_038.minigami.core.win.WinCondition;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * One running round. Owns its scope, clock, roster, scores, stats and phases, and asks the win condition
 * after every elimination and score change whether it is decided. Once decided it skips to its last
 * phase. Reaching the last phase undecided, for example when time runs out, the win condition gives
 * the final result. When the last phase ends, the match is finished and its owner reads the result
 * and calls {@link #dispose()}.
 *
 * <p>Not thread-safe: use it from the server thread only.
 */
public final class Match {

    private final Scope scope = new Scope();
    private final MatchClock clock = new MatchClock();
    private final Roster roster = new Roster();
    private final Scores scores = new Scores();
    private final Tally stats = new Tally();
    private final PhaseMachine phases;
    private final WinCondition winCondition;
    private final List<Consumer<MatchResult>> resultListeners = new ArrayList<>();
    private MatchResult result;
    private long expectedPhaseTicks;
    private long phaseStart;
    private long countdownStart;

    /** @param phaseListener told when each phase starts, e.g. to enable that phase's features */
    public Match(List<Phase> phases, WinCondition winCondition, PhaseListener phaseListener) {
        this.phases = new PhaseMachine(phases, clock, scope, new PhaseListener() {
            @Override
            public void onEnter(Phase phase, Scope phaseScope) {
                phaseStart = clock.elapsedTicks();
                countdownStart = phaseStart;
                expectedPhaseTicks = 0;
                // A single phase is also the first one; that match is only decided when it runs out.
                if (phases.size() > 1 && phase.equals(phases.getLast())) {
                    decideAsThingsStand();
                }
                phaseListener.onEnter(phase, phaseScope);
            }

            @Override
            public void onFinish() {
                decideAsThingsStand();
                phaseListener.onFinish();
            }
        });
        this.winCondition = winCondition;
    }

    public void start() {
        phases.start();
    }

    /** Advances the match time by one tick; call once per server tick. */
    public void tick() {
        clock.tick();
    }

    public void advancePhase() {
        phases.advance();
    }

    /** Eliminates a participant and ends the match if that decides it. Repeats are ignored. */
    public void eliminate(UUID id) {
        if (roster.eliminate(id) && result == null) {
            winCondition.check(roster, scores).ifPresent(this::end);
        }
    }

    /**
     * Moves a participant to another team mid-match, for example a caught hider who becomes a seeker,
     * and ends the match if that decides it.
     */
    public void switchTeam(UUID id, String team) {
        roster.assignTeam(id, team);
        if (result == null) {
            winCondition.check(roster, scores).ifPresent(this::end);
        }
    }

    /** Gives a participant points, or takes them away when negative, and ends the match if that decides it. */
    public void addPoints(UUID id, int points) {
        scores.add(id, points);
        if (result == null) {
            winCondition.check(roster, scores).ifPresent(this::end);
        }
    }

    /**
     * Skips to a later phase, for example by an admin. Reaching the last phase undecided asks the
     * win condition for the final result, as running out of time would.
     *
     * @throws IllegalArgumentException if there is no such phase after the current one
     */
    public void skipTo(String phaseId) {
        phases.skipTo(phaseId);
    }

    /** The phases after the current one. */
    public List<Phase> laterPhases() {
        return phases.later();
    }

    /**
     * Ends the match with the given result, for example from a time limit or an admin, and skips
     * to the last phase.
     *
     * @throws IllegalStateException if the match already has a result
     */
    public void end(MatchResult result) {
        if (this.result != null) {
            throw new IllegalStateException("Match already has a result");
        }
        decide(result);
        phases.skipToEnd();
    }

    /**
     * Ends the match now with the result the win condition gives as things stand, as if time ran
     * out, for example when an admin ends it.
     *
     * @throws IllegalStateException if the match already has a result
     */
    public void endNow() {
        end(winCondition.finalResult(roster, scores));
    }

    /**
     * Calls the listener once, when the match gets its result and before its last phase starts. A
     * match ended without a result, by {@link #dispose()} before it was decided, never calls it.
     */
    public void onResult(Consumer<MatchResult> listener) {
        resultListeners.add(listener);
    }

    /** The result once decided, at the latest when the last phase starts. */
    public Optional<MatchResult> result() {
        return Optional.ofNullable(result);
    }

    public Optional<Phase> currentPhase() {
        return phases.current();
    }

    /**
     * Says how long an untimed phase is going to last from now, for displays that count down; the phase
     * still ends when something advances it. Calling it again restarts the countdown, e.g. per round of a
     * phase. Forgotten when the phase ends.
     */
    public void expectPhaseToTake(long ticks) {
        expectedPhaseTicks = ticks;
        countdownStart = clock.elapsedTicks();
    }

    /** The ticks the current countdown lasts: the timed phase, or the last expectation; 0 when open-ended. */
    public long phaseLengthTicks() {
        return currentPhase().map(phase -> phase.isTimed() ? phase.durationTicks() : expectedPhaseTicks).orElse(0L);
    }

    /** The ticks left of the current countdown; 0 when open-ended or run out. */
    public long phaseLeftTicks() {
        var length = phaseLengthTicks();
        var start = currentPhase().filter(Phase::isTimed).isPresent() ? phaseStart : countdownStart;
        return Math.max(0, length - (clock.elapsedTicks() - start));
    }

    /** How long the current phase has run, in match ticks, so a pause doesn't count. */
    public long phaseElapsedTicks() {
        return clock.elapsedTicks() - phaseStart;
    }

    /** True once the last phase has ended or the match was disposed. */
    public boolean isFinished() {
        return phases.isFinished() || scope.isClosed();
    }

    /** Releases everything the match owns. Calling it again does nothing. */
    public void dispose() {
        scope.close();
    }

    public Scope scope() {
        return scope;
    }

    public MatchClock clock() {
        return clock;
    }

    public Roster roster() {
        return roster;
    }

    public Scores scores() {
        return scores;
    }

    /** What is counted per participant for the record, apart from the points that decide the match. */
    public Tally stats() {
        return stats;
    }

    private void decideAsThingsStand() {
        if (result == null) {
            decide(winCondition.finalResult(roster, scores));
        }
    }

    private void decide(MatchResult result) {
        this.result = result;
        resultListeners.forEach(listener -> listener.accept(result));
    }
}
