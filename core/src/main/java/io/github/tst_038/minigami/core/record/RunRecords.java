package io.github.tst_038.minigami.core.record;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Where each player's best run per course is kept. */
public interface RunRecords {

    /** The best runs of these players on the course; one without a run isn't in the map. */
    CompletableFuture<Map<UUID, Run>> best(Course course, Collection<UUID> ids);

    /**
     * Keeps the run as the player's best on the course if it {@linkplain Run#replaces replaces} the one kept, or they have none.
     *
     * @return whether it was kept
     */
    CompletableFuture<Boolean> offer(Course course, UUID id, Run run);
}
