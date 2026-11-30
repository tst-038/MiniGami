package io.github.tst_038.minigami.core.namecolour;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * A value of a player, such as their tab list name, that a match replaces and gives back: what they had before the first
 * replacement, and what the match put there. Nothing here touches the player; the caller reads the current value, asks, and
 * sets what it is told.
 *
 * <p>Whoever else changes the value while it is lent (a nickname set during the match) wins: it is the new original when
 * the match replaces the value again, and it is left alone when the match gives back.
 *
 * @param <T> the kind of value
 */
public final class Borrowed<T> {

    private final Function<T, ?> identity;
    private T original;
    private T lent;
    private boolean held;

    /**
     * @param identity what makes two values the same, for values that come back from the platform in another shape than they went in
     */
    public Borrowed(Function<T, ?> identity) {
        this.identity = identity;
    }

    /** What the player has apart from the match: the value from before it, while the match's is the current one, else the current one. */
    public T original(T current) {
        return isLent(current) ? original : current;
    }

    /**
     * To be called when the match replaces the player's value.
     *
     * @param current what the player has now
     * @param next what the match sets
     */
    public void lend(T current, T next) {
        if (!isLent(current)) {
            original = current;
        }
        held = true;
        lent = next;
    }

    /**
     * To be called when the match gives the value back.
     *
     * @param current what the player has now
     * @return what to set; empty if nothing was lent, or someone else changed the value since, which then stays
     */
    public Optional<T> takeBack(T current) {
        var give = isLent(current) ? Optional.of(original) : Optional.<T>empty();
        held = false;
        original = null;
        lent = null;
        return give;
    }

    private boolean isLent(T current) {
        return held && Objects.equals(identity.apply(current), identity.apply(lent));
    }
}
