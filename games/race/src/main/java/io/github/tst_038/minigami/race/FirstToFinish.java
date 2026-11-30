package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.feature.Feature;
import io.github.tst_038.minigami.api.feature.MatchContext;
import io.github.tst_038.minigami.core.win.WinCondition;
import java.util.List;
import java.util.UUID;
import org.bukkit.entity.Player;

/** The plain race: everyone goes once, the first over the finish wins, and those who don't finish rank by how far they got. */
final class FirstToFinish implements RaceMode {

    private final RaceRun run;
    private final FinishLine finishLine;

    FirstToFinish(RaceRun run) {
        this.run = run;
        this.finishLine = new FinishLine(run);
    }

    @Override
    public List<Feature> features() {
        return List.of(finishLine);
    }

    @Override
    public void finished(MatchContext context, Player player, long raceTicks) {
        finishLine.crossed(context, player, raceTicks);
    }

    @Override
    public int place(UUID racer) {
        return run.place(racer);
    }

    @Override
    public WinCondition winCondition() {
        return new FinishOrder(run::position);
    }
}
