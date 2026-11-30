package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class TrackPositionTest {

    private static List<TrackPosition> sorted(TrackPosition... positions) {
        var order = new ArrayList<>(List.of(positions));
        order.sort(TrackPosition.AHEAD_FIRST);
        return order;
    }

    @Test
    void moreGatesAreAheadWhateverTheTrackPoints() {
        var further = new TrackPosition(2, 0, 9);
        var behind = new TrackPosition(1, 5, 1);

        assertEquals(List.of(further, behind), sorted(behind, further));
    }

    @Test
    void atTheSameGateMoreTrackPointsAreAhead() {
        var further = new TrackPosition(1, 2, 9);
        var behind = new TrackPosition(1, 1, 1);

        assertEquals(List.of(further, behind), sorted(behind, further));
    }

    @Test
    void ofThoseAsFarWhoGotThereFirstIsAhead() {
        var first = new TrackPosition(1, 1, 3);
        var later = new TrackPosition(1, 1, 4);

        assertEquals(List.of(first, later), sorted(later, first));
    }

    @Test
    void withoutTrackPointsWhoPassedMoreGatesAndOfThoseWhoGotThereFirstIsAheadAsWithoutThem() {
        var far = new TrackPosition(2, 0, 4);
        var fast = new TrackPosition(1, 0, 1);
        var slow = new TrackPosition(1, 0, 2);

        assertEquals(List.of(far, fast, slow), sorted(slow, fast, far));
    }

    @Test
    void racersWhoPassedNothingAreBehindEveryoneAndAsFarAsEachOther() {
        var started = new TrackPosition(0, 1, 7);

        assertEquals(List.of(started, TrackPosition.NOWHERE), sorted(TrackPosition.NOWHERE, started));
        assertEquals(0, TrackPosition.AHEAD_FIRST.compare(TrackPosition.NOWHERE, new TrackPosition(0, 0, TrackPosition.NEVER)));
    }
}
