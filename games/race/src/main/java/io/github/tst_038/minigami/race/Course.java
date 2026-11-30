package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.region.Region;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.IntFunction;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

/**
 * The gates one lap goes through, in order: the arena's checkpoints by their number ({@code checkpoint-1},
 * {@code checkpoint-2}, ...), then the finish.
 *
 * <p>The arena may also have track points along each section of a lap, {@code track-point-<section>-<number>}: {@code track-point-2-1},
 * {@code track-point-2-2}, ... in the order they are ridden through section 2, from {@code checkpoint-1} to {@code checkpoint-2}.
 * They are no checkpoints: they only tell the race order between two gates ({@link TrackPosition}).
 *
 * @param trackPoints for every gate, the track points of the section that ends at it, in order
 */
record Course(List<Gate> gates, List<List<Gate>> trackPoints) {

    /** The group of the checkpoint regions. */
    static final String CHECKPOINT = "checkpoint";
    /** The region that ends a lap. */
    static final String FINISH = "finish";
    /** The group of the track point regions. */
    static final String TRACK_POINT = "track-point";

    private static final Pattern NUMBERED = Pattern.compile(CHECKPOINT + "-([1-9][0-9]{0,3})");
    private static final Pattern TRACK_POINT_NUMBERED = Pattern.compile(TRACK_POINT + "-([1-9][0-9]{0,3})-([1-9][0-9]{0,3})");

    /** Something about the checkpoints or track points that keeps the course from being raced, with the code of its text in the messages' diagnosis section. */
    record Problem(String code, Map<String, String> values) {
    }

    /** Where a track point is: the section of the lap it is in and its number there, both from 1. */
    record TrackPointNumber(int section, int number) {
    }

    /** A gate or track point a move entered. */
    sealed interface Entry {
    }

    /** The move entered the gate with this index. */
    record GateEntry(int gate) implements Entry {
    }

    /** The move entered the track point with this index, from 0, of the section ending at the gate with index {@code gate}. */
    record TrackPointEntry(int gate, int index) implements Entry {
    }

    private record Along(double along, Entry entry) {
    }

    Course {
        if (gates.size() < 2) {
            throw new IllegalArgumentException("A course needs a checkpoint and the finish");
        }
        if (trackPoints.size() != gates.size()) {
            throw new IllegalArgumentException("A course needs the track points of every section, one ending at each gate");
        }
        gates = List.copyOf(gates);
        trackPoints = trackPoints.stream().<List<Gate>>map(List::copyOf).toList();
    }

    /**
     * @param checkpoints the arena's regions of the checkpoint group, which {@link #problems} found nothing wrong with
     * @param trackPoints the arena's regions of the track point group, which {@link #problems} found nothing wrong with
     */
    static Course of(List<Region> checkpoints, Region finish, List<Region> trackPoints) {
        var gates = new ArrayList<Gate>();
        checkpoints.stream().sorted(Comparator.comparingInt(region -> number(region.id()).orElseThrow())).map(Gate::of).forEach(gates::add);
        gates.add(Gate.of(finish));
        var sections = IntStream.rangeClosed(1, gates.size()).mapToObj(section -> trackPoints.stream()
                .filter(region -> trackPointNumber(region.id()).orElseThrow().section() == section)
                .sorted(Comparator.comparingInt(region -> trackPointNumber(region.id()).orElseThrow().number()))
                .map(Gate::of).toList()).toList();
        return new Course(gates, sections);
    }

    /** The number of a checkpoint region, such as 3 for {@code checkpoint-3}; empty for a region of the group without one. */
    static OptionalInt number(String id) {
        var matcher = NUMBERED.matcher(id);
        return matcher.matches() ? OptionalInt.of(Integer.parseInt(matcher.group(1))) : OptionalInt.empty();
    }

    /** Where a track point region is, such as section 2, number 1 for {@code track-point-2-1}; empty for a region of the group without both. */
    static Optional<TrackPointNumber> trackPointNumber(String id) {
        var matcher = TRACK_POINT_NUMBERED.matcher(id);
        return matcher.matches()
                ? Optional.of(new TrackPointNumber(Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2))))
                : Optional.empty();
    }

    /**
     * What keeps checkpoints and track points by these region ids from making a course: a checkpoint without a number, or a
     * number skipped; a track point without its section and number, in a section the course doesn't have, or a number
     * skipped in its section.
     */
    static List<Problem> problems(List<String> checkpointIds, List<String> trackPointIds) {
        var problems = new ArrayList<Problem>();
        var numbers = new TreeSet<Integer>();
        for (var id : checkpointIds) {
            number(id).ifPresentOrElse(numbers::add, () -> problems.add(new Problem("race-checkpoint-unnumbered", Map.of("region", id))));
        }
        skipped(numbers, number -> new Problem("race-checkpoint-missing", Map.of("region", CHECKPOINT + "-" + number)), problems);
        int sections = (numbers.isEmpty() ? 0 : numbers.last()) + 1;
        trackPointProblems(trackPointIds, sections, problems);
        return problems;
    }

    private static void trackPointProblems(List<String> ids, int sections, List<Problem> problems) {
        var numbers = new TreeMap<Integer, SortedSet<Integer>>();
        for (var id : ids) {
            trackPointNumber(id).ifPresentOrElse(at -> {
                if (at.section() > sections) {
                    problems.add(new Problem("race-track-point-off-course",
                            Map.of("region", id, "section", String.valueOf(at.section()), "sections", String.valueOf(sections))));
                } else {
                    numbers.computeIfAbsent(at.section(), section -> new TreeSet<>()).add(at.number());
                }
            }, () -> problems.add(new Problem("race-track-point-unnumbered", Map.of("region", id))));
        }
        numbers.forEach((section, inSection) -> skipped(inSection, number -> new Problem("race-track-point-missing",
                Map.of("region", TRACK_POINT + "-" + section + "-" + number, "section", String.valueOf(section))), problems));
    }

    /** Adds a problem for every number from 1 to the highest of these that they skip. */
    private static void skipped(SortedSet<Integer> numbers, IntFunction<Problem> problem, List<Problem> problems) {
        int last = numbers.isEmpty() ? 0 : numbers.last();
        IntStream.rangeClosed(1, last).filter(number -> !numbers.contains(number)).mapToObj(problem).forEach(problems::add);
    }

    /** The gates and track points the move from {@code from} to {@code to} entered, in the order it entered them. */
    List<Entry> entered(Point from, Point to) {
        var entered = new ArrayList<Along>();
        for (int gate = 0; gate < gates.size(); gate++) {
            var entry = new GateEntry(gate);
            gates.get(gate).entry(from, to).ifPresent(along -> entered.add(new Along(along, entry)));
            var section = trackPoints.get(gate);
            for (int index = 0; index < section.size(); index++) {
                var trackPoint = new TrackPointEntry(gate, index);
                section.get(index).entry(from, to).ifPresent(along -> entered.add(new Along(along, trackPoint)));
            }
        }
        return entered.stream().sorted(Comparator.comparingDouble(Along::along)).map(Along::entry).toList();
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
