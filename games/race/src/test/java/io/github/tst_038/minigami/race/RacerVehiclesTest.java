package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.api.feature.FakeMatch;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.boat.OakBoat;
import org.junit.jupiter.api.Test;

class RacerVehiclesTest {

    private final List<Boat> spawned = new ArrayList<>();
    private final List<Boat> removed = new ArrayList<>();
    private final List<Boat> persistent = new ArrayList<>();
    private final World world = FakeMatch.proxy(World.class, Map.of("spawn", (Function<Object[], Object>) args -> {
        var passengers = new ArrayList<Entity>();
        var boat = new OakBoat[1];
        boat[0] = FakeMatch.proxy(OakBoat.class, Map.of("isValid", (Supplier<Object>) () -> !removed.contains(boat[0]),
                "setInvulnerable", (Function<Object[], Object>) a -> null,
                "setPersistent", (Function<Object[], Object>) a -> (Boolean) a[0] ? persistent.add(boat[0]) : persistent.remove(boat[0]),
                "teleport", (Function<Object[], Object>) a -> true, "setVelocity", (Function<Object[], Object>) a -> null,
                "getPassengers", (Supplier<Object>) () -> passengers,
                "addPassenger", (Function<Object[], Object>) a -> passengers.add((Entity) a[0]),
                "remove", (Function<Object[], Object>) a -> removed.add(boat[0])));
        persistent.add(boat[0]);
        @SuppressWarnings("unchecked")
        var init = (Consumer<OakBoat>) args[2];
        init.accept(boat[0]);
        spawned.add(boat[0]);
        return boat[0];
    }));
    private final Location at = new Location(world, 0, 64, 0);

    private static Player racer() {
        return FakeMatch.proxy(Player.class, Map.of("getUniqueId", UUID.randomUUID(), "teleport", (Function<Object[], Object>) args -> true));
    }

    @Test
    void aRacerWhoIsGoneLosesTheBoatAndOthersKeepTheirs() {
        var vehicles = new RacerVehicles(List.of(VehicleType.OAK_BOAT, VehicleType.BIRCH_BOAT));
        var staying = racer();
        var quitting = racer();
        vehicles.seat(staying, at);
        vehicles.seat(quitting, at);

        vehicles.freeAbsent(List.of(staying.getUniqueId()));

        assertEquals(List.of(spawned.get(1)), removed);
    }

    @Test
    void aRacerWhoComesBackIsSeatedInANewBoat() {
        var vehicles = new RacerVehicles(List.of(VehicleType.OAK_BOAT, VehicleType.BIRCH_BOAT));
        var player = racer();
        vehicles.seat(player, at);
        vehicles.freeAbsent(List.of());

        vehicles.seat(player, at);

        assertEquals(2, spawned.size());
        assertTrue(spawned.get(1).getPassengers().contains(player));
        assertTrue(vehicles.holds(player, spawned.get(1)));
    }

    @Test
    void aBoatIsNeverSavedWithTheWorldOrTheRacerSittingInIt() {
        new RacerVehicles(List.of(VehicleType.OAK_BOAT)).seat(racer(), at);

        assertFalse(persistent.contains(spawned.getFirst()));
    }
}
