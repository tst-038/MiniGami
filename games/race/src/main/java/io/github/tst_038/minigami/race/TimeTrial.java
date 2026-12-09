package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.feature.Feature;
import io.github.tst_038.minigami.api.feature.MatchContext;
import io.github.tst_038.minigami.core.win.WinCondition;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;

/**
 * Racers go as often as they like until the time ({@code play-seconds}) is up or they have used the attempts they get,
 * each run starting over from where they started, and the fastest run wins. Finishing doesn't end anything, so a racer
 * who had a bad run simply goes again while attempts are left; one who has used them all stays where they are.
 */
final class TimeTrial implements RaceMode {

    private final RaceRun run;
    private final Attempts attempts;
    private final FastestRuns fastest;

    TimeTrial(RaceRun run) {
        this.run = run;
    }

    @Override
    public List<Feature> features() {
        return List.of(new TimeTrialHud(run, attempts, fastest));
    }

    /** Keeps the run if it is the racer's fastest, tells them how it went and everyone when it is the fastest of all, and starts them over while attempts are left. */
    @Override
    public void finished(MatchContext context, Player player, long raceTicks) {
        var id = player.getUniqueId();
        long now = context.clock().elapsedTicks();
        long millis = raceTicks * Laps.MILLIS_PER_TICK;
        if (fastest.record(id, millis) && fastest.leads(millis)) {
            context.messages().send(context.audience(), "race.fastest-run", Placeholder.component("player", context.playerName(player)),
                    Laps.time(raceTicks));
        }
        context.messages().send(player, "race.run-done", Laps.time(raceTicks),
                Placeholder.unparsed("best", Laps.millis(fastest.of(id).orElseThrow())), Formatter.number("place", place(id)));
        run.startOver(player, context.clock().elapsedTicks());
    }

    @Override
    public int place(UUID racer) {
        return fastest.place(racer, run.ids());
    }

    @Override
    public WinCondition winCondition() {
        return fastest;
    }
}
