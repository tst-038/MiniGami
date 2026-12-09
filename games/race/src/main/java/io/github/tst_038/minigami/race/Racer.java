package io.github.tst_038.minigami.race;

import java.util.Optional;
import java.util.OptionalLong;
import org.bukkit.Location;

/**
 * One racer during the race: how far they are and where that puts them in the race order, how fast so far, where they go back
 * to, and how they have been moving.
 */
final class Racer {

    private final Progress progress;
    private final Splits splits;
    private final SpeedMeter speed = new SpeedMeter();
    private final TrackPoints trackPoints;
    /** Whether this run is a whole one of the course, which may be the racer's best; not one begun from a regroup. */
    private final boolean wholeRun;
    private final Location start;
    private Location checkpoint;
    private Optional<Point> last = Optional.empty();
    private boolean flown;
    private int glideTries;
    /** The tick they were last put somewhere; none yet. */
    private long putAt = Long.MIN_VALUE;
    private OptionalLong gap = OptionalLong.empty();
    private long flashUntil;

    /** @param start where they started, which is where they go back to until they pass a checkpoint */
    Racer(Progress progress, Location start) {
        this(progress, start, new Splits(progress.allPoints()), new TrackPoints(), true);
    }

    private Racer(Progress progress, Location start, Splits splits, TrackPoints trackPoints, boolean wholeRun) {
        this.progress = progress;
        this.splits = splits;
        this.trackPoints = trackPoints;
        this.wholeRun = wholeRun;
        this.start = start.clone();
        this.checkpoint = start.clone();
    }

    /** The racer on their next run, from where they started this one, with its splits compared with the fastest they had. */
    Racer startOver(Progress progress) {
        return new Racer(progress, start, splits.next(), new TrackPoints(), true);
    }

    /**
     * The racer back at the start of the lap after a regroup, where they can be put again, with the race order this puts them
     * at and a run that is no whole one of the course, so it is never their best.
     */
    Racer regroup(Progress progress, TrackPoints trackPoints) {
        return new Racer(progress, start, Splits.unranked(), trackPoints, false);
    }

    Progress progress() {
        return progress;
    }

    /** Whether the run is a whole one of the course, which can be the racer's best; a run begun from a regroup is not. */
    boolean wholeRun() {
        return wholeRun;
    }

    Splits splits() {
        return splits;
    }

    SpeedMeter speed() {
        return speed;
    }

    TrackPoints trackPoints() {
        return trackPoints;
    }

    /** Where they are on the course, as the race order sees it. */
    TrackPosition position() {
        return trackPoints.position();
    }

    /** Where they are sent back to: where they were when they last passed a gate that counted, or their start. */
    Location checkpoint() {
        return checkpoint.clone();
    }

    void passed(Location at) {
        checkpoint = at.clone();
    }

    /** How far behind their best run they were at the last gate that counted, negative when ahead; empty without a best to compare with. */
    OptionalLong gap() {
        return gap;
    }

    void gap(OptionalLong gap) {
        this.gap = gap;
    }

    /** A one-off action bar was shown on {@code now}: the live bar waits {@code ticks} for them to read it. */
    void flash(long now, long ticks) {
        flashUntil = now + ticks;
    }

    /** Whether the live bar may show on tick {@code now}, rather than a one-off action bar still being read. */
    boolean showsLiveBar(long now) {
        return now >= flashUntil;
    }

    /** Where they were on the last tick; empty right after the start or being put somewhere. */
    Optional<Point> last() {
        return last;
    }

    void movedTo(Point at) {
        last = Optional.of(at);
    }

    /** Whether they have flown with an elytra since they were last put somewhere. */
    boolean hasFlown() {
        return flown;
    }

    /**
     * They were put somewhere on this tick rather than moved there, so neither the way there nor its speed counts, nor the section
     * they were riding.
     */
    void interrupt(long tick) {
        putAt = tick;
        last = Optional.empty();
        speed.interrupt();
        flown = false;
        glideTries = 0;
    }

    /**
     * Whether they rode the section cleanly: they weren't put anywhere after it began, such as sent back to the gate it began at,
     * so its time is how long they took through it. Being put somewhere as it began, as on the start line, is no part of it.
     */
    boolean rodeCleanly(Progress.Section section) {
        return putAt <= section.from();
    }

    /** They should glide again, for at most this many ticks of trying. */
    void glideAgain(int ticks) {
        glideTries = ticks;
    }

    /** Whether they should be gliding again but aren't yet; each call uses up a tick of trying. */
    boolean wantsToGlide() {
        if (glideTries == 0) {
            return false;
        }
        glideTries--;
        return true;
    }

    /** They are gliding: flying with an elytra. */
    void glides() {
        glideTries = 0;
        flown = true;
    }
}
