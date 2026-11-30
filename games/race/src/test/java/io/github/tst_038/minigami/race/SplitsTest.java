package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.core.record.Run;
import java.util.List;
import java.util.OptionalInt;
import java.util.OptionalLong;
import org.junit.jupiter.api.Test;

class SplitsTest {

    private final Splits splits = new Splits(OptionalInt.of(3));

    @Test
    void eachSplitIsComparedWithTheSameSplitOfTheBest() {
        splits.compareWith(new Run(List.of(10_000L, 20_000L, 30_000L)));

        assertEquals(OptionalLong.of(-1_000), splits.split(9_000));
        assertEquals(OptionalLong.of(500), splits.split(20_500));
        assertEquals(OptionalLong.of(-50), splits.split(29_950));
        assertEquals(new Run(List.of(9_000L, 20_500L, 29_950L)), splits.run());
        assertTrue(splits.personalBest());
    }

    @Test
    void splitsWithoutALapLimitGoOnAndHaveNoWholeRun() {
        var endless = new Splits(OptionalInt.empty());
        endless.compareWith(new Run(List.of(10_000L, 20_000L, 30_000L)));

        for (int i = 1; i <= 10; i++) {
            assertEquals(OptionalLong.empty(), endless.split(i * 1_000L));
        }
        assertThrows(IllegalStateException.class, endless::run);
    }

    @Test
    void theNextRunIsComparedWithThisOneWhenItWasAPersonalBest() {
        splits.compareWith(new Run(List.of(10_000L, 20_000L, 30_000L)));
        splits.split(9_000);
        splits.split(19_000);
        splits.split(29_000);

        var next = splits.next();

        assertEquals(OptionalLong.of(1_000), next.split(10_000));
    }

    @Test
    void theNextRunIsComparedWithTheSameBestAfterASlowerRun() {
        splits.compareWith(new Run(List.of(10_000L, 20_000L, 30_000L)));
        splits.split(11_000);
        splits.split(21_000);
        splits.split(31_000);

        var next = splits.next();

        assertEquals(OptionalLong.of(0), next.split(10_000));
    }

    @Test
    void aSlowerRunIsNoPersonalBest() {
        splits.compareWith(new Run(List.of(10_000L, 20_000L, 30_000L)));
        List.of(11_000L, 21_000L, 31_000L).forEach(splits::split);

        assertFalse(splits.personalBest());
    }

    @Test
    void withoutABestNothingIsComparedAndTheFirstRunIsTheBest() {
        assertEquals(OptionalLong.empty(), splits.split(9_000));
        splits.split(20_000);
        splits.split(30_000);

        assertTrue(splits.personalBest());
    }

    @Test
    void aBestOfACourseThatChangedIsNotComparedWith() {
        splits.compareWith(new Run(List.of(10_000L, 30_000L)));

        assertEquals(OptionalLong.empty(), splits.split(9_000));
    }

    @Test
    void theRunIsOnlyThereOnceEverySplitIsIn() {
        splits.split(9_000);

        assertThrows(IllegalStateException.class, splits::run);
        splits.split(10_000);
        splits.split(11_000);
        assertThrows(IllegalStateException.class, () -> splits.split(12_000));
    }
}
