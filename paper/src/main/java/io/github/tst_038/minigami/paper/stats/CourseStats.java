package io.github.tst_038.minigami.paper.stats;

import io.github.tst_038.minigami.core.record.Course;
import io.github.tst_038.minigami.core.stat.Stat;
import io.github.tst_038.minigami.core.storage.Storage;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;

/** The per-course stats players have on an arena, read from storage. What it reads comes back on the server thread. */
public final class CourseStats {

    static final String TABLE = "player_arena_stats";

    private final Storage storage;
    private final Executor serverThread;
    private final Logger logger;

    public CourseStats(Storage storage, Executor serverThread, Logger logger) {
        this.storage = storage;
        this.serverThread = serverThread;
        this.logger = logger;
    }

    /**
     * The amounts these players have of these stats on the course; a player without any isn't in the map.
     *
     * @throws IllegalArgumentException for a stat not kept per course
     * @return completes on the server thread; empty if they can't be read, which is logged
     */
    public CompletableFuture<Map<UUID, Map<Stat, Long>>> read(Course course, Collection<UUID> ids, Collection<Stat> stats) {
        var players = List.copyOf(ids);
        var perCourse = List.copyOf(stats);
        for (var stat : perCourse) {
            if (stat.scope() != Stat.Scope.COURSE) {
                throw new IllegalArgumentException(stat + " is not kept per course");
            }
        }
        if (players.isEmpty() || perCourse.isEmpty()) {
            return CompletableFuture.completedFuture(Map.of());
        }
        var requested = new HashMap<String, Stat>();
        perCourse.forEach(stat -> requested.putIfAbsent(stat.id(), stat));
        var names = List.copyOf(requested.keySet());
        var marks = String.join(", ", Collections.nCopies(names.size(), "?"));
        return storage.submit(connection -> read(connection, course, players, requested, names, marks)).exceptionally(failure -> {
            logger.log(Level.SEVERE, "Could not read the stats on " + course, failure);
            return Map.of();
        }).thenApplyAsync(amounts -> amounts, serverThread);
    }

    private static Map<UUID, Map<Stat, Long>> read(Connection connection, Course course, List<UUID> players, Map<String, Stat> requested,
            List<String> names, String marks) throws SQLException {
        var amounts = new HashMap<UUID, Map<Stat, Long>>();
        var sql = "SELECT stat, amount FROM " + TABLE + " WHERE player = ? AND game = ? AND variant = ? AND arena = ? AND amount > 0 AND stat IN (" + marks + ")";
        try (var select = connection.prepareStatement(sql)) {
            for (var id : players) {
                select.setString(1, id.toString());
                select.setString(2, course.game());
                select.setString(3, course.variant().orElse(""));
                select.setString(4, course.arena());
                for (int index = 0; index < names.size(); index++) {
                    select.setString(5 + index, names.get(index));
                }
                var byStat = new HashMap<Stat, Long>();
                try (var rows = select.executeQuery()) {
                    while (rows.next()) {
                        var stat = requested.get(rows.getString(1));
                        if (stat != null) {
                            byStat.put(stat, rows.getLong(2));
                        }
                    }
                }
                if (!byStat.isEmpty()) {
                    amounts.put(id, byStat);
                }
            }
        }
        return Map.copyOf(amounts);
    }
}
