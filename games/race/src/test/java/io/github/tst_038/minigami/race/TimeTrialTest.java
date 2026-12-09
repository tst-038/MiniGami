package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TimeTrialTest {

    private static void drive(RaceFixture race, RaceFixture.Racer racer, double x) {
        racer.at().setX(x);
        race.match.tick(1);
    }

    private static void ride(RaceFixture race, RaceFixture.Racer racer) {
        drive(race, racer, -5);
        drive(race, racer, 10.5);
        drive(race, racer, -3);
    }

    private static RaceFixture started(String settings, String... names) throws Exception {
        var race = new RaceFixture(settings, names.length == 0 ? new String[] {"a"} : names);
        var mode = race.run.settings().mode().start(race.run);
        new Laps(race.run, mode).enable(race.match);
        mode.features().forEach(feature -> feature.enable(race.match));
        return race;
    }

    private static long sent(RaceFixture race, RaceFixture.Racer racer, String start) {
        return racer.sent().stream().map(RaceFixture::plain).filter(text -> text.startsWith(start)).count();
    }

    private static String hud(RaceFixture race, RaceFixture.Racer racer, String name) {
        return RaceFixture.plain(race.match.shownTexts.get(name).apply(racer.id()));
    }

    @Test
    void aFinishedRunStartsTheRacerOverAtTheStartAndTheNextRunCountsAgain() throws Exception {
        var race = started("mode: time-trial\n");
        var racer = race.racers.getFirst();
        var id = racer.id();
        var start = racer.at().clone();

        ride(race, racer);

        assertEquals(start, racer.teleports().getLast());
        assertTrue(race.run.racing(id).isPresent(), "the racer is on their next run");

        ride(race, racer);

        assertEquals(2, sent(race, racer, "Run "));
        assertEquals(2, race.match.stats.of(id, Race.FINISHES));
    }

    @Test
    void withoutAFixedNumberOfAttemptsTheRacerNeverStops() throws Exception {
        var race = started("mode: time-trial\n");
        var racer = race.racers.getFirst();
        var id = racer.id();

        ride(race, racer);
        ride(race, racer);
        ride(race, racer);

        assertTrue(race.run.racing(id).isPresent());
        assertEquals(3, race.match.stats.of(id, Race.FINISHES));
        assertEquals(3, racer.teleports().size(), "every run starts over");
        assertEquals(0, race.match.phaseEnds);
        assertEquals(0, sent(race, racer, "Last run"));
        assertEquals(0, sent(race, racer, "Used all"));
    }

    @Test
    void aRacerStopsOnceTheyHaveRiddenEveryAttemptTheyGet() throws Exception {
        var race = started("mode: time-trial\nattempts: 2\n");
        var racer = race.racers.getFirst();
        var id = racer.id();

        ride(race, racer);

        assertTrue(race.run.racing(id).isPresent());
        assertEquals(1, sent(race, racer, "Run "));
        assertEquals(1, sent(race, racer, "1 left"));
        assertEquals(0, race.match.phaseEnds);

        ride(race, racer);

        assertTrue(race.run.racing(id).isEmpty(), "the racer is done");
        assertEquals(1, sent(race, racer, "Last run"));
        assertEquals(1, sent(race, racer, "Used all"));
        assertEquals(1, racer.teleports().size(), "the last run does not start over");
        assertEquals(1, race.match.phaseEnds, "nobody is left with an attempt");

        ride(race, racer);

        assertEquals(2, race.match.stats.of(id, Race.FINISHES), "a done racer rides no more runs");
    }

    @Test
    void theLastAttemptReplacesRunDoneAndSaysTheAttemptsAreUsedUp() throws Exception {
        var race = started("mode: time-trial\nattempts: 1\n");
        var racer = race.racers.getFirst();

        ride(race, racer);

        assertEquals(0, sent(race, racer, "Run "));
        assertEquals(1, sent(race, racer, "Last run"));
        assertEquals(1, sent(race, racer, "Used all"));
    }

    @Test
    void theTrialEndsOnlyOnceEveryRacerStillInIsDone() throws Exception {
        var race = started("mode: time-trial\nattempts: 1\n", "a", "b");
        var alice = race.racers.get(0);
        var bob = race.racers.get(1);

        ride(race, alice);

        assertEquals(0, race.match.phaseEnds, "bob still has an attempt");
        assertTrue(race.run.racing(bob.id()).isPresent());

        ride(race, bob);

        assertEquals(1, race.match.phaseEnds);
    }

    @Test
    void theHudShowsTheAttemptBeingRiddenAndTheFastestRun() throws Exception {
        var race = started("mode: time-trial\nattempts: 2\n");
        var racer = race.racers.getFirst();

        assertEquals("1/2", hud(race, racer, "attempt"));
        assertEquals("", hud(race, racer, "best-time"));

        ride(race, racer);

        assertEquals("2/2", hud(race, racer, "attempt"));
        assertEquals(Laps.millis(race.match.stats.of(racer.id(), Race.BEST_TIME)), hud(race, racer, "best-time"));

        ride(race, racer);

        assertEquals("2/2", hud(race, racer, "attempt"), "the last attempt is still the second");
    }

    @Test
    void withInfiniteAttemptsTheHudCountsTheRunsRidden() throws Exception {
        var race = started("mode: time-trial\n");
        var racer = race.racers.getFirst();

        assertEquals("1", hud(race, racer, "attempt"));

        ride(race, racer);

        assertEquals("2", hud(race, racer, "attempt"));
    }
}
