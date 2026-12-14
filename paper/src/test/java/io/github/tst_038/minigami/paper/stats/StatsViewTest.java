package io.github.tst_038.minigami.paper.stats;

import io.github.tst_038.minigami.paper.config.Settings;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.api.feature.Feature;
import io.github.tst_038.minigami.api.game.GameType;
import io.github.tst_038.minigami.api.message.Messages;
import io.github.tst_038.minigami.api.registry.IdRegistry;
import io.github.tst_038.minigami.core.phase.Phase;
import io.github.tst_038.minigami.core.result.MatchRecord;
import io.github.tst_038.minigami.core.result.MatchRecord.Entry;
import io.github.tst_038.minigami.core.result.MatchResult;
import io.github.tst_038.minigami.core.result.Placement;
import io.github.tst_038.minigami.core.stat.Stat;
import io.github.tst_038.minigami.core.stat.StatFamily;
import io.github.tst_038.minigami.core.storage.Migrations;
import io.github.tst_038.minigami.core.storage.SqliteStorage;
import io.github.tst_038.minigami.core.storage.Storage;
import io.github.tst_038.minigami.core.win.LastManStanding;
import io.github.tst_038.minigami.core.win.WinCondition;
import io.github.tst_038.minigami.paper.game.ArenaPick;
import io.github.tst_038.minigami.paper.game.Game;
import io.github.tst_038.minigami.paper.game.Variant;
import io.github.tst_038.minigami.paper.game.Start;
import io.github.tst_038.minigami.paper.sky.SkyChoices;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StatsViewTest {

    private static final Stat KILLS = new Stat("kills");
    private static final Stat CAPTURES = new Stat("captures");
    private static final Stat LAP = Stat.lowest("fastest-lap", Stat.Unit.MILLIS).perCourse();
    private static final Stat LAPS = new Stat("laps");
    private static final Stat TIME = Stat.lowest("best-time", Stat.Unit.MILLIS).perCourse();
    private static final StatFamily SECTIONS = new StatFamily(Stat.lowest("section", Stat.Unit.MILLIS).perCourse());
    private static final Logger LOGGER = Logger.getLogger(StatsViewTest.class.getName());
    private static final Instant START = Instant.parse("2026-10-28T20:00:00Z");

    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();
    /** The texts the view sent, as plain text. */
    private final List<String> sent = new ArrayList<>();
    /** The same texts as sent. */
    private final List<Component> components = new ArrayList<>();
    @TempDir
    private Path folder;
    private Storage storage;
    private StatsRecorder recorder;
    private PlayerProfiles profiles;
    private PluginStats pluginStats;
    private Leaderboards leaderboards;
    private StatsView view;
    private CommandSender sender;
    private final IdRegistry<Game> games = new IdRegistry<>(Game::id);

    @BeforeEach
    void open() {
        storage = new SqliteStorage(folder.resolve("stats.db"), new Migrations(getClass().getClassLoader(), "storage/sqlite"), "Test storage", LOGGER);
        // Everything handed to the server thread runs at once, on whichever thread hands it over.
        profiles = new PlayerProfiles(storage, Runnable::run, Clock.systemUTC(), LOGGER);
        leaderboards = new Leaderboards(storage, Runnable::run, LOGGER, Clock.fixed(START, ZoneOffset.UTC), id -> Optional.empty(), () -> 5, (game, stat) -> games.find(game).flatMap(found -> found.stat(stat)));
        recorder = new StatsRecorder(storage, profiles, Clock.fixed(START, ZoneOffset.UTC), LOGGER);
        pluginStats = new PluginStats(storage, profiles, leaderboards, Runnable::run, Clock.fixed(START, ZoneOffset.UTC), LOGGER);
        games.register(new Game("tdm", variant("tdm", "Team Deathmatch", Set.of(KILLS)), Map.of()));
        games.register(new Game("race", variant("race", "Boat Race", Set.of(LAP, LAPS)), Map.of()));
        var texts = new YamlConfiguration();
        texts.set("stats.header", "stats of %player%");
        texts.set("stats.none", "none");
        texts.set("stats.game-header", "%player% in %game%");
        texts.set("stats.record", "played %played%, won %wins%");
        texts.set("stats.stat", "%stat%: %amount%");
        texts.set("stats.arena-header", "%player% in %game% on %arena%");
        texts.set("stats.arena-record", "played %played%, won %wins%");
        texts.set("stats.arena-variant", "%variant%: played %played%, won %wins%");
        texts.set("stats.family", "%stats%");
        texts.set("stats.family-member", "%stat%: %amount%");
        texts.set("stats.name.section", "section %number%");
        texts.set("stats.name.best-time", "Best time");
        texts.set("stats.unknown-arena", "%game% has no %arena%, only %arenas%");
        texts.set("stats.name.kills", "Kills");
        texts.set("stats.name.captures", "Captures");
        texts.set("stats.name.fastest-lap", "Fastest lap");
        texts.set("stats.name.laps", "Laps");
        texts.set("stats.game-name", "%game%");
        texts.set("stats.game-stats", "%stats%");
        texts.set("stats.stat-inline", "%stat% %amount%");
        texts.set("stats.separator", ", ");
        texts.set("stats.arenas", "per arena");
        texts.set("stats.arena", "<open>%arena%</open>: played %played%, won %wins%: %stats%");
        texts.set("stats.arena-stat-top", "%stat% in %game% needs an arena: %command% <arena>, one of %arenas%");
        texts.set("stats.arena-top-header", "top %stat% in %game% on %arena%");
        texts.set("stats.top-entry", "%position%. %player% %amount%");
        texts.set("stats.unknown-stat", "%game% has no %stat%");
        var messages = new Messages(texts, LOGGER);
        // A player is looked up by name, so nobody is online.
        var server = (Server) Proxy.newProxyInstance(Server.class.getClassLoader(), new Class<?>[] {Server.class}, (self, method, args) -> null);
        view = new StatsView(profiles, leaderboards, () -> games, server, messages, LOGGER);
        sender = (CommandSender) Proxy.newProxyInstance(CommandSender.class.getClassLoader(), new Class<?>[] {CommandSender.class},
                (self, method, args) -> {
                    if (method.getName().equals("sendMessage") && args[0] instanceof Component component) {
                        sent.add(PlainTextComponentSerializer.plainText().serialize(component));
                        components.add(component);
                    }
                    return switch (method.getName()) {
                        case "hashCode" -> System.identityHashCode(self);
                        case "equals" -> self == args[0];
                        default -> null;
                    };
                });
        profiles.join(alice, "Alice");
        profiles.join(bob, "Bob");
        settle();
    }

    @AfterEach
    void close() {
        storage.close();
    }

    /** A game's base; the view only asks for its name and stats. */
    static Variant variant(String id, String name, Set<Stat> stats) {
        return variant(id, Optional.empty(), name, stats, Set.of());
    }

    /** @param variant empty for the game itself */
    static Variant variant(String game, Optional<String> variant, String name, Set<Stat> stats, Set<StatFamily> families) {
        var type = new GameType() {
            @Override
            public String id() {
                return "test";
            }

            @Override
            public List<Phase> phases() {
                return List.of(Phase.untimed("waiting"));
            }

            @Override
            public Map<String, List<Feature>> features() {
                return Map.of();
            }

            @Override
            public WinCondition winCondition() {
                return new LastManStanding();
            }

            @Override
            public Set<Stat> stats() {
                return stats;
            }

            @Override
            public Set<StatFamily> statFamilies() {
                return families;
            }
        };
        return new Variant(game, variant, type, name, 2, 8, null, 0, null, Map.of(), Optional.empty(), Settings.DEFAULTS.teamPalette(), null, null, false, null, 0, Start.DEFAULT, 0,
                List.of(), List.of(), null, List.of(), ArenaPick.FIRST, List.of(), Map.of(), List.of(), null, false, SkyChoices.WORLDS);
    }

    /** Waits for the work submitted so far, and for what that work submits in turn. */
    private void settle() {
        for (int round = 0; round < 3; round++) {
            storage.submit(connection -> null).join();
        }
    }

    /** Shows the stats and waits for the lookup by name, which is done in the background. */
    private void show(String name, Optional<String> game) {
        show(name, game.map(StatsFocus::game).orElse(StatsFocus.EVERY_GAME));
    }

    private void show(String name, StatsFocus focus) {
        view.show(sender, name, focus);
        settle();
    }

    /** Alice wins, Bob is second; Alice has a kill. */
    private void play(String game) {
        play(game, "arena-1");
    }

    private void play(String game, String arena) {
        recorder.record(new MatchRecord(game, game, Optional.empty(), arena, START, START.plusSeconds(60),
                new MatchResult(List.of(new Placement(1, List.of(alice)), new Placement(2, List.of(bob)))),
                List.of(new Entry(alice, Optional.empty(), false, Map.of(KILLS, 1L)), new Entry(bob, Optional.empty(), false, Map.of())))).join();
        settle();
    }

    @Test
    void aLoadedGameShowsTheRecordAndItsStatsOfThePlayer() {
        play("tdm");

        show("alice", Optional.of("tdm"));

        assertEquals(List.of("Alice in Team Deathmatch", "played 1, won 1", "Kills: 1"), sent);
    }

    @Test
    void aLoadedGameNobodyPlayedYetStillShowsItsRecordAndStats() {
        show("bob", Optional.of("tdm"));

        assertEquals(List.of("Bob in Team Deathmatch", "played 0, won 0", "Kills: 0"), sent);
    }

    @Test
    void aGameOfAnotherPluginIsListedAndShowsItsStatWithoutARecord() {
        pluginStats.add("koth", Map.of(alice, Map.of(CAPTURES, 4L)));
        settle();

        assertTrue(view.gameIds().contains("koth"));
        show("alice", Optional.of("koth"));

        assertEquals(List.of("Alice in koth", "Captures: 4"), sent);
    }

    @Test
    void aGameOfAnotherPluginThatMatchesWerePlayedInShowsItsRecordToo() {
        pluginStats.add("koth", Map.of(alice, Map.of(CAPTURES, 4L)));
        play("koth");

        show("alice", Optional.of("koth"));

        assertEquals(List.of("Alice in koth", "played 1, won 1", "Captures: 4", "Kills: 1"), sent);
    }

    @Test
    void anArenaShowsWhatThePlayerDidOnItOnly() {
        play("tdm", "castle");
        play("tdm", "castle");
        play("tdm", "forest");
        leaderboards.refresh();
        settle();

        show("alice", StatsFocus.arena("tdm", "castle"));

        assertEquals(List.of("Alice in Team Deathmatch on castle", "played 2, won 2", "Kills: 2"), sent);
    }

    @Test
    void anArenaWithoutStatsIsToldSo() {
        play("tdm", "castle");
        leaderboards.refresh();
        settle();

        show("alice", StatsFocus.arena("tdm", "desert"));

        assertEquals(List.of("Team Deathmatch has no desert, only castle"), sent);
    }

    /** Alice races the arena with the lap time; Bob too, a second slower. */
    private void race(String arena, long lap) {
        recorder.record(new MatchRecord("race", "race", Optional.empty(), arena, START, START.plusSeconds(60),
                new MatchResult(List.of(new Placement(1, List.of(alice)), new Placement(2, List.of(bob)))),
                List.of(new Entry(alice, Optional.empty(), false, Map.of(LAP, lap, LAPS, 3L)),
                        new Entry(bob, Optional.empty(), false, Map.of(LAP, lap + 1000, LAPS, 3L))))).join();
        settle();
        leaderboards.refresh();
        settle();
    }

    @Test
    void aGameShowsAStatKeptPerArenaPerArenaOnlyWithAClickToTheArena() {
        race("harbor", 40_000);
        race("canyon", 90_000);
        race("canyon", 80_000);

        show("alice", Optional.of("race"));

        assertEquals(List.of("Alice in Boat Race", "played 3, won 3", "Laps: 9", "per arena",
                "canyon: played 2, won 2: Fastest lap 1:20.000", "harbor: played 1, won 1: Fastest lap 0:40.000"), sent);
        assertEquals(Optional.of("/mg stats Alice race arena harbor"), command(components.getLast()));
    }

    /** The command a click on the text runs. */
    private static Optional<String> command(Component text) {
        if (text.clickEvent() != null) {
            return Optional.of(((ClickEvent.Payload.Text) text.clickEvent().payload()).value());
        }
        return text.children().stream().map(StatsViewTest::command).flatMap(Optional::stream).findFirst();
    }

    @Test
    void everyGameShowsAStatKeptPerArenaUnderTheGamePerArena() {
        race("harbor", 40_000);
        race("canyon", 80_000);

        show("alice", Optional.empty());

        assertEquals(List.of("stats of Alice", "Boat Race", "played 2, won 2", "Laps 6",
                "canyon: played 1, won 1: Fastest lap 1:20.000", "harbor: played 1, won 1: Fastest lap 0:40.000"), sent);
    }

    @Test
    void oneStatKeptPerArenaShowsPerArena() {
        race("harbor", 40_000);
        race("canyon", 80_000);

        show("bob", StatsFocus.stat("race", LAP.id()));

        assertEquals(List.of("Bob in Boat Race", "canyon: played 1, won 0: Fastest lap 1:21.000", "harbor: played 1, won 0: Fastest lap 0:41.000"), sent);
    }

    @Test
    void anArenaShowsAStatKeptPerArenaWithTheOthers() {
        race("harbor", 40_000);

        show("alice", StatsFocus.arena("race", "harbor"));

        assertEquals(List.of("Alice in Boat Race on harbor", "played 1, won 1", "Laps: 3", "Boat Race: played 1, won 1", "Fastest lap: 0:40.000"), sent);
    }

    /** A race game with a time trial, both keeping their times and sections per course. */
    private void registerTrials() {
        var stats = Set.of(LAP, TIME, LAPS);
        games.register(new Game("boat", variant("boat", Optional.empty(), "Race", stats, Set.of(SECTIONS)),
                Map.of("trial", variant("boat", Optional.of("trial"), "Time trial", stats, Set.of(SECTIONS)))));
    }

    private void ride(Optional<String> variant, UUID who, Map<Stat, Long> stats) {
        recorder.record(new MatchRecord("race", "boat", variant, "lake", START, START.plusSeconds(60),
                new MatchResult(List.of(new Placement(1, List.of(who)))), List.of(new Entry(who, Optional.empty(), false, stats)))).join();
        settle();
        leaderboards.refresh();
        settle();
    }

    @Test
    void anArenaShowsTheStatsKeptPerCourseUnderEachVariantWithTheSectionsOnOneLine() {
        registerTrials();
        ride(Optional.empty(), alice, Map.of(TIME, 95_000L, LAP, 30_500L, LAPS, 3L, SECTIONS.member(1), 12_300L, SECTIONS.member(2), 9_150L,
                SECTIONS.member(10), 4_000L));
        ride(Optional.of("trial"), alice, Map.of(TIME, 29_000L, LAP, 29_000L, LAPS, 1L, SECTIONS.member(2), 8_950L));

        show("alice", StatsFocus.arena("boat", "lake"));

        assertEquals(List.of("Alice in Race on lake", "played 2, won 2", "Laps: 4",
                "Race: played 1, won 1", "Best time: 1:35.000", "Fastest lap: 0:30.500", "section 1: 0:12.300, section 2: 0:09.150, section 10: 0:04.000",
                "Time trial: played 1, won 1", "Best time: 0:29.000", "Fastest lap: 0:29.000", "section 2: 0:08.950"), sent);
    }

    @Test
    void aBoardOfAStatKeptPerCourseIsOfTheGameItselfWithoutAVariant() {
        registerTrials();
        ride(Optional.empty(), alice, Map.of(TIME, 95_000L, SECTIONS.member(2), 9_150L));
        ride(Optional.of("trial"), bob, Map.of(TIME, 29_000L, SECTIONS.member(2), 8_950L));
        recorder.record(new MatchRecord("race", "boat", Optional.of("trial"), "pond", START, START.plusSeconds(60),
                new MatchResult(List.of(new Placement(1, List.of(bob)))), List.of(new Entry(bob, Optional.empty(), false, Map.of(SECTIONS.member(2), 7_000L))))).join();
        settle();
        leaderboards.refresh();
        settle();

        view.top(sender, "boat", TIME.id(), Optional.empty(), Optional.of("lake"));
        view.top(sender, "boat", "section-2", Optional.of("trial"), Optional.of("lake"));
        view.top(sender, "boat", "section-3", Optional.empty(), Optional.of("lake"));
        view.top(sender, "boat", "section-2", Optional.empty(), Optional.empty());

        assertEquals(List.of("top Best time in Race on lake", "1. Alice 1:35.000",
                "top section 2 in Time trial on lake", "1. Bob 0:08.950",
                "top section 3 in Race on lake", "stats.top-none",
                "section 2 in Race needs an arena: /mg leaderboard boat section-2 arena <arena>, one of lake, pond"), sent);
    }

    @Test
    void theBoardOfAStatKeptPerArenaNeedsAnArenaAndNamesThose() {
        race("harbor", 40_000);
        race("canyon", 80_000);

        view.top(sender, "race", LAP.id(), Optional.empty(), Optional.empty());
        view.top(sender, "race", LAP.id(), Optional.empty(), Optional.of("harbor"));

        assertEquals(List.of("Fastest lap in Boat Race needs an arena: /mg leaderboard race fastest-lap arena <arena>, one of canyon, harbor",
                "top Fastest lap in Boat Race on harbor", "1. Alice 0:40.000", "2. Bob 0:41.000"), sent);
    }

    @Test
    void aPlayerWithoutStatsIsToldSo() {
        show("bob", Optional.empty());

        assertEquals(List.of("stats of Bob", "none"), sent);
    }
}
