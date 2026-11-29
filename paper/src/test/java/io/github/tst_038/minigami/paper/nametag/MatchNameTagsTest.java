package io.github.tst_038.minigami.paper.nametag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.EnumSet;
import org.bukkit.event.entity.EntityRemoveEvent.Cause;
import org.junit.jupiter.api.Test;

class MatchNameTagsTest {

    @Test
    void aDisplayKilledOrRemovedBySomeoneElseIsMadeAgain() {
        assertTrue(MatchNameTags.rebuilds(Cause.DEATH));
        assertTrue(MatchNameTags.rebuilds(Cause.PLUGIN));
        assertTrue(MatchNameTags.rebuilds(Cause.DISCARD));
        assertTrue(MatchNameTags.rebuilds(Cause.OUT_OF_WORLD));
    }

    @Test
    void notWhenItsChunkUnloadsOrItsPlayerQuits() {
        assertFalse(MatchNameTags.rebuilds(Cause.UNLOAD));
        assertFalse(MatchNameTags.rebuilds(Cause.PLAYER_QUIT));
        var others = EnumSet.allOf(Cause.class);
        others.removeAll(EnumSet.of(Cause.UNLOAD, Cause.PLAYER_QUIT));
        assertEquals(Arrays.stream(Cause.values()).filter(MatchNameTags::rebuilds).toList(), others.stream().toList());
    }
}
