package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.feature.Feature;
import io.github.tst_038.minigami.api.feature.MatchContext;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

/**
 * Shows a time trial's racer the attempt they are riding out of the ones they get, and their fastest finished run, as
 * {@code %attempt%} and {@code %best-time%} in the HUD.
 */
final class TimeTrialHud implements Feature {

    private final RaceRun run;
    private final Attempts attempts;
    private final FastestRuns fastest;

    TimeTrialHud(RaceRun run, Attempts attempts, FastestRuns fastest) {
        this.run = run;
        this.attempts = attempts;
        this.fastest = fastest;
    }

    @Override
    public void enable(MatchContext context) {
        context.showText("attempt", id -> attempt(context, id));
        context.showText("best-time", id -> bestTime(context, id));
    }

    private Component attempt(MatchContext context, UUID viewer) {
        if (run.racer(viewer).isEmpty()) {
            return Component.empty();
        }
        int attempt = attempt(viewer);
        return run.settings().attempts().isPresent()
                ? context.messages().render("race.hud-attempt", Formatter.number("attempt", attempt),
                        Formatter.number("attempts", run.settings().attempts().getAsInt()))
                : context.messages().render("race.hud-attempt-infinite", Formatter.number("attempt", attempt));
    }

    /** The run being ridden, from 1; the last one once the racer has used every attempt they get. */
    private int attempt(UUID racer) {
        int used = attempts.used(racer);
        return run.settings().attempts().isPresent() ? Math.min(used + 1, run.settings().attempts().getAsInt()) : used + 1;
    }

    private Component bestTime(MatchContext context, UUID viewer) {
        var best = fastest.of(viewer);
        return best.isEmpty() ? Component.empty()
                : context.messages().render("race.hud-best-time", Placeholder.unparsed("time", Laps.millis(best.getAsLong())));
    }
}
