package io.github.tst_038.minigami.core.nametag;

import java.util.Optional;
import java.util.UUID;

/**
 * Whose name tag a viewer sees, and how it looks, the way vanilla shows the name above a player's head: never your own,
 * an invisible player's only to their team and to spectators, and a sneaking player's dimmed, not through walls and only
 * from nearby.
 */
public final class TagVisibility {

    /** How far vanilla shows a name tag, and a sneaking player's. */
    public static final int RANGE_BLOCKS = 64;
    public static final int SNEAKING_RANGE_BLOCKS = 32;

    /**
     * @param team the owner's team in the match; a player without one wears no tag
     * @param rule who sees the tag, from the owner's team's setting
     */
    public record Owner(UUID id, String team, NameTags rule, boolean invisible, boolean sneaking) {
    }

    /**
     * @param team the viewer's team in the same match; empty for anyone outside it
     * @param spectator whether the viewer is in spectator mode, in which vanilla shows invisible players
     */
    public record Viewer(UUID id, Optional<String> team, boolean spectator) {
    }

    /**
     * How the tag is drawn. Vanilla draws a name twice: faintly over everything, background included, and on top of that
     * in full where nothing is in front of it. Sneaking it draws only the faint one, and not through walls.
     *
     * @param face whether the full-strength name shows
     * @param seeThrough whether the faint name and its background show through blocks
     * @param rangeBlocks how far away the tag still shows
     */
    public record Look(boolean face, boolean seeThrough, int rangeBlocks) {
    }

    private TagVisibility() {
    }

    /**
     * Teammates see each other's tags even when invisible, as the match's teams let them see friendly invisibles. As with
     * vanilla's hide-for-other-teams, {@code teammates} hides a tag only from the match's other teams: a viewer outside the
     * match sees it as with {@code everyone}.
     */
    public static boolean sees(Viewer viewer, Owner owner) {
        if (viewer.id().equals(owner.id())) {
            return false;
        }
        var teammate = viewer.team().equals(Optional.of(owner.team()));
        var visible = !owner.invisible() || teammate || viewer.spectator();
        return switch (owner.rule()) {
            case NOBODY -> false;
            case TEAMMATES -> teammate || viewer.team().isEmpty() && visible;
            case EVERYONE -> visible;
        };
    }

    public static Look look(boolean sneaking) {
        return sneaking ? new Look(false, false, SNEAKING_RANGE_BLOCKS) : new Look(true, true, RANGE_BLOCKS);
    }
}
