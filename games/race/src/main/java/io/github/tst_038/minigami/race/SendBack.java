package io.github.tst_038.minigami.race;

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent;
import io.github.tst_038.minigami.api.feature.Feature;
import io.github.tst_038.minigami.api.feature.MatchContext;
import io.github.tst_038.minigami.api.feature.MatchRejoinEvent;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;

/**
 * Puts racers back at the gate they last passed: after a respawn or coming back, when they use the reset item, when they
 * land after flying ({@code reset-on-landing}) and when they drop too far below it ({@code reset-drop}).
 *
 * <p>Only racers still racing are sent back, use the reset item and keep it; it is taken away when they are out or
 * finished. A finished racer who drops or comes back is put back at the finish.
 *
 * <p>A racer who dies is sent back as they respawn, so a {@code respawn-seconds} wait doesn't apply to a race.
 */
final class SendBack implements Feature {

    /** How far below their feet a block counts as landed on. */
    private static final double LANDING_DEPTH = 0.05;

    private final RaceRun run;
    /** Racers given the reset item, while they still have it. */
    private final Set<UUID> holders = new HashSet<>();

    SendBack(RaceRun run) {
        this.run = run;
    }

    @Override
    public void enable(MatchContext context) {
        var settings = run.settings();
        settings.resetItem().ifPresent(material -> {
            context.players().forEach(player -> give(context, player, material));
            context.on(PlayerInteractEvent.class, event -> {
                if (event.getAction().isRightClick() && ResetItem.isResetItem(event.getItem())) {
                    event.setCancelled(true);
                    if (run.racing(event.getPlayer().getUniqueId()).isPresent()) {
                        sendBack(context, event.getPlayer());
                    }
                }
            });
            context.on(PlayerDropItemEvent.class, event -> {
                if (ResetItem.isResetItem(event.getItemDrop().getItemStack())) {
                    event.setCancelled(true);
                }
            });
        });
        context.on(PlayerPostRespawnEvent.class, event -> returned(context, event.getPlayer()));
        // A tick later, once the login has placed the player; a boat seated during the join event could be undone by it.
        context.on(MatchRejoinEvent.class, event -> {
            var id = event.getPlayer().getUniqueId();
            context.scope().register(context.clock().schedule(1, () -> context.player(id).ifPresent(back -> returned(context, back))));
        });
        context.scope().register(() -> holders.forEach(id -> context.player(id).ifPresent(ResetItem::take)));
        context.scope().register(context.clock().repeat(1, () -> {
            holders.removeIf(id -> {
                if (run.racing(id).isPresent()) {
                    return false;
                }
                context.player(id).ifPresent(ResetItem::take);
                return true;
            });
            context.players().forEach(player -> watch(context, player));
        }));
    }

    /** Back from a death or from having left: on the course again where they were, with what they reset with, or at the finish if finished. */
    private void returned(MatchContext context, Player player) {
        var id = player.getUniqueId();
        if (run.racing(id).isPresent()) {
            run.sendBack(player, context.clock().elapsedTicks());
            run.settings().resetItem().ifPresent(material -> give(context, player, material));
            return;
        }
        // Out racers stay where they are; a finished one goes back to the finish.
        run.racer(id).filter(racer -> racer.progress().finished()).ifPresent(racer -> run.park(player));
    }

    private void watch(MatchContext context, Player player) {
        var id = player.getUniqueId();
        var racing = run.racing(id);
        if (racing.isPresent()) {
            var racer = racing.get();
            run.resumeGliding(player, racer);
            var settings = run.settings();
            boolean landed = settings.resetOnLanding() && racer.hasFlown() && !player.isGliding() && standsOnABlock(player);
            if (landed || dropped(player, racer)) {
                sendBack(context, player);
            }
            return;
        }
        run.racer(id).filter(racer -> racer.progress().finished()).ifPresent(racer -> {
            if (dropped(player, racer)) {
                run.park(player);
            }
        });
    }

    private boolean dropped(Player player, Racer racer) {
        return run.settings().resetDrop().filter(drop -> player.getLocation().getY() < racer.checkpoint().getY() - drop).isPresent();
    }

    private void sendBack(MatchContext context, Player player) {
        run.sendBack(player, context.clock().elapsedTicks());
        run.flash(context, player, context.messages().render("race.sent-back"));
    }

    private void give(MatchContext context, Player player, Material material) {
        ResetItem.give(context, player, material);
        holders.add(player.getUniqueId());
    }

    /** Judged by the server rather than by what the client says, which it can get wrong or fake. */
    private static boolean standsOnABlock(Player player) {
        return player.getLocation().subtract(0, LANDING_DEPTH, 0).getBlock().isSolid();
    }
}
