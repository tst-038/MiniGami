package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

class ProgressTest {

    // Two checkpoints (gates 0 and 1) and the finish (gate 2).
    private static final int FINISH = 2;

    @Test
    void passingTheGatesInOrderCountsThemAndTheFinishEndsTheRace() {
        var progress = new Progress(3, OptionalInt.of(1), 1, 100);

        assertEquals(0, progress.reachedTicks());
        assertEquals(new Progress.Pass.Counted(0, new Progress.Section(1, 100, 20)), progress.pass(0, 120));
        assertEquals(20, progress.reachedTicks());
        assertEquals(new Progress.Pass.Counted(1, new Progress.Section(2, 120, 30)), progress.pass(1, 150));
        assertEquals(new Progress.Pass.Finished(100, 100, new Progress.Section(3, 150, 50)), progress.pass(FINISH, 200));
        assertTrue(progress.finished());
        assertEquals(3, progress.points());
        assertEquals(2, progress.checkpointsPassed());
    }

    @Test
    void eachLapButTheLastIsALapWithItsOwnTime() {
        var progress = new Progress(3, OptionalInt.of(2), 1, 0);
        progress.pass(0, 10);
        progress.pass(1, 20);

        assertEquals(new Progress.Pass.Lap(1, 30, new Progress.Section(3, 20, 10)), progress.pass(FINISH, 30));
        assertEquals(2, progress.lap());
        assertEquals(0, progress.checkpointsPassed());
        assertEquals(new Progress.Pass.Counted(0, new Progress.Section(1, 30, 10)), progress.pass(0, 40), "the next lap's first section begins at the finish");
        progress.pass(1, 50);
        assertEquals(new Progress.Pass.Finished(40, 70, new Progress.Section(3, 50, 20)), progress.pass(FINISH, 70));
        assertEquals(6, progress.points());
        assertEquals(OptionalInt.of(6), progress.allPoints());
        assertEquals(2, progress.lap());
    }

    @Test
    void theFinishBeforeTheFirstCheckpointIsIgnored() {
        var progress = new Progress(3, OptionalInt.of(1), 1, 0);

        assertInstanceOf(Progress.Pass.Ignored.class, progress.pass(FINISH, 5));
        assertEquals(0, progress.points());
    }

    @Test
    void gatesAlreadyPassedAreIgnored() {
        var progress = new Progress(3, OptionalInt.of(1), 1, 0);
        progress.pass(0, 10);

        assertInstanceOf(Progress.Pass.Ignored.class, progress.pass(0, 20));
        assertEquals(1, progress.points());
    }

    @Test
    void skippingAGateSendsTheRacerBackWhenNoneMayBeMissed() {
        var progress = new Progress(3, OptionalInt.of(1), 1, 0);

        assertEquals(new Progress.Pass.Missed(1), progress.pass(1, 10));
        assertEquals(0, progress.points());
    }

    @Test
    void skippingFewerThanMayBeMissedDoesntCountYetSoTheRacerCanTurnBack() {
        var progress = new Progress(3, OptionalInt.of(1), 2, 0);

        assertInstanceOf(Progress.Pass.Ignored.class, progress.pass(1, 10));
        assertEquals(new Progress.Pass.Counted(0, new Progress.Section(1, 0, 20)), progress.pass(0, 20), "the gate skipped first isn't in the section");
        assertEquals(new Progress.Pass.Missed(2), new Progress(4, OptionalInt.of(1), 2, 0).pass(2, 10));
    }

    @Test
    void skippingTheLastCheckpointToTheFinishIsAMiss() {
        var progress = new Progress(3, OptionalInt.of(1), 1, 0);
        progress.pass(0, 10);

        assertEquals(new Progress.Pass.Missed(1), progress.pass(FINISH, 20));
        assertFalse(progress.finished());
    }

    @Test
    void nothingCountsOnceFinished() {
        var progress = new Progress(2, OptionalInt.of(1), 1, 0);
        progress.pass(0, 10);
        progress.pass(1, 20);

        assertInstanceOf(Progress.Pass.Ignored.class, progress.pass(0, 30));
        assertEquals(2, progress.points());
    }

    @Test
    void whoGotFurtherIsAheadAndOfThoseAsFarWhoGotThereFirst() {
        var slow = new Progress(3, OptionalInt.of(1), 1, 0);
        var fast = new Progress(3, OptionalInt.of(1), 1, 0);
        var far = new Progress(3, OptionalInt.of(1), 1, 0);
        slow.pass(0, 20);
        fast.pass(0, 10);
        far.pass(0, 30);
        far.pass(1, 40);

        var order = new ArrayList<>(List.of(slow, fast, far));
        order.sort(Progress.AHEAD_FIRST);

        assertEquals(List.of(far, fast, slow), order);
    }

    @Test
    void aRaceWithoutALapLimitNeverFinishesAndCountsLapsWithoutATotal() {
        var progress = new Progress(3, OptionalInt.empty(), 1, 0);
        progress.pass(0, 10);
        progress.pass(1, 20);

        assertEquals(new Progress.Pass.Lap(1, 30, new Progress.Section(3, 20, 10)), progress.pass(FINISH, 30));
        progress.pass(0, 40);
        progress.pass(1, 50);
        assertEquals(new Progress.Pass.Lap(2, 30, new Progress.Section(3, 50, 10)), progress.pass(FINISH, 60));
        assertFalse(progress.finished());
        assertEquals(3, progress.lap());
        assertEquals(6, progress.points());
        assertEquals(OptionalInt.empty(), progress.allPoints());
    }

    @Test
    void aRaceNeedsACheckpointALapAndAMissableGate() {
        assertThrows(IllegalArgumentException.class, () -> new Progress(1, OptionalInt.of(1), 1, 0));
        assertThrows(IllegalArgumentException.class, () -> new Progress(3, OptionalInt.of(0), 1, 0));
        assertThrows(IllegalArgumentException.class, () -> new Progress(3, OptionalInt.of(1), 0, 0));
    }

    @Test
    void theRaceAndLapTimesRunFromTheStartAndFromTheLapStart() {
        var progress = new Progress(3, OptionalInt.of(2), 1, 100);

        assertEquals(30, progress.raceTicks(130));
        assertEquals(30, progress.lapTicks(130));
        progress.pass(0, 140);
        progress.pass(1, 150);
        progress.pass(FINISH, 160);

        assertEquals(80, progress.raceTicks(180));
        assertEquals(20, progress.lapTicks(180));
    }

    @Test
    void theTimesStandStillOnceTheRaceIsFinished() {
        var progress = new Progress(3, OptionalInt.of(1), 1, 100);
        progress.pass(0, 120);
        progress.pass(1, 150);
        progress.pass(FINISH, 200);

        assertEquals(100, progress.raceTicks(500));
        assertEquals(100, progress.lapTicks(500));
    }

    @Test
    void aSectionRunsFromTheGateLastPassedSoGatesIgnoredOrSkippedOnTheWayDontEndIt() {
        var progress = new Progress(3, OptionalInt.of(1), 2, 0);
        progress.pass(0, 10);

        assertInstanceOf(Progress.Pass.Ignored.class, progress.pass(0, 15), "passed already");
        assertInstanceOf(Progress.Pass.Ignored.class, progress.pass(FINISH, 18), "skipped, which may be missed once");
        assertEquals(new Progress.Pass.Counted(1, new Progress.Section(2, 10, 15)), progress.pass(1, 25));
    }
}
