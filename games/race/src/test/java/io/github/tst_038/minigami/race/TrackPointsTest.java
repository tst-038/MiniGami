package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TrackPointsTest {

    private final TrackPoints trackPoints = new TrackPoints();

    @Test
    void aRacerWhoPassedNothingIsNowhere() {
        assertEquals(TrackPosition.NOWHERE, trackPoints.position(0));
    }

    @Test
    void passingTrackPointsInOrderCountsEach() {
        assertTrue(trackPoints.pass(0, 1));
        assertTrue(trackPoints.pass(1, 2));

        assertEquals(new TrackPosition(0, 2, 2), trackPoints.position(0));
    }

    @Test
    void aSkippedTrackPointCountsWithTheOneAfterIt() {
        assertTrue(trackPoints.pass(2, 5));

        assertEquals(new TrackPosition(0, 3, 5), trackPoints.position(0));
    }

    @Test
    void passingOneAgainOrOneBehindMovesNothing() {
        trackPoints.pass(1, 3);

        assertFalse(trackPoints.pass(1, 4), "passed already");
        assertFalse(trackPoints.pass(0, 5), "behind them");
        assertEquals(new TrackPosition(0, 2, 3), trackPoints.position(0), "not even when they got there");
    }

    @Test
    void aGateBeginsTheSectionWithNoneOfItsTrackPointsPassed() {
        trackPoints.pass(1, 3);

        trackPoints.gate(4);

        assertEquals(new TrackPosition(1, 0, 4), trackPoints.position(1));
        assertTrue(trackPoints.pass(0, 5), "the first track point of the next section");
    }

    @Test
    void beingSentBackPutsThemWhereTheyWereAtTheGate() {
        trackPoints.gate(2);
        trackPoints.pass(1, 6);

        trackPoints.back();

        assertEquals(new TrackPosition(1, 0, 2), trackPoints.position(1));
        assertTrue(trackPoints.pass(0, 8), "the track points of the section count again");
    }

    @Test
    void beingSentBackBeforeAnyGateIsNowhere() {
        trackPoints.pass(0, 1);

        trackPoints.back();

        assertEquals(TrackPosition.NOWHERE, trackPoints.position(0));
    }
}
