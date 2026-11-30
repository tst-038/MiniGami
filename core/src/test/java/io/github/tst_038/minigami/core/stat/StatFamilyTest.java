package io.github.tst_038.minigami.core.stat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.tst_038.minigami.core.stat.Stat.Aggregate;
import io.github.tst_038.minigami.core.stat.Stat.Unit;
import java.util.Optional;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

class StatFamilyTest {

    private final StatFamily sections = new StatFamily(Stat.lowest("section", Unit.MILLIS).perCourse());

    @Test
    void aMemberIsNumberedFromOneAndKeptLikeTheFamily() {
        var second = sections.member(2);

        assertEquals("section-2", second.id());
        assertEquals(Aggregate.LOWEST, second.aggregate());
        assertEquals(Unit.MILLIS, second.unit());
        assertEquals(Stat.Scope.COURSE, second.scope());
        assertThrows(IllegalArgumentException.class, () -> sections.member(0));
    }

    @Test
    void aStatIdNamesAMemberOnlyByTheFamilysIdAndANumberFromOne() {
        assertEquals(OptionalInt.of(12), sections.number("section-12"));
        assertEquals(Optional.of(Stat.Scope.COURSE), sections.member("section-3").map(Stat::scope));
        for (var other : new String[] {"section", "section-0", "section-01", "section-x", "sections-1", "best-section-1", "section-1-2"}) {
            assertEquals(OptionalInt.empty(), sections.number(other), other);
        }
    }
}
