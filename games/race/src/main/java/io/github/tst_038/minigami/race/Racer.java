package io.github.tst_038.minigami.race;

import java.util.Optional;
import org.bukkit.Location;

/** One racer during the race: how far they are and how fast so far, where they go back to, and how they have been moving. */
final class Racer {

    private final Progress progress;
    private final Splits splits;
    private final SpeedMeter speed = new SpeedMeter();
    private final Location start;
    private Location checkpoint;
    private Optional<Point> last = Optional.empty();
    private boolean flown;
    private int glideTries;

    /** @param start where they started, which is where they go back to until they pass a checkpoint */
    Racer(Progress progress, Location start) {
        this(progress, start, new Splits(progress.allPoints()));
    }

    private Racer(Progress progress, Location start, Splits splits) {
        this.progress = progress;
        this.splits = splits;
        this.start = start.clone();
        this.checkpoint = start.clone();
    }

    /** The racer on their next run, from where they started this one, with its splits compared with the fastest they had. */
    Racer startOver(Progress progress) {
        return new Racer(progress, start, splits.next());
    }

    Progress progress() {
        return progress;
    }

    Splits splits() {
        return splits;
    }

    SpeedMeter speed() {
        return speed;
    }

    /** Where they are sent back to: where they were when they last passed a gate that counted, or their start. */
    Location checkpoint() {
        return checkpoint.clone();
    }

    void passed(Location at) {
        checkpoint = at.clone();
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

    /** They were put somewhere rather than moved there, so neither the way there nor its speed counts. */
    void interrupt() {
        last = Optional.empty();
        speed.interrupt();
        flown = false;
        glideTries = 0;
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
