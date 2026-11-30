package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SpeedMeterTest {

    private final SpeedMeter meter = new SpeedMeter();

    private void move(int ticks, double blocks) {
        for (int i = 0; i < ticks; i++) {
            meter.moved(blocks);
        }
    }

    @Test
    void hasNoSpeedUntilItMeasuredAFullSecond() {
        move(SpeedMeter.TICKS_PER_SECOND - 1, 0.5);

        assertTrue(meter.blocksPerSecond().isEmpty());
        move(1, 0.5);
        assertEquals(10, meter.blocksPerSecond().orElseThrow(), 1e-9);
    }

    @Test
    void isTheDistanceOfTheLastSecondOnly() {
        move(SpeedMeter.TICKS_PER_SECOND, 1);
        move(SpeedMeter.TICKS_PER_SECOND, 0.25);

        assertEquals(5, meter.blocksPerSecond().orElseThrow(), 1e-9);
    }

    @Test
    void aSingleJumpDoesntMakeATopSpeed() {
        move(SpeedMeter.TICKS_PER_SECOND - 1, 0.5);
        move(1, 8);

        assertEquals(17.5, meter.blocksPerSecond().orElseThrow(), 1e-9);
    }

    @Test
    void anInterruptionStartsTheMeasureAgain() {
        move(SpeedMeter.TICKS_PER_SECOND, 1);
        meter.interrupt();

        assertTrue(meter.blocksPerSecond().isEmpty());
    }
}
