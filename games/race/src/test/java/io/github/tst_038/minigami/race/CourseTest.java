package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.tst_038.minigami.api.region.Region;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

class CourseTest {

    private static Region at(String id, int x) {
        return Region.between(id, null, x, 64, 0, x, 66, 4);
    }

    @Test
    void theCheckpointsGoInTheOrderOfTheirNumberAndTheFinishLast() {
        var course = Course.of(List.of(at("checkpoint-10", 30), at("checkpoint-2", 20), at("checkpoint-1", 10)), at("finish", 0), List.of());

        assertEquals(List.of(Gate.of(at("", 10)), Gate.of(at("", 20)), Gate.of(at("", 30)), Gate.of(at("", 0))), course.gates());
        assertEquals(3, course.checkpoints());
        assertEquals(3, course.finish());
        assertEquals(List.of(List.of(), List.of(), List.of(), List.of()), course.trackPoints(), "an arena without track points has none in any section");
    }

    @Test
    void theTrackPointsGoToTheirSectionInTheOrderOfTheirNumber() {
        var course = Course.of(List.of(at("checkpoint-1", 10)), at("finish", 0),
                List.of(at("track-point-1-10", 8), at("track-point-2-1", 15), at("track-point-1-2", 5), at("track-point-1-1", 3)));

        assertEquals(List.of(List.of(Gate.of(at("", 3)), Gate.of(at("", 5)), Gate.of(at("", 8))), List.of(Gate.of(at("", 15)))), course.trackPoints());
    }

    @Test
    void aTrackPointIsKnownByItsSectionAndItsNumberThere() {
        assertEquals(Optional.of(new Course.TrackPointNumber(2, 13)), Course.trackPointNumber("track-point-2-13"));
        assertEquals(Optional.empty(), Course.trackPointNumber("track-point-2"));
        assertEquals(Optional.empty(), Course.trackPointNumber("track-point-0-1"));
        assertEquals(Optional.empty(), Course.trackPointNumber("track-point-1-0"));
        assertEquals(Optional.empty(), Course.trackPointNumber("track-point-hairpin"));
    }

    @Test
    void aMoveEntersGatesAndTrackPointsInTheOrderItReachesThem() {
        var course = Course.of(List.of(at("checkpoint-1", 10)), at("finish", 0), List.of(at("track-point-1-1", 5), at("track-point-2-1", 12)));

        assertEquals(List.of(new Course.TrackPointEntry(0, 0), new Course.GateEntry(0), new Course.TrackPointEntry(1, 0)),
                course.entered(new Point(4, 65, 2), new Point(13, 65, 2)));
        assertEquals(List.of(new Course.GateEntry(0), new Course.TrackPointEntry(0, 0)),
                course.entered(new Point(11, 65, 2), new Point(5, 65, 2)), "riding back enters them the other way round");
        assertEquals(List.of(), course.entered(new Point(6.5, 65, 2), new Point(9, 65, 2)));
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
        assertEquals(List.of(), Course.problems(List.of("checkpoint-2", "checkpoint-1", "checkpoint-3"),
                List.of("track-point-1-1", "track-point-1-2", "track-point-4-1")));
    }

    @Test
    void unnumberedAndMissingCheckpointsAreProblems() {
        var problems = Course.problems(List.of("checkpoint-north", "checkpoint-1", "checkpoint-4"), List.of());

        assertEquals(List.of(new Course.Problem("race-checkpoint-unnumbered", Map.of("region", "checkpoint-north")),
                new Course.Problem("race-checkpoint-missing", Map.of("region", "checkpoint-2")),
                new Course.Problem("race-checkpoint-missing", Map.of("region", "checkpoint-3"))), problems);
    }

    @Test
    void trackPointsWithoutSectionAndNumberBeyondTheLastSectionOrSkippedInTheirSectionAreProblems() {
        var problems = Course.problems(List.of("checkpoint-1"), List.of("track-point-hairpin", "track-point-1-1", "track-point-1-3", "track-point-2-2", "track-point-3-1"));

        assertEquals(List.of(new Course.Problem("race-track-point-unnumbered", Map.of("region", "track-point-hairpin")),
                new Course.Problem("race-track-point-off-course", Map.of("region", "track-point-3-1", "section", "3", "sections", "2")),
                new Course.Problem("race-track-point-missing", Map.of("region", "track-point-1-2", "section", "1")),
                new Course.Problem("race-track-point-missing", Map.of("region", "track-point-2-1", "section", "2"))), problems);
    }

    @Test
    void aCourseNeedsACheckpointAndTheTrackPointsOfEverySection() {
        var finish = Gate.of(at("finish", 0));
        assertThrows(IllegalArgumentException.class, () -> new Course(List.of(finish), List.of(List.of())));
        assertThrows(IllegalArgumentException.class, () -> new Course(List.of(finish, finish), List.of(List.of())));
    }
}
