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
    void waitingInPlaceInTheOpenWorldIsNeverProtected() {
        assertFalse(BeforePlay.protects(BeforePlay.isBeforePlay(false, false, true), BeforePlay.isPlaced(false, false, true)));
        // A game without spawns leaves them where they stood through the countdown too.
        assertFalse(BeforePlay.protects(BeforePlay.isBeforePlay(false, true, true), BeforePlay.isPlaced(false, true, false)));
    }

    @Test
    void waitingInPlaceIsProtectedOnceOnASpawn() {
        assertTrue(BeforePlay.protects(BeforePlay.isBeforePlay(false, true, true), BeforePlay.isPlaced(false, true, true)));
    }

    @Test
    void waitingInTheArenaOrLobbyIsProtectedUntilPlay() {
        assertTrue(BeforePlay.protects(BeforePlay.isBeforePlay(false, false, true), BeforePlay.isPlaced(true, false, false)));
        assertTrue(BeforePlay.protects(BeforePlay.isBeforePlay(false, true, true), BeforePlay.isPlaced(true, true, false)));
        assertFalse(BeforePlay.protects(BeforePlay.isBeforePlay(false, false, false), BeforePlay.isPlaced(true, false, true)));
    }

    @Test
    void inANightWaitingInPlaceIsProtectedOnlyInTheNightsLobby() {
        // The night parked them in its lobby: the game hasn't placed them yet, but the night has.
        assertTrue(BeforePlay.protects(true, true));
        // A night without a lobby leaves them where they stood.
        assertFalse(BeforePlay.protects(true, false));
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
