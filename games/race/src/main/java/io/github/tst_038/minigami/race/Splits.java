package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.core.record.Run;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;

/** A racer's splits in this race, a split per gate that counted, and how they compare with the racer's best run on the course. */
final class Splits {

    private final OptionalInt count;
    private final List<Long> millis = new ArrayList<>();
    private Optional<Run> best = Optional.empty();

    /** @param count the splits of a whole run: a split per gate that counts, over all laps; empty for a race without a lap limit, which has no whole run */
    Splits(OptionalInt count) {
        this.count = count;
    }

    /**
     * Splits of a run that is no whole run of the course, such as one begun from a regroup: its gates still record, but it is
     * never compared with a best nor offered as one.
     */
    static Splits unranked() {
        return new Splits(OptionalInt.empty());
    }

    /** Compares with this run from now on, if it is a run of the same course; one of a course that changed since tells nothing. */
    void compareWith(Run run) {
        if (count.isPresent() && run.splits().size() == count.getAsInt()) {
            best = Optional.of(run);
        }
    }

    /**
     * Records the next split, the time since the start in milliseconds.
     *
     * @return how far behind their best they are there, negative when ahead; empty without a best to compare with
     */
    OptionalLong split(long time) {
        if (count.isPresent() && millis.size() == count.getAsInt()) {
            throw new IllegalStateException("The run is over: it has all its " + count.getAsInt() + " splits");
        }
        int at = millis.size();
        millis.add(time);
        return best.isPresent() ? best.get().gap(at, time) : OptionalLong.empty();
    }

    /** The time since the start in milliseconds at the split with this index, from 0; empty before the racer got there. */
    OptionalLong at(int split) {
        return split < millis.size() ? OptionalLong.of(millis.get(split)) : OptionalLong.empty();
    }

    /** The whole run, once every split is in. */
    Run run() {
        if (count.isEmpty()) {
            throw new IllegalStateException("A race without a lap limit has no whole run");
        }
        if (millis.size() != count.getAsInt()) {
            throw new IllegalStateException("The run has " + millis.size() + " of its " + count.getAsInt() + " splits");
        }
        return new Run(millis);
    }

    /** Splits for the racer's next run on the course, compared with this whole run if it is a personal best, else with the same best as this. */
    Splits next() {
        var next = new Splits(count);
        next.best = personalBest() ? Optional.of(run()) : best;
        return next;
    }

    /** Whether the whole run is a personal best: faster than the best compared with, or the first on the course. */
    boolean personalBest() {
        var run = run();
        return best.map(run::replaces).orElse(true);
    }
}
