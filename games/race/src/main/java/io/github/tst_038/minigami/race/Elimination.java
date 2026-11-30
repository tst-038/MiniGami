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
 * A race in which the last racer is out every time the leader completes a lap; the last one left wins, or whoever finishes
 * first. Otherwise a plain race ({@link FirstToFinish}): the eliminated place after those still in, by how far they got.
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

    /** The first racer to complete a lap puts the last one still racing out, as long as someone else is left racing. */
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
        var last = racing.stream().max(Comparator.comparingInt(racer -> run.place(racer.getUniqueId()))).orElseThrow();
        run.boats().ifPresent(boats -> boats.free(last));
        context.eliminate(last);
        context.messages().send(context.audience(), "race.eliminated", Placeholder.component("player", context.playerName(last)),
                Formatter.number("lap", lap));
        if (racing.size() == 2) {
            context.endPhase();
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
