package io.github.tst_038.minigami.paper.match;

import io.github.tst_038.minigami.core.colour.ColourMatch;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

/**
 * The colours of a match's teams: each team's exact colour, and the legacy colour the scoreboard
 * gives it (glow, the vanilla name), the same if the colour is one, else the nearest one no other team
 * of the match has while one is free.
 */
final class TeamColours {

    /** Sorted, so ties always go the same way. */
    private static final List<NamedTextColor> LEGACY = NamedTextColor.NAMES.values().stream().sorted(Comparator.comparingInt(TextColor::value)).toList();

    private final Map<String, TextColor> colours;
    private final Map<String, NamedTextColor> legacy = new HashMap<>();

    /** @param colours every team the match can have, by id, in the order teams are handed out */
    TeamColours(SequencedMap<String, TextColor> colours) {
        this.colours = Map.copyOf(colours);
        var chosen = ColourMatch.assign(colours.values().stream().map(TextColor::value).toList(), LEGACY.stream().map(TextColor::value).toList());
        var ids = List.copyOf(colours.keySet());
        for (int i = 0; i < ids.size(); i++) {
            legacy.put(ids.get(i), LEGACY.get(chosen.get(i)));
        }
    }

    /**
     * A team beyond those given, which only an admin adding players past the maximum makes, has the
     * colour it is named after.
     *
     * @throws java.util.NoSuchElementException for a team that is neither given nor named after a colour
     */
    TextColor colour(String teamId) {
        var colour = colours.get(teamId);
        return colour != null ? colour : NamedTextColor.NAMES.valueOrThrow(teamId);
    }

    // shortcut: a team beyond those given may share a legacy colour; give it a free one if over-full matches become common.
    NamedTextColor legacy(String teamId) {
        var colour = legacy.get(teamId);
        return colour != null ? colour : NamedTextColor.nearestTo(colour(teamId));
    }
}
