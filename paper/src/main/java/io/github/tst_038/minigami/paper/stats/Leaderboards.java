package io.github.tst_038.minigami.paper.stats;

import io.github.tst_038.minigami.api.match.MatchEndEvent;
import io.github.tst_038.minigami.core.stat.Period;
import io.github.tst_038.minigami.core.stat.Stat;
import io.github.tst_038.minigami.core.storage.Storage;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * The best players per game and stat, wins included, over the whole game and per variant, for all time and for this week and this month,
 * and per arena for all time. A stat a loaded game keeps per course only, such as a fastest lap, has boards per variant on an arena only,
 * where the boards without a variant are the game's own, not its variants added up.
 * Read from storage in the background whenever {@link #refresh()} is called, every few minutes, and kept in memory in between, so showing a
 * board never waits on the database. Refreshed again after each match, and when the date changes, which moves the weekly and monthly
 * boards on. Refresh from the server thread; read from any.
 */
public final class Leaderboards implements Listener {

    /** @param name the name they last joined with; empty if nobody knows it, e.g. they haven't joined since names were kept */
    public record Entry(UUID id, Optional<String> name, long amount) {
    }

    /**
     * @param variant empty for the whole game
     * @param arena empty for every arena together
     */
    private record Board(Period period, String game, Optional<String> variant, Optional<String> arena, String stat) {
    }

    /** A board's players, best first, with the stat as its rows describe it. */
    private record Ranking(Stat stat, List<Entry> entries) {
    }

    private final Storage storage;
    private final Executor serverThread;
    private final Logger logger;
    private final Clock clock;
    private final Function<UUID, Optional<String>> cachedName;
    private final IntSupplier size;
    private final BiFunction<String, String, Optional<Stat>> declaredStats;
    /** The variant of the rows of the game itself, as stored. */
    private static final String OWN = "";

    private volatile Map<Board, Ranking> boards = Map.of();

    /**
     * @param clock tells today, in the server's time zone, which is where a week or a month starts
     * @param cachedName the name the server knows for a player whose name isn't stored; must not block
     * @param size how many players a board shows; read on each refresh, so a reload applies to the next one
     * @param declaredStats the stat of a game and stat id as the loaded game keeps it, a member of a stat family too; empty for a game
     *     that isn't loaded or doesn't keep it. Asked on the server thread as a refresh lands, so a board's stat is as its game declares it now
     */
    public Leaderboards(Storage storage, Executor serverThread, Logger logger, Clock clock, Function<UUID, Optional<String>> cachedName, IntSupplier size,
            BiFunction<String, String, Optional<Stat>> declaredStats) {
        this.storage = storage;
        this.serverThread = serverThread;
        this.logger = logger;
        this.clock = clock;
        this.cachedName = cachedName;
        this.size = size;
        this.declaredStats = declaredStats;
    }

    /**
     * Best first; empty until the first refresh is done, or when nobody has any of it.
     *
     * @param variant empty for the whole game, its variants added up
     */
    public List<Entry> top(String game, Optional<String> variant, String stat) {
        return top(Period.ALL_TIME, game, variant, stat);
    }

    /**
     * Best first, over the days of the period up to today, as of the last refresh; otherwise as {@link #top(String, Optional, String)}.
     */
    public List<Entry> top(Period period, String game, Optional<String> variant, String stat) {
        return entries(new Board(period, game, variant, Optional.empty(), stat));
    }

    /**
     * Best first, of all time on the arena only; otherwise as {@link #top(String, Optional, String)}, but for a stat kept per course an
     * empty variant is the game itself.
     */
    public List<Entry> arenaTop(String game, Optional<String> variant, String arena, String stat) {
        return entries(new Board(Period.ALL_TIME, game, variant, Optional.of(arena), stat));
    }

    private List<Entry> entries(Board board) {
        var ranking = boards.get(board);
        return ranking == null ? List.of() : ranking.entries();
    }

    /**
     * The stat of the game's boards by its id, as its loaded game declares it, otherwise as stored: how its amounts make one and show. Empty if the game has no board of it, as
     * of the last refresh.
     */
    public Optional<Stat> stat(String game, String stat) {
        return boards.entrySet().stream().filter(board -> board.getKey().game().equals(game) && board.getKey().stat().equals(stat))
                .map(board -> board.getValue().stat()).findFirst();
    }

    /** The games that have a board, as of the last refresh: also those no loaded game has, such as the ones other plugins keep stats for. */
    public Set<String> games() {
        var games = new TreeSet<String>();
        boards.keySet().stream().filter(board -> board.period() == Period.ALL_TIME).forEach(board -> games.add(board.game()));
        return games;
    }

    /** The arenas the game has a board on, as of the last refresh: also arenas since removed, as their records stay. */
    public Set<String> arenas(String game) {
        var arenas = new TreeSet<String>();
        boards.keySet().stream().filter(board -> board.game().equals(game)).forEach(board -> board.arena().ifPresent(arenas::add));
        return arenas;
    }

    /** The stats the game has a board for, wins and played included once anyone has them. */
    public Set<String> stats(String game) {
        var stats = new TreeSet<String>();
        boards.keySet().stream().filter(board -> board.period() == Period.ALL_TIME && board.game().equals(game)).forEach(board -> stats.add(board.stat()));
        return stats;
    }

    /** Runs after the match is stored; storage works in order, so the refresh sees it. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onMatchEnd(MatchEndEvent event) {
        refresh();
    }

    public void refresh() {
        storage.submit(this::read).whenCompleteAsync((read, failure) -> {
            if (failure != null) {
                logger.log(Level.SEVERE, "Could not load the leaderboards", failure);
            } else {
                var kept = new HashMap<Board, Ranking>();
                read.forEach((board, ranking) -> {
                    var stat = declared(board.game(), ranking.stat());
                    var named = new Ranking(stat, ranking.entries().stream()
                            .map(entry -> entry.name().isPresent() ? entry : new Entry(entry.id(), cachedName.apply(entry.id()), entry.amount()))
                            .toList());
                    courseBoard(board, stat).ifPresent(on -> kept.put(on, named));
                });
                boards = kept;
            }
        }, serverThread);
    }

    /** The stat as its loaded game declares it, which says whether it is kept per course; as stored for a game that isn't loaded. */
    private Stat declared(String game, Stat stored) {
        return declaredStats.apply(game, stored.id()).orElse(stored);
    }

    /**
     * The board as it is shown, for the stat as declared; empty for one that isn't. The rows of the game itself on an arena
     * ({@link #OWN}) make the board without a variant of a stat kept per course, and none of any other stat, which adds the variants up
     * there instead. A stat kept per course has no board over the variants of an arena, nor over the game: rows stored before it was kept
     * per course add it up over the game, which mixes courses.
     */
    private static Optional<Board> courseBoard(Board board, Stat stat) {
        var own = board.variant().filter(OWN::equals).isPresent();
        if (stat.scope() != Stat.Scope.COURSE) {
            return own ? Optional.empty() : Optional.of(board);
        }
        if (board.arena().isEmpty() || board.variant().isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(own ? new Board(board.period(), board.game(), Optional.empty(), board.arena(), board.stat()) : board);
    }

    // Ties keep a stable order by player, so a board doesn't shuffle between refreshes. A whole game's rows have no variant;
    // the game itself ('') only has rows of its own per arena, for the stats kept per course. Rows of every arena together have no arena. Amounts of 0 are left out:
    // nothing to rank for one that is added up, and none yet for one that keeps the lowest or highest.
    // shortcut: every board is read on each refresh; read only boards someone looked at once there are many games and players.
    private Map<Board, Ranking> read(Connection connection) throws SQLException {
        var read = new HashMap<Board, Ranking>();
        rank(connection, Period.ALL_TIME, """
                SELECT player, game, NULL AS variant, NULL AS arena, ? AS stat, 'sum' AS aggregate, 'count' AS unit, SUM(wins) AS amount
                    FROM player_totals GROUP BY player, game HAVING SUM(wins) > 0
                UNION ALL
                SELECT player, game, variant, NULL, ?, 'sum', 'count', wins FROM player_totals WHERE wins > 0 AND variant <> ''
                UNION ALL
                SELECT player, game, NULL, NULL, ?, 'sum', 'count', SUM(played) FROM player_totals
                    GROUP BY player, game HAVING SUM(played) > 0
                UNION ALL
                SELECT player, game, variant, NULL, ?, 'sum', 'count', played FROM player_totals WHERE played > 0 AND variant <> ''
                UNION ALL
                SELECT player, game, NULL, NULL, stat, aggregate, unit, %1$s FROM player_stat_totals
                    GROUP BY player, game, stat, aggregate, unit HAVING %1$s > 0
                UNION ALL
                SELECT player, game, variant, NULL, stat, aggregate, unit, amount FROM player_stat_totals WHERE amount > 0 AND variant <> ''
                UNION ALL
                SELECT player, game, NULL, arena, stat, aggregate, unit, %1$s FROM player_arena_stats
                    GROUP BY player, game, arena, stat, aggregate, unit HAVING %1$s > 0
                UNION ALL
                SELECT player, game, variant, arena, stat, aggregate, unit, amount FROM player_arena_stats WHERE amount > 0"""
                .formatted(StatRows.COMBINED_AMOUNT), List.of(Stat.WINS, Stat.WINS, Stat.PLAYED, Stat.PLAYED), read);
        var today = LocalDate.now(clock);
        for (var period : List.of(Period.WEEK, Period.MONTH)) {
            var first = period.firstDay(today).orElseThrow().toEpochDay();
            // The days hold played and wins as stats too.
            rank(connection, period, """
                    SELECT player, game, NULL AS variant, NULL AS arena, stat, aggregate, unit, %1$s AS amount FROM player_daily_stats
                        WHERE day >= ? GROUP BY player, game, stat, aggregate, unit HAVING %1$s > 0
                    UNION ALL
                    SELECT player, game, variant, NULL, stat, aggregate, unit, %1$s FROM player_daily_stats WHERE day >= ? AND variant <> ''
                        GROUP BY player, game, variant, stat, aggregate, unit HAVING %1$s > 0""".formatted(StatRows.COMBINED_AMOUNT),
                    List.of(first, first), read);
        }
        return read;
    }

    /**
     * Adds the best players of each board that the amounts, rows of player, game, variant, arena, stat, aggregate, unit and amount,
     * make up.
     */
    private void rank(Connection connection, Period period, String amounts, List<Object> parameters, Map<Board, Ranking> into) throws SQLException {
        try (var select = connection.prepareStatement("""
                SELECT ranked.game, ranked.variant, ranked.arena, ranked.stat, ranked.aggregate, ranked.unit, ranked.player, player_names.name,
                    ranked.amount
                FROM (
                    SELECT game, variant, arena, stat, aggregate, unit, player, amount,
                        ROW_NUMBER() OVER (PARTITION BY game, variant, arena, stat ORDER BY %s, player) AS position
                    FROM (
                """.formatted(StatRows.BEST_FIRST) + amounts + """

                    ) AS amounts
                ) AS ranked
                LEFT JOIN player_names ON player_names.player = ranked.player
                WHERE ranked.position <= ?
                ORDER BY ranked.game, ranked.variant, ranked.arena, ranked.stat, ranked.position""")) {
            for (var i = 0; i < parameters.size(); i++) {
                select.setObject(i + 1, parameters.get(i));
            }
            select.setInt(parameters.size() + 1, size.getAsInt());
            try (var rows = select.executeQuery()) {
                while (rows.next()) {
                    var stat = StatRows.stat(rows.getString(4), rows.getString(5), rows.getString(6));
                    var board = new Board(period, rows.getString(1), Optional.ofNullable(rows.getString(2)), Optional.ofNullable(rows.getString(3)),
                            stat.id());
                    into.computeIfAbsent(board, ignored -> new Ranking(stat, new ArrayList<>()))
                            .entries().add(new Entry(UUID.fromString(rows.getString(7)), Optional.ofNullable(rows.getString(8)), rows.getLong(9)));
                }
            }
        }
    }
}
