package io.github.tst_038.minigami.paper.stats;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * A player's stored totals, per game and variant, as they were when it was loaded: of all time, or of a week or month, which only
 * keep played, wins and the stats. Of all time they are kept per variant on each arena too, also with only played, wins and the stats.
 *
 * @param byArena empty for a week or month
 */
public record Profile(Map<VariantId, Totals> byVariant, Map<ArenaId, Totals> byArena) {

    /** @param variant empty for the game itself */
    public record VariantId(String game, Optional<String> variant) {
    }

    /** What was played on an arena in a variant of a game. */
    public record ArenaId(VariantId variant, String arena) {
    }

    public Profile {
        byVariant = Map.copyOf(byVariant);
        byArena = Map.copyOf(byArena);
    }

    /** @param variant empty for the game itself, not its variants added up */
    public Totals arena(String game, Optional<String> variant, String arena) {
        return byArena.getOrDefault(new ArenaId(new VariantId(game, variant), arena), Totals.NONE);
    }

    /** The game's totals on the arena, over all its variants. */
    public Totals arena(String game, String arena) {
        return byArena.entrySet().stream().filter(entry -> entry.getKey().variant().game().equals(game) && entry.getKey().arena().equals(arena))
                .map(Map.Entry::getValue).reduce(Totals.NONE, Totals::plus);
    }

    /** The arenas they played the game on, by id. */
    public Set<String> arenas(String game) {
        var arenas = new TreeSet<String>();
        byArena.keySet().stream().filter(key -> key.variant().game().equals(game)).forEach(key -> arenas.add(key.arena()));
        return arenas;
    }

    /** The variants they played the game in on the arena, by id: the game itself (empty) first, then the variants by id. */
    public List<Optional<String>> variants(String game, String arena) {
        return byArena.keySet().stream().filter(key -> key.variant().game().equals(game) && key.arena().equals(arena))
                .map(key -> key.variant().variant()).distinct()
                .sorted(Comparator.comparing((Optional<String> variant) -> variant.isPresent()).thenComparing(variant -> variant.orElse(""))).toList();
    }

    /** @param variant empty for the game itself */
    public Totals variant(String game, Optional<String> variant) {
        return byVariant.getOrDefault(new VariantId(game, variant), Totals.NONE);
    }

    /** The game's totals over all its variants. */
    public Totals game(String game) {
        return byVariant.entrySet().stream().filter(entry -> entry.getKey().game().equals(game))
                .map(Map.Entry::getValue).reduce(Totals.NONE, Totals::plus);
    }

    /** The games they have stats or matches in, by id. */
    public Set<String> games() {
        var games = new TreeSet<String>();
        byVariant.keySet().forEach(key -> games.add(key.game()));
        return games;
    }
}
