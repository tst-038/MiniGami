package io.github.tst_038.minigami.paper.game;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;

/** Which of a game's arenas a new match opens in. */
public enum ArenaPick {
    /** The first free arena in the order of the game's arenas. */
    FIRST,
    /** Any free arena, rolled for each new match. */
    RANDOM;

    /** The arena to open in, or empty if none is free. */
    public <T> Optional<T> pick(List<T> arenas, Predicate<? super T> free, RandomGenerator random) {
        if (this == FIRST) {
            for (T arena : arenas) {
                if (free.test(arena)) {
                    return Optional.of(arena);
                }
            }
            return Optional.empty();
        }
        var freeArenas = arenas.stream().filter(free).toList();
        return freeArenas.isEmpty() ? Optional.empty() : Optional.of(freeArenas.get(random.nextInt(freeArenas.size())));
    }
}
