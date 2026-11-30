package io.github.tst_038.minigami.paper.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.core.result.MatchRecord;
import io.github.tst_038.minigami.core.result.MatchResult;
import io.github.tst_038.minigami.core.result.Placement;
import io.github.tst_038.minigami.core.stat.Period;
import io.github.tst_038.minigami.core.stat.Stat;
import io.github.tst_038.minigami.paper.stats.Leaderboards.Entry;
import io.github.tst_038.minigami.core.storage.Migrations;
import io.github.tst_038.minigami.core.storage.SqliteStorage;
import io.github.tst_038.minigami.core.storage.Storage;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LeaderboardsTest {

    private static final Stat KILLS = new Stat("kills");
    private static final Logger LOGGER = Logger.getLogger(LeaderboardsTest.class.getName());
    private static final Instant START = Instant.parse("2026-10-28T20:00:00Z");
    /** A Wednesday: its week started on Monday the 23rd, its month on the 1st. */
    private static final Clock TODAY = Clock.fixed(Instant.parse("2026-11-25T12:00:00Z"), ZoneOffset.UTC);

    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();
    private final UUID carol = UUID.randomUUID();
    private final List<Runnable> serverThread = new ArrayList<>();
    /** The stats each loaded game keeps, by its id. */
    private final Map<String, Set<Stat>> declared = new HashMap<>();
    @TempDir
    private Path folder;
    private Storage storage;
    private PlayerProfiles profiles;
    private StatsRecorder recorder;
    private Leaderboards leaderboards;

    @BeforeEach
    void open() {
        storage = new SqliteStorage(folder.resolve("stats.db"), new Migrations(getClass().getClassLoader(), "storage/sqlite"), "Test storage", LOGGER);
        profiles = new PlayerProfiles(storage, serverThread::add, Clock.systemUTC(), LOGGER);
        recorder = new StatsRecorder(storage, profiles, TODAY, LOGGER);
        leaderboards = new Leaderboards(storage, serverThread::add, LOGGER, TODAY, id -> Optional.empty(), () -> 2, (game, stat) -> declared.getOrDefault(game, Set.of()).stream().filter(kept -> kept.id().equals(stat)).findFirst());
    }

    @AfterEach
    void close() {
        storage.close();
    }

    private void settle() {
        storage.submit(connection -> null).join();
        List.copyOf(serverThread).forEach(Runnable::run);
        serverThread.clear();
    }

    /** The winner first; each player's kills. */
    private void play(Optional<String> variant, UUID winner, Map<UUID, Long> kills) {
        play(START, variant, winner, kills);
    }

    private void play(Instant start, Optional<String> variant, UUID winner, Map<UUID, Long> kills) {
        var players = List.of(alice, bob, carol);
        var rest = players.stream().filter(id -> !id.equals(winner)).toList();
        recorder.record(new MatchRecord("team-deathmatch", "tdm", variant, "arena-1", start, start.plusSeconds(60),
                new MatchResult(List.of(new Placement(1, List.of(winner)), new Placement(2, rest))),
                players.stream().map(id -> new MatchRecord.Entry(id, Optional.empty(), false,
                        kills.containsKey(id) ? Map.of(KILLS, kills.get(id)) : Map.<Stat, Long>of())).toList())).join();
    }

    @Test
    void boardsShowTheBestPerGameAndPerVariantOnlyAfterARefresh() {
        profiles.join(alice, "Alice");
        profiles.join(bob, "Bob");
        play(Optional.empty(), alice, Map.of(alice, 2L, bob, 5L, carol, 1L));
        play(Optional.empty(), alice, Map.of(bob, 1L));
        play(Optional.of("big"), bob, Map.of(carol, 9L));
        settle();
        assertTrue(leaderboards.top("tdm", Optional.empty(), KILLS.id()).isEmpty(), "not refreshed yet");
        assertTrue(leaderboards.games().isEmpty());

        leaderboards.refresh();
        settle();

        assertEquals(List.of(new Entry(carol, Optional.empty(), 10), new Entry(bob, Optional.of("Bob"), 6)),
                leaderboards.top("tdm", Optional.empty(), KILLS.id()), "the variants added up, cut to the size; carol never joined, so no name");
        assertEquals(List.of(new Entry(alice, Optional.of("Alice"), 2), new Entry(bob, Optional.of("Bob"), 1)),
                leaderboards.top("tdm", Optional.empty(), Stat.WINS));
        assertEquals(List.of(new Entry(carol, Optional.empty(), 9)), leaderboards.top("tdm", Optional.of("big"), KILLS.id()));
        assertEquals(List.of(new Entry(bob, Optional.of("Bob"), 1)), leaderboards.top("tdm", Optional.of("big"), Stat.WINS));
        assertEquals(List.of(3L, 3L), leaderboards.top("tdm", Optional.empty(), Stat.PLAYED).stream().map(Entry::amount).toList(),
                "everyone played all three matches, variants added up");
        assertEquals(List.of(1L, 1L), leaderboards.top("tdm", Optional.of("big"), Stat.PLAYED).stream().map(Entry::amount).toList());
        assertEquals(Set.of(Stat.WINS, Stat.PLAYED, KILLS.id()), leaderboards.stats("tdm"));
        assertEquals(Set.of("tdm"), leaderboards.games());

        play(Optional.empty(), bob, Map.of(alice, 10L));
        settle();
        assertEquals(new Entry(carol, Optional.empty(), 10), leaderboards.top("tdm", Optional.empty(), KILLS.id()).getFirst(), "cached until the next refresh");
        leaderboards.refresh();
        settle();
        assertEquals(new Entry(alice, Optional.of("Alice"), 12), leaderboards.top("tdm", Optional.empty(), KILLS.id()).getFirst());
    }

    @Test
    void weeklyAndMonthlyBoardsCountOnlyTheDaysOfThePeriod() {
        profiles.join(alice, "Alice");
        profiles.join(bob, "Bob");
        play(Instant.parse("2026-10-31T23:00:00Z"), Optional.empty(), alice, Map.of(alice, 100L));
        play(Instant.parse("2026-11-01T00:30:00Z"), Optional.empty(), alice, Map.of(alice, 10L, bob, 1L));
        play(Instant.parse("2026-11-22T23:00:00Z"), Optional.empty(), bob, Map.of(alice, 20L));
        play(Instant.parse("2026-11-23T00:30:00Z"), Optional.of("big"), bob, Map.of(bob, 5L, alice, 4L));
        play(Instant.parse("2026-11-25T11:00:00Z"), Optional.empty(), bob, Map.of(bob, 2L));
        leaderboards.refresh();
        settle();

        assertEquals(List.of(new Entry(alice, Optional.of("Alice"), 134), new Entry(bob, Optional.of("Bob"), 8)),
                leaderboards.top("tdm", Optional.empty(), KILLS.id()));
        assertEquals(leaderboards.top("tdm", Optional.empty(), KILLS.id()), leaderboards.top(Period.ALL_TIME, "tdm", Optional.empty(), KILLS.id()));
        assertEquals(List.of(new Entry(alice, Optional.of("Alice"), 34), new Entry(bob, Optional.of("Bob"), 8)),
                leaderboards.top(Period.MONTH, "tdm", Optional.empty(), KILLS.id()), "from the 1st on, so not the 31st");
        assertEquals(List.of(new Entry(bob, Optional.of("Bob"), 7), new Entry(alice, Optional.of("Alice"), 4)),
                leaderboards.top(Period.WEEK, "tdm", Optional.empty(), KILLS.id()), "from Monday on, so not the 22nd, the variants added up");
        assertEquals(List.of(new Entry(bob, Optional.of("Bob"), 5), new Entry(alice, Optional.of("Alice"), 4)),
                leaderboards.top(Period.WEEK, "tdm", Optional.of("big"), KILLS.id()));
        assertTrue(leaderboards.top(Period.WEEK, "tdm", Optional.of("small"), KILLS.id()).isEmpty());
    }

    @Test
    void aBoardOfAStatThatKeepsTheLowestShowsTheLowestFirstOverVariantsAndDays() {
        var lap = Stat.lowest("fastest-lap", Stat.Unit.MILLIS);
        profiles.join(alice, "Alice");
        profiles.join(bob, "Bob");
        lap(Instant.parse("2026-11-20T12:00:00Z"), Optional.empty(), Map.of(alice, 30_000L, bob, 45_000L), lap);
        lap(Instant.parse("2026-11-24T12:00:00Z"), Optional.of("night"), Map.of(alice, 50_000L, bob, 40_000L), lap);
        lap(Instant.parse("2026-11-25T11:00:00Z"), Optional.empty(), Map.of(alice, 41_000L, bob, 42_000L), lap);
        leaderboards.refresh();
        settle();

        assertEquals(List.of(new Entry(alice, Optional.of("Alice"), 30_000), new Entry(bob, Optional.of("Bob"), 40_000)),
                leaderboards.top("tdm", Optional.empty(), lap.id()), "the lowest of each, over the variants");
        assertEquals(List.of(new Entry(bob, Optional.of("Bob"), 40_000), new Entry(alice, Optional.of("Alice"), 50_000)),
                leaderboards.top("tdm", Optional.of("night"), lap.id()));
        assertEquals(List.of(new Entry(bob, Optional.of("Bob"), 40_000), new Entry(alice, Optional.of("Alice"), 41_000)),
                leaderboards.top(Period.WEEK, "tdm", Optional.empty(), lap.id()), "the lowest of this week's days");
        assertEquals(Optional.of(Stat.Unit.MILLIS), leaderboards.stat("tdm", lap.id()).map(Stat::unit), "the rows say how it shows");
        assertEquals(Optional.empty(), leaderboards.stat("tdm", "deaths"));
    }

    @Test
    void anArenaHasBoardsOfItsOwnOverItsVariants() {
        var lap = Stat.lowest("fastest-lap", Stat.Unit.MILLIS);
        profiles.join(alice, "Alice");
        profiles.join(bob, "Bob");
        lap(START, Optional.empty(), "short", Map.of(alice, 20_000L, bob, 25_000L), lap);
        lap(START, Optional.empty(), "long", Map.of(alice, 90_000L, bob, 60_000L), lap);
        lap(START, Optional.of("night"), "long", Map.of(alice, 70_000L), lap);
        leaderboards.refresh();
        settle();

        assertEquals(List.of(new Entry(alice, Optional.of("Alice"), 20_000), new Entry(bob, Optional.of("Bob"), 25_000)),
                leaderboards.top("tdm", Optional.empty(), lap.id()), "every arena together");
        assertEquals(List.of(new Entry(bob, Optional.of("Bob"), 60_000), new Entry(alice, Optional.of("Alice"), 70_000)),
                leaderboards.arenaTop("tdm", Optional.empty(), "long", lap.id()), "only the long track, over its variants");
        assertEquals(List.of(new Entry(alice, Optional.of("Alice"), 70_000)), leaderboards.arenaTop("tdm", Optional.of("night"), "long", lap.id()));
        assertEquals(List.of(new Entry(alice, Optional.of("Alice"), 2), new Entry(bob, Optional.of("Bob"), 1)),
                leaderboards.arenaTop("tdm", Optional.empty(), "long", Stat.PLAYED), "played counts per arena too");
        assertTrue(leaderboards.arenaTop("tdm", Optional.empty(), "nowhere", lap.id()).isEmpty());
        assertEquals(Set.of("long", "short"), leaderboards.arenas("tdm"));
        assertEquals(Set.of(Stat.WINS, Stat.PLAYED, lap.id()), leaderboards.stats("tdm"));
    }

    @Test
    void aStatTheGameKeepsPerCourseHasBoardsPerVariantOnAnArenaOnlyEvenFromRowsStoredOverTheGame() {
        var lap = Stat.lowest("fastest-lap", Stat.Unit.MILLIS);
        // Stored while the game still kept it over every arena, so it has totals over the game and per day too.
        lap(START, Optional.empty(), "short", Map.of(alice, 20_000L), lap);
        lap(Instant.parse("2026-11-24T20:00:00Z"), Optional.of("night"), "long", Map.of(alice, 90_000L), lap);
        declared.put("tdm", Set.of(lap.perCourse()));
        leaderboards.refresh();
        settle();

        assertTrue(leaderboards.top("tdm", Optional.empty(), lap.id()).isEmpty());
        assertTrue(leaderboards.top("tdm", Optional.of("night"), lap.id()).isEmpty());
        assertTrue(leaderboards.top(Period.WEEK, "tdm", Optional.empty(), lap.id()).isEmpty());
        assertEquals(List.of(new Entry(alice, Optional.empty(), 90_000)), leaderboards.arenaTop("tdm", Optional.of("night"), "long", lap.id()));
        assertTrue(leaderboards.arenaTop("tdm", Optional.empty(), "long", lap.id()).isEmpty(), "the game itself never rode there");
        assertEquals(List.of(new Entry(alice, Optional.empty(), 20_000)), leaderboards.arenaTop("tdm", Optional.empty(), "short", lap.id()));
        assertEquals(Optional.of(Stat.Scope.COURSE), leaderboards.stat("tdm", lap.id()).map(Stat::scope));
        assertEquals(Set.of(Stat.WINS, Stat.PLAYED, lap.id()), leaderboards.stats("tdm"));
    }

    @Test
    void aRaceTimeOnAnArenaIsNeverMixedWithTheTimeOfAShorterVariant() {
        var lap = Stat.lowest("fastest-lap", Stat.Unit.MILLIS).perCourse();
        var time = Stat.lowest("best-time", Stat.Unit.MILLIS).perCourse();
        declared.put("boat-race", Set.of(lap, time));
        // The race itself: 3 laps of about 30 s.
        race(Optional.empty(), Map.of(time, 90_000L, lap, 29_500L));
        // Its time trial on the same arena: 1 lap, so its run is a lap.
        race(Optional.of("time-trial"), Map.of(time, 29_000L, lap, 29_000L));
        profiles.join(alice, "Alice");
        leaderboards.refresh();
        settle();
        var onLake = profiles.of(alice).orElseThrow().arena("boat-race", Optional.empty(), "lake");

        assertEquals(List.of(new Entry(alice, Optional.of("Alice"), 90_000)), leaderboards.arenaTop("boat-race", Optional.empty(), "lake", time.id()),
                "the race's own best time, not the time trial's run of a lap");
        assertEquals(90_000, onLake.stat(time));
        assertEquals(List.of(new Entry(alice, Optional.of("Alice"), 29_000)),
                leaderboards.arenaTop("boat-race", Optional.of("time-trial"), "lake", time.id()));
    }

    private void race(Optional<String> variant, Map<Stat, Long> stats) {
        recorder.record(new MatchRecord("race", "boat-race", variant, "lake", START, START.plusSeconds(120),
                new MatchResult(List.of(new Placement(1, List.of(alice)))), List.of(new MatchRecord.Entry(alice, Optional.empty(), false, stats)))).join();
    }

    private void lap(Instant start, Optional<String> variant, Map<UUID, Long> laps, Stat lap) {
        lap(start, variant, "track", laps, lap);
    }

    private void lap(Instant start, Optional<String> variant, String arena, Map<UUID, Long> laps, Stat lap) {
        recorder.record(new MatchRecord("race", "tdm", variant, arena, start, start.plusSeconds(60),
                new MatchResult(List.of(new Placement(1, List.copyOf(laps.keySet())))),
                laps.entrySet().stream().map(entry -> new MatchRecord.Entry(entry.getKey(), Optional.empty(), false, Map.of(lap, entry.getValue()))).toList()))
                .join();
    }

    @Test
    void weeklyAndMonthlyBoardsHaveWinsAndPlayedFromTheDays() {
        profiles.join(alice, "Alice");
        profiles.join(bob, "Bob");
        play(Instant.parse("2026-11-16T12:00:00Z"), Optional.empty(), alice, Map.of());
        play(Instant.parse("2026-11-16T13:00:00Z"), Optional.empty(), alice, Map.of());
        play(Instant.parse("2026-11-24T12:00:00Z"), Optional.of("big"), bob, Map.of());
        leaderboards.refresh();
        settle();

        assertEquals(List.of(new Entry(alice, Optional.of("Alice"), 2), new Entry(bob, Optional.of("Bob"), 1)),
                leaderboards.top(Period.MONTH, "tdm", Optional.empty(), Stat.WINS));
        assertEquals(List.of(new Entry(bob, Optional.of("Bob"), 1)), leaderboards.top(Period.WEEK, "tdm", Optional.empty(), Stat.WINS),
                "last week's matches count in the month but not the week");
        assertEquals(List.of(1L, 1L), leaderboards.top(Period.WEEK, "tdm", Optional.empty(), Stat.PLAYED).stream().map(Entry::amount).toList());
        assertEquals(List.of(3L, 3L), leaderboards.top(Period.MONTH, "tdm", Optional.empty(), Stat.PLAYED).stream().map(Entry::amount).toList());
        assertEquals(List.of(1L, 1L), leaderboards.top(Period.WEEK, "tdm", Optional.of("big"), Stat.PLAYED).stream().map(Entry::amount).toList());
        assertEquals(Set.of(Stat.WINS, Stat.PLAYED), leaderboards.stats("tdm"));
    }
}
