package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.core.result.Placement;
import io.github.tst_038.minigami.core.roster.Roster;
import io.github.tst_038.minigami.core.score.Scores;
import java.util.List;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FastestRunsTest {

    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();
    private final UUID carol = UUID.randomUUID();
    private final Attempts attempts = new Attempts(OptionalInt.empty());
    private final FastestRuns runs = new FastestRuns(attempts, () -> Set.of(alice, bob, carol));
    private final Roster roster = new Roster();
    private final Scores scores = new Scores();

    {
        roster.add(alice);
        roster.add(bob);
        roster.add(carol);
    }

    @Test
    void onlyAFasterRunReplacesTheFastest() {
        assertTrue(runs.record(alice, 30_000, 10));
        assertFalse(runs.record(alice, 31_000, 20));
        assertFalse(runs.record(alice, 30_000, 30));
        assertTrue(runs.record(alice, 29_000, 40));

        assertEquals(OptionalLong.of(29_000), runs.of(alice));
        assertEquals(OptionalLong.empty(), runs.of(bob));
    }

    @Test
    void anAsFastRunSetEarlierReplacesTheOneKept() {
        assertTrue(runs.record(alice, 30_000, 20));
        assertTrue(runs.record(alice, 30_000, 10));
        assertFalse(runs.record(alice, 30_000, 15));

        runs.record(bob, 30_000, 12);

        assertEquals(1, runs.place(alice, Set.of(alice, bob)));
        assertEquals(2, runs.place(bob, Set.of(alice, bob)));
    }

    @Test
    void aRunLeadsWhenNoOtherIsFaster() {
        runs.record(alice, 30_000, 10);
        runs.record(bob, 29_000, 20);

        assertFalse(runs.leads(alice));
        assertTrue(runs.leads(bob));
    }

    @Test
    void anEquallyFastRunSetLaterDoesNotLead() {
        runs.record(bob, 30_000, 20);
        runs.record(alice, 30_000, 10);

        assertTrue(runs.leads(alice));
        assertFalse(runs.leads(bob));

        runs.record(carol, 30_000, 10);

        assertTrue(runs.leads(carol), "a run on the same tick is level");
    }

    @Test
    void theFastestRunPlacesFirstAndRacersWithoutOneShareTheLastPlace() {
        runs.record(bob, 40_000, 20);
        runs.record(alice, 50_000, 10);
        runs.record(alice, 35_000, 30);

        assertEquals(List.of(new Placement(1, List.of(alice)), new Placement(2, List.of(bob)), new Placement(3, List.of(carol))),
                runs.finalResult(roster, scores).placements());
        assertEquals(1, runs.place(alice, Set.of(alice, bob, carol)));
        assertEquals(3, runs.place(carol, Set.of(alice, bob, carol)));
    }

    @Test
    void equallyFastRunsSetAtTheSameTimeShareAPlaceAndTheOneSetEarlierPlacesAhead() {
        runs.record(bob, 30_000, 20);
        runs.record(alice, 30_000, 10);
        runs.record(carol, 30_000, 10);

        var placements = runs.finalResult(roster, scores).placements();

        assertEquals(1, placements.getFirst().place());
        assertEquals(Set.of(alice, carol), Set.copyOf(placements.getFirst().participants()));
        assertEquals(new Placement(3, List.of(bob)), placements.get(1));
        assertEquals(1, runs.place(alice, Set.of(alice, bob, carol)));
        assertEquals(3, runs.place(bob, Set.of(alice, bob, carol)));
    }

    @Test
    void theTimeDecidesWhenItIsOverUnlessNobodyIsLeft() {
        runs.record(alice, 30_000, 10);

        assertTrue(runs.check(roster, scores).isEmpty());
    }

    @Test
    void theMatchEndsOnceEveryRacerStillInHasUsedTheirAttempts() {
        var limited = new Attempts(OptionalInt.of(1));
        var finished = new FastestRuns(limited, () -> Set.of(alice, bob, carol));

        limited.use(alice);
        limited.use(bob);

        assertTrue(finished.check(roster, scores).isEmpty(), "the last racer still has an attempt left");

        limited.use(carol);

        assertTrue(finished.check(roster, scores).isPresent());
    }

    @Test
    void aParticipantWhoIsNotARacerDoesNotKeepTheMatchGoing() {
        var limited = new Attempts(OptionalInt.of(1));
        var finished = new FastestRuns(limited, () -> Set.of(alice, bob));

        limited.use(alice);
        limited.use(bob);

        assertTrue(finished.check(roster, scores).isPresent(), "carol never lined up, so she has no attempt to finish");
    }
}
