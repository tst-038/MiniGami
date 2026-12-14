package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.tst_038.minigami.api.feature.MatchRejoinEvent;
import org.junit.jupiter.api.Test;

class SendBackTest {

    private static RaceFixture started() throws Exception {
        var race = new RaceFixture("mode: race\n", "a");
        new SendBack(race.run).enable(race.match);
        return race;
    }

    private static RaceFixture riding(String settings) throws Exception {
        var race = new RaceFixture(settings, "a");
        var mode = race.run.settings().mode().start(race.run);
        new Laps(race.run, mode).enable(race.match);
        new SendBack(race.run).enable(race.match);
        return race;
    }

    private static void drive(RaceFixture race, RaceFixture.Racer racer, double x) {
        racer.at().setX(x);
        race.match.tick(1);
    }

    private static void rideToFinish(RaceFixture race, RaceFixture.Racer racer) {
        drive(race, racer, -5);
        drive(race, racer, 10.5);
        drive(race, racer, -3);
    }

    @Test
    void aFinishedRacerWhoDropsBelowTheFinishIsPutBackAtTheFinish() throws Exception {
        var race = riding("mode: race\nfinish-seconds: 0\nreset-drop: 10\n");
        var racer = race.racers.getFirst();
        rideToFinish(race, racer);
        var finish = race.run.racer(racer.id()).orElseThrow().checkpoint();
        racer.at().setY(finish.getY() - 11);

        race.match.tick(1);

        assertEquals(finish, racer.teleports().getLast());
    }

    @Test
    void aFinishedRacerWhoComesBackIsPutBackAtTheFinish() throws Exception {
        var race = riding("mode: race\nfinish-seconds: 0\n");
        var racer = race.racers.getFirst();
        rideToFinish(race, racer);
        var finish = race.run.racer(racer.id()).orElseThrow().checkpoint();
        racer.at().setX(-5);

        race.match.fire(new MatchRejoinEvent(racer.player()));
        race.match.tick(1);

        assertEquals(finish, racer.teleports().getLast());
    }

    @Test
    void aDoneTimeTrialRacerIsPutBackAtTheFinishWithoutANewVehicle() throws Exception {
        var race = riding("mode: time-trial\nattempts: 1\nvehicles: [oak-boat]\n");
        var racer = race.racers.getFirst();
        rideToFinish(race, racer);
        var finish = race.run.racer(racer.id()).orElseThrow().checkpoint();
        racer.at().setX(-5);

        race.match.fire(new MatchRejoinEvent(racer.player()));
        race.match.tick(1);

        assertEquals(finish, racer.teleports().getLast());
    }

    @Test
    void aRacerWhoComesBackIsPutBackOnTheCourseOneTickLater() throws Exception {
        var race = started();
        var racer = race.racers.getFirst();

        race.match.fire(new MatchRejoinEvent(racer.player()));
        assertEquals(0, racer.teleports().size());
        race.match.tick(1);

        assertEquals(1, racer.teleports().size());
    }

    @Test
    void aRacerWhoIsOutGetsNothingWhenTheyComeBack() throws Exception {
        var race = started();
        var racer = race.racers.getFirst();
        race.match.roster.eliminate(racer.id());

        race.match.fire(new MatchRejoinEvent(racer.player()));
        race.match.tick(1);

        assertEquals(0, racer.teleports().size());
    }
}
