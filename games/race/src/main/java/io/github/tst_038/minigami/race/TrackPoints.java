package io.github.tst_038.minigami.race;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;

/**
 * Where one racer is in the race order and when they got there: the gates that counted, the track points they passed in the
 * section they are riding, and the tick they reached each of these points, which tells how far apart two racers are.
 *
 * <p>Passing a track point counts it and every one before it in the section, so one that was skipped doesn't hold the racer
 * back. One they passed already, or one behind them, doesn't move them on, so riding back gains nothing. A gate that counts
 * begins a section with none passed, and being sent back to the gate puts them where they were when they passed it.
 */
final class TrackPoints {

    /** A point that orders racers, the gate they passed or a track point after it, and the tick they reached it. */
    private record Reach(int gates, int trackPoints, long tick) {

        /** Whether this is the same point as the other, whenever either reached it. */
        boolean at(Reach other) {
            return gates == other.gates && trackPoints == other.trackPoints;
        }
    }

    /** Every point they reached and still count, in order. */
    private final List<Reach> reaches = new ArrayList<>();
    private int gates;
    private int passed;
    private long reached = TrackPosition.NEVER;
    private long reachedGate = TrackPosition.NEVER;

    /**
     * Track points of a racer who passed nothing yet.
     */
    TrackPoints() {
    }

    /**
     * Where a racer is put back at the start of a lap after a regroup: as many gates passed as the leader had, none of this
     * lap's track points, and the point they are at reached on {@code tick}, the same for everyone regrouped, so they share a
     * place and their gaps read 0 until the next gate. {@code order} as for {@link #gate}.
     */
    TrackPoints(int gates, long order, long tick) {
        if (gates < 0) {
            throw new IllegalArgumentException("A racer can't have passed a negative number of gates");
        }
        this.gates = gates;
        this.reached = order;
        this.reachedGate = order;
        this.reaches.add(new Reach(gates, 0, tick));
    }

    /** They passed a gate that counted on tick {@code tick}; {@code order} is when, as {@link TrackPosition#reached} counts it. */
    void gate(long order, long tick) {
        gates++;
        passed = 0;
        reached = order;
        reachedGate = order;
        reaches.add(new Reach(gates, 0, tick));
    }

    /**
     * They passed the track point with this index in the section they ride, from 0; {@code order} and {@code tick} as for {@link #gate}.
     *
     * @return whether it moved them on
     */
    boolean pass(int index, long order, long tick) {
        if (index < passed) {
            return false;
        }
        while (passed <= index) {
            reaches.add(new Reach(gates, ++passed, tick));
        }
        reached = order;
        return true;
    }

    /** They were sent back to the gate they last passed: as far along as when they passed it. */
    void back() {
        reaches.subList(reaches.size() - passed, reaches.size()).clear();
        passed = 0;
        reached = reachedGate;
    }

    TrackPosition position() {
        return new TrackPosition(gates, passed, reached);
    }

    /**
     * How many ticks this racer is behind one ahead of them in the race order: how much later they reached the furthest point both
     * reached, as timing does at every point that orders racers and nowhere else, so it changes only as a point is passed. Empty
     * when they have no point in common, and when the other reached that point later: they overtook since, and the gap shows
     * again once this racer reaches the next point the other did.
     */
    OptionalLong ticksBehind(TrackPoints ahead) {
        for (var reach : reaches.reversed()) {
            var there = ahead.reaches.stream().filter(other -> other.at(reach)).findFirst();
            if (there.isPresent()) {
                long behind = reach.tick() - there.get().tick();
                return behind < 0 ? OptionalLong.empty() : OptionalLong.of(behind);
            }
        }
        return OptionalLong.empty();
    }
}
