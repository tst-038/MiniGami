package io.github.tst_038.minigami.paper.click;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class ClicksTest {

    private static final ClickEvent<?> CLICK = ClickEvent.runCommand("/x");

    @Test
    void theClickIsOnlyMadeForTextsThatUseTheTag() {
        var calls = new AtomicInteger();
        var tag = Clicks.lazily("join", () -> {
            calls.incrementAndGet();
            return CLICK;
        });

        MiniMessage.miniMessage().deserialize("<gray>joined", tag);
        assertEquals(0, calls.get(), "a text without the tag makes no callback");

        var text = MiniMessage.miniMessage().deserialize("<join>[Join]</join>", tag);
        assertEquals(1, calls.get(), "the tag makes one callback");
        var clicked = clickedPart(text, CLICK);
        assertTrue(clicked.isPresent(), "the [Join] part carries the click");
        assertEquals("[Join]", PlainTextComponentSerializer.plainText().serialize(clicked.get()));
    }

    private static Optional<Component> clickedPart(Component component, ClickEvent<?> click) {
        if (click.equals(component.clickEvent())) {
            return Optional.of(component);
        }
        for (var child : component.children()) {
            var found = clickedPart(child, click);
            if (found.isPresent()) {
                return found;
            }
        }
        return Optional.empty();
    }
}
