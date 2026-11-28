package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.core.result.MatchResult;
import io.github.tst_038.minigami.core.result.Placement;
import io.github.tst_038.minigami.core.roster.MatchTeam;
import io.github.tst_038.minigami.core.roster.Roster;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Places the teams of a race: those still in before those who are out, each ahead first, and teams that stand as well sharing a place. */
final class Placings {

    private Placings() {
    }

    static MatchResult of(Roster roster, Comparator<MatchTeam> aheadFirst) {
        var placements = new ArrayList<Placement>();
        int placed = place(roster.teamsLeft(), aheadFirst, placements, 0);
        place(roster.teamsOut(), aheadFirst, placements, placed);
        return new MatchResult(placements);
    }

    /**
     * Places the teams after the {@code placed} teams before them, the places after a shared one skipping ahead (1, 1, 3).
     *
     * @return how many teams are placed after these
     */
    private static int place(List<MatchTeam> teams, Comparator<MatchTeam> aheadFirst, List<Placement> placements, int placed) {
        var sorted = teams.stream().sorted(aheadFirst).toList();
        for (int i = 0; i < sorted.size(); i++) {
            var team = sorted.get(i);
            if (i > 0 && aheadFirst.compare(sorted.get(i - 1), team) == 0) {
                var shared = placements.removeLast();
                var members = new ArrayList<>(shared.participants());
                members.addAll(team.ids());
                placements.add(new Placement(shared.place(), members));
            } else {
                placements.add(new Placement(placed + i + 1, team.ids()));
            }
        }
        return placed + sorted.size();
    }
}
