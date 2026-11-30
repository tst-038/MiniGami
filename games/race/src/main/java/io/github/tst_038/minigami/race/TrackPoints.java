package io.github.tst_038.minigami.race;

/**
 * The track points one racer passed in the section they are riding, and when they reached their {@link TrackPosition}.
 *
 * <p>Passing a track point counts it and every one before it in the section, so one that was skipped doesn't hold the racer
 * back. One they passed already, or one behind them, doesn't move them on, so riding back gains nothing. A gate that counts
 * begins a section with none passed, and being sent back to the gate puts them where they were when they passed it.
 */
final class TrackPoints {

    private int passed;
    private long reached = TrackPosition.NEVER;
    private long reachedGate = TrackPosition.NEVER;

    /** They passed a gate that counted; {@code order} is when, as {@link TrackPosition#reached} counts it. */
    void gate(long order) {
        passed = 0;
        reached = order;
        reachedGate = order;
    }

    /**
     * They passed the track point with this index in the section they ride, from 0; {@code order} as for {@link #gate}.
     *
     * @return whether it moved them on
     */
    boolean pass(int index, long order) {
        if (index < passed) {
            return false;
        }
        passed = index + 1;
        reached = order;
        return true;
    }

    /** They were sent back to the gate they last passed: as far along as when they passed it. */
    void back() {
        passed = 0;
        reached = reachedGate;
    }

    /** @param gates the gates that counted, over all laps */
    TrackPosition position(int gates) {
        return new TrackPosition(gates, passed, reached);
    }
}
