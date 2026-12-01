package io.github.tst_038.minigami.race;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.boat.OakBoat;
import org.bukkit.util.Vector;

/** The boat of each racer, which can't be broken, goes away when the race is over, and is never saved with the racer, so a quit and login can't bring it back. */
final class Boats {

    private final Map<UUID, Boat> boats = new HashMap<>();
    private boolean released;

    /** Puts the racer in their boat at this spot, bringing the boat along, or a new one if theirs is gone. */
    void seat(Player player, Location at) {
        var boat = boats.get(player.getUniqueId());
        if (boat == null || !boat.isValid()) {
            boat = at.getWorld().spawn(at, OakBoat.class, spawned -> {
                spawned.setInvulnerable(true);
                spawned.setPersistent(false);
            });
            boats.put(player.getUniqueId(), boat);
        }
        // A teleport keeps the passengers, so a seated racer comes along.
        boat.teleport(at);
        if (!boat.getPassengers().contains(player)) {
            player.teleport(at);
            boat.addPassenger(player);
        }
        boat.setVelocity(new Vector());
    }

    /** Whether this is the racer's boat, which they may not leave. */
    boolean holds(Player player, Entity vehicle) {
        return !released && vehicle.equals(boats.get(player.getUniqueId()));
    }

    /** Takes the racer's boat away, letting them out, such as when they are out of the race. */
    void free(Player player) {
        var boat = boats.remove(player.getUniqueId());
        if (boat != null) {
            boat.remove();
        }
    }

    /** Takes away the boats of everyone not in {@code present}, such as racers who quit or are out; they get a new one when they come back. */
    void freeAbsent(Collection<UUID> present) {
        boats.entrySet().removeIf(entry -> {
            boolean gone = !present.contains(entry.getKey());
            if (gone) {
                entry.getValue().remove();
            }
            return gone;
        });
    }

    /** Takes every boat away, letting the racers out. */
    void release() {
        released = true;
        boats.values().forEach(Entity::remove);
        boats.clear();
    }
}
