package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.core.roster.Participant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class EliminationTest {

    /** Four racers where the leader is a lap ahead, then {@code b}, {@code c} and, last, {@code d}, who passed nothing. */
    private static RaceFixture four(String settings) throws Exception {
        var race = new RaceFixture(settings, "a", "b", "c", "d");
        race.completeLap(race.racers.get(0), 5);
        race.passCheckpoint(race.racers.get(1), 10);
        race.passCheckpoint(race.racers.get(2), 20);
        return race;
    }

    private static Elimination start(RaceFixture race) {
        return new Elimination(race.run);
    }

    /** Moves the racer on the next tick, from where they are to this x, the way a racer drives along the course. */
    private static void drive(RaceFixture race, RaceFixture.Racer racer, double x) {
        racer.at().setX(x);
        race.match.tick(1);
    }

    private static Set<UUID> inRace(RaceFixture race) {
        return race.match.roster.alive().stream().map(Participant::id).collect(Collectors.toSet());
    }

    private static Set<UUID> ids(RaceFixture race, int... racers) {
        return java.util.Arrays.stream(racers).mapToObj(index -> race.racers.get(index).id()).collect(Collectors.toSet());
    }

    private static List<String> announced(RaceFixture race) {
        return race.match.chat.stream().map(RaceFixture::plain).toList();
    }

    @Test
    void theLastRacerIsOutWhenTheLeaderCompletesALapByDefault() throws Exception {
        var race = four("mode: elimination\nlaps: 3\n");

        start(race).lapped(race.match, race.racers.get(0).player(), 1);

        assertEquals(ids(race, 0, 1, 2), inRace(race));
        assertEquals(List.of("d out in lap 1"), announced(race));
        assertEquals(0, race.match.phaseEnds);
    }

    @Test
    void thePlayersGivenNumberOfLastRacersAreOutEveryLapEachNamedLastFirst() throws Exception {
        var race = four("mode: elimination\nlaps: infinite\neliminate-per-lap: 2\n");

        start(race).lapped(race.match, race.racers.get(0).player(), 1);

        assertEquals(ids(race, 0, 1), inRace(race));
        assertEquals(List.of("d out in lap 1", "c out in lap 1"), announced(race));
        assertEquals(0, race.match.phaseEnds);
    }

    @Test
    void neverEveryoneIsOutAndTheRaceEndsWhenOneRacerIsLeft() throws Exception {
        var race = four("mode: elimination\nlaps: infinite\neliminate-per-lap: 50\n");

        start(race).lapped(race.match, race.racers.get(0).player(), 1);

        assertEquals(ids(race, 0), inRace(race));
        assertEquals(List.of("d out in lap 1", "c out in lap 1", "b out in lap 1"), announced(race));
        assertEquals(1, race.match.phaseEnds);
    }

    @Test
    void aRacerWhoIsPutOutIsNotRacing() throws Exception {
        var race = four("mode: elimination\nlaps: 3\n");

        start(race).lapped(race.match, race.racers.get(0).player(), 1);

        assertTrue(race.run.racing(race.racers.get(3).id()).isEmpty(), "the racer who is out is no longer racing");
    }

    @Test
    void theLeaderCompletingTheSameLapAgainPutsNobodyElseOut() throws Exception {
        var race = four("mode: elimination\nlaps: infinite\n");
        var elimination = start(race);

        elimination.lapped(race.match, race.racers.get(0).player(), 1);
        elimination.lapped(race.match, race.racers.get(1).player(), 1);

        assertEquals(ids(race, 0, 1, 2), inRace(race));
    }

    @Test
    void withInfiniteLapsOneRacerIsOutEveryLapUntilOneIsLeftWhoThenWins() throws Exception {
        var race = four("mode: elimination\nlaps: infinite\n");
        var elimination = start(race);
        var leader = race.racers.get(0).player();

        elimination.lapped(race.match, leader, 1);
        elimination.lapped(race.match, leader, 2);
        assertEquals(ids(race, 0, 1), inRace(race));
        assertEquals(0, race.match.phaseEnds);
        elimination.lapped(race.match, leader, 3);

        assertEquals(ids(race, 0), inRace(race));
        assertEquals(1, race.match.phaseEnds);
        assertEquals(List.of("d out in lap 1", "c out in lap 2", "b out in lap 3"), announced(race));
        assertEquals(1, elimination.winCondition().finalResult(race.match.roster, race.match.scores).placements().getFirst().place());
        assertEquals(Set.of(race.racers.get(0).id()),
                Set.copyOf(elimination.winCondition().finalResult(race.match.roster, race.match.scores).placements().getFirst().participants()));
    }

    @Test
    void aRacerWhoFinishedIsNotPutOut() throws Exception {
        var race = four("mode: elimination\nlaps: 2\n");
        race.completeLap(race.racers.get(3), 30);
        race.completeLap(race.racers.get(3), 40);

        start(race).lapped(race.match, race.racers.get(0).player(), 1);

        assertEquals(ids(race, 0, 1, 3), inRace(race));
        assertEquals(List.of("c out in lap 1"), announced(race));
    }

    @Test
    void afterAnEliminationTheSurvivorsGoBackToTheirStartOnTheLeadersLapTogether() throws Exception {
        var race = four("mode: elimination\nlaps: 3\nregroup: true\n");

        start(race).lapped(race.match, race.racers.get(0).player(), 1);

        assertEquals(ids(race, 0, 1, 2), inRace(race));
        assertEquals(List.of("d out in lap 1", "Regroup lap 2"), announced(race));
        for (int index : new int[] {0, 1, 2}) {
            var id = race.racers.get(index).id();
            var racer = race.run.racer(id).orElseThrow();
            assertEquals(2, racer.progress().points(), "as many gates as the leader had");
            assertEquals(2, racer.progress().lap(), "the lap the leader began");
            assertEquals(1, race.run.place(id), "a place shared until the next gate");
            assertEquals(-5, race.racers.get(index).teleports().getLast().getX(), "put on their own start spot");
        }
    }

    @Test
    void theRegroupedLeadersLaterFinishIsNotOfferedAsABestRun() throws Exception {
        var race = new RaceFixture("mode: elimination\nlaps: 3\nregroup: true\n", "a", "b", "c");
        new Laps(race.run, new Elimination(race.run)).enable(race.match);
        var leader = race.racers.get(0);

        drive(race, leader, -5);
        drive(race, leader, 10.5);
        drive(race, leader, -3);
        drive(race, leader, -3);
        drive(race, leader, 10.5);
        drive(race, leader, -3);
        drive(race, leader, 10.5);
        drive(race, leader, -3);

        assertEquals(1, race.match.stats.of(leader.id(), Race.FINISHES));
        assertEquals(0, race.match.stats.of(leader.id(), Race.BEST_TIME));
        assertEquals(List.of(), race.match.offeredRuns);
    }

    @Test
    void aLoneRacerIsNotPutOut() throws Exception {
        var race = new RaceFixture("mode: elimination\nlaps: infinite\n", "a");

        start(race).lapped(race.match, race.racers.get(0).player(), 1);

        assertEquals(ids(race, 0), inRace(race));
        assertEquals(0, race.match.phaseEnds);
    }
}
