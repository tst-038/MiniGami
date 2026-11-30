package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.api.region.Region;
import org.junit.jupiter.api.Test;

class GateTest {

    // The blocks x 10, y 64 to 66, z 0 to 4: a wall across a course that runs along x.
    private final Gate gate = Gate.of(Region.between("checkpoint-1", null, 10, 64, 0, 10, 66, 4));

    @Test
    void coversTheWholeOfItsBlocks() {
        assertTrue(gate.contains(new Point(10.0, 64.0, 0.0)));
        assertTrue(gate.contains(new Point(10.99, 66.99, 4.99)));
        assertFalse(gate.contains(new Point(11.0, 65, 2)));
        assertFalse(gate.contains(new Point(9.99, 65, 2)));
    }

    @Test
    void aMoveIntoItIsAnEntryPartWayAlong() {
        var along = gate.entry(new Point(8, 65, 2), new Point(12, 65, 2));

        assertEquals(0.5, along.orElseThrow(), 1e-9);
    }

    @Test
    void aMoveRightThroughItInOneTickStillEntersIt() {
        assertTrue(gate.entry(new Point(0, 65, 2), new Point(40, 65, 2)).isPresent());
    }

    @Test
    void aMoveThatStartsInsideOrMissesItIsNoEntry() {
        assertTrue(gate.entry(new Point(10.5, 65, 2), new Point(12, 65, 2)).isEmpty());
        assertTrue(gate.entry(new Point(8, 70, 2), new Point(12, 70, 2)).isEmpty());
        assertTrue(gate.entry(new Point(8, 65, 2), new Point(9.5, 65, 2)).isEmpty());
    }

    @Test
    void standingStillBesideItIsNoEntry() {
        assertTrue(gate.entry(new Point(9, 65, 2), new Point(9, 65, 2)).isEmpty());
    }
}
