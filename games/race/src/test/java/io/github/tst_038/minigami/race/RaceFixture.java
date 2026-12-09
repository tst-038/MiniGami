package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.config.ConfigReader;
import io.github.tst_038.minigami.api.feature.FakeMatch;
import io.github.tst_038.minigami.api.region.Region;
import io.github.tst_038.minigami.core.stat.Stat;
import java.util.ArrayList;
import java.util.HashMap;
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

/** A race of racers standing at the start of a course of one checkpoint (x 10) and the finish (x 0), made without a server. */
final class RaceFixture {

    /** The texts the race shows, as short as they can be to tell apart. */
    static final String TEXTS = """
            race:
              go: "Go %laps% laps %checkpoints% checkpoints"
              go-infinite: "Go infinite %checkpoints% checkpoints"
              lap: "Lap %lap%/%laps%"
              lap-infinite: "Lap %lap%"
              eliminated: "%player% out in lap %lap%"
              regrouped: "Regroup lap %lap%"
              hud-lap: "%lap%/%laps%"
              hud-lap-infinite: "%lap%"
              hud-place: "%place%/%racers%"
              bar: "Bar %time% lap %lap%/%laps% %lap-time% cp %checkpoint%/%checkpoints% %delta%"
              bar-infinite: "Bar %time% lap %lap% %lap-time% cp %checkpoint%/%checkpoints% %delta%"
              checkpoint: "Checkpoint %checkpoint%"
              missed: "Missed %missed%"
              run-done: "Run %time% best %best% place %place%"
              run-done-last: "Last run %time% best %best% place %place%"
              attempts-left: "%left% left"
              attempts-used: "Used all, best %best%"
              fastest-run: "Fastest %player% %time%"
              hud-attempt: "%attempt%/%attempts%"
              hud-attempt-infinite: "%attempt%"
              hud-best-time: "%time%"
              sections:
                faster: "S%section% -%gap%"
                slower: "S%section% +%gap%"
                even: "S%section% =%gap%"
                first: "S%section% %time%"
                unclean: "S%section% x"
                riding: "S%section% ..."
                upcoming: "S%section%"
            """;

    /** A racer: the player, where they are and what they were sent. */
    record Racer(Player player, Location at, List<Component> sent, List<Component> bars, List<Location> teleports) {
        UUID id() {
            return player.getUniqueId();
        }
    }

    final FakeMatch match = new FakeMatch();
    final RaceRun run;
    final List<Racer> racers = new ArrayList<>();

    /** @param settings the game file's text, such as {@code mode: elimination} */
    RaceFixture(String settings, String... names) throws Exception {
        this(settings, Map.of(), names);
    }

    /** @param sectionBests the saved best of each section, by its number, every racer starts with */
    RaceFixture(String settings, Map<Integer, Long> sectionBests, String... names) throws Exception {
        var yaml = new YamlConfiguration();
        yaml.loadFromString(settings);
        var config = ConfigReader.of("race.yml", yaml);
        run = new RaceRun(RaceSettings.read(config));
        config.check();
        match.texts.loadFromString(TEXTS);
        match.regions.put("checkpoint-1", Region.between("checkpoint-1", null, 10, 64, 0, 10, 66, 4));
        match.regions.put("finish", Region.between("finish", null, 0, 64, 0, 0, 66, 4));
        for (var name : names) {
            racers.add(join(name));
        }
        for (var racer : racers) {
            var byStat = new HashMap<Stat, Long>();
            sectionBests.forEach((section, millis) -> byStat.put(Race.SECTIONS.member(section), millis));
            match.courseStats.put(racer.id(), byStat);
        }
        run.begin(match);
    }

    private Racer join(String name) {
        var id = UUID.randomUUID();
        var at = new Location(null, -5, 65, 2);
        var sent = new ArrayList<Component>();
        var bars = new ArrayList<Component>();
        var teleports = new ArrayList<Location>();
        var player = FakeMatch.proxy(Player.class, Map.of("getUniqueId", id, "name", Component.text(name), "getLocation", (Supplier<Location>) () -> at,
                "getVehicle", (Supplier<Object>) () -> null, "setVelocity", (Function<Object[], Object>) args -> null, "isGliding", false,
                "setFallDistance", (Function<Object[], Object>) args -> null,
                "teleport", (Function<Object[], Object>) args -> teleports.add((Location) args[0]),
                "sendMessage", (Function<Object[], Object>) args -> sent.add((Component) args[0]),
                "sendActionBar", (Function<Object[], Object>) args -> bars.add((Component) args[0])));
        match.join(player);
        return new Racer(player, at, sent, bars, teleports);
    }

    /** The racer passes the checkpoint and then the finish, as the racer who completes the next lap. */
    void completeLap(Racer racer, long tick) {
        pass(racer, 0, tick);
        pass(racer, 1, tick + 1);
    }

    /** The racer passes the checkpoint only. */
    void passCheckpoint(Racer racer, long tick) {
        pass(racer, 0, tick);
    }

    /** The racer passes the gate and, if it counted, is as far along as the race order sees it, as passing it in the race does. */
    private void pass(Racer racer, int gate, long tick) {
        var racing = run.racer(racer.id()).orElseThrow();
        if (racing.progress().pass(gate, tick) instanceof Progress.Pass.Through) {
            racing.trackPoints().gate(run.reached(), tick);
        }
    }

    static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }
}
