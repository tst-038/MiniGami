package io.github.tst_038.minigami.paper.match;

import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

/**
 * The time from the first join until play begins: the wait while players gather and the countdown at the spawns.
 * Nobody fights or gets hurt then, except by falling out of the world or being killed by a command, but only in a
 * place MiniGami put them: one still standing where they were in the open world keeps its rules.
 */
public final class BeforePlay {

    private BeforePlay() {
    }

    /**
     * @param finished whether the match is over
     * @param countingDown whether the countdown before play runs; a game that starts during it is already in a later phase
     * @param inFirstPhase whether the match is still in its first phase
     */
    public static boolean isBeforePlay(boolean finished, boolean countingDown, boolean inFirstPhase) {
        return !finished && (countingDown || inFirstPhase);
    }

    /**
     * Whether a match put its player where they stand: in its waiting spot (the arena or the lobby), or, once the
     * countdown runs, on a spawn. A game without spawns leaves those who wait in place where they are.
     *
     * @param waitsInSpot whether the match waits in a spot of its own rather than in place
     */
    public static boolean isPlaced(boolean waitsInSpot, boolean countingDown, boolean usesSpawns) {
        return waitsInSpot || countingDown && usesSpawns;
    }

    /** Whether a player is kept from harm: before play, and only in a place MiniGami put them. */
    public static boolean protects(boolean beforePlay, boolean placed) {
        return beforePlay && placed;
    }

    /** Whether damage of this cause is held off before play; the void and kill stay deadly so nobody falls forever. */
    public static boolean spares(DamageCause cause) {
        return cause != DamageCause.VOID && cause != DamageCause.KILL;
    }
}
