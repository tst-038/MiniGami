package io.github.tst_038.minigami.paper.match;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.paper.config.Settings;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import java.util.stream.IntStream;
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
        // All sixteen at once, as near as they can be in total: each keeps its hue, and only the four gray dyes get grays. Brown
        // takes red and purple blue, the nearest left once the dyes nearer dark red and the purples have them.
        assertEquals(List.of(NamedTextColor.DARK_RED, NamedTextColor.DARK_BLUE, NamedTextColor.DARK_GREEN, NamedTextColor.YELLOW,
                NamedTextColor.AQUA, NamedTextColor.DARK_PURPLE, NamedTextColor.WHITE, NamedTextColor.DARK_GRAY, NamedTextColor.GOLD,
                NamedTextColor.GREEN, NamedTextColor.LIGHT_PURPLE, NamedTextColor.GRAY, NamedTextColor.RED, NamedTextColor.BLUE,
                NamedTextColor.DARK_AQUA, NamedTextColor.BLACK), palette.ids().stream().map(colours::legacy).toList());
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

    private static TextColor rgb(DyeColor dye) {
        return TextColor.color(dye.getColor().asRGB());
    }

    @Test
    void aTeamWithADyesColourGetsThatDyeEvenIfAnotherTeamCameFirst() {
        var colours = of("navy", TextColor.color(0x2020C0), "blue", rgb(DyeColor.BLUE), "red", rgb(DyeColor.RED));

        assertEquals(DyeColor.BLUE, colours.dye("blue"));
        assertEquals(DyeColor.RED, colours.dye("red"));
        assertEquals(DyeColor.PURPLE, colours.dye("navy"), "the nearest dye still free");
    }

    @Test
    void aHexColourGetsTheNearestDye() {
        assertEquals(DyeColor.LIME, of("fresh", TextColor.color(0x70D010)).dye("fresh"));
    }

    @Test
    void teamsOfTheSameColourGetDifferentDyes() {
        var colours = of("a", rgb(DyeColor.RED), "b", rgb(DyeColor.RED));

        assertEquals(DyeColor.RED, colours.dye("a"));
        assertNotEquals(DyeColor.RED, colours.dye("b"));
    }

    @Test
    void aTeamFormedLaterTakesTheNearestFreeDyeAndMovesNoOne() {
        SequencedMap<String, TextColor> known = new LinkedHashMap<>(Map.of("seeker", rgb(DyeColor.RED)));
        var colours = new TeamColours(known, Map.of("crimson", TextColor.color(0xFF0000)));

        assertEquals(DyeColor.RED, colours.dye("seeker"));
        assertNotEquals(DyeColor.RED, colours.dye("crimson"));
        assertEquals(DyeColor.RED, colours.dye("seeker"));
    }

    @Test
    void sixteenTeamsOfTheDefaultPaletteGetSixteenDifferentDyesEachItsOwnColour() {
        var palette = Settings.DEFAULTS.teamPalette();
        var colours = new TeamColours(new LinkedHashMap<>(palette.colours()), palette.colours());

        palette.ids().forEach(id -> assertEquals(palette.colour(id).orElseThrow(), rgb(colours.dye(id)), id));
        assertEquals(16, palette.ids().stream().map(colours::dye).distinct().count());
    }

    @Test
    void sixteenHexTeamsGetSixteenDifferentDyesAndASeventeenthRepeatsOne() {
        var colours = of();
        var dyes = IntStream.range(0, 16).mapToObj(i -> colours.dye("team" + i)).toList();

        assertEquals(16, dyes.stream().distinct().count());
        assertTrue(dyes.contains(colours.dye("team16")));
    }
}
