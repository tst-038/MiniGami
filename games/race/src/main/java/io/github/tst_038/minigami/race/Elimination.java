package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.feature.Feature;
import io.github.tst_038.minigami.api.feature.MatchContext;
import io.github.tst_038.minigami.core.win.WinCondition;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;

/**
 * A race in which the last racers (one by default, {@code eliminate-per-lap} in all) are out every time the leader completes
 * a lap; the last one left wins, or whoever finishes first. With infinite laps it goes on until one racer is left. At least
 * one racer always stays in. Otherwise a plain race ({@link FirstToFinish}): the eliminated place after those still in, by how
 * far they got.
 *
 * <p>With {@code regroup}, everyone still racing is put back at their start for the next lap after an elimination.
 */
final class Elimination implements RaceMode {

    private final RaceRun run;
    private final FirstToFinish race;
    private int lapsLed;

    Elimination(RaceRun run) {
        this.run = run;
        this.race = new FirstToFinish(run);
    }

    @Override
    public List<Feature> features() {
        return race.features();
    }

    /** The first racer to complete a lap puts the last ones still racing out, as long as someone is left racing. */
    @Override
    public void lapped(MatchContext context, Player player, int lap) {
        if (lap <= lapsLed) {
            return;
        }
        lapsLed = lap;
        var racing = context.players().stream().filter(racer -> run.racing(racer.getUniqueId()).isPresent()).toList();
        if (racing.size() < 2) {
            return;
        }
        int out = Math.min(run.settings().eliminatePerLap(), racing.size() - 1);
        // Last first, so the one who was further behind places lower.
        var last = racing.stream().sorted(Comparator.comparingInt((Player racer) -> run.place(racer.getUniqueId())).reversed()).limit(out).toList();
        for (var racer : last) {
            run.vehicles().ifPresent(vehicles -> vehicles.free(racer));
            context.eliminate(racer);
            context.messages().send(context.audience(), "race.eliminated", Placeholder.component("player", context.playerName(racer)),
                    Formatter.number("lap", lap));
        }
        if (racing.size() - out == 1) {
            context.endPhase();
        } else if (run.settings().regroup()) {
            run.regroup(context, lap);
        }
    }

    @Override
    public void finished(MatchContext context, Player player, long raceTicks) {
        race.finished(context, player, raceTicks);
    }

    @Override
    public int place(UUID racer) {
        return race.place(racer);
    }

    @Override
    public WinCondition winCondition() {
        return race.winCondition();
    }
}
