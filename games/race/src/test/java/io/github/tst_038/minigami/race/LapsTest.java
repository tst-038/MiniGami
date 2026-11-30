package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.bukkit.Location;
import org.junit.jupiter.api.Test;

class LapsTest {

    private static String hud(RaceFixture race, String name, int racer) {
        return RaceFixture.plain(race.match.shownTexts.get(name).apply(race.racers.get(racer).id()));
    }

    private static Laps enable(RaceFixture race) {
        var laps = new Laps(race.run, new Elimination(race.run));
        laps.enable(race.match);
        return laps;
    }

    /** Moves the racer on the next tick, from where they are to this x, the way a racer drives along the course. */
    private static void drive(RaceFixture race, RaceFixture.Racer racer, double x) {
        racer.at().setX(x);
        race.match.tick(1);
    }

    @Test
    void withALapLimitTheLapAndTheStartShowTheTotal() throws Exception {
        var race = new RaceFixture("mode: elimination\nlaps: 3\n", "a", "b");

        enable(race);

        assertEquals(List.of("Go 3 laps 1 checkpoints"), race.match.chat.stream().map(RaceFixture::plain).toList());
        assertEquals("1/3", hud(race, "lap", 0));
    }

    @Test
    void withInfiniteLapsTheLapAndTheStartHaveNoTotal() throws Exception {
        var race = new RaceFixture("mode: elimination\nlaps: infinite\n", "a", "b");

        enable(race);

        assertEquals(List.of("Go infinite 1 checkpoints"), race.match.chat.stream().map(RaceFixture::plain).toList());
        assertEquals("1", hud(race, "lap", 0));
        assertEquals("1/2", hud(race, "place", 0));
    }

    @Test
    void theHudLapCountsOnWithoutATotalAsLapsAreCompleted() throws Exception {
        var race = new RaceFixture("mode: elimination\nlaps: infinite\n", "a", "b");
        enable(race);
        var leader = race.racers.get(0);

        drive(race, leader, -5);
        drive(race, leader, 10.5);
        drive(race, leader, -3);

        assertEquals("2", hud(race, "lap", 0));
        assertEquals("1", hud(race, "lap", 1));
    }

    @Test
    void theLapMessageHasNoTotalWithInfiniteLaps() throws Exception {
        var race = new RaceFixture("mode: elimination\nlaps: infinite\n", "a", "b");
        enable(race);
        var leader = race.racers.get(0);

        drive(race, leader, -5);
        drive(race, leader, 10.5);
        drive(race, leader, -3);

        assertEquals(List.of("Lap 1"), leader.sent().stream().map(RaceFixture::plain).toList());
    }

    @Test
    void theLapMessageShowsTheTotalWithALapLimit() throws Exception {
        var race = new RaceFixture("mode: elimination\nlaps: 3\n", "a", "b");
        enable(race);
        var leader = race.racers.get(0);

        drive(race, leader, -5);
        drive(race, leader, 10.5);
        drive(race, leader, -3);

        assertEquals(List.of("Lap 1/3"), leader.sent().stream().map(RaceFixture::plain).toList());
    }
}
