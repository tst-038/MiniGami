package io.github.tst_038.minigami.paper.match;

import io.github.tst_038.minigami.paper.arena.Arena;
import java.util.OptionalDouble;

/**
 * The height below which a watcher is brought back up. The spectator and respawning spots and the arena's
 * spawns lower it, so a rescue destination below the play area can't send watchers back down forever.
 */
final class ArenaFloor {

    private ArenaFloor() {}

    /** The rescue floor of the arena; empty when the arena has no area and only the void rescue applies. */
    static OptionalDouble of(Arena arena) {
        var floor = arena.floor();
        if (floor.isEmpty()) {
            return OptionalDouble.empty();
        }
        double lowest = floor.getAsInt();
        var spectatorSpot = arena.spectatorSpot();
        if (spectatorSpot.isPresent()) {
            lowest = Math.min(lowest, spectatorSpot.get().getY());
        }
        var respawningSpot = arena.respawningSpot();
        if (respawningSpot.isPresent()) {
            lowest = Math.min(lowest, respawningSpot.get().getY());
        }
        for (var spawn : arena.spawns()) {
            lowest = Math.min(lowest, spawn.location().getY());
        }
        return OptionalDouble.of(lowest);
    }

    /** Whether a watcher at this height is below the floor and should be brought back up. */
    static boolean below(double floor, double y) {
        return y < floor;
    }
}
