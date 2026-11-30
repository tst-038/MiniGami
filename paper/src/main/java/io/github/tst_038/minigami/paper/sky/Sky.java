package io.github.tst_038.minigami.paper.sky;

import java.util.OptionalInt;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.entity.Player;

/**
 * What the players of one match see of the sky, whatever the world shows everyone else. Only their own view
 * changes, never the world, so an arena can share its world with others.
 *
 * @param time a fixed time of day in ticks; empty: the world's own
 */
public record Sky(OptionalInt time) {

    /** The world's own sky. */
    public static final Sky WORLDS = new Sky(OptionalInt.empty());

    /**
     * Shows it to the player and returns what gives them back the view they had before, such as a time
     * another plugin set for them. That runs once, and only if they are online then: a new login shows the
     * world's own sky anyway.
     */
    public AutoCloseable show(Player player) {
        if (time.isEmpty()) {
            return () -> { };
        }
        var offset = player.getPlayerTimeOffset();
        var relative = player.isPlayerTimeRelative();
        apply(player);
        var id = player.getUniqueId();
        var server = player.getServer();
        var shown = new AtomicBoolean(true);
        return () -> {
            if (shown.getAndSet(false)) {
                var online = server.getPlayer(id);
                if (online != null) {
                    // Offset 0, relative is no time of their own, the same as resetPlayerTime().
                    online.setPlayerTime(offset, relative);
                }
            }
        };
    }

    /** Shows it again to a player it is already {@link #show shown} to, such as after a respawn. */
    public void apply(Player player) {
        time.ifPresent(ticks -> player.setPlayerTime(ticks, false));
    }
}
