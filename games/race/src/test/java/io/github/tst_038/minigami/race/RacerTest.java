package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.OptionalInt;
import org.bukkit.Location;
import org.junit.jupiter.api.Test;

class RacerTest {

    private final Racer racer = new Racer(new Progress(3, OptionalInt.of(2), 1, 0), new Location(null, 1, 64, 2));

    @Test
    void theLiveBarWaitsForAOneOffBarToBeReadAndThenResumes() {
        assertTrue(racer.showsLiveBar(0));

        racer.flash(100, RaceRun.FLASH_TICKS);

        assertFalse(racer.showsLiveBar(100));
        assertFalse(racer.showsLiveBar(139));
        assertTrue(racer.showsLiveBar(140));
    }

    @Test
    void aLaterOneOffBarHoldsTheLiveBarBackAgain() {
        racer.flash(100, 40);
        racer.flash(120, 40);

        assertFalse(racer.showsLiveBar(150));
        assertTrue(racer.showsLiveBar(160));
    }

    @Test
    void aRacerSentBackWhileFlyingWantsToGlideForAsManyTicksAsTried() {
        racer.glides();
        assertTrue(racer.hasFlown());
        racer.interrupt();
        racer.glideAgain(2);

        assertFalse(racer.hasFlown(), "being put somewhere is no flight");
        assertTrue(racer.wantsToGlide());
        assertTrue(racer.wantsToGlide());
        assertFalse(racer.wantsToGlide(), "the tries are used up");
    }

    @Test
    void glidingAgainStopsTheTries() {
        racer.glideAgain(5);
        racer.glides();

        assertFalse(racer.wantsToGlide());
        assertTrue(racer.hasFlown());
    }

    @Test
    void beingPutSomewhereForgetsTheWayThereAndStopsTrying() {
        racer.movedTo(new Point(1, 64, 2));
        racer.glideAgain(5);
        racer.interrupt();

        assertEquals(Optional.empty(), racer.last());
        assertFalse(racer.wantsToGlide());
    }

    @Test
    void aRacerGoesBackToTheirStartUntilTheyPassAGate() {
        assertEquals(new Location(null, 1, 64, 2), racer.checkpoint());
        racer.passed(new Location(null, 5, 70, 9));

        assertEquals(new Location(null, 5, 70, 9), racer.checkpoint());
    }

    @Test
    void aRunHasASplitPerGateOverAllLaps() {
        for (long split = 1; split <= 6; split++) {
            racer.splits().split(split * 1_000);
        }

        assertEquals(6, racer.splits().run().splits().size());
    }
}
