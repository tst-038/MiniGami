package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.feature.Feature;
import io.github.tst_038.minigami.api.feature.MatchContext;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDismountEvent;

/** Seats every racer in a boat of their own as the race starts, keeps them in it, and takes the boats away of those who quit and after the race. */
final class Vehicles implements Feature {

    private final RaceRun run;

    Vehicles(RaceRun run) {
        this.run = run;
    }

    @Override
    public void enable(MatchContext context) {
        run.boats().ifPresent(boats -> {
            context.players().forEach(player -> boats.seat(player, RaceRun.spotOf(player)));
            // Dying takes the racer out of the boat; the respawn seats them again.
            context.on(EntityDismountEvent.class, event -> {
                if (event.getEntity() instanceof Player player && !player.isDead() && boats.holds(player, event.getDismounted())) {
                    event.setCancelled(true);
                }
            });
            // A racer who quit is still the boat's passenger while the server disconnects them, so the boat goes a tick later, on the
            // match clock, once vanilla is done with the passengers. This also frees the boat of one who left for good or is out.
            context.scope().register(context.clock().repeat(1, () ->
                    boats.freeAbsent(context.players().stream().map(Player::getUniqueId).toList())));
            context.scope().register(boats::release);
        });
    }
}
