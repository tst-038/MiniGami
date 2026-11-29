package io.github.tst_038.minigami.core.nametag;

/** Who sees a player's name tag above their head in a match. */
public enum NameTags {
    EVERYONE,
    /** Only their own team, so hiders can't be found by a tag showing through a wall. */
    TEAMMATES,
    NOBODY
}
