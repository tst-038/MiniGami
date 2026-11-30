package io.github.tst_038.minigami.core.nametag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.core.nametag.TagVisibility.Look;
import io.github.tst_038.minigami.core.nametag.TagVisibility.Owner;
import io.github.tst_038.minigami.core.nametag.TagVisibility.Viewer;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TagVisibilityTest {

    private static final UUID OWNER = UUID.randomUUID();

    private static Owner owner(NameTags rule) {
        return new Owner(OWNER, "red", rule, false, false);
    }

    private static Owner invisible(NameTags rule) {
        return new Owner(OWNER, "red", rule, true, false);
    }

    private static Viewer on(String team) {
        return new Viewer(UUID.randomUUID(), Optional.of(team), false);
    }

    private static final Viewer OUTSIDER = new Viewer(UUID.randomUUID(), Optional.empty(), false);
    private static final Viewer SPECTATOR = new Viewer(UUID.randomUUID(), Optional.empty(), true);

    @Test
    void theOwnerNeverSeesTheirOwnTag() {
        for (var rule : NameTags.values()) {
            assertFalse(TagVisibility.sees(new Viewer(OWNER, Optional.of("red"), false), owner(rule)), rule.name());
        }
    }

    @Test
    void everyoneShowsTheTagToEveryViewer() {
        assertTrue(TagVisibility.sees(on("red"), owner(NameTags.EVERYONE)));
        assertTrue(TagVisibility.sees(on("blue"), owner(NameTags.EVERYONE)));
        assertTrue(TagVisibility.sees(OUTSIDER, owner(NameTags.EVERYONE)));
    }

    @Test
    void teammatesHidesTheTagOnlyFromTheMatchsOtherTeamsNotFromOutsiders() {
        assertTrue(TagVisibility.sees(on("red"), owner(NameTags.TEAMMATES)));
        assertFalse(TagVisibility.sees(on("blue"), owner(NameTags.TEAMMATES)));
        assertTrue(TagVisibility.sees(OUTSIDER, owner(NameTags.TEAMMATES)));
        assertTrue(TagVisibility.sees(SPECTATOR, owner(NameTags.TEAMMATES)));
    }

    @Test
    void nobodyShowsTheTagToNobody() {
        assertFalse(TagVisibility.sees(on("red"), owner(NameTags.NOBODY)));
        assertFalse(TagVisibility.sees(OUTSIDER, owner(NameTags.NOBODY)));
        assertFalse(TagVisibility.sees(SPECTATOR, owner(NameTags.NOBODY)));
    }

    @Test
    void anInvisibleOwnersTagShowsOnlyToTheirTeamAndToSpectators() {
        assertTrue(TagVisibility.sees(on("red"), invisible(NameTags.EVERYONE)));
        assertFalse(TagVisibility.sees(on("blue"), invisible(NameTags.EVERYONE)));
        assertFalse(TagVisibility.sees(OUTSIDER, invisible(NameTags.EVERYONE)));
        assertTrue(TagVisibility.sees(SPECTATOR, invisible(NameTags.EVERYONE)));
    }

    @Test
    void withTeammatesAnInvisibleOwnersTagShowsToTheirTeamAndToOutsidersOnlyInSpectatorMode() {
        assertTrue(TagVisibility.sees(on("red"), invisible(NameTags.TEAMMATES)));
        assertFalse(TagVisibility.sees(on("blue"), invisible(NameTags.TEAMMATES)));
        assertFalse(TagVisibility.sees(OUTSIDER, invisible(NameTags.TEAMMATES)));
        assertTrue(TagVisibility.sees(SPECTATOR, invisible(NameTags.TEAMMATES)));
    }

    @Test
    void aSneakingOwnersTagShowsToTheSameViewers() {
        var sneaking = new Owner(OWNER, "red", NameTags.TEAMMATES, false, true);

        assertTrue(TagVisibility.sees(on("red"), sneaking));
        assertFalse(TagVisibility.sees(on("blue"), sneaking));
    }

    @Test
    void standingTheTagShowsInFullAndFaintlyThroughWallsFromAsFarAsVanilla() {
        assertEquals(new Look(true, true, 64), TagVisibility.look(false));
    }

    @Test
    void sneakingOnlyTheFaintTagShowsNotThroughWallsAndFromHalfAsFar() {
        assertEquals(new Look(false, false, 32), TagVisibility.look(true));
    }
}
