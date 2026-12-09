package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SectionTimesTest {

    private final UUID racer = UUID.randomUUID();

    @Test
    void aRiddenSectionIsComparedWithItsStoredBest() {
        var times = new SectionTimes(3);
        times.stored(racer, Map.of(1, 500L, 2, 500L));

        times.rode(racer, 1, 400, true);
        times.rode(racer, 2, 600, true);

        assertEquals(List.of(new SectionTimes.Gap(1, -100), new SectionTimes.Gap(2, 100), new SectionTimes.Riding(3)), times.lap(racer, 3));
    }

    @Test
    void aSectionAsFastAsItsBestShowsNoGap() {
        var times = new SectionTimes(2);
        times.stored(racer, Map.of(1, 500L));

        times.rode(racer, 1, 500, true);

        assertEquals(new SectionTimes.Gap(1, 0), times.lap(racer, 2).getFirst());
    }

    @Test
    void withoutABestTheSectionShowsItsTime() {
        var times = new SectionTimes(2);

        times.rode(racer, 1, 500, true);

        assertEquals(new SectionTimes.First(1, 500), times.lap(racer, 2).getFirst());
    }

    @Test
    void anUncleanSectionIsNotComparedAndDoesNotLowerTheBest() {
        var times = new SectionTimes(2);
        times.stored(racer, Map.of(1, 500L));

        times.rode(racer, 1, 100, false);

        assertEquals(new SectionTimes.Unclean(1), times.lap(racer, 2).getFirst());
        times.lapBegun(racer);
        times.rode(racer, 1, 600, true);
        assertEquals(new SectionTimes.Gap(1, 100), times.lap(racer, 2).getFirst());
    }

    @Test
    void aCleanSectionOfThisMatchBecomesTheBestForTheNextLap() {
        var times = new SectionTimes(2);

        times.rode(racer, 1, 400, true);
        times.lapBegun(racer);
        times.rode(racer, 1, 500, true);

        assertEquals(new SectionTimes.Gap(1, 100), times.lap(racer, 2).getFirst());
    }

    @Test
    void aStoredBestThatArrivesLateAppliesToSectionsRiddenAfterIt() {
        var times = new SectionTimes(3);

        times.rode(racer, 1, 500, true);
        times.lapBegun(racer);
        times.stored(racer, Map.of(1, 400L, 2, 300L));
        times.rode(racer, 1, 450, true);
        times.rode(racer, 2, 350, true);

        var lap = times.lap(racer, 3);
        assertEquals(new SectionTimes.Gap(1, 50), lap.get(0));
        assertEquals(new SectionTimes.Gap(2, 50), lap.get(1));
    }

    @Test
    void aSentBackSectionShowsUncleanUntilItIsRiddenAgain() {
        var times = new SectionTimes(2);

        times.unclean(racer, 1);

        assertEquals(List.of(new SectionTimes.Unclean(1), new SectionTimes.Riding(2)), times.lap(racer, 2));
    }

    @Test
    void theFinishedLapStaysShownUntilTheNextLapsFirstSectionIsRidden() {
        var times = new SectionTimes(3);
        times.stored(racer, Map.of(1, 500L, 2, 400L, 3, 300L));
        times.rode(racer, 1, 450, true);
        times.rode(racer, 2, 350, true);
        times.rode(racer, 3, 250, true);

        times.lapBegun(racer);

        assertEquals(List.of(new SectionTimes.Gap(1, -50), new SectionTimes.Gap(2, -50), new SectionTimes.Gap(3, -50)), times.lap(racer, 1),
                "the last section's gap stays visible after the lap ends");
        times.rode(racer, 1, 500, true);
        assertEquals(List.of(new SectionTimes.Gap(1, 50), new SectionTimes.Riding(2), new SectionTimes.Upcoming(3)), times.lap(racer, 2));
    }
}
