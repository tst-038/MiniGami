package io.github.tst_038.minigami.paper.permission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PlayPermissionsTest {

    @Test
    void theBaseGameUsesTheGamesOwnNode() {
        assertEquals("minigami.play.spleef", PlayPermissions.of("spleef"));
        assertEquals(PlayPermissions.of("spleef"), PlayPermissions.of("spleef", Optional.empty()));
        assertEquals("minigami.play.spleef.duos", PlayPermissions.of("spleef", Optional.of("duos")));
    }

    @Test
    void variantsAreChildrenOfTheirGameAndGamesOfAllGames() {
        var tree = PlayPermissions.gameTree(Map.of("spleef", Set.of("duos", "tnt-run"), "parkour", Set.of("easy")));

        assertEquals(5, tree.size());
        assertEquals(PlayPermissions.ALL_GAMES, tree.get("minigami.play.spleef"));
        assertEquals(PlayPermissions.ALL_GAMES, tree.get("minigami.play.parkour"));
        assertEquals("minigami.play.spleef", tree.get("minigami.play.spleef.duos"));
        assertEquals("minigami.play.spleef", tree.get("minigami.play.spleef.tnt-run"));
        assertEquals("minigami.play.parkour", tree.get("minigami.play.parkour.easy"));
    }

    @Test
    void everyGameComesBeforeItsVariants() {
        var names = List.copyOf(PlayPermissions.gameTree(Map.of("spleef", Set.of("duos", "tnt-run"), "parkour", Set.of("easy"))).keySet());

        names.forEach(name -> {
            if (name.equals("minigami.play.spleef") || name.equals("minigami.play.parkour")) {
                return;
            }
            var game = name.substring(0, name.lastIndexOf('.'));
            assertTrue(names.indexOf(game) < names.indexOf(name), name + " comes before " + game);
        });
    }

    @Test
    void aVariantMayShareAnotherGamesIdWithoutSharingItsNode() {
        var tree = PlayPermissions.gameTree(Map.of("spleef", Set.of("parkour"), "parkour", Set.of()));

        assertEquals(3, tree.size());
        assertEquals(PlayPermissions.ALL_GAMES, tree.get("minigami.play.parkour"));
        assertEquals("minigami.play.spleef", tree.get("minigami.play.spleef.parkour"));
        assertFalse(tree.containsKey("minigami.play.spleef.parkour.parkour"));
    }

    @Test
    void aGameWithoutVariantsGivesOneNode() {
        var tree = PlayPermissions.gameTree(Map.of("spleef", Set.of()));

        assertEquals(1, tree.size());
        assertEquals(PlayPermissions.ALL_GAMES, tree.get("minigami.play.spleef"));
    }
}
