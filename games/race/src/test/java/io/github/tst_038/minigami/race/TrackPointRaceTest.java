package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.tst_038.minigami.api.config.ConfigReader;
import io.github.tst_038.minigami.api.feature.FakeMatch;
import io.github.tst_038.minigami.api.region.Region;
import io.github.tst_038.minigami.core.result.Placement;
import io.github.tst_038.minigami.core.roster.Participant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

/**
 * The race order of racers riding a course along x, made without a server: from the start (x -5) over the finish (x 0, which
 * doesn't count yet) to {@code checkpoint-1} (x 10), and back to the finish. Section 1 has {@code track-point-1-1} (x 3) and
 * {@code track-point-1-2} (x 7), section 2 has {@code track-point-2-1} (x 5), which section 1 rides through as well.
 */
class TrackPointRaceTest {

    private final FakeMatch match = new FakeMatch();
    private final List<Location> spots = new ArrayList<>();
    private final List<Player> players = new ArrayList<>();
    private RaceRun run;
    private RaceMode mode;

    private void race(String settings, boolean trackPoints, int racers) throws Exception {
        var yaml = new YamlConfiguration();
        yaml.loadFromString(settings);
        var config = ConfigReader.of("race.yml", yaml);
        run = new RaceRun(RaceSettings.read(config));
        config.check();
        mode = RaceSettings.read(config).mode().start(run);
        gate("finish", 0);
        gate("checkpoint-1", 10);
        if (trackPoints) {
            gate("track-point-1-1", 3);
            gate("track-point-1-2", 7);
            gate("track-point-2-1", 5);
        }
        for (int i = 0; i < racers; i++) {
            join();
        }
        run.begin(match);
        new Laps(run, mode).enable(match);
        // The first tick only notes where everyone is.
        match.tick(1);
    }

    private void gate(String id, int x) {
        match.regions.put(id, Region.between(id, null, x, 64, 0, x, 66, 4));
    }

    private void join() {
        var at = new Location(null, -5, 65, 2);
        spots.add(at);
        var player = FakeMatch.proxy(Player.class, Map.of("getUniqueId", UUID.randomUUID(), "name", Component.text("racer"),
                "getLocation", (Supplier<Location>) at::clone, "getVehicle", (Supplier<Object>) () -> null,
                "sendMessage", (Function<Object[], Object>) args -> true, "sendActionBar", (Function<Object[], Object>) args -> true,
                "teleport", (Function<Object[], Object>) args -> {
                    var to = (Location) args[0];
                    at.set(to.getX(), to.getY(), to.getZ());
                    return true;
                }, "setVelocity", (Runnable) () -> { }, "setFallDistance", (Runnable) () -> { }));
        match.join(player);
        players.add(player);
    }

    /** The racer rides on the next tick from where they are to this x, along the middle of the gates (z 2). */
    private void ride(int racer, double x) {
        ride(racer, x, 2);
    }

    private void ride(int racer, double x, double z) {
        spots.get(racer).set(x, 65, z);
        match.tick(1);
    }

    private UUID id(int racer) {
        return players.get(racer).getUniqueId();
    }

    private int place(int racer) {
        return mode.place(id(racer));
    }

    @Test
    void passingATrackPointOvertakesARacerInTheSameSection() throws Exception {
        race("laps: 2", true, 2);
        assertEquals(List.of(1, 1), List.of(place(0), place(1)), "nobody passed anything yet");

        ride(1, 4);
        assertEquals(List.of(2, 1), List.of(place(0), place(1)));

        ride(0, 8);
        assertEquals(List.of(1, 2), List.of(place(0), place(1)), "both track points of the section at once");
    }

    @Test
    void aSkippedTrackPointDoesntHoldTheRacerBack() throws Exception {
        race("laps: 2", true, 2);
        ride(1, 4);

        ride(0, 4, 10);
        ride(0, 8, 2);

        assertEquals(2, run.position(id(0)).trackPoints(), "track-point-1-2 counts track-point-1-1 as well");
        assertEquals(List.of(1, 2), List.of(place(0), place(1)));
    }

    @Test
    void ridingBackGainsNothing() throws Exception {
        race("laps: 2", true, 2);
        ride(0, 8);
        ride(1, 8);

        ride(0, 2);
        ride(0, 8);

        assertEquals(2, run.position(id(0)).trackPoints());
        assertEquals(List.of(1, 2), List.of(place(0), place(1)), "passing its track points again doesn't make them later there");
    }

    @Test
    void theTrackPointsOfAnotherSectionDontCount() throws Exception {
        race("laps: 2", true, 1);

        ride(0, 6);

        assertEquals(1, run.position(id(0)).trackPoints(), "track-point-2-1 is ridden through in section 1 too");
        ride(0, 11);
        ride(0, 4);
        assertEquals(new TrackPosition(1, 1, run.position(id(0)).reached()), run.position(id(0)), "track-point-2-1 counts after checkpoint-1, track-point-1-2 doesn't");
    }

    @Test
    void aGateBeginsTheSectionWithNoTrackPointsPassedAndIsStillAheadOfThem() throws Exception {
        race("laps: 2", true, 2);
        ride(1, 8);

        ride(0, 11);

        assertEquals(0, run.position(id(0)).trackPoints());
        assertEquals(List.of(1, 2), List.of(place(0), place(1)));
    }

    @Test
    void beingSentBackPutsTheRacerAsFarAlongAsAtTheGate() throws Exception {
        race("laps: 2", true, 2);
        ride(1, 11);
        ride(0, 11);
        ride(0, 4);
        assertEquals(List.of(1, 2), List.of(place(0), place(1)));

        run.sendBack(players.getFirst(), match.clock.elapsedTicks());

        assertEquals(0, run.position(id(0)).trackPoints());
        assertEquals(List.of(2, 1), List.of(place(0), place(1)), "back at checkpoint-1, which the other passed first");
    }

    @Test
    void withoutTrackPointsOnlyTheGatesTellTheOrder() throws Exception {
        race("laps: 2", false, 2);
        ride(1, 11);
        ride(0, 11);

        ride(0, 2);

        assertEquals(new TrackPosition(1, 0, run.position(id(0)).reached()), run.position(id(0)));
        assertEquals(List.of(2, 1), List.of(place(0), place(1)), "whoever passed the gate first, however far the other rode on");
    }

    @Test
    void racersWhoDidntFinishPlaceByTheirTrackPoints() throws Exception {
        race("laps: 2", true, 3);
        ride(0, 4);
        ride(1, 8);

        var placements = mode.winCondition().finalResult(match.roster, match.scores).placements();

        assertEquals(List.of(new Placement(1, List.of(id(1))), new Placement(2, List.of(id(0))), new Placement(3, List.of(id(2)))), placements);
    }

    @Test
    void anEliminationPutsOutTheRacerLastByTheirTrackPoints() throws Exception {
        race("mode: elimination\nlaps: 2", true, 3);
        ride(1, 8);
        ride(2, 4);

        ride(0, 11);
        ride(0, -1);

        assertEquals(List.of(id(2)), match.roster.eliminationOrder().stream().map(Participant::id).toList());
    }
}
