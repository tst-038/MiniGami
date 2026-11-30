package io.github.tst_038.minigami.paper.match;

import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

/**
 * The time from the first join until play begins: the wait while players gather and the countdown at the spawns.
 * Nobody fights or gets hurt then, except by falling out of the world or being killed by a command.
 */
final class BeforePlay {

    private BeforePlay() {
    }

    /**
     * @param finished whether the match is over
     * @param countingDown whether the countdown before play runs; a game that starts during it is already in a later phase
     * @param inFirstPhase whether the match is still in its first phase
     */
    static boolean isBeforePlay(boolean finished, boolean countingDown, boolean inFirstPhase) {
        return !finished && (countingDown || inFirstPhase);
    }

    /** Whether damage of this cause is held off before play; the void and kill stay deadly so nobody falls forever. */
    static boolean spares(DamageCause cause) {
        return cause != DamageCause.VOID && cause != DamageCause.KILL;
    }
}
