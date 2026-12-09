package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TimeTrialTest {

    private static void drive(RaceFixture race, RaceFixture.Racer racer, double x) {
        racer.at().setX(x);
        race.match.tick(1);
    }

    private static RaceFixture started() throws Exception {
        var race = new RaceFixture("mode: time-trial\n", "a");
        new Laps(race.run, new TimeTrial(race.run)).enable(race.match);
        return race;
    }

    @Test
    void aFinishedRunStartsTheRacerOverAtTheStartAndTheNextRunCountsAgain() throws Exception {
        var race = started();
        var racer = race.racers.getFirst();
        var id = racer.id();
        var start = racer.at().clone();

        drive(race, racer, -5);
        drive(race, racer, 10.5);
        drive(race, racer, -3);

        assertEquals(start, racer.teleports().getLast());
        assertTrue(race.run.racing(id).isPresent(), "the racer is on their next run");

        drive(race, racer, -5);
        drive(race, racer, 10.5);
        drive(race, racer, -3);

        assertEquals(2, racer.sent().stream().map(RaceFixture::plain).filter(text -> text.startsWith("Run ")).count());
        assertEquals(2, race.match.stats.of(id, Race.FINISHES));
    }
}
