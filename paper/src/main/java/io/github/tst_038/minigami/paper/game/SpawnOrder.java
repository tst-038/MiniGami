package io.github.tst_038.minigami.paper.game;

/** Which of the arena's spawns that are not meant for one team a match starts its players on. */
public enum SpawnOrder {
    /** Any of them, in a random order (the default). */
    RANDOM,
    /** From the first of the arena's list on, as numbered by {@code /mg arena <arena> spawn list}, for a starting grid; which player gets which is still random. */
    IN_ORDER
}
