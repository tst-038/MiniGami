package io.github.tst_038.minigami.paper.game;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class ArenaPickTest {

    private static final List<String> ARENAS = List.of("busy", "harbor", "lake");
    private static final Predicate<String> FREE = arena -> !arena.equals("busy");

    @Test
    void firstSkipsBusyArenasAndTakesTheFirstFreeOne() {
        assertEquals(Optional.of("harbor"), ArenaPick.FIRST.pick(ARENAS, FREE, new Random(1)));
    }

    @Test
    void randomPicksBothFreeArenasAndNeverTheBusyOne() {
        var random = new Random(1);
        var picked = new HashSet<String>();
        for (int i = 0; i < 50; i++) {
            picked.add(ArenaPick.RANDOM.pick(ARENAS, FREE, random).orElseThrow());
        }

        assertEquals(Set.of("harbor", "lake"), picked);
    }

    @Test
    void noFreeArenaOrNoArenasPicksNothing() {
        var random = new Random(1);
        for (var pick : ArenaPick.values()) {
            assertEquals(Optional.empty(), pick.pick(ARENAS, arena -> false, random));
            assertEquals(Optional.empty(), pick.pick(List.<String>of(), arena -> true, random));
        }
    }
}
