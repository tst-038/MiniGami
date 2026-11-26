package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.region.Region;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * The gates one lap goes through, in order: the arena's checkpoints by their number ({@code checkpoint-1},
 * {@code checkpoint-2}, ...), then the finish.
 */
record Course(List<Gate> gates) {

    /** The group of the checkpoint regions. */
    static final String CHECKPOINT = "checkpoint";
    /** The region that ends a lap. */
    static final String FINISH = "finish";

    private static final Pattern NUMBERED = Pattern.compile(CHECKPOINT + "-([1-9][0-9]{0,3})");

    /** Something about the checkpoints that keeps the course from being raced, with the code of its text in the messages' diagnosis section. */
    record Problem(String code, Map<String, String> values) {
    }

    Course {
        if (gates.size() < 2) {
            throw new IllegalArgumentException("A course needs a checkpoint and the finish");
        }
        gates = List.copyOf(gates);
    }

    /** @param checkpoints the arena's regions of the checkpoint group, which {@link #problems} found nothing wrong with */
    static Course of(List<Region> checkpoints, Region finish) {
        var gates = new ArrayList<Gate>();
        checkpoints.stream().sorted(Comparator.comparingInt(region -> number(region.id()).orElseThrow())).map(Gate::of).forEach(gates::add);
        gates.add(Gate.of(finish));
        return new Course(gates);
    }

    /** The number of a checkpoint region, such as 3 for {@code checkpoint-3}; empty for a region of the group without one. */
    static OptionalInt number(String id) {
        var matcher = NUMBERED.matcher(id);
        return matcher.matches() ? OptionalInt.of(Integer.parseInt(matcher.group(1))) : OptionalInt.empty();
    }

    /** What keeps checkpoints by these region ids from making a course: one without a number, or a number skipped. */
    static List<Problem> problems(List<String> checkpointIds) {
        var problems = new ArrayList<Problem>();
        var numbers = new TreeSet<Integer>();
        for (var id : checkpointIds) {
            number(id).ifPresentOrElse(numbers::add, () -> problems.add(new Problem("race-checkpoint-unnumbered", Map.of("region", id))));
        }
        int last = numbers.isEmpty() ? 0 : numbers.last();
        for (int number = 1; number <= last; number++) {
            if (!numbers.contains(number)) {
                problems.add(new Problem("race-checkpoint-missing", Map.of("region", CHECKPOINT + "-" + number)));
            }
        }
        return problems;
    }

    /** How many checkpoints a lap has, not counting the finish. */
    int checkpoints() {
        return gates.size() - 1;
    }

    /** The index of the finish among the gates: the last one. */
    int finish() {
        return gates.size() - 1;
    }
}
