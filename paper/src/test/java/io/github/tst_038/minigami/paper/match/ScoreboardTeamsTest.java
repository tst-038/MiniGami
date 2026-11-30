package io.github.tst_038.minigami.paper.match;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.tst_038.minigami.core.nametag.NameTags;
import org.bukkit.scoreboard.Team.OptionStatus;
import org.junit.jupiter.api.Test;

class ScoreboardTeamsTest {

    @Test
    void teammatesHidesTheTagsFromOtherTeamsNotFromTheOwnOne() {
        assertEquals(OptionStatus.FOR_OTHER_TEAMS, ScoreboardTeams.status(NameTags.TEAMMATES));
    }

    @Test
    void everyoneAndNobodyAreAlwaysAndNever() {
        assertEquals(OptionStatus.ALWAYS, ScoreboardTeams.status(NameTags.EVERYONE));
        assertEquals(OptionStatus.NEVER, ScoreboardTeams.status(NameTags.NOBODY));
    }
}
