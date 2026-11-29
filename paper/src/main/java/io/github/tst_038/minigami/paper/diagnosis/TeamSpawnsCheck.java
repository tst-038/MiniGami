package io.github.tst_038.minigami.paper.diagnosis;

import io.github.tst_038.minigami.core.diagnosis.Check;
import io.github.tst_038.minigami.core.diagnosis.Diagnosis;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * With fewer spawns than teams, teams start mixed at a shared spawn; the game still plays. A spawn tagged for a team or role
 * that doesn't exist, such as a team the palette no longer has, is no team's own spawn; it is listed to be tagged again.
 */
final class TeamSpawnsCheck implements Check<Hosting> {

    @Override
    public void check(Hosting hosting, Diagnosis diagnosis) {
        unknownTags(hosting, diagnosis);
        var spawns = hosting.arena().spawns().size();
        // No spawns at all is the spawns check's finding.
        if (hosting.needsSpawn() && hosting.hasTeams() && spawns > 0 && spawns < hosting.mostTeams()) {
            diagnosis.warning("few-team-spawns", Map.of("spawns", String.valueOf(spawns), "teams", String.valueOf(hosting.mostTeams())),
                    hosting.command("spawn add"));
        }
    }

    private static void unknownTags(Hosting hosting, Diagnosis diagnosis) {
        if (hosting.spawnTags().isEmpty()) {
            return;
        }
        // Counted, not numbered: a game that plays in a region sees only the spawns in it, whose numbers differ from the arena's.
        hosting.arena().spawns().stream().flatMap(spawn -> spawn.team().stream()).filter(tag -> !hosting.spawnTags().contains(tag))
                .collect(Collectors.groupingBy(tag -> tag, LinkedHashMap::new, Collectors.counting()))
                .forEach((tag, count) -> diagnosis.warning("unknown-spawn-team", Map.of("team", tag, "spawns", String.valueOf(count)),
                        hosting.command("spawn list")));
    }
}
