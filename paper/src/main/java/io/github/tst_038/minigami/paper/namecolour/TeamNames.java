package io.github.tst_038.minigami.paper.namecolour;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;

/** The names a match shows in the tab list and in chat. */
final class TeamNames {

    private TeamNames() {
    }

    /**
     * The name entirely in the team colour: every colour it had of its own is removed, and bold, italics, hover and the like
     * stay, so a styled nickname keeps its look in the team's colour.
     */
    static Component coloured(Component name, TextColor colour) {
        return withoutColour(name).color(colour);
    }

    private static Component withoutColour(Component name) {
        return name.color(null).children(name.children().stream().map(TeamNames::withoutColour).toList());
    }
}
