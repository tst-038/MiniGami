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
