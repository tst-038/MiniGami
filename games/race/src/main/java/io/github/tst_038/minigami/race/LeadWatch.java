package io.github.tst_038.minigami.race;

import java.util.Optional;
import java.util.UUID;

/**
 * Tells when the race has a new leader worth announcing: one who kept the lead for {@link #HOLD_TICKS}, unlike the last one
 * announced. Racers swapping places back and forth within that time announce nothing, and the first leader of the race isn't
 * announced either, since everyone just set off.
 */
final class LeadWatch {

    /** How long a racer must keep the lead before it counts: three seconds. */
    static final long HOLD_TICKS = 60;

    /** The leader who kept the lead long enough last; empty before anyone did. */
    private Optional<UUID> held = Optional.empty();
    private Optional<UUID> leader = Optional.empty();
    private long since;

    /**
     * Looks at who leads on tick {@code now}.
     *
     * @param leader the racer ahead of all others, empty while none is (such as racers level at the start)
     * @return the new leader to announce, once they have kept the lead long enough and if they took it from another
     */
    Optional<UUID> update(Optional<UUID> leader, long now) {
        if (!leader.equals(this.leader)) {
            this.leader = leader;
            since = now;
        }
        if (leader.isEmpty() || leader.equals(held) || now - since < HOLD_TICKS) {
            return Optional.empty();
        }
        var before = held;
        held = leader;
        return before.isPresent() ? leader : Optional.empty();
    }
}
