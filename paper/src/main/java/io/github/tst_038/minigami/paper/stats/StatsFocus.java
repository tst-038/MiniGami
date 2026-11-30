package io.github.tst_038.minigami.paper.stats;

import java.util.Optional;

/**
 * What of a player's stats to show: every game they played, one game, one stat of a game, or a game on one arena.
 *
 * @param game empty for every game they played
 * @param arena empty for every arena together; only with a game
 * @param stat empty for all of them; only with a game
 */
public record StatsFocus(Optional<String> game, Optional<String> arena, Optional<String> stat) {

    public static final StatsFocus EVERY_GAME = new StatsFocus(Optional.empty(), Optional.empty(), Optional.empty());

    public StatsFocus {
        if (game.isEmpty() && (arena.isPresent() || stat.isPresent())) {
            throw new IllegalArgumentException("An arena or a stat needs a game");
        }
    }

    public static StatsFocus game(String game) {
        return new StatsFocus(Optional.of(game), Optional.empty(), Optional.empty());
    }

    public static StatsFocus stat(String game, String stat) {
        return new StatsFocus(Optional.of(game), Optional.empty(), Optional.of(stat));
    }

    public static StatsFocus arena(String game, String arena) {
        return new StatsFocus(Optional.of(game), Optional.of(arena), Optional.empty());
    }
}
