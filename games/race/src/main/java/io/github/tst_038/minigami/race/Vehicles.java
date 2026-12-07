package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.feature.Feature;
import io.github.tst_038.minigami.api.feature.MatchContext;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDismountEvent;

/** Seats every racer in a vehicle of their own as the race starts, keeps them in it, and takes the vehicles away of those who quit and after the race. */
final class Vehicles implements Feature {

    private final RaceRun run;

    Vehicles(RaceRun run) {
        this.run = run;
    }

    @Override
    public void enable(MatchContext context) {
        run.vehicles().ifPresent(vehicles -> {
            context.players().forEach(player -> vehicles.seat(player, RaceRun.spotOf(player)));
            // Dying takes the racer out of the vehicle; the respawn seats them again.
            context.on(EntityDismountEvent.class, event -> {
                if (event.getEntity() instanceof Player player && !player.isDead() && vehicles.holds(player, event.getDismounted())) {
                    event.setCancelled(true);
                }
            });
            // A racer who quit is still the vehicle's passenger while the server disconnects them, so the vehicle goes a tick later, on the
            // match clock, once vanilla is done with the passengers. This also frees the vehicle of one who left for good or is out.
            context.scope().register(context.clock().repeat(1, () ->
                    vehicles.freeAbsent(context.players().stream().map(Player::getUniqueId).toList())));
            context.scope().register(vehicles::release);
        });
    }
}
