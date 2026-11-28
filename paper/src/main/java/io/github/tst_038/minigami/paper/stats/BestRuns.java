package io.github.tst_038.minigami.paper.stats;

import io.github.tst_038.minigami.core.record.Course;
import io.github.tst_038.minigami.core.record.Run;
import io.github.tst_038.minigami.core.record.RunRecords;
import io.github.tst_038.minigami.core.storage.Storage;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Each player's best run per course, with its splits, kept in storage. What it reads comes back on the server thread. */
public final class BestRuns implements RunRecords {

    static final String TABLE = "best_runs";

    private final Storage storage;
    private final Executor serverThread;
    private final Logger logger;

    public BestRuns(Storage storage, Executor serverThread, Logger logger) {
        this.storage = storage;
        this.serverThread = serverThread;
        this.logger = logger;
    }

    /** Completes on the server thread; with no runs if they can't be read, which is logged. */
    @Override
    public CompletableFuture<Map<UUID, Run>> best(Course course, Collection<UUID> ids) {
        var players = List.copyOf(ids);
        return storage.submit(connection -> {
            var runs = new HashMap<UUID, Run>();
            for (var id : players) {
                read(connection, id, course).ifPresent(run -> runs.put(id, run));
            }
            return Map.copyOf(runs);
        }).exceptionally(failure -> {
            logger.log(Level.SEVERE, "Could not read the best runs on " + course, failure);
            return Map.of();
        }).thenApplyAsync(runs -> runs, serverThread);
    }

    /** Completes on the storage thread; a failure is logged. */
    @Override
    public CompletableFuture<Boolean> offer(Course course, UUID id, Run run) {
        return storage.submit(connection -> {
            var kept = read(connection, id, course);
            if (kept.isPresent() && !run.replaces(kept.get())) {
                return false;
            }
            write(connection, id, course, run);
            return true;
        }).whenComplete((kept, failure) -> {
            if (failure != null) {
                logger.log(Level.SEVERE, "Could not keep the run of " + id + " on " + course, failure);
            }
        });
    }

    private static Optional<Run> read(Connection connection, UUID id, Course course) throws SQLException {
        try (var select = connection.prepareStatement("SELECT millis FROM " + TABLE + " WHERE player = ? AND game = ? AND variant = ? AND arena = ? ORDER BY split")) {
            bind(select, id, course);
            var splits = new ArrayList<Long>();
            try (var rows = select.executeQuery()) {
                while (rows.next()) {
                    splits.add(rows.getLong(1));
                }
            }
            return splits.isEmpty() ? Optional.empty() : Optional.of(new Run(splits));
        }
    }

    private static void write(Connection connection, UUID id, Course course, Run run) throws SQLException {
        try (var delete = connection.prepareStatement("DELETE FROM " + TABLE + " WHERE player = ? AND game = ? AND variant = ? AND arena = ?")) {
            bind(delete, id, course);
            delete.executeUpdate();
        }
        try (var insert = connection.prepareStatement("INSERT INTO " + TABLE + " (player, game, variant, arena, split, millis) VALUES (?, ?, ?, ?, ?, ?)")) {
            for (int split = 0; split < run.splits().size(); split++) {
                bind(insert, id, course);
                insert.setInt(5, split);
                insert.setLong(6, run.splits().get(split));
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    private static void bind(PreparedStatement statement, UUID id, Course course) throws SQLException {
        statement.setString(1, id.toString());
        statement.setString(2, course.game());
        statement.setString(3, course.variant().orElse(""));
        statement.setString(4, course.arena());
    }
}
