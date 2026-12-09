package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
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

    private static List<String> bars(RaceFixture.Racer racer) {
        return racer.bars().stream().map(RaceFixture::plain).toList();
    }

    private static List<String> lines(RaceFixture race, int racer) {
        return race.match.shownLines("sections", race.racers.get(racer).id()).stream().map(RaceFixture::plain).toList();
    }

    @Test
    void theSectionLinesCompareWithTheStoredBestAndShowTheNextSectionRiding() throws Exception {
        var race = new RaceFixture("laps: 3\n", Map.of(1, 500L), "a");
        enable(race);
        var racer = race.racers.get(0);

        assertEquals(List.of("S1 ...", "S2"), lines(race, 0));
        drive(race, racer, -5);
        drive(race, racer, 10.5);

        assertEquals(List.of("S1 -0:00.400", "S2 ..."), lines(race, 0));
    }

    @Test
    void theSectionLinesShowTheTimeOfASectionWithoutAStoredBest() throws Exception {
        var race = new RaceFixture("laps: 3\n", "a");
        enable(race);
        var racer = race.racers.get(0);

        drive(race, racer, -5);
        drive(race, racer, 10.5);

        assertEquals(List.of("S1 0:00.100", "S2 ..."), lines(race, 0));
    }

    @Test
    void aSectionSentBackMidRideShowsUnclean() throws Exception {
        var race = new RaceFixture("laps: 3\n", Map.of(1, 500L), "a");
        enable(race);
        var racer = race.racers.get(0);
        drive(race, racer, -5);

        race.run.sendBack(racer.player(), race.match.clock.elapsedTicks());

        assertEquals(List.of("S1 x", "S2"), lines(race, 0));
    }

    @Test
    void theLastSectionsGapStaysUntilTheNextLapIsRiddenThenTheLinesReset() throws Exception {
        var race = new RaceFixture("laps: 3\n", Map.of(1, 500L, 2, 500L), "a");
        enable(race);
        var racer = race.racers.get(0);
        drive(race, racer, -5);
        drive(race, racer, 10.5);
        drive(race, racer, -3);

        assertEquals(List.of("S1 -0:00.400", "S2 -0:00.450"), lines(race, 0), "the finished lap, its last section included, stays shown");
        drive(race, racer, 10.5);

        assertEquals(List.of("S1 -0:00.050", "S2 ..."), lines(race, 0), "the first section of the new lap resets the lines");
    }

    @Test
    void aRacerWhoIsOutGetsNoSectionLines() throws Exception {
        var race = new RaceFixture("mode: elimination\nlaps: 2\n", "a", "b", "c");
        enable(race);
        race.match.eliminate(race.racers.get(1).player());

        assertEquals(List.of(), lines(race, 1));
    }

    @Test
    void theLiveBarShowsEveryOtherTickWithTenthsOfASecond() throws Exception {
        var race = new RaceFixture("laps: 3\n", "a");
        enable(race);

        race.match.tick(1);
        assertEquals(List.of(), bars(race.racers.get(0)));
        race.match.tick(1);
        race.match.tick(2);

        assertEquals(List.of("Bar 0:00.1 lap 1/3 0:00.1 cp 0/1 ", "Bar 0:00.2 lap 1/3 0:00.2 cp 0/1 "), bars(race.racers.get(0)));
    }

    @Test
    void theLiveBarHasNoLapTotalWithInfiniteLaps() throws Exception {
        var race = new RaceFixture("mode: elimination\nlaps: infinite\n", "a", "b");
        enable(race);

        race.match.tick(2);

        assertEquals(List.of("Bar 0:00.1 lap 1 0:00.1 cp 0/1 "), bars(race.racers.get(0)));
    }

    @Test
    void aOneOffBarIsShownForTwoSecondsBeforeTheLiveBarResumes() throws Exception {
        var race = new RaceFixture("laps: 3\n", "a");
        enable(race);
        var racer = race.racers.get(0);
        drive(race, racer, -5);
        drive(race, racer, 10.5);

        assertEquals(List.of("Bar 0:00.1 lap 1/3 0:00.1 cp 0/1 ", "Checkpoint 1"), bars(racer));
        race.match.tick(39);
        assertEquals("Checkpoint 1", bars(racer).getLast(), "the checkpoint is still being read");
        race.match.tick(1);

        assertEquals(3, racer.bars().size());
        assertEquals("Bar 0:02.1 lap 1/3 0:02.1 cp 1/1 ", bars(racer).getLast());
    }

    @Test
    void theLiveBarShowsTheSplitOfTheLastCheckpoint() throws Exception {
        var race = new RaceFixture("laps: 3\n", "a");
        race.match.texts.loadFromString(RaceFixture.TEXTS + "  delta-behind: \"+%gap%\"\n");
        enable(race);
        var racer = race.run.racer(race.racers.get(0).id()).orElseThrow();
        racer.gap(java.util.OptionalLong.of(1500));

        race.match.tick(2);

        assertEquals(List.of("Bar 0:00.1 lap 1/3 0:00.1 cp 0/1 +0:01.500"), bars(race.racers.get(0)));
    }

    @Test
    void aRacerWhoFinishedOrIsOutGetsNoLiveBar() throws Exception {
        var race = new RaceFixture("mode: elimination\nlaps: 2\n", "a", "b", "c");
        enable(race);
        race.completeLap(race.racers.get(0), 1);
        race.completeLap(race.racers.get(0), 3);
        race.match.eliminate(race.racers.get(1).player());

        race.match.tick(2);

        assertEquals(List.of(), bars(race.racers.get(0)), "finished");
        assertEquals(List.of(), bars(race.racers.get(1)), "out");
        assertEquals(1, race.racers.get(2).bars().size());
    }

    @Test
    void withoutTheLiveBarNothingIsShownUntilACheckpoint() throws Exception {
        var race = new RaceFixture("live-bar: false\n", "a");
        enable(race);

        race.match.tick(10);

        assertEquals(List.of(), bars(race.racers.get(0)));
    }

    @Test
    void theHudTimesCountInWholeSeconds() throws Exception {
        var race = new RaceFixture("laps: 3\n", "a");
        enable(race);

        race.match.tick(79);

        assertEquals("0:03", hud(race, "race-time", 0));
        assertEquals("0:03", hud(race, "lap-time", 0));
    }

    @Test
    void timesAreShownAsMinutesSecondsAndTenths() {
        assertEquals("0:00.0", Laps.tenths(0));
        assertEquals("0:00.1", Laps.tenths(2));
        assertEquals("1:00.3", Laps.tenths(1207));
        assertEquals("0:59", Laps.seconds(1199));
        assertEquals("1:00", Laps.seconds(1207));
    }
}
