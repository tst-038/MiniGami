package io.github.tst_038.minigami.paper.stats;

import io.github.tst_038.minigami.api.message.Messages;
import io.github.tst_038.minigami.core.stat.Stat;
import io.github.tst_038.minigami.core.stat.Stat.Aggregate;
import io.github.tst_038.minigami.core.storage.Storage;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;

/**
 * Changes the stored totals by hand: a stat of one player and game raised, lowered or set, and the totals of a player
 * or a game cleared. The matches themselves stay in the history; only the running totals, which are what the stats and boards read, change.
 * A hand edit lands on the game's own row, not on one of its variants, so it shows in the game's totals and board but not in a variant's.
 * It changes the all-time totals only: the weekly and monthly ones, kept per day, and the ones per arena count what was played. A stat that keeps the lowest
 * or highest, such as a top speed, can only be set: its amounts aren't added up. A stat the game keeps per arena only, such as a fastest
 * lap, has no totals over the game to change, so it can't be edited. Clearing a player's or a game's totals clears
 * their best runs too.
 *
 * <p>Call from the server thread.
 */
public final class StatsAdmin {

    private final Storage storage;
    private final PlayerProfiles profiles;
    private final Leaderboards leaderboards;
    private final StatsView view;
    private final Executor serverThread;
    private final Messages messages;
    private final Logger logger;

    public StatsAdmin(Storage storage, PlayerProfiles profiles, Leaderboards leaderboards, StatsView view, Executor serverThread, Messages messages,
            Logger logger) {
        this.storage = storage;
        this.profiles = profiles;
        this.leaderboards = leaderboards;
        this.view = view;
        this.serverThread = serverThread;
        this.messages = messages;
        this.logger = logger;
    }

    /** Raises the stat by the amount; a negative amount lowers it. Refused for a stat that keeps the lowest or highest. */
    public void add(CommandSender sender, String playerName, String game, String stat, long amount) {
        if (!knownGame(sender, Optional.of(game)) || !knownStat(sender, game, stat) || perCourse(sender, game, stat)) {
            return;
        }
        if (view.stat(game, stat).aggregate() != Aggregate.SUM) {
            messages.send(sender, "stats.admin.not-added-up", Placeholder.unparsed("stat", stat));
            return;
        }
        change(sender, playerName, game, stat, (connection, id, kept) -> {
            adjust(connection, id, game, kept, amount);
            return current(connection, id, game, kept);
        });
    }

    /**
     * Makes the stat exactly this: by changing the game's own row by what is missing for one that is added up, or for one that
     * keeps the lowest or highest, by making it this in every row of the game.
     */
    public void set(CommandSender sender, String playerName, String game, String stat, long amount) {
        change(sender, playerName, game, stat, (connection, id, kept) -> {
            if (kept.aggregate() == Aggregate.SUM) {
                adjust(connection, id, game, kept, amount - current(connection, id, game, kept));
            } else {
                StatRows.replaceTotal(connection, id, game, kept, amount);
            }
            return amount;
        });
    }

    /** Clears one game's totals of the player, or every game's. */
    public void resetPlayer(CommandSender sender, String playerName, Optional<String> game) {
        if (!knownGame(sender, game)) {
            return;
        }
        profiles.find(playerName).whenComplete((found, failure) -> {
            if (failure != null || found.isEmpty()) {
                messages.send(sender, "stats.unknown-player", Placeholder.unparsed("player", playerName));
                return;
            }
            var id = found.get().id();
            run(sender, connection -> {
                for (var table : StatRows.PER_PLAYER) {
                    delete(connection, table, "player = ?", id.toString(), game);
                }
                return null;
            }, () -> {
                profiles.reload(java.util.Set.of(id));
                messages.send(sender, "stats.admin.reset-player", Placeholder.unparsed("player", found.get().name()),
                        Placeholder.unparsed("game", game.orElse("*")));
            });
        });
    }

    /** Clears the totals of everyone in the game, or in one of its variants. */
    public void resetGame(CommandSender sender, String game, Optional<String> variant) {
        if (!knownGame(sender, Optional.of(game))) {
            return;
        }
        run(sender, connection -> {
            for (var table : StatRows.PER_PLAYER) {
                try (var delete = connection.prepareStatement("DELETE FROM " + table + " WHERE game = ?" + (variant.isPresent() ? " AND variant = ?" : ""))) {
                    delete.setString(1, game);
                    if (variant.isPresent()) {
                        delete.setString(2, variant.get());
                    }
                    delete.executeUpdate();
                }
            }
            return null;
        }, () -> {
            profiles.reloadOnline();
            leaderboards.refresh();
            messages.send(sender, "stats.admin.reset-game", Placeholder.unparsed("game", game + variant.map(name -> " (" + name + ")").orElse("")));
        });
    }

    /**
     * Moves everything stored under one game id to another, the match history included, and reloads what is cached.
     * The id must not have stats of its own yet.
     */
    public CompletableFuture<Void> renameGame(String from, String to) {
        return storage.submit(connection -> {
            for (var table : Stream.concat(Stream.of("matches"), StatRows.PER_PLAYER.stream()).toList()) {
                try (var update = connection.prepareStatement("UPDATE " + table + " SET game = ? WHERE game = ?")) {
                    update.setString(1, to);
                    update.setString(2, from);
                    update.executeUpdate();
                }
            }
            return null;
        }).thenRunAsync(() -> {
            profiles.reloadOnline();
            leaderboards.refresh();
        }, serverThread);
    }

    private interface Edit {
        /** @param stat as the game keeps it */
        long apply(Connection connection, UUID id, Stat stat) throws SQLException;
    }

    private void change(CommandSender sender, String playerName, String game, String stat, Edit edit) {
        if (!knownGame(sender, Optional.of(game)) || !knownStat(sender, game, stat) || perCourse(sender, game, stat)) {
            return;
        }
        profiles.find(playerName).whenComplete((found, failure) -> {
            if (failure != null || found.isEmpty()) {
                messages.send(sender, "stats.unknown-player", Placeholder.unparsed("player", playerName));
                return;
            }
            var id = found.get().id();
            var kept = view.stat(game, stat);
            var result = new long[1];
            run(sender, connection -> {
                result[0] = edit.apply(connection, id, kept);
                return null;
            }, () -> {
                profiles.reload(java.util.Set.of(id));
                leaderboards.refresh();
                messages.send(sender, "stats.admin.changed", Placeholder.unparsed("player", found.get().name()), Placeholder.unparsed("game", game),
                        Placeholder.unparsed("stat", stat), StatText.amount("amount", kept, result[0]));
            });
        });
    }

    private <T> void run(CommandSender sender, Storage.Work<T> work, Runnable done) {
        storage.submit(work).whenCompleteAsync((ignored, failure) -> {
            if (failure != null) {
                logger.log(Level.SEVERE, "Could not change the stats", failure);
                messages.send(sender, "stats.failed");
            } else {
                done.run();
            }
        }, serverThread);
    }

    private boolean knownStat(CommandSender sender, String game, String stat) {
        var known = view.boardStats(game).contains(stat);
        if (!known) {
            messages.send(sender, "stats.unknown-stat", Placeholder.parsed("game", game), Placeholder.unparsed("stat", stat));
        }
        return known;
    }

    /** Whether the game keeps the stat per arena only; tells the sender so. */
    private boolean perCourse(CommandSender sender, String game, String stat) {
        var perCourse = view.perCourse(game, stat);
        if (perCourse) {
            messages.send(sender, "stats.admin.per-course", Placeholder.unparsed("stat", stat));
        }
        return perCourse;
    }

    private boolean knownGame(CommandSender sender, Optional<String> game) {
        if (game.isPresent() && !view.gameIds().contains(game.get())) {
            messages.send(sender, "stats.unknown-game", Placeholder.unparsed("game", game.get()));
            return false;
        }
        return true;
    }

    /** The stat over the game's variants, as the stats and boards show it. */
    private static long current(Connection connection, UUID id, String game, Stat stat) throws SQLException {
        var sql = stat.keptByMiniGami() ? "SELECT COALESCE(SUM(" + stat.id() + "), 0) FROM player_totals WHERE player = ? AND game = ?"
                : "SELECT COALESCE(" + StatRows.function(stat.aggregate()) + "(amount), 0) FROM player_stat_totals WHERE player = ? AND game = ? AND stat = ?";
        try (var select = connection.prepareStatement(sql)) {
            select.setString(1, id.toString());
            select.setString(2, game);
            if (!stat.keptByMiniGami()) {
                select.setString(3, stat.id());
            }
            try (var rows = select.executeQuery()) {
                rows.next();
                return rows.getLong(1);
            }
        }
    }

    /** Changes a stat that is added up by the difference, on the game's own row. */
    private static void adjust(Connection connection, UUID id, String game, Stat stat, long delta) throws SQLException {
        if (!stat.keptByMiniGami()) {
            StatRows.addTotal(connection, id, game, "", stat, delta);
            return;
        }
        StatRows.addMatchTotals(connection, id, game, "", stat.id().equals(Stat.PLAYED) ? delta : 0, stat.id().equals(Stat.WINS) ? delta : 0, 0, 0, 0, 0);
    }

    private static void delete(Connection connection, String table, String where, String player, Optional<String> game) throws SQLException {
        try (var delete = connection.prepareStatement("DELETE FROM " + table + " WHERE " + where + (game.isPresent() ? " AND game = ?" : ""))) {
            delete.setString(1, player);
            if (game.isPresent()) {
                delete.setString(2, game.get());
            }
            delete.executeUpdate();
        }
    }
}
