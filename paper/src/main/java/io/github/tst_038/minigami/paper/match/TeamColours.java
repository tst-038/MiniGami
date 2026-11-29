package io.github.tst_038.minigami.paper.match;

import io.github.tst_038.minigami.api.colour.ColourNames;
import io.github.tst_038.minigami.core.colour.ColourMatch;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.DyeColor;

/**
 * The colours of a match's teams: each team's exact colour, the legacy colour the scoreboard gives it
 * (glow, the vanilla name) and the dye its blocks take: the same if the colour is one, else one no other
 * team of the match has while one is free, chosen for all known teams together so they come out as near
 * as they can.
 */
final class TeamColours {

    /** In the order of their codes, so ties always go the same way. */
    private static final List<NamedTextColor> LEGACY = ColourNames.TEXT_COLOURS;

    /** In the order of {@link DyeColor}, so ties always go the same way. */
    private static final List<DyeColor> DYES = List.of(DyeColor.values());

    private final Map<String, TextColor> colours = new HashMap<>();
    private final Map<String, NamedTextColor> legacy = new HashMap<>();
    private final Map<String, DyeColor> dyes = new HashMap<>();
    private final Map<String, TextColor> palette;

    /**
     * @param colours the teams the match is known to have, by id, in the order teams are handed out
     * @param palette the colour of each team the match may hand out, by id, for a team that only forms later
     */
    TeamColours(SequencedMap<String, TextColor> colours, Map<String, TextColor> palette) {
        this.palette = Map.copyOf(palette);
        this.colours.putAll(colours);
        var wanted = colours.values().stream().map(TextColor::value).toList();
        var legacyChosen = ColourMatch.assign(wanted, values(LEGACY));
        var dyeChosen = ColourMatch.assign(wanted, dyeValues(DYES));
        var ids = List.copyOf(colours.keySet());
        for (int i = 0; i < ids.size(); i++) {
            legacy.put(ids.get(i), LEGACY.get(legacyChosen.get(i)));
            dyes.put(ids.get(i), DYES.get(dyeChosen.get(i)));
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

    DyeColor dye(String teamId) {
        add(teamId);
        return dyes.get(teamId);
    }

    /**
     * A team not known at the start, such as one more formed after an admin added players past the
     * maximum, gets its colours the first time it is asked for and keeps them: its palette colour, and
     * the nearest legacy colour and dye still free. One the palette doesn't have takes the first free
     * legacy colour as its colour too.
     */
    private void add(String teamId) {
        if (legacy.containsKey(teamId)) {
            return;
        }
        var legacyPool = free(LEGACY, legacy.values());
        var own = palette.get(teamId);
        var chosen = own == null ? legacyPool.getFirst() : legacyPool.get(ColourMatch.assign(List.of(own.value()), values(legacyPool)).getFirst());
        var colour = own == null ? chosen : own;
        var dyePool = free(DYES, dyes.values());
        colours.put(teamId, colour);
        legacy.put(teamId, chosen);
        dyes.put(teamId, dyePool.get(ColourMatch.assign(List.of(colour.value()), dyeValues(dyePool)).getFirst()));
    }

    /** The candidates not taken yet, or all of them once every one is. */
    private static <T> List<T> free(List<T> all, Collection<T> taken) {
        var free = all.stream().filter(candidate -> !taken.contains(candidate)).toList();
        return free.isEmpty() ? all : free;
    }

    private static List<Integer> dyeValues(List<DyeColor> dyes) {
        return dyes.stream().map(dye -> dye.getColor().asRGB()).toList();
    }

    private static List<Integer> values(List<NamedTextColor> colours) {
        return colours.stream().map(TextColor::value).toList();
    }
}
