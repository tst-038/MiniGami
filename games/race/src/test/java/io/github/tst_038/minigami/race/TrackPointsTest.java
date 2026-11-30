package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.OptionalLong;
import org.junit.jupiter.api.Test;

class TrackPointsTest {

    private final TrackPoints trackPoints = new TrackPoints();

    @Test
    void aRacerWhoPassedNothingIsNowhere() {
        assertEquals(TrackPosition.NOWHERE, trackPoints.position());
    }

    @Test
    void passingTrackPointsInOrderCountsEach() {
        assertTrue(trackPoints.pass(0, 1, 10));
        assertTrue(trackPoints.pass(1, 2, 20));

        assertEquals(new TrackPosition(0, 2, 2), trackPoints.position());
    }

    @Test
    void aSkippedTrackPointCountsWithTheOneAfterIt() {
        assertTrue(trackPoints.pass(2, 5, 10));

        assertEquals(new TrackPosition(0, 3, 5), trackPoints.position());
    }

    @Test
    void passingOneAgainOrOneBehindMovesNothing() {
        trackPoints.pass(1, 3, 10);

        assertFalse(trackPoints.pass(1, 4, 20), "passed already");
        assertFalse(trackPoints.pass(0, 5, 30), "behind them");
        assertEquals(new TrackPosition(0, 2, 3), trackPoints.position(), "not even when they got there");
    }

    @Test
    void aGateBeginsTheSectionWithNoneOfItsTrackPointsPassed() {
        trackPoints.pass(1, 3, 10);

        trackPoints.gate(4, 20);

        assertEquals(new TrackPosition(1, 0, 4), trackPoints.position());
        assertTrue(trackPoints.pass(0, 5, 30), "the first track point of the next section");
    }

    @Test
    void beingSentBackPutsThemWhereTheyWereAtTheGate() {
        trackPoints.gate(2, 10);
        trackPoints.pass(1, 6, 20);

        trackPoints.back();

        assertEquals(new TrackPosition(1, 0, 2), trackPoints.position());
        assertTrue(trackPoints.pass(0, 8, 30), "the track points of the section count again");
    }

    @Test
    void beingSentBackBeforeAnyGateIsNowhere() {
        trackPoints.pass(0, 1, 10);

        trackPoints.back();

        assertEquals(TrackPosition.NOWHERE, trackPoints.position());
    }

    @Test
    void theGapIsHowMuchLaterTheRacerBehindReachedTheFurthestPointBothReached() {
        var ahead = new TrackPoints();
        ahead.gate(1, 100);
        ahead.pass(0, 3, 200);
        trackPoints.gate(2, 130);

        assertEquals(OptionalLong.of(30), trackPoints.ticksBehind(ahead), "it stays until a point is passed");

        trackPoints.pass(0, 4, 260);

        assertEquals(OptionalLong.of(60), trackPoints.ticksBehind(ahead));
    }

    @Test
    void afterAnOvertakeThereIsNoGapUntilTheOneOvertakenReachesTheNextPoint() {
        var ahead = new TrackPoints();
        trackPoints.gate(1, 100);
        ahead.gate(2, 720);
        ahead.pass(0, 3, 800);

        assertEquals(OptionalLong.empty(), trackPoints.ticksBehind(ahead), "they passed the gate 620 ticks earlier, which would say they lead");

        trackPoints.pass(0, 4, 860);

        assertEquals(OptionalLong.of(60), trackPoints.ticksBehind(ahead));
    }

    @Test
    void aTrackPointTheOneAheadSkippedIsNoPointInCommon() {
        var ahead = new TrackPoints();
        ahead.gate(1, 100);
        trackPoints.gate(2, 110);
        trackPoints.pass(0, 3, 200);
        ahead.gate(4, 300);

        assertEquals(OptionalLong.of(10), trackPoints.ticksBehind(ahead), "the gate, the furthest point both reached");
    }

    @Test
    void aRacerSentBackIsTimedFromTheGateAgain() {
        var ahead = new TrackPoints();
        ahead.gate(1, 100);
        trackPoints.gate(2, 110);
        ahead.pass(0, 3, 200);
        trackPoints.pass(0, 4, 230);
        assertEquals(OptionalLong.of(30), trackPoints.ticksBehind(ahead));

        trackPoints.back();
        assertEquals(OptionalLong.of(10), trackPoints.ticksBehind(ahead), "the gate is the furthest point they still count");

        trackPoints.pass(0, 5, 300);
        assertEquals(OptionalLong.of(100), trackPoints.ticksBehind(ahead), "timed as they reach the track point again");
    }

    @Test
    void thereIsNoGapWithoutAPointInCommon() {
        var ahead = new TrackPoints();
        ahead.gate(1, 100);

        assertEquals(OptionalLong.empty(), trackPoints.ticksBehind(ahead), "the one behind reached nothing yet");
        assertEquals(OptionalLong.empty(), ahead.ticksBehind(trackPoints), "nor the other way round");
    }

    @Test
    void gatesCountOverAllLaps() {
        var ahead = new TrackPoints();
        for (int gate = 0; gate < 3; gate++) {
            ahead.gate(gate, 100 * gate);
            trackPoints.gate(10 + gate, 100 * gate + 5 * (gate + 1));
        }
        ahead.gate(20, 300);

        assertEquals(OptionalLong.of(15), trackPoints.ticksBehind(ahead), "the same gate on a later lap is a point of its own");
    }
}
