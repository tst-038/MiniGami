package io.github.tst_038.minigami.race;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Vehicle;
import org.bukkit.util.Vector;

/** The vehicle of each racer, picked at random from the allowed types, which can't be broken, goes away when the race is over, and is never saved with the racer, so a quit and login can't bring it back. */
final class RacerVehicles {

    private final Map<UUID, Vehicle> vehicles = new HashMap<>();
    /** Racers whose vehicle was taken away for good, who never get another one. */
    private final Set<UUID> retired = new HashSet<>();
    private final List<VehicleType> types;
    private boolean released;
    /** The racer being taken out of their vehicle to be seated again, who the vehicle does not hold meanwhile. */
    private UUID reseating;

    RacerVehicles(Collection<VehicleType> types) {
        this.types = List.copyOf(types);
    }

    /** Puts the racer in their vehicle at this spot, bringing the vehicle along, or a new one if theirs is gone; a racer retired gets none. */
    void seat(Player player, Location at) {
        if (retired.contains(player.getUniqueId())) {
            player.teleport(at);
            return;
        }
        var vehicle = vehicles.get(player.getUniqueId());
        if (vehicle == null || !vehicle.isValid()) {
            var type = types.get(ThreadLocalRandom.current().nextInt(types.size()));
            vehicle = at.getWorld().spawn(at, type.entity(), spawned -> {
                spawned.setInvulnerable(true);
                spawned.setPersistent(false);
            });
            vehicles.put(player.getUniqueId(), vehicle);
        }
        if (vehicle.getPassengers().contains(player)) {
            reseating = player.getUniqueId();
            try {
                vehicle.removePassenger(player);
            } finally {
                reseating = null;
            }
        }
        vehicle.teleport(at);
        player.teleport(at);
        vehicle.addPassenger(player);
        vehicle.setVelocity(new Vector());
    }

    /** Whether this is the racer's vehicle, which they may not leave. */
    boolean holds(Player player, Entity vehicle) {
        return !released && !player.getUniqueId().equals(reseating) && vehicle.equals(vehicles.get(player.getUniqueId()));
    }

    /** Takes the racer's vehicle away for good, letting them out, such as when they are out of the race or finished their attempts. */
    void free(Player player) {
        retired.add(player.getUniqueId());
        var vehicle = vehicles.remove(player.getUniqueId());
        if (vehicle != null) {
            vehicle.remove();
        }
    }

    /** Takes away the vehicles of everyone not in {@code present}, such as racers who quit or are out; they get a new one when they come back. */
    void freeAbsent(Collection<UUID> present) {
        vehicles.entrySet().removeIf(entry -> {
            boolean gone = !present.contains(entry.getKey());
            if (gone) {
                entry.getValue().remove();
            }
            return gone;
        });
    }

    /** Takes every vehicle away, letting the racers out. */
    void release() {
        released = true;
        vehicles.values().forEach(Entity::remove);
        vehicles.clear();
    }
}
