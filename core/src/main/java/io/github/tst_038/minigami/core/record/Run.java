package io.github.tst_038.minigami.core.record;

import java.util.List;
import java.util.OptionalLong;

/**
 * One go at a course from start to finish, as its splits: the time since the start at each point of the way that counted,
 * in milliseconds, the finish last. A course is the same course as long as it has as many splits, so splits are only
 * compared between runs of the same length.
 *
 * @param splits in the order they were reached, none earlier than the one before
 */
public record Run(List<Long> splits) {

    public Run {
        splits = List.copyOf(splits);
        if (splits.isEmpty()) {
            throw new IllegalArgumentException("A run has its finish at least");
        }
        for (int split = 0; split < splits.size(); split++) {
            if (splits.get(split) < (split == 0 ? 0 : splits.get(split - 1))) {
                throw new IllegalArgumentException("A run's splits can't go back in time: " + splits);
            }
        }
    }

    /** How long the whole run took. */
    public long millis() {
        return splits.getLast();
    }

    /** Whether the run is of the same course as the other: as many splits. */
    public boolean sameCourse(Run other) {
        return splits.size() == other.splits.size();
    }

    /** Whether this run should be kept instead of the one kept so far: it is faster, or the course changed since. */
    public boolean replaces(Run kept) {
        return !sameCourse(kept) || millis() < kept.millis();
    }

    /**
     * How far behind this run another is at one of the splits, given when the other got there: negative when ahead.
     * Empty for a split this run doesn't have.
     */
    public OptionalLong gap(int split, long millis) {
        return split < splits.size() ? OptionalLong.of(millis - splits.get(split)) : OptionalLong.empty();
    }
}
