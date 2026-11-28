package io.github.tst_038.minigami.core.record;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.OptionalLong;
import org.junit.jupiter.api.Test;

class RunTest {

    private final Run best = new Run(List.of(10_000L, 25_000L, 40_000L));

    @Test
    void theFinishIsTheTimeOfTheRun() {
        assertEquals(40_000, best.millis());
    }

    @Test
    void aFasterRunOfTheSameCourseReplacesTheKeptOne() {
        assertTrue(new Run(List.of(9_000L, 26_000L, 39_000L)).replaces(best));
        assertFalse(new Run(List.of(9_000L, 20_000L, 40_000L)).replaces(best), "as fast is no better");
        assertFalse(new Run(List.of(11_000L, 26_000L, 41_000L)).replaces(best));
    }

    @Test
    void aRunOfAChangedCourseReplacesTheKeptOneHoweverSlow() {
        assertTrue(new Run(List.of(30_000L, 90_000L)).replaces(best));
    }

    @Test
    void theGapAtASplitIsNegativeWhenAhead() {
        assertEquals(OptionalLong.of(-500), best.gap(1, 24_500));
        assertEquals(OptionalLong.of(1_250), best.gap(0, 11_250));
        assertEquals(OptionalLong.empty(), best.gap(3, 50_000));
    }

    @Test
    void splitsDontGoBackInTime() {
        assertThrows(IllegalArgumentException.class, () -> new Run(List.of(10_000L, 9_000L)));
        assertThrows(IllegalArgumentException.class, () -> new Run(List.of()));
    }
}
