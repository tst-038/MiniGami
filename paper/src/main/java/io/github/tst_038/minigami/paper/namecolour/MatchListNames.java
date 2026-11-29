package io.github.tst_038.minigami.paper.namecolour;

import io.github.tst_038.minigami.core.namecolour.Borrowed;
import io.github.tst_038.minigami.core.scope.Scope;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import org.bukkit.entity.Player;

/**
 * The names a match gives its players in the tab list and in chat: their display name text, in the colour of their team.
 * What a player had before is kept when the match first replaces it, and goes back when they leave the match, or with
 * the match's scope; a name someone else set in the meantime stays.
 *
 * <p>The display name is what chat plugins show, and its text is what both names are made from, so a nickname from
 * another plugin carries over. A player in a team keeps the colour while they are out and watching, as the vanilla team
 * colour does.
 */
public final class MatchListNames {

    private final Scope scope;
    private final boolean tabList;
    private final boolean chat;
    private final Function<UUID, Optional<TextColor>> colours;
    private final Map<UUID, Held> held = new HashMap<>();

    /** One player's names; closing gives them back, as often as asked. */
    private static final class Held implements AutoCloseable {

        private final Player player;
        private final Borrowed<Component> listName = new Borrowed<>(Held::identity);
        private final Borrowed<Component> displayName = new Borrowed<>(Held::identity);

        Held(Player player) {
            this.player = player;
        }

        /** The platform hands names back rebuilt, so they are told apart by what they say. */
        private static String identity(Component name) {
            return GsonComponentSerializer.gson().serialize(name);
        }

        @Override
        public void close() {
            listName.takeBack(player.playerListName()).ifPresent(name -> player.playerListName(unset(name)));
            displayName.takeBack(player.displayName()).ifPresent(name -> player.displayName(unset(name)));
        }

        /** A name that is just the player's name is how the platform has none set. */
        private Component unset(Component name) {
            return identity(name).equals(identity(player.name())) ? null : name;
        }
    }

    /**
     * @param scope the match's; the names go back with it
     * @param tabList whether the tab list name is ours
     * @param chat whether the display name is ours
     * @param colours the colour of a player's team; empty for one who is in no team or has left the match
     */
    public MatchListNames(Scope scope, boolean tabList, boolean chat, Function<UUID, Optional<TextColor>> colours) {
        this.scope = scope;
        this.tabList = tabList;
        this.chat = chat;
        this.colours = colours;
    }

    /** Gives the player their team's colour, or their own names back if the match has none for them. */
    public void update(Player player) {
        if (scope.isClosed()) {
            return;
        }
        var id = player.getUniqueId();
        var colour = colours.apply(id);
        if (colour.isEmpty()) {
            release(id);
            return;
        }
        var names = held.get(id);
        if (names == null || names.player != player) {
            // Someone who came back is a new player object that never had ours.
            names = scope.register(new Held(player));
            held.put(id, names);
        }
        var shown = TeamNames.coloured(names.displayName.original(player.displayName()), colour.get());
        if (tabList) {
            names.listName.lend(player.playerListName(), shown);
            player.playerListName(shown);
        }
        if (chat) {
            names.displayName.lend(player.displayName(), shown);
            player.displayName(shown);
        }
    }

    /** Gives the player back what they had. */
    public void release(UUID id) {
        var names = held.remove(id);
        if (names != null) {
            names.close();
        }
    }
}
