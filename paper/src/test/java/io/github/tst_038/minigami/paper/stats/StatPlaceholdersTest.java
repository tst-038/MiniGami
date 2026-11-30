package io.github.tst_038.minigami.paper.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.github.tst_038.minigami.core.result.MatchRecord;
import io.github.tst_038.minigami.core.result.MatchResult;
import io.github.tst_038.minigami.core.result.Placement;
import io.github.tst_038.minigami.core.stat.Stat;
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

class StatPlaceholdersTest {

    private static final Logger LOGGER = Logger.getLogger(StatPlaceholdersTest.class.getName());
    private static final Instant START = Instant.parse("2026-10-28T20:00:00Z");

    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();
    private final List<Runnable> serverThread = new ArrayList<>();
    /** The stats each loaded game keeps, by its id. */
    private final Map<String, Set<Stat>> declared = new HashMap<>();
    @TempDir
    private Path folder;
    private Storage storage;
    private PlayerProfiles profiles;
    private Leaderboards leaderboards;
    private StatPlaceholders placeholders;

    @BeforeEach
    void open() {
        storage = new SqliteStorage(folder.resolve("stats.db"), new Migrations(getClass().getClassLoader(), "storage/sqlite"), "Test storage", LOGGER);
        var today = Clock.fixed(START.plusSeconds(3600), ZoneOffset.UTC);
        profiles = new PlayerProfiles(storage, serverThread::add, today, LOGGER);
        leaderboards = new Leaderboards(storage, serverThread::add, LOGGER, today, id -> Optional.empty(), () -> 10, (game, stat) -> declared.getOrDefault(game, Set.of()).stream().filter(kept -> kept.id().equals(stat)).findFirst());
        placeholders = new StatPlaceholders(leaderboards, profiles);
        profiles.join(alice, "Alice");
        profiles.join(bob, "Bob");
        var recorder = new StatsRecorder(storage, profiles, Clock.systemUTC(), LOGGER);
        play(recorder, Optional.empty(), Map.of(alice, 3L, bob, 1L));
        play(recorder, Optional.of("duos"), Map.of(alice, 2L, bob, 3L));
        leaderboards.refresh();
        profiles.load(alice);
        storage.submit(connection -> null).join();
        List.copyOf(serverThread).forEach(Runnable::run);
    }

    @AfterEach
    void close() {
        storage.close();
    }

    /** Alice wins; each player's kills. */
    private void play(StatsRecorder recorder, Optional<String> variant, Map<UUID, Long> kills) {
        recorder.record(new MatchRecord("last-standing", "spleef", variant, "arena-1", START, START.plusSeconds(60),
                new MatchResult(List.of(new Placement(1, List.of(alice)), new Placement(2, List.of(bob)))),
                List.of(alice, bob).stream().map(id -> new MatchRecord.Entry(id, Optional.empty(), false,
                        Map.of(new Stat("kills"), kills.get(id)))).toList())).join();
    }

    @Test
    void placesOnABoardOfTheGameOrAVariant() {
        assertEquals("Alice", placeholders.resolve(Optional.empty(), "top_spleef_kills_1_name"));
        assertEquals("5", placeholders.resolve(Optional.empty(), "top_spleef_kills_1_value"));
        assertEquals("Bob", placeholders.resolve(Optional.empty(), "top_spleef_duos_kills_1_name"));
        assertEquals("2", placeholders.resolve(Optional.empty(), "top_spleef_wins_1_value"));
        assertEquals("", placeholders.resolve(Optional.empty(), "top_spleef_kills_3_name"));
        assertEquals("", placeholders.resolve(Optional.empty(), "top_tnt-run_kills_1_name"));
    }

    @Test
    void placesOnABoardOfThisWeekOrMonth() {
        // The test's clock is the 28th at 21:00: the two matches count this week and this month.
        assertEquals("Alice", placeholders.resolve(Optional.empty(), "weekly_top_spleef_kills_1_name"));
        assertEquals("5", placeholders.resolve(Optional.empty(), "weekly_top_spleef_kills_1_value"));
        assertEquals("Bob", placeholders.resolve(Optional.empty(), "monthly_top_spleef_duos_kills_1_name"));
        assertEquals("2", placeholders.resolve(Optional.empty(), "monthly_top_spleef_wins_1_value"));
        assertEquals("", placeholders.resolve(Optional.empty(), "weekly_top_spleef_kills_3_name"));
        assertEquals("", placeholders.resolve(Optional.empty(), "weekly_top_tnt-run_kills_1_name"));
    }

    @Test
    void theViewersOwnStats() {
        assertEquals("5", placeholders.resolve(Optional.of(alice), "stat_spleef_kills"));
        assertEquals("2", placeholders.resolve(Optional.of(alice), "stat_spleef_duos_kills"));
        assertEquals("2", placeholders.resolve(Optional.of(alice), "stat_spleef_played"));
        assertEquals("1", placeholders.resolve(Optional.of(alice), "stat_spleef_duos_wins"));
        assertEquals("", placeholders.resolve(Optional.of(UUID.randomUUID()), "stat_spleef_kills"), "not online or still loading");
        assertEquals("", placeholders.resolve(Optional.empty(), "stat_spleef_kills"));
    }

    @Test
    void theViewersOwnStatsOfThisWeekOrMonth() {
        assertEquals("5", placeholders.resolve(Optional.of(alice), "weekly_stat_spleef_kills"));
        assertEquals("2", placeholders.resolve(Optional.of(alice), "monthly_stat_spleef_duos_kills"));
        assertEquals("2", placeholders.resolve(Optional.of(alice), "weekly_stat_spleef_played"));
        assertEquals("1", placeholders.resolve(Optional.of(alice), "monthly_stat_spleef_duos_wins"));
        assertEquals("", placeholders.resolve(Optional.of(UUID.randomUUID()), "weekly_stat_spleef_kills"), "not online or still loading");
        assertEquals("", placeholders.resolve(Optional.empty(), "monthly_stat_spleef_kills"));
    }

    @Test
    void theArenaOnlyCountsWhatWasPlayedOnIt() {
        assertEquals("Alice", placeholders.resolve(Optional.empty(), "arena_arena-1_top_spleef_kills_1_name"));
        assertEquals("5", placeholders.resolve(Optional.empty(), "arena_arena-1_top_spleef_kills_1_value"));
        assertEquals("Bob", placeholders.resolve(Optional.empty(), "arena_arena-1_top_spleef_duos_kills_1_name"));
        assertEquals("", placeholders.resolve(Optional.empty(), "arena_arena-2_top_spleef_kills_1_name"), "nobody played there");
        assertEquals("5", placeholders.resolve(Optional.of(alice), "arena_arena-1_stat_spleef_kills"));
        assertEquals("1", placeholders.resolve(Optional.of(alice), "arena_arena-1_stat_spleef_duos_wins"));
        assertEquals("0", placeholders.resolve(Optional.of(alice), "arena_arena-2_stat_spleef_kills"));
    }

    @Test
    void aStatTheGameKeepsPerCourseHasOnlyTheArenaFormsOfTheGameItselfOrAVariant() {
        declared.put("spleef", Set.of(new Stat("kills").perCourse()));
        leaderboards.refresh();
        storage.submit(connection -> null).join();
        List.copyOf(serverThread).forEach(Runnable::run);

        for (var mixed : List.of("stat_spleef_kills", "stat_spleef_duos_kills", "weekly_stat_spleef_kills", "top_spleef_kills_1_name",
                "monthly_top_spleef_kills_1_value")) {
            assertNull(placeholders.resolve(Optional.of(alice), mixed), mixed);
        }
        assertEquals("3", placeholders.resolve(Optional.of(alice), "arena_arena-1_stat_spleef_kills"), "the game itself, not its variants added up");
        assertEquals("Alice", placeholders.resolve(Optional.empty(), "arena_arena-1_top_spleef_kills_1_name"));
        assertEquals("3", placeholders.resolve(Optional.empty(), "arena_arena-1_top_spleef_kills_1_value"));
        assertEquals("2", placeholders.resolve(Optional.of(alice), "arena_arena-1_stat_spleef_duos_kills"));
        assertEquals("Bob", placeholders.resolve(Optional.empty(), "arena_arena-1_top_spleef_duos_kills_1_name"));
        assertEquals("2", placeholders.resolve(Optional.of(alice), "stat_spleef_played"), "played stays over the game");
    }

    @Test
    void whatIsNotOursStaysAsTyped() {
        assertNull(placeholders.resolve(Optional.empty(), "top_spleef_kills_first_name"));
        assertNull(placeholders.resolve(Optional.empty(), "top_spleef_kills_0_name"));
        assertNull(placeholders.resolve(Optional.empty(), "top_spleef_kills_1_uuid"));
        assertNull(placeholders.resolve(Optional.empty(), "kills"));
        assertNull(placeholders.resolve(Optional.empty(), "stat_spleef"));
        assertNull(placeholders.resolve(Optional.empty(), "weekly_top_spleef_kills_first_name"));
        assertNull(placeholders.resolve(Optional.empty(), "yearly_top_spleef_kills_1_name"));
        assertNull(placeholders.resolve(Optional.of(alice), "weekly_stat_spleef"));
        assertNull(placeholders.resolve(Optional.of(alice), "yearly_stat_spleef_kills"));
        assertNull(placeholders.resolve(Optional.empty(), "weekly_weekly_top_spleef_kills_1_name"));
        assertNull(placeholders.resolve(Optional.empty(), "arena_arena-1"));
        assertNull(placeholders.resolve(Optional.empty(), "arena_arena-1_weekly_top_spleef_kills_1_name"));
    }
}
