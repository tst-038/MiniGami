package io.github.tst_038.minigami.paper.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.tst_038.minigami.core.record.Course;
import io.github.tst_038.minigami.core.stat.Stat;
import io.github.tst_038.minigami.core.storage.Migrations;
import io.github.tst_038.minigami.core.storage.SqliteStorage;
import io.github.tst_038.minigami.core.storage.Storage;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CourseStatsTest {

    private static final Stat SECTION_1 = Stat.lowest("section-1", Stat.Unit.MILLIS).perCourse();
    private static final Stat SECTION_2 = Stat.lowest("section-2", Stat.Unit.MILLIS).perCourse();
    private static final Course TIME_TRIAL = new Course("boat-race", Optional.of("time-trial"), "harbor");

    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();
    @TempDir
    private Path folder;
    private Storage storage;
    private CourseStats stats;

    @BeforeEach
    void open() {
        storage = new SqliteStorage(folder.resolve("stats.db"), new Migrations(getClass().getClassLoader(), "storage/sqlite"), "Test storage",
                Logger.getLogger(getClass().getName()));
        stats = new CourseStats(storage, Runnable::run, Logger.getLogger(getClass().getName()));
    }

    @AfterEach
    void close() {
        storage.close();
    }

    private void keep(UUID id, String game, String variant, String arena, String stat, long amount) {
        storage.submit(connection -> {
            try (var insert = connection.prepareStatement(
                    "INSERT INTO player_arena_stats (player, game, variant, arena, stat, amount, aggregate, unit) VALUES (?, ?, ?, ?, ?, ?, 'lowest', 'millis')")) {
                insert.setString(1, id.toString());
                insert.setString(2, game);
                insert.setString(3, variant);
                insert.setString(4, arena);
                insert.setString(5, stat);
                insert.setLong(6, amount);
                insert.executeUpdate();
            }
            return null;
        }).join();
    }

    @Test
    void readsOnlyTheStatsOfTheMatchsCourse() {
        keep(alice, "boat-race", "time-trial", "harbor", "section-1", 12_300);
        keep(alice, "boat-race", "time-trial", "harbor", "section-2", 9_150);
        keep(alice, "boat-race", "time-trial", "harbor", "best-time", 30_000);
        keep(alice, "boat-race", "", "harbor", "section-1", 10_000);
        keep(alice, "boat-race", "time-trial", "short", "section-1", 9_000);
        keep(alice, "elytra-race", "", "harbor", "section-1", 8_000);

        var read = stats.read(TIME_TRIAL, List.of(alice, bob), List.of(SECTION_1, SECTION_2)).join();

        assertEquals(Map.of(alice, Map.of(SECTION_1, 12_300L, SECTION_2, 9_150L)), read, "Bob has none, and only this course's rows are read");
        assertSame(SECTION_1, read.get(alice).keySet().stream().filter(stat -> stat.equals(SECTION_1)).findFirst().orElseThrow());
    }

    @Test
    void ignoresAStoredAmountOfZero() {
        keep(alice, "boat-race", "time-trial", "harbor", "section-1", 0);

        assertEquals(Map.of(), stats.read(TIME_TRIAL, List.of(alice), List.of(SECTION_1)).join());
    }

    @Test
    void refusesAStatThatIsNotKeptPerCourse() {
        assertThrows(IllegalArgumentException.class, () -> stats.read(TIME_TRIAL, List.of(alice), List.of(new Stat("kills"))));
    }

    @Test
    void readsNothingWhenStorageFails() {
        close();

        assertEquals(Map.of(), stats.read(TIME_TRIAL, List.of(alice), List.of(SECTION_1)).join());
    }
}
