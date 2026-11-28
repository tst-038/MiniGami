package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.core.result.Placement;
import io.github.tst_038.minigami.core.roster.Roster;
import io.github.tst_038.minigami.core.score.Scores;
import java.util.List;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FastestRunsTest {

    private final FastestRuns runs = new FastestRuns();
    private final Roster roster = new Roster();
    private final Scores scores = new Scores();
    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();
    private final UUID carol = UUID.randomUUID();

    {
        roster.add(alice);
        roster.add(bob);
        roster.add(carol);
    }

    @Test
    void onlyAFasterRunReplacesTheFastest() {
        assertTrue(runs.record(alice, 30_000));
        assertFalse(runs.record(alice, 31_000));
        assertFalse(runs.record(alice, 30_000));
        assertTrue(runs.record(alice, 29_000));

        assertEquals(OptionalLong.of(29_000), runs.of(alice));
        assertEquals(OptionalLong.empty(), runs.of(bob));
    }

    @Test
    void aRunLeadsWhenNoOtherIsFaster() {
        runs.record(alice, 30_000);

        assertTrue(runs.leads(30_000));
        assertTrue(runs.leads(29_000));
        assertFalse(runs.leads(31_000));
    }

    @Test
    void theFastestRunPlacesFirstAndRacersWithoutOneShareTheLastPlace() {
        runs.record(bob, 40_000);
        runs.record(alice, 50_000);
        runs.record(alice, 35_000);

        assertEquals(List.of(new Placement(1, List.of(alice)), new Placement(2, List.of(bob)), new Placement(3, List.of(carol))),
                runs.finalResult(roster, scores).placements());
        assertEquals(1, runs.place(alice, Set.of(alice, bob, carol)));
        assertEquals(3, runs.place(carol, Set.of(alice, bob, carol)));
    }

    @Test
    void racersAsFastShareAPlace() {
        runs.record(alice, 30_000);
        runs.record(bob, 30_000);
        runs.record(carol, 31_000);

        var placements = runs.finalResult(roster, scores).placements();

        assertEquals(1, placements.getFirst().place());
        assertEquals(Set.of(alice, bob), Set.copyOf(placements.getFirst().participants()));
        assertEquals(new Placement(3, List.of(carol)), placements.get(1));
    }

    @Test
    void theTimeDecidesWhenItIsOverUnlessNobodyIsLeft() {
        runs.record(alice, 30_000);

        assertTrue(runs.check(roster, scores).isEmpty());
    }
}
