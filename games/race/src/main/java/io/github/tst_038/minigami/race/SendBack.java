package io.github.tst_038.minigami.race;

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent;
import io.github.tst_038.minigami.api.feature.Feature;
import io.github.tst_038.minigami.api.feature.MatchContext;
import io.github.tst_038.minigami.api.feature.MatchRejoinEvent;
import io.github.tst_038.minigami.core.roster.Participant;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/**
 * Puts racers back at the gate they last passed: after a respawn or coming back, when they use the reset item, when they
 * land after flying ({@code reset-on-landing}) and when they drop too far below it ({@code reset-drop}).
 *
 * <p>A racer who dies is sent back as they respawn, so a {@code respawn-seconds} wait doesn't apply to a race.
 */
final class SendBack implements Feature {

    private static final NamespacedKey RESET_ITEM = new NamespacedKey("minigami", "race-reset");
    private static final int RESET_SLOT = 8;
    /** How far below their feet a block counts as landed on. */
    private static final double LANDING_DEPTH = 0.05;

    private final RaceRun run;

    SendBack(RaceRun run) {
        this.run = run;
    }

    @Override
    public void enable(MatchContext context) {
        var settings = run.settings();
        settings.resetItem().ifPresent(material -> {
            context.players().forEach(player -> giveResetItem(context, player, material));
            context.on(PlayerInteractEvent.class, event -> {
                if (event.getAction().isRightClick() && isResetItem(event.getItem())) {
                    event.setCancelled(true);
                    sendBack(context, event.getPlayer());
                }
            });
            context.on(PlayerDropItemEvent.class, event -> {
                if (isResetItem(event.getItemDrop().getItemStack())) {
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
        context.scope().register(context.clock().repeat(1, () -> context.players().forEach(player -> watch(context, player))));
    }

    /** Back from a death or from having left: on the course again where they were, with what they reset with. */
    private void returned(MatchContext context, Player player) {
        // One who is out or has finished stays where they are, and gets no boat.
        boolean alive = context.roster().find(player.getUniqueId()).filter(Participant::isAlive).isPresent();
        if (!alive || run.racing(player.getUniqueId()).isEmpty()) {
            return;
        }
        run.sendBack(player, context.clock().elapsedTicks());
        run.settings().resetItem().ifPresent(material -> giveResetItem(context, player, material));
    }

    private void watch(MatchContext context, Player player) {
        run.racing(player.getUniqueId()).ifPresent(racer -> {
            run.resumeGliding(player, racer);
            var settings = run.settings();
            boolean landed = settings.resetOnLanding() && racer.hasFlown() && !player.isGliding() && standsOnABlock(player);
            boolean dropped = settings.resetDrop().filter(drop -> player.getY() < racer.checkpoint().getY() - drop).isPresent();
            if (landed || dropped) {
                sendBack(context, player);
            }
        });
    }

    private void sendBack(MatchContext context, Player player) {
        if (run.racing(player.getUniqueId()).isPresent()) {
            run.sendBack(player, context.clock().elapsedTicks());
            run.flash(context, player, context.messages().render("race.sent-back"));
        }
    }

    /** Judged by the server rather than by what the client says, which it can get wrong or fake. */
    private static boolean standsOnABlock(Player player) {
        return player.getLocation().subtract(0, LANDING_DEPTH, 0).getBlock().isSolid();
    }

    private static void giveResetItem(MatchContext context, Player player, Material material) {
        var item = ItemStack.of(material);
        item.editMeta(meta -> {
            meta.itemName(context.messages().render("race.reset-item"));
            meta.getPersistentDataContainer().set(RESET_ITEM, PersistentDataType.BOOLEAN, true);
        });
        player.getInventory().setItem(RESET_SLOT, item);
    }

    private static boolean isResetItem(ItemStack item) {
        return item != null && item.hasItemMeta() && item.getItemMeta().getPersistentDataContainer().has(RESET_ITEM);
    }
}
