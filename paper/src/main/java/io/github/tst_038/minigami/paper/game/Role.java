package io.github.tst_038.minigami.paper.game;

import io.github.tst_038.minigami.core.nametag.NameTags;
import io.github.tst_038.minigami.api.feature.Feature;
import io.github.tst_038.minigami.core.team.RoleShare;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;

/**
 * A part a game hands out at the start, such as seeker or hider: a team the game names itself. Its id
 * is the team id, so spawns tagged with it are the role's.
 *
 * @param name display name, in MiniMessage
 * @param color colours the members' names and the parts of the name without a colour of their own
 * @param lives the role's own lives, instead of the game's
 * @param onOut the role a member joins instead of going out, such as an infected hider becoming a seeker
 * @param nameTags who sees the members' name tags, instead of the game's setting
 * @param features per phase, on top of the game's; they only see the role's members
 */
public record Role(String id, String name, TextColor color, RoleShare share, OptionalInt lives, Optional<String> onOut, Optional<NameTags> nameTags,
        Map<String, List<Feature>> features) {

    public Role {
        features = Map.copyOf(features);
    }

    public Component displayName() {
        return MiniMessage.miniMessage().deserialize(name).colorIfAbsent(color);
    }
}
