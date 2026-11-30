package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.tst_038.minigami.api.config.ConfigReader;
import io.github.tst_038.minigami.api.feature.FakeMatch;
import io.github.tst_038.minigami.api.region.Region;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

/**
 * The standings and announcements of racers riding a course along x, made without a server: from the start (x -5) to
 * {@code checkpoint-1} (x 10), and back over the finish (x 0) for a lap. A tick is 50 ms.
 */
class RaceStandingsTest {

    private final FakeMatch match = new FakeMatch();
    private final List<Location> spots = new ArrayList<>();
    private final List<Player> players = new ArrayList<>();

    private void race(String settings, int racers) throws Exception {
        var yaml = new YamlConfiguration();
        yaml.loadFromString("finish-seconds: 0\n" + settings);
        var config = ConfigReader.of("race.yml", yaml);
        var run = new RaceRun(RaceSettings.read(config));
        config.check();
        var mode = RaceSettings.read(config).mode().start(run);
        match.texts.loadFromString("""
                race:
                  standings:
                    racing: "%place% %player% L%lap% %gap%"
                    finished: "%place% %player% done %time%"
                    out: "%place% %player% out"
                    gap-behind: "behind +%gap%"
                    gap-ahead: "ahead -%gap%"
                    gap-leader: "leader %sign%%gap%"
                    own: "> %line%"
                  finished: "%player% #%place% %time% %gap%"
                  finished-gap: "+%gap%"
                  lap-started: "%player% lap %lap%/%laps% #%place% %time%"
                  final-lap: "%player% final lap #%place% %time%"
                  lead: "%player% leads on lap %lap%"
                """);
        gate("finish", 0);
        gate("checkpoint-1", 10);
        gate("track-point-2-1", 5);
        for (int i = 0; i < racers; i++) {
            join(i);
        }
        run.begin(match);
        new Laps(run, mode).enable(match);
        mode.features().forEach(feature -> feature.enable(match));
        match.tick(1);
        match.chat.clear();
    }

    private void gate(String id, int x) {
        match.regions.put(id, Region.between(id, null, x, 64, 0, x, 66, 4));
    }

    private void join(int number) {
        var at = new Location(null, -5, 65, 2);
        spots.add(at);
        var player = FakeMatch.proxy(Player.class, Map.of("getUniqueId", UUID.randomUUID(), "name", Component.text("r" + number),
                "getLocation", (Supplier<Location>) at::clone, "getVehicle", (Supplier<Object>) () -> null,
                "sendMessage", (Function<Object[], Object>) args -> true, "sendActionBar", (Function<Object[], Object>) args -> true));
        match.join(player);
        players.add(player);
    }

    /** The racer rides on the next tick from where they are to this x. */
    private void ride(int racer, double x) {
        spots.get(racer).set(x, 65, 2);
        match.tick(1);
    }

    /** Rides one lap: over the checkpoint and back over the finish. */
    private void lap(int racer) {
        ride(racer, 11);
        ride(racer, -1);
    }

    private List<String> standings(int viewer) {
        return standings(players.get(viewer).getUniqueId());
    }

    private List<String> standings(UUID viewer) {
        return match.lines.get(RaceStandings.NAME).apply(viewer).stream().map(RaceStandingsTest::plain).toList();
    }

    private List<String> chat() {
        return match.chat.stream().map(RaceStandingsTest::plain).toList();
    }

    private static String plain(Component text) {
        return PlainTextComponentSerializer.plainText().serialize(text).strip();
    }

    @Test
    void aRacerBehindTheViewerIsGreenAndOneAheadIsRed() throws Exception {
        race("laps: 2", 3);
        ride(0, 11);
        match.tick(1);
        ride(1, 11);

        assertEquals(List.of("> 1 r0 L1", "2 r1 L1 behind +0:00.100", "3 r2 L1"), standings(0));
        assertEquals(List.of("1 r0 L1 ahead -0:00.100", "> 2 r1 L1", "3 r2 L1"), standings(1));
    }

    @Test
    void aViewerWithoutAGateInCommonSeesNoGaps() throws Exception {
        race("laps: 2", 3);
        ride(0, 11);
        ride(1, 11);

        assertEquals(List.of("1 r0 L1", "2 r1 L1", "> 3 r2 L1"), standings(2));
    }

    /**
     * As seen in a race: r1 passes the checkpoint 31 seconds before r0, then r0 overtakes by the track point after it. r0 is ahead,
     * so the gap at the checkpoint, where r1 was ahead, isn't shown; once r1 reaches the track point, the gap there is.
     */
    @Test
    void afterAnOvertakeWithinTheSectionTheGapShowsOnceTheOneOvertakenReachesTheNextPoint() throws Exception {
        race("laps: 2", 3);
        ride(1, 11);
        match.tick(619);
        ride(0, 11);
        ride(0, 5);
        match.tick(20);

        assertEquals(List.of("> 1 r0 L1", "2 r1 L1", "3 r2 L1"), standings(0));
        assertEquals(List.of("1 r0 L1", "> 2 r1 L1", "3 r2 L1"), standings(1));
        assertEquals(List.of("1 r0 L1", "2 r1 L1", "3 r2 L1"), standings(UUID.randomUUID()));

        ride(1, 5);

        assertEquals(List.of("> 1 r0 L1", "2 r1 L1 behind +0:01.050", "3 r2 L1"), standings(0), "how much later r1 reached the track point");
        assertEquals(List.of("1 r0 L1 ahead -0:01.050", "> 2 r1 L1", "3 r2 L1"), standings(1));
    }

    @Test
    void aViewerWhoIsntRacingSeesTheGapToTheLeader() throws Exception {
        race("laps: 2", 3);
        ride(0, 11);
        match.tick(1);
        ride(1, 11);
        ride(1, 5);
        match.tick(5);
        ride(0, 5);

        assertEquals(List.of("1 r1 L1", "2 r0 L1 leader +0:00.300", "3 r2 L1"), standings(UUID.randomUUID()));
    }

    @Test
    void theViewerIsAlwaysAmongTheLinesShown() throws Exception {
        race("laps: 2\nstandings-lines: 2", 4);
        ride(0, 11);
        ride(1, 11);
        ride(2, 11);

        assertEquals(List.of("> 1 r0 L1", "2 r1 L1 behind +0:00.050"), standings(0));
        assertEquals(List.of("1 r0 L1 ahead -0:00.100", "> 3 r2 L1"), standings(2), "the last line makes room for the viewer");
        assertEquals(List.of("1 r0 L1", "> 4 r3 L1"), standings(3));
    }

    @Test
    void finishedRacersShowTheirTimeAndThoseOutComeLast() throws Exception {
        race("laps: 1", 3);
        lap(0);
        ride(1, 11);
        match.eliminate(players.get(1));

        assertEquals(List.of("> 1 r0 done 0:00.150", "2 r2 L1", "3 r1 out"), standings(0));
    }

    @Test
    void windowShowsTheFirstAndTheOwnLast() {
        var ordered = List.of("a", "b", "c", "d", "e");

        assertEquals(List.of("a", "b", "c"), RaceStandings.window(ordered, 1, 3));
        assertEquals(List.of("a", "b", "c"), RaceStandings.window(ordered, -1, 3), "a spectator sees the first");
        assertEquals(List.of("a", "b", "e"), RaceStandings.window(ordered, 4, 3));
        assertEquals(List.of("d"), RaceStandings.window(ordered, 3, 1));
        assertEquals(ordered, RaceStandings.window(ordered, 4, 9));
    }

    @Test
    void everyFinisherAfterTheWinnerHearsHowFarBehindTheyAre() throws Exception {
        race("laps: 1", 3);
        lap(0);
        match.tick(2);
        lap(1);

        assertEquals(List.of("r0 #1 0:00.150", "r1 #2 0:00.350 +0:00.200"), chat());
    }

    @Test
    void withoutFinishAmongTheAnnouncementsOnlyTheRacerHearsOfTheirFinish() throws Exception {
        race("laps: 1\nannounce: [lead]", 3);
        lap(0);

        assertEquals(List.of(), chat());
    }

    @Test
    void byDefaultOnlyTheFinalLapIsAnnounced() throws Exception {
        race("laps: 3", 3);
        lap(0);
        assertEquals(List.of(), chat(), "lap 2 of 3");

        lap(0);
        assertEquals(List.of("r0 final lap #1 0:00.100"), chat());
    }

    @Test
    void withLapsAnnouncedEveryLapIsAndTheFinalOneOnlyOnce() throws Exception {
        race("laps: 3\nannounce: [laps, final-lap]", 3);
        lap(0);
        lap(0);

        assertEquals(List.of("r0 lap 2/3 #1 0:00.150", "r0 final lap #1 0:00.100"), chat());
    }

    @Test
    void lapAnnouncementsFollowTheSettings() throws Exception {
        assertEquals(List.of("", "race.final-lap"), keys(""));
        assertEquals(List.of("race.lap-started", "race.lap-started"), keys("announce: [laps]"));
        assertEquals(List.of("race.lap-started", "race.final-lap"), keys("announce: [laps, final-lap]"));
        assertEquals(List.of("", ""), keys("announce: []"));
    }

    @Test
    void aRaceWithInfiniteLapsAnnouncesLapsWithoutATotalAndHasNoFinalLap() throws Exception {
        var yaml = new YamlConfiguration();
        yaml.loadFromString("mode: elimination\nlaps: infinite\nannounce: [laps, final-lap]");
        var read = RaceSettings.read(ConfigReader.of("race.yml", yaml));

        assertEquals("race.lap-started-infinite", Laps.lapAnnouncement(read, 2).orElse(""));
    }

    /** The message announcing laps 2 and 3 of 3. */
    private static List<String> keys(String settings) throws Exception {
        var yaml = new YamlConfiguration();
        yaml.loadFromString("laps: 3\n" + settings);
        var read = RaceSettings.read(ConfigReader.of("race.yml", yaml));
        return List.of(Laps.lapAnnouncement(read, 2).orElse(""), Laps.lapAnnouncement(read, 3).orElse(""));
    }

    @Test
    void aRacerWhoTakesTheLeadAndKeepsItIsAnnounced() throws Exception {
        race("laps: 3", 3);
        ride(0, 11);
        match.tick(LeadWatch.HOLD_TICKS + 10);
        lap(1);
        match.chat.clear();

        match.tick(LeadWatch.HOLD_TICKS + 10);

        assertEquals(List.of("r1 leads on lap 2"), chat());
    }

    @Test
    void takingTheLeadBackSoonAnnouncesNothing() throws Exception {
        race("laps: 3", 3);
        ride(0, 11);
        match.tick(LeadWatch.HOLD_TICKS + 10);
        lap(1);
        match.tick(20);
        lap(0);
        ride(0, 11);
        match.chat.clear();

        match.tick(LeadWatch.HOLD_TICKS * 3);

        assertEquals(List.of(), chat());
    }
}
