package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.core.result.Placement;
import io.github.tst_038.minigami.core.roster.Roster;
import io.github.tst_038.minigami.core.score.Scores;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FinishOrderTest {

    private final Map<UUID, TrackPosition> positions = new HashMap<>();
    private final FinishOrder win = new FinishOrder(id -> positions.getOrDefault(id, TrackPosition.NOWHERE));
    private final Roster roster = new Roster();
    private final Scores scores = new Scores();
    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();
    private final UUID carol = UUID.randomUUID();
    private long reached;

    {
        roster.add(alice);
        roster.add(bob);
        roster.add(carol);
    }

    /** A racer passes a gate. */
    private void pass(UUID racer) {
        var position = positions.getOrDefault(racer, TrackPosition.NOWHERE);
        positions.put(racer, new TrackPosition(position.gates() + 1, 0, ++reached));
    }

    /** A racer passes a track point after the last gate they passed. */
    private void passTrackPoint(UUID racer) {
        var position = positions.getOrDefault(racer, TrackPosition.NOWHERE);
        positions.put(racer, new TrackPosition(position.gates(), position.trackPoints() + 1, ++reached));
    }

    @Test
    void theRaceIsntOverWhileAnyoneIsIn() {
        pass(alice);

        assertTrue(win.check(roster, scores).isEmpty());
    }

    @Test
    void whoGotFurtherPlacesHigher() {
        pass(bob);
        pass(alice);
        pass(alice);

        assertEquals(List.of(new Placement(1, List.of(alice)), new Placement(2, List.of(bob)), new Placement(3, List.of(carol))),
                win.finalResult(roster, scores).placements());
    }

    @Test
    void ofThoseAsFarWhoGotThereFirstPlacesHigherSoFinishersPlaceInTheOrderTheyFinished() {
        pass(alice);
        pass(bob);
        pass(bob);
        pass(alice);

        assertEquals(List.of(new Placement(1, List.of(bob)), new Placement(2, List.of(alice)), new Placement(3, List.of(carol))),
                win.finalResult(roster, scores).placements());
    }

    @Test
    void ofThoseAtTheSameGateWhoPassedMoreTrackPointsPlacesHigher() {
        pass(alice);
        pass(bob);
        passTrackPoint(bob);
        passTrackPoint(carol);

        assertEquals(List.of(new Placement(1, List.of(bob)), new Placement(2, List.of(alice)), new Placement(3, List.of(carol))),
                win.finalResult(roster, scores).placements());
    }

    @Test
    void racersWhoPassedNothingShareTheLastPlace() {
        pass(carol);

        assertEquals(List.of(new Placement(1, List.of(carol)), new Placement(2, List.of(alice, bob))),
                sorted(win.finalResult(roster, scores).placements()));
    }

    @Test
    void racersWhoLeftPlaceAfterThoseStillIn() {
        pass(alice);
        pass(alice);
        roster.eliminate(alice);
        pass(bob);

        assertEquals(List.of(new Placement(1, List.of(bob)), new Placement(2, List.of(carol)), new Placement(3, List.of(alice))),
                win.finalResult(roster, scores).placements());
    }

    @Test
    void theMatchEndsWhenNobodyIsLeft() {
        pass(bob);
        roster.eliminate(alice);
        roster.eliminate(bob);
        roster.eliminate(carol);

        assertTrue(win.check(roster, scores).isPresent());
    }

    @Test
    void aTeamPlacesByItsBestRacer() {
        roster.assignTeam(alice, "red");
        roster.assignTeam(bob, "red");
        roster.assignTeam(carol, "blue");
        pass(carol);
        pass(bob);
        pass(bob);

        var placements = win.finalResult(roster, scores).placements();

        assertEquals(1, placements.getFirst().place());
        assertTrue(placements.getFirst().participants().containsAll(List.of(alice, bob)));
        assertEquals(new Placement(2, List.of(carol)), placements.get(1));
    }

    /** The members of each place in a fixed order, as a shared place lists them in roster order. */
    private List<Placement> sorted(List<Placement> placements) {
        var order = List.of(alice, bob, carol);
        return placements.stream().map(placement -> new Placement(placement.place(),
                placement.participants().stream().sorted(java.util.Comparator.comparingInt(order::indexOf)).toList())).toList();
    }
}
