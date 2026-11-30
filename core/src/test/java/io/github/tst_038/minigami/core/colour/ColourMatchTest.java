package io.github.tst_038.minigami.core.colour;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ColourMatchTest {

    private static final int RED = 0xFF5555;
    private static final int DARK_RED = 0xAA0000;
    private static final int BLUE = 0x5555FF;
    private static final int GREEN = 0x55FF55;
    private static final List<Integer> CANDIDATES = List.of(RED, DARK_RED, BLUE, GREEN);

    /** The 16 legacy text colours, in the order of their codes. */
    private static final List<String> LEGACY_NAMES = List.of("black", "dark_blue", "dark_green", "dark_aqua", "dark_red", "dark_purple", "gold", "gray",
            "dark_gray", "blue", "green", "aqua", "red", "light_purple", "yellow", "white");
    private static final List<Integer> LEGACY = List.of(0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA, 0x555555, 0x5555FF,
            0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF);
    private static final Set<String> GRAYS = Set.of("black", "dark_gray", "gray", "white");

    /** The colour of each dye as the server gives it; after the first four, each the one least like all before it. */
    private static final Map<String, Integer> DYES = sequenced("red", 0xB02E26, "blue", 0x3C44AA, "green", 0x5E7C16, "yellow", 0xFED83D,
            "light_blue", 0x3AB3DA, "magenta", 0xC74EBD, "white", 0xF9FFFE, "gray", 0x474F52, "orange", 0xF9801D, "lime", 0x80C71F, "pink", 0xF38BAA,
            "light_gray", 0x9D9D97, "brown", 0x835432, "purple", 0x8932B8, "cyan", 0x169C9C, "black", 0x1D1D21);
    private static final Set<String> GRAY_DYES = Set.of("white", "light_gray", "gray", "black");

    @Test
    void exactColoursGetThemselves() {
        assertEquals(List.of(2, 0, 3), ColourMatch.assign(List.of(BLUE, RED, GREEN), CANDIDATES));
    }

    @Test
    void theSecondTeamWantingATakenColourGetsTheNearestFree() {
        assertEquals(List.of(0, 1), ColourMatch.assign(List.of(RED, RED), CANDIDATES));
    }

    @Test
    void anInexactColourNeverTakesTheColourOfALaterExactOne() {
        // Pinkish red is nearest to red, but red belongs to the team that is exactly red.
        assertEquals(List.of(1, 0), ColourMatch.assign(List.of(0xFF6060, RED), CANDIDATES));
    }

    @Test
    void anInexactColourGetsItsNearestCandidate() {
        assertEquals(List.of(2), ColourMatch.assign(List.of(0x3030C0), CANDIDATES));
    }

    @Test
    void theTeamsTogetherGetTheLeastTotalDistanceNotEachInTurnItsNearest() {
        // #D03838 is a little nearer dark red than red, #B00808 much nearer: in turn, the first would take dark red and leave the
        // second on red, far from it.
        int brightish = 0xD03838, dark = 0xB00808;
        assertTrue(ColourMatch.distance(brightish, DARK_RED) < ColourMatch.distance(brightish, RED));

        assertEquals(List.of(0, 1), ColourMatch.assign(List.of(brightish, dark), List.of(RED, DARK_RED)));
    }

    @Test
    void ofSharesThatAreEquallyGoodTheFirstTeamGetsTheNearerCandidate() {
        // Either way round the total is the same; the first team gets blue though green is listed first.
        assertEquals(List.of(1, 0), ColourMatch.assign(List.of(0x3030C0, 0x3030C0), List.of(GREEN, BLUE)));
    }

    @Test
    void ofTwoEquallyNearCandidatesTheFirstListed() {
        assertEquals(List.of(0), ColourMatch.assign(List.of(0x000000), List.of(0x101010, 0x101010)));
    }

    @Test
    void exactColoursStayEvenWhenMovingThemWouldBeNearerInTotal() {
        // #FF6060 alone would take red; red is the second team's exactly, so it keeps it.
        assertEquals(List.of(1, 0), ColourMatch.assign(List.of(0xFF6060, RED), List.of(RED, DARK_RED)));
    }

    @Test
    void repeatsOnlyOnceEveryCandidateIsTaken() {
        var chosen = ColourMatch.assign(List.of(RED, DARK_RED, BLUE, GREEN, RED), CANDIDATES);

        assertEquals(List.of(0, 1, 2, 3, 0), chosen);
    }

    @Test
    void needsACandidate() {
        assertThrows(IllegalArgumentException.class, () -> ColourMatch.assign(List.of(RED), List.of()));
    }

    @Test
    void eachDyeAloneIsNearestALegacyColourOfItsHue() {
        var expected = sequenced("red", "dark_red", "blue", "dark_blue", "green", "dark_green", "yellow", "yellow", "light_blue", "dark_aqua",
                "magenta", "dark_purple", "white", "white", "gray", "dark_gray", "orange", "gold", "lime", "dark_green", "pink", "red", "light_gray", "gray",
                "brown", "dark_gray", "purple", "dark_purple", "cyan", "dark_aqua", "black", "black");
        DYES.forEach((dye, colour) -> assertEquals(expected.get(dye), LEGACY_NAMES.get(ColourMatch.assign(List.of(colour), LEGACY).getFirst()), dye));
    }

    @Test
    void theSixteenDyesTogetherKeepTheirHueAndOnlyGrayDyesGetGrays() {
        var chosen = match(16);

        assertEquals(List.of("dark_red", "dark_blue", "dark_green", "yellow", "aqua", "dark_purple", "white", "dark_gray", "gold", "green", "light_purple",
                "gray", "red", "blue", "dark_aqua", "black"), chosen);
    }

    @Test
    void inNoMatchOfTheFirstDyesDoesAColouredOneGetAGrayExceptBrown() {
        // Brown is a dark orange of little chroma; while black is free it is nearer black than any coloured legacy colour.
        var dyes = List.copyOf(DYES.keySet());
        for (int teams = 2; teams <= 16; teams++) {
            var chosen = match(teams);
            for (int i = 0; i < teams; i++) {
                var dye = dyes.get(i);
                if (!dye.equals("brown")) {
                    assertEquals(GRAY_DYES.contains(dye), GRAYS.contains(chosen.get(i)), teams + " teams: " + dye + " got " + chosen.get(i));
                }
            }
        }
    }

    @Test
    void aTwoAndAFourTeamMatchGlowInTheirOwnHues() {
        assertEquals(List.of("dark_red", "dark_blue"), match(2));
        assertEquals(List.of("dark_red", "dark_blue", "dark_green", "yellow"), match(4));
    }

    @Test
    void blueDyeIsNearerBothBluesThanDarkGray() {
        int blueDye = DYES.get("blue");
        assertTrue(ColourMatch.distance(blueDye, BLUE) < ColourMatch.distance(blueDye, 0x555555));
        assertTrue(ColourMatch.distance(blueDye, 0x0000AA) < ColourMatch.distance(blueDye, 0x555555));
    }

    private static List<String> match(int teams) {
        var wanted = new ArrayList<>(DYES.values()).subList(0, teams);
        return ColourMatch.assign(wanted, LEGACY).stream().map(LEGACY_NAMES::get).toList();
    }

    @SuppressWarnings("unchecked")
    private static <V> Map<String, V> sequenced(Object... keysAndValues) {
        var map = new LinkedHashMap<String, V>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            map.put((String) keysAndValues[i], (V) keysAndValues[i + 1]);
        }
        return map;
    }
}
