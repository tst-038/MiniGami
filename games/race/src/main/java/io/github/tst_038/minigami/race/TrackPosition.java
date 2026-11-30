package io.github.tst_038.minigami.race;

import java.util.Comparator;

/**
 * Where a racer is on the course, as the race order sees it: the gates they passed in order over all laps, then the track
 * points they passed since the last of those, and of racers as far along, whoever got there first is ahead. Every order of
 * racers by how far they got, while racing and in the end, goes by this.
 *
 * <p>Track points only refine the order between two gates, so a course without any orders racers by their gates alone.
 *
 * @param gates the gates that counted, over all laps ({@link Progress#points})
 * @param trackPoints the track points passed in the section they are riding
 * @param reached when they got here, as a count of the positions reached in the race that only goes up; {@link #NEVER} for a
 *     racer who passed nothing yet
 */
record TrackPosition(int gates, int trackPoints, long reached) {

    static final long NEVER = Long.MAX_VALUE;

    /** A racer who passed nothing, or isn't in the race: behind everyone who did, and as far as all others who didn't. */
    static final TrackPosition NOWHERE = new TrackPosition(0, 0, NEVER);

    /** Further along first: more gates, then more track points, and of those as far, who got there first. */
    static final Comparator<TrackPosition> AHEAD_FIRST = Comparator.comparingInt(TrackPosition::gates).reversed()
            .thenComparing(Comparator.comparingInt(TrackPosition::trackPoints).reversed())
            .thenComparingLong(TrackPosition::reached);
}
