package io.github.tst_038.minigami.paper.game;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TeamSetupTest {

    @Test
    void moreTeamsThanThePaletteHasMakeTheTeamsLargerInstead() {
        assertEquals(5, TeamSetup.ofSize(2).teamsFor(10, 16));
        assertEquals(4, TeamSetup.ofSize(2).teamsFor(10, 4), "an admin added players past the most a palette of 4 teams can take");
        assertEquals(3, TeamSetup.ofCount(3).teamsFor(40, 16));
    }
}
