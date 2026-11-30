package io.github.tst_038.minigami.core.stat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.core.stat.Stat.Aggregate;
import io.github.tst_038.minigami.core.stat.Stat.Unit;
import org.junit.jupiter.api.Test;

class StatTest {

    @Test
    void onlyWinsAndPlayedAreKeptByMiniGami() {
        assertTrue(new Stat(Stat.WINS).keptByMiniGami());
        assertTrue(new Stat(Stat.PLAYED).keptByMiniGami());
        assertFalse(Stat.POINTS.keptByMiniGami());
        assertFalse(new Stat("kills").keptByMiniGami());
    }

    @Test
    void aStatIsKnownByItsIdAlone() {
        assertEquals(new Stat("fastest-lap"), Stat.lowest("fastest-lap", Unit.MILLIS));
        assertEquals(new Stat("fastest-lap").hashCode(), Stat.lowest("fastest-lap", Unit.MILLIS).hashCode());
    }

    @Test
    void aggregatesAddUpOrKeepTheLowestOrHighest() {
        assertEquals(7, Aggregate.SUM.combine(3, 4));
        assertEquals(3, Aggregate.LOWEST.combine(3, 4));
        assertEquals(4, Aggregate.HIGHEST.combine(3, 4));
    }

    @Test
    void unitsShowAmountsAsPlayersReadThem() {
        assertEquals("1234", Unit.COUNT.format(1234));
        assertEquals("1:23.456", Unit.MILLIS.format(83_456));
        assertEquals("0:05.007", Unit.MILLIS.format(5_007));
        assertEquals("61:00.000", Unit.MILLIS.format(3_660_000));
        assertEquals("12.34", Unit.HUNDREDTHS.format(1234));
        assertEquals("0.05", Unit.HUNDREDTHS.format(5));
        assertEquals("-1.50", Unit.HUNDREDTHS.format(-150));
    }

    @Test
    void aStatThatKeepsTheBestShowsNothingUntilItHasAnAmount() {
        assertEquals("-", Stat.lowest("fastest-lap", Unit.MILLIS).format(0));
        assertEquals("0", new Stat("kills").format(0));
        assertFalse(Stat.highest("top-speed", Unit.HUNDREDTHS).has(0));
        assertTrue(new Stat("kills").has(0));
    }

    @Test
    void aggregatesAndUnitsGoThroughStorageByKey() {
        for (var aggregate : Aggregate.values()) {
            assertEquals(aggregate, Aggregate.ofKey(aggregate.key()));
        }
        for (var unit : Unit.values()) {
            assertEquals(unit, Unit.ofKey(unit.key()));
        }
        assertEquals("lowest", Aggregate.LOWEST.key());
    }

    @Test
    void aStatIsOfTheGameUnlessDeclaredPerArenaAndKeepsTheRest() {
        var lap = Stat.lowest("fastest-lap", Unit.MILLIS);
        var perCourse = lap.perCourse();

        assertEquals(Stat.Scope.GAME, lap.scope());
        assertEquals(Stat.Scope.COURSE, perCourse.scope());
        assertEquals(Aggregate.LOWEST, perCourse.aggregate());
        assertEquals(Unit.MILLIS, perCourse.unit());
        assertEquals(lap, perCourse);
    }
}
