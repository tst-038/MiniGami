package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.OptionalInt;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AttemptsTest {

    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    @Test
    void withoutALimitNoAttemptIsEverUsedUp() {
        var attempts = new Attempts(OptionalInt.empty());

        attempts.use(alice);
        attempts.use(alice);

        assertEquals(2, attempts.used(alice));
        assertEquals(OptionalInt.empty(), attempts.left(alice));
        assertFalse(attempts.done(alice));
        assertFalse(attempts.allDone(List.of(alice, bob)));
    }

    @Test
    void eachFinishedRunUsesOneAttemptUntilNoneAreLeft() {
        var attempts = new Attempts(OptionalInt.of(2));

        assertEquals(0, attempts.used(alice));
        assertEquals(OptionalInt.of(2), attempts.left(alice));
        assertFalse(attempts.done(alice));

        attempts.use(alice);

        assertEquals(1, attempts.used(alice));
        assertEquals(OptionalInt.of(1), attempts.left(alice));
        assertFalse(attempts.done(alice));
        assertEquals(OptionalInt.of(2), attempts.left(bob), "each racer has their own attempts");

        attempts.use(alice);

        assertEquals(2, attempts.used(alice));
        assertEquals(OptionalInt.of(0), attempts.left(alice));
        assertTrue(attempts.done(alice));
        assertFalse(attempts.done(bob));
    }

    @Test
    void aRacerWhoFinishedMoreRunsThanTheyGetIsStillDoneWithNoneLeft() {
        var attempts = new Attempts(OptionalInt.of(1));

        attempts.use(alice);
        attempts.use(alice);

        assertTrue(attempts.done(alice));
        assertEquals(OptionalInt.of(0), attempts.left(alice));
    }

    @Test
    void allDoneOnlyOnceEveryRacerStillInHasFinishedEveryRunTheyGet() {
        var attempts = new Attempts(OptionalInt.of(1));
        attempts.use(alice);

        assertFalse(attempts.allDone(List.of(alice, bob)));

        attempts.use(bob);

        assertTrue(attempts.allDone(List.of(alice, bob)));
        assertTrue(attempts.allDone(List.of()));
    }
}
