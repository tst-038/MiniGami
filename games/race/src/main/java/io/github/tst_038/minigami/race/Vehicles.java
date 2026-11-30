package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.feature.Feature;
import io.github.tst_038.minigami.api.feature.MatchContext;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDismountEvent;

/** Seats every racer in a boat of their own as the race starts, keeps them in it, and takes the boats away after. */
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
            context.scope().register(boats::release);
        });
    }
}
