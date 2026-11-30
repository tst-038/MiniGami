package io.github.tst_038.minigami.paper.match;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.junit.jupiter.api.Test;

class BeforePlayTest {

    @Test
    void theWaitWhilePlayersGatherIsBeforePlay() {
        assertTrue(BeforePlay.isBeforePlay(false, false, true));
    }

    @Test
    void theCountdownAtTheSpawnsIsStillBeforePlay() {
        assertTrue(BeforePlay.isBeforePlay(false, true, true));
    }

    @Test
    void aGameThatStartsDuringTheCountdownIsBeforePlayUntilItEnds() {
        assertTrue(BeforePlay.isBeforePlay(false, true, false));
    }

    @Test
    void playAndTheEndAreNot() {
        assertFalse(BeforePlay.isBeforePlay(false, false, false));
        assertFalse(BeforePlay.isBeforePlay(true, false, true));
        assertFalse(BeforePlay.isBeforePlay(true, true, false));
    }

    @Test
    void theVoidAndKillStayDeadly() {
        assertFalse(BeforePlay.spares(DamageCause.VOID));
        assertFalse(BeforePlay.spares(DamageCause.KILL));
        assertTrue(BeforePlay.spares(DamageCause.ENTITY_ATTACK));
        assertTrue(BeforePlay.spares(DamageCause.FALL));
        assertTrue(BeforePlay.spares(DamageCause.PROJECTILE));
    }
}
