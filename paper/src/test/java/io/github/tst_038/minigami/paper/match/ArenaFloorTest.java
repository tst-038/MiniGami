package io.github.tst_038.minigami.paper.match;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.api.region.Region;
import io.github.tst_038.minigami.paper.arena.Arena;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import org.bukkit.Location;
import org.junit.jupiter.api.Test;

class ArenaFloorTest {

    private static final Region MAP = new Region("map", null, 0, 60, 0, 10, 70, 10);

    private static Arena arena(Optional<Region> map, List<Region> playRegions, Optional<Location> spectatorSpot, Optional<Location> respawningSpot) {
        return new Arena("test", null, List.of(), Optional.empty(), spectatorSpot, Map.of(), map, List.of(), playRegions, respawningSpot);
    }

    @Test
    void floorIsTheLowestMinYOfTheRegionsTheGamePlaysIn() {
        var low = new Region("low", null, 0, 40, 0, 5, 50, 5);
        var high = new Region("high", null, 0, 55, 0, 5, 65, 5);

        assertEquals(OptionalInt.of(40), arena(Optional.of(MAP), List.of(high, low), Optional.empty(), Optional.empty()).floor());
        assertEquals(OptionalInt.of(60), arena(Optional.of(MAP), List.of(), Optional.empty(), Optional.empty()).floor());
    }

    @Test
    void floorIsEmptyWithoutAnArea() {
        var arena = arena(Optional.empty(), List.of(), Optional.of(new Location(null, 0, 50, 0)), Optional.of(new Location(null, 0, 45, 0)));

        assertEquals(OptionalInt.empty(), arena.floor());
        assertEquals(OptionalDouble.empty(), ArenaFloor.of(arena));
    }

    @Test
    void aSpectatorOrRespawningSpotBelowTheFloorLowersIt() {
        assertEquals(OptionalDouble.of(58.5), ArenaFloor.of(arena(Optional.of(MAP), List.of(),
                Optional.of(new Location(null, 0, 58.5, 0)), Optional.empty())));
        assertEquals(OptionalDouble.of(55.5), ArenaFloor.of(arena(Optional.of(MAP), List.of(),
                Optional.of(new Location(null, 0, 70, 0)), Optional.of(new Location(null, 0, 55.5, 0)))));
    }

    @Test
    void aSpotOrSpawnAboveTheFloorLeavesItAlone() {
        var withHighSpots = arena(Optional.of(MAP), List.of(),
                Optional.of(new Location(null, 0, 70, 0)), Optional.of(new Location(null, 0, 75, 0)));
        var withHighSpawn = new Arena("test", null,
                List.of(new Arena.Spawn(new Location(null, 0, 80, 0), Optional.empty())),
                Optional.empty(), Optional.empty(), Map.of(), Optional.of(MAP), List.of());

        assertEquals(OptionalDouble.of(60), ArenaFloor.of(withHighSpots));
        assertEquals(OptionalDouble.of(60), ArenaFloor.of(withHighSpawn));
    }

    @Test
    void aSpawnBelowTheFloorLowersIt() {
        var withLowSpawn = new Arena("test", null,
                List.of(new Arena.Spawn(new Location(null, 0, 45, 0), Optional.empty())),
                Optional.empty(), Optional.empty(), Map.of(), Optional.of(MAP), List.of());

        assertEquals(OptionalDouble.of(45), ArenaFloor.of(withLowSpawn));
    }

    @Test
    void onlyAHeightBelowTheFloorIsRescued() {
        assertTrue(ArenaFloor.below(60, 59.9));
        assertFalse(ArenaFloor.below(60, 60));
        assertFalse(ArenaFloor.below(60, 60.1));
    }
}
