package io.github.tst_038.minigami.race;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;

/** How many finished runs each racer of a time trial has ridden, out of the attempts they get. */
final class Attempts {

    private final OptionalInt limit;
    private final Map<UUID, Integer> ridden = new HashMap<>();

    /** @param limit how many finished runs each racer gets; empty for as many as fit in the time */
    Attempts(OptionalInt limit) {
        this.limit = limit;
    }

    /** The finished runs the racer has ridden, which is how many attempts they have used. */
    int used(UUID racer) {
        return ridden.getOrDefault(racer, 0);
    }

    /** The racer finished a run: one attempt used. */
    void use(UUID racer) {
        ridden.merge(racer, 1, Integer::sum);
    }

    /** How many finished runs the racer may still ride; empty without a limit. */
    OptionalInt left(UUID racer) {
        return limit.isPresent() ? OptionalInt.of(Math.max(0, limit.getAsInt() - used(racer))) : OptionalInt.empty();
    }

    /** Whether the racer has finished every run they get. */
    boolean done(UUID racer) {
        return limit.isPresent() && used(racer) >= limit.getAsInt();
    }

    /** Whether every racer still in the match has finished every run they get. */
    boolean allDone(Collection<UUID> alive) {
        return alive.stream().allMatch(this::done);
    }
}
