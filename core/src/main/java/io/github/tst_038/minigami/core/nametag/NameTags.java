package io.github.tst_038.minigami.core.nametag;

/** Who sees a player's name tag above their head in a match. */
public enum NameTags {
    EVERYONE,
    /** Hidden from the match's other teams, so hiders can't be found by a tag showing through a wall; players outside the match still see it. */
    TEAMMATES,
    NOBODY
}
