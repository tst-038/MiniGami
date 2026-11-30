package io.github.tst_038.minigami.core.stat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TallyTest {

    private final UUID alice = UUID.randomUUID();
    private final Stat hill = new Stat("hill-seconds");
    private final Stat kills = new Stat("kills");
    private final Stat deaths = new Stat("deaths");

    @Test
    void refusesTheStatsMiniGamiKeepsFromTheResults() {
        var tally = new Tally();

        assertThrows(IllegalArgumentException.class, () -> tally.add(alice, new Stat(Stat.WINS), 1));
        assertThrows(IllegalArgumentException.class, () -> tally.add(alice, new Stat(Stat.PLAYED), 1));
    }

    @Test
    void countsPerParticipantAndStatFromZero() {
        var tally = new Tally();

        tally.add(alice, kills, 1);
        tally.add(alice, kills, 2);
        tally.add(alice, hill, 5);

        assertEquals(3, tally.of(alice, kills));
        assertEquals(0, tally.of(alice, deaths));
        assertEquals(0, tally.of(UUID.randomUUID(), kills));
    }

    @Test
    void aParticipantsStatsLeaveOutThoseBackAtZero() {
        var tally = new Tally();
        tally.add(alice, kills, 1);
        tally.add(alice, hill, 4);
        tally.add(alice, hill, -4);

        assertEquals(Map.of(kills, 1L), tally.of(alice));
    }

    @Test
    void aStatThatKeepsTheBestKeepsTheFirstAmountAndThenOnlyBetterOnes() {
        var tally = new Tally();
        var lap = Stat.lowest("fastest-lap", Stat.Unit.MILLIS);
        var speed = Stat.highest("top-speed", Stat.Unit.HUNDREDTHS);

        tally.add(alice, lap, 41_000);
        tally.add(alice, lap, 39_500);
        tally.add(alice, lap, 40_200);
        tally.add(alice, speed, 950);
        tally.add(alice, speed, 1210);
        tally.add(alice, speed, 1100);

        assertEquals(39_500, tally.of(alice, lap));
        assertEquals(1210, tally.of(alice, speed));
    }

    @Test
    void statIdsFollowTheIdRules() {
        assertThrows(IllegalArgumentException.class, () -> new Stat("Hill Time"));
        assertEquals("hill-seconds", hill.id());
    }
}
