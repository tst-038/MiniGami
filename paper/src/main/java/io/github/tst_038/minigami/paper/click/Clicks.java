package io.github.tst_038.minigami.paper.click;

import java.util.function.Consumer;
import java.util.function.Supplier;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.entity.Player;

/**
 * Click events that run on the server for whoever clicked. A run-command click makes the client ask the player to
 * confirm a command, which is no way to join a game; a callback does not.
 */
public final class Clicks {

    private Clicks() {
    }

    /**
     * A {@code <name>…</name>} tag that runs the action for whoever clicks; the callback is only made for texts that
     * use the tag.
     */
    public static TagResolver tag(String name, Consumer<Player> action) {
        return lazily(name, () -> by(action));
    }

    static TagResolver lazily(String name, Supplier<ClickEvent<?>> click) {
        return TagResolver.caching(key -> name.equals(key) ? Tag.styling(click.get()) : null);
    }

    /** One message goes to many players and each may click it, so it can be used any number of times. */
    private static ClickEvent<?> by(Consumer<Player> action) {
        return ClickEvent.callback(audience -> {
            if (audience instanceof Player player) {
                action.accept(player);
            }
        }, ClickCallback.Options.builder().uses(ClickCallback.UNLIMITED_USES).build());
    }
}
