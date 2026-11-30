package io.github.tst_038.minigami.paper.namecolour;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class TeamNamesTest {

    private static final TextColor TEAM = TextColor.color(0x12ab34);

    @Test
    void aPlainNameTakesTheTeamColour() {
        assertEquals(Component.text("Steve", TEAM), TeamNames.coloured(Component.text("Steve"), TEAM));
    }

    @Test
    void theNamesOwnColoursGoAtAnyDepthAndTheDecorationsStay() {
        var nick = Component.text("Ste", NamedTextColor.RED).decorate(TextDecoration.BOLD)
                .append(Component.text("ve", NamedTextColor.BLUE).append(Component.text("!", TextColor.color(0xffffff))));

        var shown = TeamNames.coloured(nick, TEAM);

        assertEquals(TEAM, shown.color());
        assertEquals(TextDecoration.State.TRUE, shown.decoration(TextDecoration.BOLD));
        var second = shown.children().getFirst();
        assertNull(second.color());
        assertNull(second.children().getFirst().color());
        assertEquals("Steve!", PlainTextComponentSerializer.plainText().serialize(shown));
    }
}
