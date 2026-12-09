package io.github.tst_038.minigami.race;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * How each racer's lap compares with their best through every section, kept by {@link RaceRun} across the laps of a run and the
 * runs of a racer. A section's best is the lower of the saved all-time stat and a clean section ridden earlier in the match.
 */
final class SectionTimes {

    /** One section of the lap, as the sidebar shows it. */
    sealed interface Entry {
        int section();
    }

    /** Faster (negative) or slower (positive) than the best by this many milliseconds. */
    record Gap(int section, long gapMillis) implements Entry {
    }

    /** Ridden cleanly without a best to compare with yet. */
    record First(int section, long millis) implements Entry {
    }

    /** Not ridden cleanly, so not compared and no best. */
    record Unclean(int section) implements Entry {
    }

    /** The section being ridden. */
    record Riding(int section) implements Entry {
    }

    /** Not reached yet this lap. */
    record Upcoming(int section) implements Entry {
    }

    private final int sections;
    private final Map<UUID, Map<Integer, Long>> bests = new HashMap<>();
    private final Map<UUID, Map<Integer, Entry>> laps = new HashMap<>();
    /** Racers whose last lap is still shown, until the next one has a section ridden. */
    private final Set<UUID> ended = new HashSet<>();

    SectionTimes(int sections) {
        if (sections < 1) {
            throw new IllegalArgumentException("A lap needs a section, not " + sections);
        }
        this.sections = sections;
    }

    /** The saved bests of the racer, which may arrive after sections of this lap were ridden. */
    void stored(UUID racer, Map<Integer, Long> bestBySection) {
        var best = bests.computeIfAbsent(racer, id -> new HashMap<>());
        bestBySection.forEach((section, millis) -> {
            if (section >= 1 && section <= sections) {
                best.merge(section, millis, Math::min);
            }
        });
    }

    /**
     * The racer began a lap: the last one stays shown until the first section of this one is ridden, while the bests carry over.
     */
    void lapBegun(UUID racer) {
        ended.add(racer);
    }

    /** The racer finished this section of the lap in this many milliseconds. */
    void rode(UUID racer, int section, long millis, boolean clean) {
        var lap = lap(racer);
        if (!clean) {
            lap.put(section, new Unclean(section));
            return;
        }
        var best = bests.computeIfAbsent(racer, id -> new HashMap<>());
        var kept = best.get(section);
        lap.put(section, kept == null ? new First(section, millis) : new Gap(section, millis - kept));
        best.merge(section, millis, Math::min);
    }

    /** The racer was put back partway through this section: it can no longer count for them. */
    void unclean(UUID racer, int section) {
        if (section >= 1 && section <= sections) {
            lap(racer).put(section, new Unclean(section));
        }
    }

    /** One entry per section of the lap, for {@code riding}: the section the racer is on now. */
    List<Entry> lap(UUID racer, int riding) {
        if (ended.contains(racer) && riding > 1) {
            laps.put(racer, new HashMap<>());
            ended.remove(racer);
        }
        var lap = laps.getOrDefault(racer, Map.of());
        var entries = new ArrayList<Entry>(sections);
        for (int section = 1; section <= sections; section++) {
            var ridden = lap.get(section);
            if (ridden != null) {
                entries.add(ridden);
            } else if (section == riding) {
                entries.add(new Riding(section));
            } else {
                entries.add(new Upcoming(section));
            }
        }
        return entries;
    }

    /** The entries of the lap being ridden, dropping the one that ended once its first section is ridden. */
    private Map<Integer, Entry> lap(UUID racer) {
        if (ended.remove(racer)) {
            laps.put(racer, new HashMap<>());
        }
        return laps.computeIfAbsent(racer, id -> new HashMap<>());
    }
}
