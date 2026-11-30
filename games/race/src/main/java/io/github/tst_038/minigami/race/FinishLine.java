package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.feature.Feature;
import io.github.tst_038.minigami.api.feature.MatchContext;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;

/**
 * The finish of a race that is over once racers are in: tells everyone the place each finisher took and how far behind the winner,
 * and ends the race when everyone still in has finished, or {@code finish-seconds} after the first did. Shows that time left as
 * {@code %finish%} in the HUD.
 */
final class FinishLine implements Feature {

    private final RaceRun run;
    private long deadline = -1;
    private int finished;
    /** The race time of the first to finish. */
    private long winnerTicks;

    FinishLine(RaceRun run) {
        this.run = run;
    }

    @Override
    public void enable(MatchContext context) {
        context.showTimer("finish", () -> deadline < 0 ? -1 : Math.max(0, deadline - context.clock().elapsedTicks()));
    }

    /** Tells everyone, or with {@code finish} not among the announcements just the racer, the place they took and how far behind the winner. */
    void crossed(MatchContext context, Player player, long raceTicks) {
        if (finished == 0) {
            winnerTicks = raceTicks;
        }
        var gap = Placeholder.component("gap", finished == 0 ? Component.empty()
                : context.messages().render("race.finished-gap",
                Placeholder.unparsed("gap", Laps.millis((raceTicks - winnerTicks) * Laps.MILLIS_PER_TICK))));
        var told = run.settings().announces(RaceSettings.Announcement.FINISH) ? context.audience() : player;
        context.messages().send(told, "race.finished", Placeholder.component("player", context.playerName(player)),
                Formatter.number("place", ++finished), Laps.time(raceTicks), gap);
        if (run.allFinished(context)) {
            context.endPhase();
            return;
        }
        int seconds = run.settings().finishSeconds();
        if (deadline < 0 && seconds > 0) {
            long ticks = seconds * 20L;
            deadline = context.clock().elapsedTicks() + ticks;
            context.scope().register(context.clock().schedule(ticks, context::endPhase));
            context.messages().send(context.audience(), "race.closing", Formatter.number("seconds", seconds));
        }
    }
}
