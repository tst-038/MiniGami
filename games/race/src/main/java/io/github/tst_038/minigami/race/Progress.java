package io.github.tst_038.minigami.race;

import java.util.OptionalInt;

/**
 * How far one racer is: the gate they need next, the laps they have done and when. Gates count only in order: one
 * behind them is ignored, as is the finish before the lap has begun (where a racer starting behind the line crosses
 * it); one ahead means they missed those in between, which sends them back once they missed too many.
 *
 * <p>Every gate that counts is a point, so the points say how far along a racer is, and those of a racer who finished
 * are the most there are. A race without a lap limit never finishes.
 */
final class Progress {

    /**
     * The stretch of a lap between two gates in a row, ridden through: section 1 from the start of the lap (the race's start, or
     * the finish ending the lap before) to the first checkpoint, the next from there to the second, and the last from the last
     * checkpoint to the finish.
     *
     * @param number from 1
     * @param from the tick it began: when the gate before was passed, or the race began
     * @param ticks how long it took
     */
    record Section(int number, long from, long ticks) {
    }

    /** What passing a gate did. */
    sealed interface Pass {
        /** It was the gate they needed, so it ended a section. */
        sealed interface Through extends Pass {
            Section section();
        }

        /** It was the checkpoint they needed. */
        record Counted(int gate, Section section) implements Through {
        }

        /** It was the finish, and laps are left. */
        record Lap(int lap, long lapTicks, Section section) implements Through {
        }

        /** It was the finish of their last lap. */
        record Finished(long lapTicks, long raceTicks, Section section) implements Through {
        }

        /** They skipped this many gates, as many as may be missed or more, and go back to the last one they passed. */
        record Missed(int gates) implements Pass {
        }

        /** It doesn't count. */
        record Ignored() implements Pass {
        }
    }

    private static final Pass IGNORED = new Pass.Ignored();

    private final int gates;
    private final OptionalInt laps;
    private final int missable;
    private final long start;
    private int next;
    private int lapsDone;
    private long lapStart;
    private long reachedAt;
    private long lastLapTicks;

    /**
     * @param gates the gates of a lap, the finish included
     * @param laps how many laps the race has; empty for no limit
     * @param missable how many gates in a row may be missed before it sends them back; fewer missed just don't count yet
     * @param start the tick the race began
     */
    Progress(int gates, OptionalInt laps, int missable, long start) {
        if (gates < 2 || laps.orElse(1) < 1 || missable < 1) {
            throw new IllegalArgumentException("A race needs two gates, a lap and a gate that may be missed");
        }
        this.gates = gates;
        this.laps = laps;
        this.missable = missable;
        this.start = start;
        this.lapStart = start;
        this.reachedAt = start;
    }

    /**
     * How far a racer is once everyone is regrouped: as many laps done as the leader, back before the first gate, with the lap
     * begun on tick {@code now} while their race time still counts from the start.
     *
     * @param lapsDone how many laps the leader had completed
     */
    Progress regrouped(int lapsDone, long now) {
        if (lapsDone < 0 || (laps.isPresent() && lapsDone > laps.getAsInt())) {
            throw new IllegalArgumentException("A regrouped racer can't be past the race's last lap");
        }
        var regrouped = new Progress(gates, laps, missable, start);
        regrouped.lapsDone = lapsDone;
        regrouped.reachedAt = now;
        regrouped.lapStart = now;
        return regrouped;
    }

    /** The racer entered the gate with this index (the finish is the last) on tick {@code now}. */
    Pass pass(int gate, long now) {
        int finish = gates - 1;
        if (finished() || gate < next || (gate == finish && next == 0)) {
            return IGNORED;
        }
        if (gate > next) {
            int missed = gate - next;
            return missed >= missable ? new Pass.Missed(missed) : IGNORED;
        }
        var section = new Section(gate + 1, reachedAt, now - reachedAt);
        reachedAt = now;
        if (gate < finish) {
            next++;
            return new Pass.Counted(gate, section);
        }
        long lapTicks = now - lapStart;
        lastLapTicks = lapTicks;
        lapStart = now;
        lapsDone++;
        next = 0;
        return finished() ? new Pass.Finished(lapTicks, now - start, section) : new Pass.Lap(lapsDone, lapTicks, section);
    }

    boolean finished() {
        return laps.isPresent() && lapsDone == laps.getAsInt();
    }

    /** The gates that count in the whole race, over all laps: the points of a racer who finished; empty without a lap limit. */
    OptionalInt allPoints() {
        return laps.isPresent() ? OptionalInt.of(laps.getAsInt() * gates) : OptionalInt.empty();
    }

    /** How long after the start they last passed a gate that counted, in ticks; 0 before they passed one. */
    long reachedTicks() {
        return reachedAt - start;
    }

    /** How long the race has gone for them on tick {@code now}; stands still once they finished. */
    long raceTicks(long now) {
        return (finished() ? reachedAt : now) - start;
    }

    /** How long their lap has gone for on tick {@code now}; once they finished, how long their last one took. */
    long lapTicks(long now) {
        return finished() ? lastLapTicks : now - lapStart;
    }

    /** The gates that counted, over all laps. */
    int points() {
        return lapsDone * gates + next;
    }

    /** The index of the gate they need next, which ends the section they are riding. */
    int nextGate() {
        return next;
    }

    /** The lap they are on, from 1; the last one once they finished. */
    int lap() {
        return laps.isPresent() ? Math.min(lapsDone + 1, laps.getAsInt()) : lapsDone + 1;
    }

    /** The checkpoints of this lap they passed, the finish not counted; all of them once they finished. */
    int checkpointsPassed() {
        return finished() ? gates - 1 : next;
    }
}
