package io.github.tst_038.minigami.paper.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.tst_038.minigami.core.result.MatchRecord;
import io.github.tst_038.minigami.core.result.MatchRecord.Entry;
import io.github.tst_038.minigami.core.result.MatchResult;
import io.github.tst_038.minigami.core.result.Placement;
import io.github.tst_038.minigami.core.stat.Stat;
import io.github.tst_038.minigami.core.storage.Migrations;
import io.github.tst_038.minigami.core.storage.SqliteStorage;
import io.github.tst_038.minigami.core.storage.Storage;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StatsRecorderTest {

    private static final Stat KILLS = new Stat("kills");
    private static final Instant START = Instant.parse("2026-10-28T20:00:00Z");

    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();
    @TempDir
    private Path folder;
    private Storage storage;
    private StatsRecorder recorder;

    @BeforeEach
    void open() {
        // The migrations the plugin ships.
        storage = new SqliteStorage(folder.resolve("stats.db"), new Migrations(getClass().getClassLoader(), "storage/sqlite"), "Test storage",
                Logger.getLogger(getClass().getName()));
        recorder = new StatsRecorder(storage, new PlayerProfiles(storage, Runnable::run, Clock.systemUTC(), Logger.getLogger(getClass().getName())),
                Clock.fixed(START, ZoneOffset.UTC), Logger.getLogger(getClass().getName()));
    }

    @AfterEach
    void close() {
        storage.close();
    }

    /** Alice wins tdm with 3 kills, Bob comes second with 1 kill and left; 90 seconds of play. */
    private MatchRecord match(Optional<String> variant) {
        return new MatchRecord("team-deathmatch", "tdm", variant, "arena-1", START, START.plusSeconds(90),
                new MatchResult(List.of(new Placement(1, List.of(alice)), new Placement(2, List.of(bob)))),
                List.of(new Entry(alice, Optional.of("red"), false, Map.of(KILLS, 3L)),
                        new Entry(bob, Optional.of("blue"), true, Map.of(KILLS, 1L))));
    }

    private List<String> rows(String sql) {
        return storage.submit(connection -> {
            var rows = new ArrayList<String>();
            try (var statement = connection.createStatement(); var result = statement.executeQuery(sql)) {
                var columns = result.getMetaData().getColumnCount();
                while (result.next()) {
                    var row = new ArrayList<String>();
                    for (int i = 1; i <= columns; i++) {
                        row.add(String.valueOf(result.getObject(i)));
                    }
                    rows.add(String.join(" ", row));
                }
            } catch (SQLException e) {
                throw new IllegalStateException(e);
            }
            return rows;
        }).join();
    }

    private List<String> withNames(List<String> rows) {
        return rows.stream().map(row -> row.replace(alice.toString(), "alice").replace(bob.toString(), "bob")).toList();
    }

    @Test
    void keepsTheMatchWithItsPlayersAndStats() {
        recorder.record(match(Optional.of("big"))).join();

        assertEquals(List.of("1 team-deathmatch tdm big arena-1 " + START.toEpochMilli() + " " + START.plusSeconds(90).toEpochMilli()),
                rows("SELECT id, gametype, game, variant, arena, started_at, ended_at FROM matches"));
        assertEquals(List.of("1 alice red 1 0", "1 bob blue 2 1"),
                withNames(rows("SELECT match_id, player, team, place, left_match FROM match_players ORDER BY place")));
        assertEquals(List.of("alice kills 3", "bob kills 1"),
                withNames(rows("SELECT player, stat, amount FROM match_stats ORDER BY amount DESC")));
    }

    @Test
    void totalsAddUpPerGameAndVariant() {
        recorder.record(match(Optional.empty())).join();
        recorder.record(match(Optional.empty())).join();
        recorder.record(match(Optional.of("big"))).join();

        assertEquals(List.of(
                        "alice tdm  2 2 2 2 0 180", "alice tdm big 1 1 1 1 0 90",
                        "bob tdm  2 0 2 4 2 180", "bob tdm big 1 0 1 2 1 90"),
                withNames(rows("SELECT player, game, variant, played, wins, placed, place_sum, left_matches, seconds_played"
                        + " FROM player_totals")).stream().sorted().toList());
        assertEquals(List.of("alice 9", "bob 3"), withNames(rows(
                "SELECT player, SUM(amount) FROM player_stat_totals WHERE game = 'tdm' AND stat = 'kills'"
                        + " GROUP BY player ORDER BY 2 DESC")));
    }

    @Test
    void statsPlayedAndWinsAddUpPerDayInTheClocksZone() {
        recorder.record(match(Optional.empty())).join();
        recorder.record(match(Optional.of("big"))).join();

        var day = LocalDate.of(2026, 10, 28).toEpochDay();
        assertEquals(List.of(
                        "alice tdm  kills " + day + " 3", "alice tdm  played " + day + " 1", "alice tdm  wins " + day + " 1",
                        "alice tdm big kills " + day + " 3", "alice tdm big played " + day + " 1", "alice tdm big wins " + day + " 1",
                        "bob tdm  kills " + day + " 1", "bob tdm  played " + day + " 1",
                        "bob tdm big kills " + day + " 1", "bob tdm big played " + day + " 1"),
                withNames(rows("SELECT player, game, variant, stat, day, amount FROM player_daily_stats")).stream().sorted().toList());
    }

    @Test
    void aMatchEndingAfterMidnightLocallyCountsOnTheNextDay() {
        recorder = new StatsRecorder(storage, new PlayerProfiles(storage, Runnable::run, Clock.systemUTC(), Logger.getLogger(getClass().getName())),
                Clock.fixed(START, ZoneId.of("Pacific/Auckland")), Logger.getLogger(getClass().getName()));

        recorder.record(match(Optional.empty())).join();

        assertEquals(List.of(String.valueOf(LocalDate.of(2026, 10, 29).toEpochDay())), rows("SELECT DISTINCT day FROM player_daily_stats"));
    }

    @Test
    void matchesAlreadyPlayedAreCountedPerDayWhenTheTableIsAdded() {
        storage.close();
        var end = Instant.parse("2026-10-28T12:00:00Z").toEpochMilli();
        oldDatabase(folder.resolve("old.db"), 5, """
                INSERT INTO matches (id, gametype, game, variant, arena, started_at, ended_at) VALUES (1, 'tdm', 'tdm', 'big', 'a', 1, %1$d);
                INSERT INTO matches (id, gametype, game, variant, arena, started_at, ended_at) VALUES (2, 'tdm', 'tdm', 'big', 'a', 1, %1$d);
                INSERT INTO match_players (match_id, player, team, place, left_match) VALUES (1, 'alice', NULL, 1, 0);
                INSERT INTO match_players (match_id, player, team, place, left_match) VALUES (1, 'bob', NULL, 2, 0);
                INSERT INTO match_players (match_id, player, team, place, left_match) VALUES (2, 'alice', NULL, 2, 0);
                INSERT INTO match_stats (match_id, player, stat, amount) VALUES (1, 'alice', 'kills', 3);
                INSERT INTO match_stats (match_id, player, stat, amount) VALUES (2, 'alice', 'kills', 2)""".formatted(end));
        storage = new SqliteStorage(folder.resolve("old.db"), new Migrations(getClass().getClassLoader(), "storage/sqlite"), "Test storage",
                Logger.getLogger(getClass().getName()));

        // SQLite's localtime is the operating system's zone, which is the JVM default unless -Duser.timezone overrides it.
        var day = LocalDate.ofInstant(Instant.ofEpochMilli(end), ZoneId.systemDefault()).toEpochDay();
        assertEquals(List.of(
                        "alice tdm big kills " + day + " 5", "alice tdm big played " + day + " 2", "alice tdm big wins " + day + " 1",
                        "bob tdm big played " + day + " 1"),
                rows("SELECT player, game, variant, stat, day, amount FROM player_daily_stats").stream().sorted().toList());
    }

    @Test
    void aStatThatKeepsTheBestKeepsTheBestOverMatchesAndDays() {
        var lap = Stat.lowest("fastest-lap", Stat.Unit.MILLIS);
        var speed = Stat.highest("top-speed", Stat.Unit.HUNDREDTHS);
        for (var amounts : List.of(Map.of(lap, 41_000L, speed, 950L), Map.of(lap, 39_500L, speed, 900L), Map.of(lap, 40_000L, speed, 1200L))) {
            recorder.record(new MatchRecord("race", "boat-race", Optional.empty(), "track", START, START.plusSeconds(90),
                    new MatchResult(List.of(new Placement(1, List.of(alice)))), List.of(new Entry(alice, Optional.empty(), false, amounts)))).join();
        }

        assertEquals(List.of("alice fastest-lap 39500 lowest millis", "alice top-speed 1200 highest hundredths"),
                withNames(rows("SELECT player, stat, amount, aggregate, unit FROM player_stat_totals ORDER BY stat")));
        assertEquals(List.of("alice fastest-lap 39500 lowest millis", "alice top-speed 1200 highest hundredths"),
                withNames(rows("SELECT player, stat, amount, aggregate, unit FROM player_daily_stats WHERE stat LIKE '%-%' ORDER BY stat")));
    }

    @Test
    void statsPlayedAndWinsAreKeptPerArenaTheWayEachStatCombines() {
        var lap = Stat.lowest("fastest-lap", Stat.Unit.MILLIS);
        for (var arena : List.of("short", "long", "long")) {
            recorder.record(new MatchRecord("race", "boat-race", Optional.empty(), arena, START, START.plusSeconds(90),
                    new MatchResult(List.of(new Placement(1, List.of(alice)))),
                    List.of(new Entry(alice, Optional.empty(), false, Map.of(lap, arena.equals("short") ? 20_000L : 60_000L, KILLS, 1L))))).join();
        }

        assertEquals(List.of("alice long fastest-lap 60000 lowest", "alice long kills 2 sum", "alice long played 2 sum", "alice long wins 2 sum",
                        "alice short fastest-lap 20000 lowest", "alice short kills 1 sum", "alice short played 1 sum", "alice short wins 1 sum"),
                withNames(rows("SELECT player, arena, stat, amount, aggregate FROM player_arena_stats ORDER BY arena, stat")));
    }

    @Test
    void aStatKeptPerArenaGetsNoTotalsOverTheGameOrPerDay() {
        var lap = Stat.lowest("fastest-lap", Stat.Unit.MILLIS).perCourse();
        for (var arena : List.of("short", "long")) {
            recorder.record(new MatchRecord("race", "boat-race", Optional.empty(), arena, START, START.plusSeconds(90),
                    new MatchResult(List.of(new Placement(1, List.of(alice)))),
                    List.of(new Entry(alice, Optional.empty(), false, Map.of(lap, arena.equals("short") ? 20_000L : 60_000L, KILLS, 1L))))).join();
        }

        assertEquals(List.of("alice kills 2"), withNames(rows("SELECT player, stat, amount FROM player_stat_totals")));
        assertEquals(List.of("kills", "played", "wins"), rows("SELECT DISTINCT stat FROM player_daily_stats ORDER BY stat"));
        assertEquals(List.of("long 60000", "short 20000"), rows("SELECT arena, amount FROM player_arena_stats WHERE stat = 'fastest-lap' ORDER BY arena"));
        assertEquals(List.of("fastest-lap 20000", "fastest-lap 60000", "kills 1", "kills 1"),
                rows("SELECT stat, amount FROM match_stats ORDER BY stat, amount"));
    }

    @Test
    void matchesAlreadyPlayedAreCountedPerArenaWhenTheTableIsAdded() {
        storage.close();
        oldDatabase(folder.resolve("old.db"), 8, """
                INSERT INTO matches (id, gametype, game, variant, arena, started_at, ended_at) VALUES (1, 'race', 'boat-race', '', 'track', 1, 2);
                INSERT INTO matches (id, gametype, game, variant, arena, started_at, ended_at) VALUES (2, 'race', 'boat-race', '', 'track', 1, 2);
                INSERT INTO match_players (match_id, player, team, place, left_match) VALUES (1, 'alice', NULL, 1, 0);
                INSERT INTO match_players (match_id, player, team, place, left_match) VALUES (2, 'alice', NULL, 2, 0);
                INSERT INTO match_stats (match_id, player, stat, amount) VALUES (1, 'alice', 'fastest-lap', 41000);
                INSERT INTO match_stats (match_id, player, stat, amount) VALUES (2, 'alice', 'fastest-lap', 39000);
                INSERT INTO match_stats (match_id, player, stat, amount) VALUES (1, 'alice', 'laps', 3);
                INSERT INTO match_stats (match_id, player, stat, amount) VALUES (2, 'alice', 'laps', 3);
                INSERT INTO player_stat_totals VALUES ('alice', 'boat-race', '', 'fastest-lap', 39000, 'lowest', 'millis')""");
        storage = new SqliteStorage(folder.resolve("old.db"), new Migrations(getClass().getClassLoader(), "storage/sqlite"), "Test storage",
                Logger.getLogger(getClass().getName()));

        assertEquals(List.of("alice track fastest-lap 39000 lowest millis", "alice track laps 6 sum count", "alice track played 2 sum count",
                        "alice track wins 1 sum count"),
                rows("SELECT player, arena, stat, amount, aggregate, unit FROM player_arena_stats ORDER BY stat"),
                "the lowest lap, as the totals say it combines; laps, without a totals row, added up");
    }

    @Test
    void aParticipantWithoutAPlaceIsPlayedButNotPlaced() {
        var record = new MatchRecord("build-battle", "build-battle", Optional.empty(), "build", START, START.plusSeconds(30),
                new MatchResult(List.of(new Placement(1, List.of(alice)))),
                List.of(new Entry(alice, Optional.empty(), false, Map.of()), new Entry(bob, Optional.empty(), true, Map.of())));

        recorder.record(record).join();

        assertEquals(List.of("alice 1 1 1 1", "bob 1 0 0 0"),
                withNames(rows("SELECT player, played, wins, placed, place_sum FROM player_totals")).stream().sorted().toList());
        assertEquals(List.of("alice null 1", "bob null null"),
                withNames(rows("SELECT player, team, place FROM match_players")).stream().sorted().toList());
    }

    @Test
    void totalsKeptPerModeMoveToTheGameItself() {
        storage.close();
        oldDatabase(folder.resolve("old.db"), 2, """
                INSERT INTO matches (game, mode, arena, started_at, ended_at) VALUES ('last-standing', 'spleef', 'snow', 1, 2);
                INSERT INTO player_totals VALUES ('alice', 'last-standing', 'spleef', 2, 1, 2, 3, 0, 60);
                INSERT INTO player_totals VALUES ('alice', 'other-type', 'spleef', 1, 1, 1, 1, 0, 30);
                INSERT INTO player_stat_totals VALUES ('alice', 'last-standing', 'spleef', 'kills', 4);
                INSERT INTO player_stat_totals VALUES ('alice', 'other-type', 'spleef', 'kills', 1)""");
        storage = new SqliteStorage(folder.resolve("old.db"), new Migrations(getClass().getClassLoader(), "storage/sqlite"), "Test storage",
                Logger.getLogger(getClass().getName()));

        assertEquals(List.of("last-standing spleef  snow"), rows("SELECT gametype, game, variant, arena FROM matches"));
        assertEquals(List.of("alice spleef  3 2 3 4 0 90"), rows("SELECT * FROM player_totals"), "the same game under two types adds up");
        assertEquals(List.of("alice spleef  kills 5 sum count"), rows("SELECT * FROM player_stat_totals"));
    }

    /** Opens a database at an old schema version and runs the statements in it. */
    private static void oldDatabase(Path file, int version, String sql) {
        var older = new ClassLoader(StatsRecorderTest.class.getClassLoader()) {
            @Override
            public java.io.InputStream getResourceAsStream(String name) {
                return name.matches(".*/\\d+\\.sql") && Integer.parseInt(name.replaceAll(".*/(\\d+)\\.sql", "$1")) > version
                        ? null : super.getResourceAsStream(name);
            }
        };
        var old = new SqliteStorage(file, new Migrations(older, "storage/sqlite"), "Test storage", Logger.getLogger(StatsRecorderTest.class.getName()));
        old.submit(connection -> {
            try (var statement = connection.createStatement()) {
                for (var line : sql.split(";\n")) {
                    statement.execute(line);
                }
            }
            return null;
        }).join();
        old.close();
    }
}
