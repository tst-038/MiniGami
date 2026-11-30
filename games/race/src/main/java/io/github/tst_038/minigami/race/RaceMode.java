package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.feature.Feature;
import io.github.tst_038.minigami.api.feature.MatchContext;
import io.github.tst_038.minigami.core.win.WinCondition;
import java.util.List;
import java.util.UUID;
import org.bukkit.entity.Player;

/**
 * What makes one kind of race, on top of what every race does ({@link Laps}): what happens as racers complete laps and
 * finish, how they stand while racing and how they are placed in the end. Chosen with the game's {@code mode}; one per
 * match, sharing that match's {@link RaceRun}.
 */
interface RaceMode {

    /** The features of the racing phase this kind of race needs besides those of every race. */
    List<Feature> features();

    /** A racer completed a lap that wasn't their last; {@code lap} is the lap done, from 1. */
    default void lapped(MatchContext context, Player player, int lap) {
    }

    /** A racer finished a run, which is already counted and offered as their best. */
    void finished(MatchContext context, Player player, long raceTicks);

    /** Where the racer stands among all racers right now, from 1; racers who stand as well share a place. */
    int place(UUID racer);

    /** How the racers are placed when the match ends. */
    WinCondition winCondition();
}
