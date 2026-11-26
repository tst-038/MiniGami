package io.github.tst_038.minigami.paper.stats;

import io.github.tst_038.minigami.core.stat.Stat;
import io.github.tst_038.minigami.core.stat.Stat.Aggregate;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.UUID;

/**
 * The rows that stats are kept in. Each row is updated, or inserted the first time: plain SQL every
 * database understands, and safe since only the storage thread writes. A stat's rows carry how its amounts make one and
 * how they show, so what reads them needs no game to know it.
 */
final class StatRows {

    /**
     * The amount of a group of stat rows, made one the way their {@code aggregate} column says; for a query that groups by it.
     */
    static final String COMBINED_AMOUNT = "CASE aggregate WHEN 'lowest' THEN MIN(amount) WHEN 'highest' THEN MAX(amount) ELSE SUM(amount) END";

    /** Orders a board's rows best first, by their {@code aggregate} and {@code amount} columns; ties are for the caller to break. */
    static final String BEST_FIRST = "CASE WHEN aggregate = 'lowest' THEN amount ELSE -amount END";

    private StatRows() {
    }

    /** The SQL aggregate function that makes the amounts of the stat's rows one. */
    static String function(Aggregate aggregate) {
        return switch (aggregate) {
            case SUM -> "SUM";
            case LOWEST -> "MIN";
            case HIGHEST -> "MAX";
        };
    }

    /** The stat as a row describes it. */
    static Stat stat(String id, String aggregate, String unit) {
        return new Stat(id, Aggregate.ofKey(aggregate), Stat.Unit.ofKey(unit));
    }

    /**
     * Raises the match totals of a player in a game or variant by these amounts, the way the stats show them: matches played and won,
     * matches with a place and the sum of those places, matches left, and seconds played. Everything is a change, so 0 leaves it as it is.
     */
    static void addMatchTotals(Connection connection, UUID player, String game, String variant, long played, long wins, long placed,
            long placeSum, long left, long seconds) throws SQLException {
        try (var update = connection.prepareStatement("""
                UPDATE player_totals SET played = played + ?, wins = wins + ?, placed = placed + ?, place_sum = place_sum + ?,
                    left_matches = left_matches + ?, seconds_played = seconds_played + ?
                WHERE player = ? AND game = ? AND variant = ?""")) {
            update.setLong(1, played);
            update.setLong(2, wins);
            update.setLong(3, placed);
            update.setLong(4, placeSum);
            update.setLong(5, left);
            update.setLong(6, seconds);
            update.setString(7, player.toString());
            update.setString(8, game);
            update.setString(9, variant);
            if (update.executeUpdate() > 0) {
                return;
            }
        }
        try (var insert = connection.prepareStatement("""
                INSERT INTO player_totals (player, game, variant, played, wins, placed, place_sum, left_matches, seconds_played)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""")) {
            insert.setString(1, player.toString());
            insert.setString(2, game);
            insert.setString(3, variant);
            insert.setLong(4, played);
            insert.setLong(5, wins);
            insert.setLong(6, placed);
            insert.setLong(7, placeSum);
            insert.setLong(8, left);
            insert.setLong(9, seconds);
            insert.executeUpdate();
        }
    }

    /**
     * Raises the all-time total of the stat, or for a stat that keeps the lowest or highest, keeps the amount if it is better;
     * the variant is '' for the game itself.
     */
    static void addTotal(Connection connection, UUID player, String game, String variant, Stat stat, long amount) throws SQLException {
        try (var update = connection.prepareStatement("UPDATE player_stat_totals SET amount = " + combined(stat.aggregate())
                + ", aggregate = ?, unit = ? WHERE player = ? AND game = ? AND variant = ? AND stat = ?")) {
            var next = bindCombined(update, 1, stat.aggregate(), amount);
            next = bindStat(update, next, stat);
            update.setString(next, player.toString());
            update.setString(next + 1, game);
            update.setString(next + 2, variant);
            update.setString(next + 3, stat.id());
            if (update.executeUpdate() > 0) {
                return;
            }
        }
        try (var insert = connection.prepareStatement(
                "INSERT INTO player_stat_totals (player, game, variant, stat, amount, aggregate, unit) VALUES (?, ?, ?, ?, ?, ?, ?)")) {
            insert.setString(1, player.toString());
            insert.setString(2, game);
            insert.setString(3, variant);
            insert.setString(4, stat.id());
            insert.setLong(5, amount);
            bindStat(insert, 6, stat);
            insert.executeUpdate();
        }
    }

    /**
     * Makes the stat exactly the amount in every row of the player's game, its variants' too, so it reads as that over the game;
     * the game's own row is added if it has none. For a stat that keeps the lowest or highest, which a change by a difference
     * can't set.
     */
    static void replaceTotal(Connection connection, UUID player, String game, Stat stat, long amount) throws SQLException {
        try (var update = connection.prepareStatement(
                "UPDATE player_stat_totals SET amount = ?, aggregate = ?, unit = ? WHERE player = ? AND game = ? AND stat = ?")) {
            update.setLong(1, amount);
            bindStat(update, 2, stat);
            update.setString(4, player.toString());
            update.setString(5, game);
            update.setString(6, stat.id());
            if (update.executeUpdate() > 0) {
                return;
            }
        }
        addTotal(connection, player, game, "", stat, amount);
    }

    /** Raises what the stat counted on one day, the epoch day in the server's time zone, or keeps the better amount as {@link #addTotal} does. */
    static void addDay(Connection connection, UUID player, String game, String variant, Stat stat, long day, long amount) throws SQLException {
        try (var update = connection.prepareStatement("UPDATE player_daily_stats SET amount = " + combined(stat.aggregate())
                + ", aggregate = ?, unit = ? WHERE player = ? AND game = ? AND variant = ? AND stat = ? AND day = ?")) {
            var next = bindCombined(update, 1, stat.aggregate(), amount);
            next = bindStat(update, next, stat);
            update.setString(next, player.toString());
            update.setString(next + 1, game);
            update.setString(next + 2, variant);
            update.setString(next + 3, stat.id());
            update.setLong(next + 4, day);
            if (update.executeUpdate() > 0) {
                return;
            }
        }
        try (var insert = connection.prepareStatement(
                "INSERT INTO player_daily_stats (player, game, variant, stat, day, amount, aggregate, unit) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
            insert.setString(1, player.toString());
            insert.setString(2, game);
            insert.setString(3, variant);
            insert.setString(4, stat.id());
            insert.setLong(5, day);
            insert.setLong(6, amount);
            bindStat(insert, 7, stat);
            insert.executeUpdate();
        }
    }

    /** A row's amount with another one made into it; {@link #bindCombined} fills in the other. */
    private static String combined(Aggregate aggregate) {
        return switch (aggregate) {
            case SUM -> "amount + ?";
            case LOWEST -> "CASE WHEN ? < amount THEN ? ELSE amount END";
            case HIGHEST -> "CASE WHEN ? > amount THEN ? ELSE amount END";
        };
    }

    /** @return the index of the next parameter */
    private static int bindCombined(PreparedStatement statement, int index, Aggregate aggregate, long amount) throws SQLException {
        statement.setLong(index, amount);
        if (aggregate == Aggregate.SUM) {
            return index + 1;
        }
        statement.setLong(index + 1, amount);
        return index + 2;
    }

    /** Fills in the stat's aggregate and unit; @return the index of the next parameter */
    private static int bindStat(PreparedStatement statement, int index, Stat stat) throws SQLException {
        statement.setString(index, stat.aggregate().key());
        statement.setString(index + 1, stat.unit().key());
        return index + 2;
    }
}
