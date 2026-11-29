package io.github.tst_038.minigami.paper.match;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.SequencedMap;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.junit.jupiter.api.Test;

class TeamColoursTest {

    private static TeamColours of(Object... idsAndColours) {
        SequencedMap<String, TextColor> colours = new LinkedHashMap<>();
        for (int i = 0; i < idsAndColours.length; i += 2) {
            colours.put((String) idsAndColours[i], (TextColor) idsAndColours[i + 1]);
        }
        return new TeamColours(colours);
    }

    @Test
    void aLegacyColourIsItsOwnLegacyColour() {
        var colours = of("red", NamedTextColor.RED, "blue", NamedTextColor.BLUE);

        assertEquals(NamedTextColor.RED, colours.legacy("red"));
        assertEquals(NamedTextColor.BLUE, colours.legacy("blue"));
    }

    @Test
    void twoTeamsOfOneColourGetDifferentLegacyColoursButKeepTheirColour() {
        var colours = of("seeker", NamedTextColor.RED, "red", NamedTextColor.RED);

        assertEquals(NamedTextColor.RED, colours.legacy("seeker"));
        assertEquals(NamedTextColor.DARK_RED, colours.legacy("red"));
        assertEquals(NamedTextColor.RED, colours.colour("red"));
    }

    @Test
    void anyColourGetsTheNearestLegacyColour() {
        var navy = TextColor.color(0x3030C0);

        var colours = of("navy", navy);

        assertEquals(navy, colours.colour("navy"));
        assertEquals(NamedTextColor.DARK_BLUE, colours.legacy("navy"));
    }

    @Test
    void aTeamFormedLaterTakesTheNearestFreeLegacyColourAndKeepsIt() {
        var colours = of("seeker", NamedTextColor.RED, "blue", NamedTextColor.BLUE);

        assertEquals(NamedTextColor.RED, colours.colour("red"));
        assertEquals(NamedTextColor.DARK_RED, colours.legacy("red"));
        assertEquals(NamedTextColor.BLUE, colours.legacy("blue"));
        assertEquals(NamedTextColor.DARK_RED, colours.legacy("red"));
    }

    @Test
    void aTeamNamedAfterNoColourStillGetsAFreeOne() {
        var colours = of("black", NamedTextColor.BLACK);

        assertEquals(NamedTextColor.DARK_BLUE, colours.colour("ghosts"));
        assertEquals(NamedTextColor.DARK_BLUE, colours.legacy("ghosts"));
    }

    @Test
    void repeatsOnlyOnceAllSixteenAreTaken() {
        var colours = of();
        NamedTextColor.NAMES.keys().stream().sorted().forEach(colours::legacy);

        assertEquals(16, NamedTextColor.NAMES.keys().stream().map(colours::legacy).distinct().count());
        assertEquals(NamedTextColor.BLACK, colours.legacy("seventeenth"));
    }
}
