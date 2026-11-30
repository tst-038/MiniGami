package io.github.tst_038.minigami.core.record;

import java.util.Optional;

/**
 * Where runs are made and compared: a game, or one of its variants, on one arena.
 *
 * @param variant empty for the game itself
 */
public record Course(String game, Optional<String> variant, String arena) {
}
