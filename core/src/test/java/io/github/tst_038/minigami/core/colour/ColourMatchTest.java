package io.github.tst_038.minigami.core.colour;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

class ColourMatchTest {

    private static final int RED = 0xFF5555;
    private static final int DARK_RED = 0xAA0000;
    private static final int BLUE = 0x5555FF;
    private static final int GREEN = 0x55FF55;
    private static final List<Integer> CANDIDATES = List.of(RED, DARK_RED, BLUE, GREEN);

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
    void repeatsOnlyOnceEveryCandidateIsTaken() {
        var chosen = ColourMatch.assign(List.of(RED, DARK_RED, BLUE, GREEN, RED), CANDIDATES);

        assertEquals(List.of(0, 1, 2, 3, 0), chosen);
    }

    @Test
    void tiesGoToTheFirstCandidate() {
        assertEquals(List.of(0), ColourMatch.assign(List.of(0x000000), List.of(0x101010, 0x101010)));
    }

    @Test
    void needsACandidate() {
        assertThrows(IllegalArgumentException.class, () -> ColourMatch.assign(List.of(RED), List.of()));
    }
}
