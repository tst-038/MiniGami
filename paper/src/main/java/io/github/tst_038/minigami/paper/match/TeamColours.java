package io.github.tst_038.minigami.paper.match;

import io.github.tst_038.minigami.core.colour.ColourMatch;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

/**
 * The colours of a match's teams: each team's exact colour, and the legacy colour the scoreboard
 * gives it (glow, the vanilla name): the same if the colour is one, else one no other team of the match
 * has while one is free, chosen for all known teams together so they come out as near as they can.
 */
final class TeamColours {

    /** In the order of their codes, 0 to f, so ties always go the same way. */
    private static final List<NamedTextColor> LEGACY = List.of(NamedTextColor.BLACK, NamedTextColor.DARK_BLUE, NamedTextColor.DARK_GREEN,
            NamedTextColor.DARK_AQUA, NamedTextColor.DARK_RED, NamedTextColor.DARK_PURPLE, NamedTextColor.GOLD, NamedTextColor.GRAY,
            NamedTextColor.DARK_GRAY, NamedTextColor.BLUE, NamedTextColor.GREEN, NamedTextColor.AQUA, NamedTextColor.RED,
            NamedTextColor.LIGHT_PURPLE, NamedTextColor.YELLOW, NamedTextColor.WHITE);

    private final Map<String, TextColor> colours = new HashMap<>();
    private final Map<String, NamedTextColor> legacy = new HashMap<>();

    /** @param colours the teams the match is known to have, by id, in the order teams are handed out */
    TeamColours(SequencedMap<String, TextColor> colours) {
        this.colours.putAll(colours);
        var chosen = ColourMatch.assign(colours.values().stream().map(TextColor::value).toList(), values(LEGACY));
        var ids = List.copyOf(colours.keySet());
        for (int i = 0; i < ids.size(); i++) {
            legacy.put(ids.get(i), LEGACY.get(chosen.get(i)));
        }
    }

    TextColor colour(String teamId) {
        add(teamId);
        return colours.get(teamId);
    }

    NamedTextColor legacy(String teamId) {
        add(teamId);
        return legacy.get(teamId);
    }

    /**
     * A team not known at the start, such as one more formed after an admin added players past the
     * maximum, gets its colours the first time it is asked for and keeps them: the colour it is named
     * after, if any, and the nearest legacy colour still free. One not named after a colour takes the
     * first free legacy colour as its colour too.
     */
    private void add(String teamId) {
        if (legacy.containsKey(teamId)) {
            return;
        }
        var free = LEGACY.stream().filter(candidate -> !legacy.containsValue(candidate)).toList();
        var pool = free.isEmpty() ? LEGACY : free;
        var named = NamedTextColor.NAMES.value(teamId);
        var chosen = named == null ? pool.getFirst() : pool.get(ColourMatch.assign(List.of(named.value()), values(pool)).getFirst());
        colours.put(teamId, named == null ? chosen : named);
        legacy.put(teamId, chosen);
    }

    private static List<Integer> values(List<NamedTextColor> colours) {
        return colours.stream().map(TextColor::value).toList();
    }
}
