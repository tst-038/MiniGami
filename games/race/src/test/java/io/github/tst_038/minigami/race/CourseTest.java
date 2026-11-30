package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.tst_038.minigami.api.region.Region;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

class CourseTest {

    private static Region at(String id, int x) {
        return Region.between(id, null, x, 64, 0, x, 66, 4);
    }

    @Test
    void theCheckpointsGoInTheOrderOfTheirNumberAndTheFinishLast() {
        var course = Course.of(List.of(at("checkpoint-10", 30), at("checkpoint-2", 20), at("checkpoint-1", 10)), at("finish", 0));

        assertEquals(List.of(Gate.of(at("", 10)), Gate.of(at("", 20)), Gate.of(at("", 30)), Gate.of(at("", 0))), course.gates());
        assertEquals(3, course.checkpoints());
        assertEquals(3, course.finish());
    }

    @Test
    void aCheckpointIsKnownByTheNumberAtTheEndOfItsName() {
        assertEquals(OptionalInt.of(12), Course.number("checkpoint-12"));
        assertEquals(OptionalInt.empty(), Course.number("checkpoint"));
        assertEquals(OptionalInt.empty(), Course.number("checkpoint-0"));
        assertEquals(OptionalInt.empty(), Course.number("checkpoint-north"));
    }

    @Test
    void aCourseNumberedFromOneWithoutGapsHasNoProblems() {
        assertEquals(List.of(), Course.problems(List.of("checkpoint-2", "checkpoint-1", "checkpoint-3")));
    }

    @Test
    void unnumberedAndMissingCheckpointsAreProblems() {
        var problems = Course.problems(List.of("checkpoint-north", "checkpoint-1", "checkpoint-4"));

        assertEquals(List.of(new Course.Problem("race-checkpoint-unnumbered", Map.of("region", "checkpoint-north")),
                new Course.Problem("race-checkpoint-missing", Map.of("region", "checkpoint-2")),
                new Course.Problem("race-checkpoint-missing", Map.of("region", "checkpoint-3"))), problems);
    }

    @Test
    void aCourseNeedsACheckpoint() {
        assertThrows(IllegalArgumentException.class, () -> new Course(List.of(Gate.of(at("finish", 0)))));
    }
}
