package io.github.tst_038.minigami.api.game;

import io.github.tst_038.minigami.api.feature.Feature;
import io.github.tst_038.minigami.core.win.WinCondition;
import java.util.List;
import java.util.Map;

/**
 * What one match of a game plays by: the game's own features per phase id and how the winner is decided, made together
 * so the win condition may go by what the features keep track of, such as each racer's best time.
 */
public record MatchRules(Map<String, List<Feature>> features, WinCondition winCondition) {

    public MatchRules {
        features = Map.copyOf(features);
    }
}
