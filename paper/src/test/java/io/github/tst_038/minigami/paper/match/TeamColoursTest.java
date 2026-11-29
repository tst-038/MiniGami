package io.github.tst_038.minigami.paper.match;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.tst_038.minigami.paper.config.Settings;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.DyeColor;
import org.junit.jupiter.api.Test;

class TeamColoursTest {

    private static TeamColours of(Object... idsAndColours) {
        SequencedMap<String, TextColor> colours = new LinkedHashMap<>();
        for (int i = 0; i < idsAndColours.length; i += 2) {
            colours.put((String) idsAndColours[i], (TextColor) idsAndColours[i + 1]);
        }
        return new TeamColours(colours, Map.of());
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
    void aTeamFormedLaterTakesItsPaletteColourAndTheNearestFreeLegacyColourAndKeepsThem() {
        var redDye = TextColor.color(DyeColor.RED.getColor().asRGB());
        SequencedMap<String, TextColor> known = new LinkedHashMap<>(Map.of("seeker", NamedTextColor.DARK_RED));
        var colours = new TeamColours(known, Map.of("red", redDye));

        assertEquals(redDye, colours.colour("red"));
        assertEquals(NamedTextColor.RED, colours.legacy("red"), "dark red, the nearest, is the seeker's");
        assertEquals(NamedTextColor.RED, colours.legacy("red"));
    }

    @Test
    void theDefaultPaletteKeepsItsDyeColoursAndGetsSixteenDifferentLegacyColours() {
        var palette = Settings.DEFAULTS.teamPalette();
        var colours = new TeamColours(new LinkedHashMap<>(palette.colours()), palette.colours());

        palette.ids().forEach(id -> assertEquals(palette.colour(id).orElseThrow(), colours.colour(id), id));
        // Redmean nearest, in palette order, each taking the nearest one still free. Blue dye (#3C44AA) is exactly as near to
        // dark gray as to blue, and dark gray comes first; the last teams get what is left, so black ends on aqua.
        assertEquals(List.of(NamedTextColor.DARK_RED, NamedTextColor.DARK_GRAY, NamedTextColor.DARK_GREEN, NamedTextColor.YELLOW,
                NamedTextColor.WHITE, NamedTextColor.DARK_AQUA, NamedTextColor.LIGHT_PURPLE, NamedTextColor.GOLD, NamedTextColor.GRAY,
                NamedTextColor.GREEN, NamedTextColor.RED, NamedTextColor.BLACK, NamedTextColor.BLUE, NamedTextColor.DARK_PURPLE,
                NamedTextColor.DARK_BLUE, NamedTextColor.AQUA), palette.ids().stream().map(colours::legacy).toList());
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
