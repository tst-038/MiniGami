package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.feature.Feature;
import io.github.tst_038.minigami.api.feature.MatchContext;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;

/**
 * The finish of a race that is over once racers are in: tells everyone the place each finisher took, and ends the race
 * when everyone still in has finished, or {@code finish-seconds} after the first did. Shows that time left as {@code %finish%}
 * in the HUD.
 */
final class FinishLine implements Feature {

    private final RaceRun run;
    private long deadline = -1;
    private int finished;

    FinishLine(RaceRun run) {
        this.run = run;
    }

    @Override
    public void enable(MatchContext context) {
        context.showTimer("finish", () -> deadline < 0 ? -1 : Math.max(0, deadline - context.clock().elapsedTicks()));
    }

    void crossed(MatchContext context, Player player, long raceTicks) {
        context.messages().send(context.audience(), "race.finished", Placeholder.component("player", context.playerName(player)),
                Formatter.number("place", ++finished), Laps.time(raceTicks));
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
