package io.github.tst_038.minigami.paper.match;

import io.github.tst_038.minigami.core.team.GroupedTeams;
import io.github.tst_038.minigami.core.team.TeamFormation;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;
import org.bukkit.entity.Player;

/**
 * How a match is opened by whoever asks for it, such as {@code /mg join} or a game night.
 *
 * @param outsiders lets a player outside the match join it, with their party; empty for a private match
 * @param teams splits the players into teams at the start, for games with teams
 */
public record Opening(Optional<BiConsumer<Player, LiveMatch>> outsiders, TeamFormation teams) {

    /** Whether anyone may join it from outside; a private match only gets the players its opener puts in. */
    public boolean isPublic() {
        return outsiders.isPresent();
    }

    /** Open to anyone, with teams dealt out at random except that each party stays in one team. */
    public static Opening publicMatch(Supplier<List<Set<UUID>>> parties, BiConsumer<Player, LiveMatch> join) {
        return new Opening(Optional.of(join), new GroupedTeams(parties, RandomGenerator.getDefault()));
    }

    /** Only the players the opener puts in. */
    public static Opening privateMatch(TeamFormation teams) {
        return new Opening(Optional.empty(), teams);
    }
}
