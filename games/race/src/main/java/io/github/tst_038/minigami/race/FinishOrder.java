package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.core.result.MatchResult;
import io.github.tst_038.minigami.core.result.Placement;
import io.github.tst_038.minigami.core.roster.MatchTeam;
import io.github.tst_038.minigami.core.roster.Roster;
import io.github.tst_038.minigami.core.score.Scores;
import io.github.tst_038.minigami.core.win.WinCondition;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Places racers by how far they got, which is their points: a point per gate passed in order, so those who finished have
 * the most. Of racers with as many points, whoever got them first places higher, which makes the finishers place in the
 * order they finished. Racers who left place after those still in, and racers who passed nothing share a place. A team
 * places by its best racer; a racer without a team is a team of one.
 *
 * <p>The race decides when it is over (when everyone finished or the time is up); this only places the racers, and ends
 * the match early only when nobody is left in it. Keeps the order points were reached in, so a fresh one is needed for every match.
 */
final class FinishOrder implements WinCondition {

    private static final long NEVER = Long.MAX_VALUE;

    /** Further along first: more points, and of those with as many, who got them first. */
    private static final Comparator<Standing> AHEAD_FIRST = Comparator.comparingInt(Standing::points).reversed().thenComparingLong(Standing::reachedAt);

    private record Standing(MatchTeam team, int points, long reachedAt) {
    }

    private final Map<UUID, Integer> points = new HashMap<>();
    private final Map<UUID, Long> reachedAt = new HashMap<>();
    private long changes;

    @Override
    public Optional<MatchResult> check(Roster roster, Scores scores) {
        record(roster, scores);
        return roster.alive().isEmpty() ? Optional.of(finalResult(roster, scores)) : Optional.empty();
    }

    @Override
    public MatchResult finalResult(Roster roster, Scores scores) {
        record(roster, scores);
        var placements = new ArrayList<Placement>();
        int placed = place(roster.teamsLeft(), placements, 0);
        place(roster.teamsOut(), placements, placed);
        return new MatchResult(placements);
    }

    /** Notes who has new points since the last time; every score change is checked right away, so no two are noted together. */
    private void record(Roster roster, Scores scores) {
        for (var team : roster.teams()) {
            for (var id : team.ids()) {
                int now = scores.of(id);
                if (now != points.getOrDefault(id, 0)) {
                    points.put(id, now);
                    reachedAt.put(id, ++changes);
                }
            }
        }
    }

    /**
     * Places the teams after the {@code placed} teams before them, those as far along sharing a place and the places after
     * skipping ahead (1, 1, 3).
     *
     * @return how many teams are placed after these
     */
    private int place(List<MatchTeam> teams, List<Placement> placements, int placed) {
        var standings = teams.stream().map(this::best).sorted(AHEAD_FIRST).toList();
        for (int i = 0; i < standings.size(); i++) {
            var standing = standings.get(i);
            if (i > 0 && AHEAD_FIRST.compare(standings.get(i - 1), standing) == 0) {
                var shared = placements.removeLast();
                var members = new ArrayList<>(shared.participants());
                members.addAll(standing.team().ids());
                placements.add(new Placement(shared.place(), members));
            } else {
                placements.add(new Placement(placed + i + 1, standing.team().ids()));
            }
        }
        return placed + standings.size();
    }

    /** A team as far as its best racer got. */
    private Standing best(MatchTeam team) {
        return team.ids().stream().map(id -> new Standing(team, points.getOrDefault(id, 0), reachedAt.getOrDefault(id, NEVER)))
                .min(AHEAD_FIRST).orElseThrow();
    }
}
