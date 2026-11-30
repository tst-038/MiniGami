package io.github.tst_038.minigami.paper.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.core.record.Course;
import io.github.tst_038.minigami.core.record.Run;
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

class BestRunsTest {

    private static final Course SHORT = new Course("boat-race", Optional.empty(), "short");
    private static final Run FAST = new Run(List.of(10_000L, 20_000L, 30_000L));
    private static final Run SLOW = new Run(List.of(11_000L, 22_000L, 33_000L));

    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();
    @TempDir
    private Path folder;
    private Storage storage;
    private BestRuns runs;

    @BeforeEach
    void open() {
        storage = new SqliteStorage(folder.resolve("stats.db"), new Migrations(getClass().getClassLoader(), "storage/sqlite"), "Test storage",
                Logger.getLogger(getClass().getName()));
        runs = new BestRuns(storage, Runnable::run, Logger.getLogger(getClass().getName()));
    }

    @AfterEach
    void close() {
        storage.close();
    }

    @Test
    void theFirstRunIsKeptAndOnlyAFasterOneReplacesIt() {
        assertTrue(runs.offer(SHORT, alice, SLOW).join());
        assertTrue(runs.offer(SHORT, alice, FAST).join());
        assertFalse(runs.offer(SHORT, alice, SLOW).join());

        assertEquals(Map.of(alice, FAST), runs.best(SHORT, List.of(alice, bob)).join(), "Bob has none");
    }

    @Test
    void aRunOfTheChangedCourseReplacesTheOldOneWithItsSplits() {
        runs.offer(SHORT, alice, FAST).join();
        var changed = new Run(List.of(40_000L, 80_000L));

        assertTrue(runs.offer(SHORT, alice, changed).join());
        assertEquals(Map.of(alice, changed), runs.best(SHORT, List.of(alice)).join());
    }

    @Test
    void eachCourseKeepsItsOwnBest() {
        var variant = new Course("boat-race", Optional.of("night"), "short");
        var arena = new Course("boat-race", Optional.empty(), "long");
        runs.offer(SHORT, alice, FAST).join();
        runs.offer(variant, alice, SLOW).join();

        assertEquals(Map.of(alice, SLOW), runs.best(variant, List.of(alice)).join());
        assertEquals(Map.of(), runs.best(arena, List.of(alice)).join());
    }
}
