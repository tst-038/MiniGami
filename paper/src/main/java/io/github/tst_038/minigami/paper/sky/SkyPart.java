package io.github.tst_038.minigami.paper.sky;

import java.util.function.BiConsumer;
import java.util.function.Function;
import org.bukkit.entity.Player;

/**
 * One part of the sky a match shows a player, such as the time or the weather: what the server keeps for them, what
 * the match shows instead, and how to give back what they had.
 */
record SkyPart<T>(Function<Player, T> kept, BiConsumer<Player, T> shown, BiConsumer<Player, T> givenBack) {

    /** Shows the match's value, and returns what gives back the player's own once they are online to take it. */
    AutoCloseable show(Player player, T value) {
        var had = kept().apply(player);
        shown().accept(player, value);
        var id = player.getUniqueId();
        var server = player.getServer();
        return () -> {
            var online = server.getPlayer(id);
            if (online != null) {
                givenBack().accept(online, had);
            }
        };
    }
}
