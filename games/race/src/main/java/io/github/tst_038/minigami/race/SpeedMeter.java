package io.github.tst_038.minigami.race;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.OptionalDouble;

/**
 * A racer's speed over the last second, in blocks per second. Averaged over a second, so the bump of a single tick (a
 * boat hitting ice, a rocket's first push) is no top speed. A teleport is no movement, so it starts the second over.
 */
final class SpeedMeter {

    static final int TICKS_PER_SECOND = 20;

    private final Deque<Double> moves = new ArrayDeque<>(TICKS_PER_SECOND);
    private double distance;

    /** How far the racer moved in the last tick, in blocks. */
    void moved(double blocks) {
        moves.addLast(blocks);
        distance += blocks;
        if (moves.size() > TICKS_PER_SECOND) {
            distance -= moves.removeFirst();
        }
    }

    /** Forgets the moves so far, after the racer was put somewhere rather than moved there. */
    void interrupt() {
        moves.clear();
        distance = 0;
    }

    /** The speed over the last second; empty until the racer has moved for a whole second since the start or a teleport. */
    OptionalDouble blocksPerSecond() {
        return moves.size() < TICKS_PER_SECOND ? OptionalDouble.empty() : OptionalDouble.of(distance);
    }
}
