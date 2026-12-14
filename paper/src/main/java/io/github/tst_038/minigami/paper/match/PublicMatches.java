package io.github.tst_038.minigami.paper.match;

import io.github.tst_038.minigami.api.ban.MiniGamiBans;
import io.github.tst_038.minigami.api.message.Messages;
import io.github.tst_038.minigami.api.registry.IdRegistry;
import io.github.tst_038.minigami.paper.arena.Arena;
import io.github.tst_038.minigami.paper.ban.PluginBans;
import io.github.tst_038.minigami.paper.diagnosis.Doctor;
import io.github.tst_038.minigami.paper.game.Game;
import io.github.tst_038.minigami.paper.game.Variant;
import io.github.tst_038.minigami.paper.party.PartyService;
import io.github.tst_038.minigami.paper.permission.PlayPermissions;
import io.github.tst_038.minigami.paper.click.Clicks;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Supplier;
import java.util.logging.Level;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Public play, through {@code /mg join}: joining a game, or one of its variants, fills its waiting
 * public match first and otherwise opens one in a free arena, picked as the game's arena-pick says
 * or the arena the player named. Private matches are never filled from here. A party joins together,
 * through its leader. Players see and join only the games they have the permission of.
 *
 * <p>Not thread-safe: use it from the server thread only.
 */
public final class PublicMatches {

    private final Plugin plugin;
    private final Supplier<IdRegistry<Game>> games;
    private final Messages messages;
    private final RunningMatches running;
    private final PartyService parties;
    private final PluginBans bans;
    private final Doctor doctor;

    /** @param games the games currently loaded; config loading replaces the registry */
    public PublicMatches(Plugin plugin, Supplier<IdRegistry<Game>> games, Messages messages, RunningMatches running, PartyService parties, PluginBans bans,
            Doctor doctor) {
        this.plugin = plugin;
        this.bans = bans;
        this.games = games;
        this.messages = messages;
        this.running = running;
        this.parties = parties;
        this.doctor = doctor;
    }

    /** The games the viewer may join: any of the game and its variants is permitted. */
    public List<String> gameIds(CommandSender viewer) {
        return games.get().ids().stream().filter(id -> games.get().find(id)
                .map(game -> game.all().stream().anyMatch(variant -> viewer.hasPermission(PlayPermissions.of(game.id(), variant.id()))))
                .orElse(false)).toList();
    }

    /** The ids of the game's variants the viewer may join, for suggestions after the game. */
    public Collection<String> variantIds(CommandSender viewer, String gameId) {
        return games.get().find(gameId)
                .map(game -> game.variants().keySet().stream()
                        .filter(id -> viewer.hasPermission(PlayPermissions.of(game.id(), Optional.of(id)))).toList())
                .orElse(List.of());
    }

    /** The ids of the game's variants, unfiltered: the admin join overrides the play permissions. */
    public Collection<String> variantIds(String gameId) {
        return games.get().find(gameId).map(game -> game.variants().keySet()).orElse(Set.of());
    }

    /** The ids of the variant's playable arenas, in file order; empty for an unknown game or variant. */
    public List<String> arenaIds(String gameId, Optional<String> variantId) {
        return games.get().find(gameId).flatMap(game -> game.variant(variantId))
                .map(variant -> variant.arenas().stream().map(Arena::id).toList()).orElse(List.of());
    }

    public boolean hasVariant(String gameId, String variant) {
        return variantIds(gameId).contains(variant);
    }

    /**
     * @param variant empty for the game itself
     * @param arena empty to let arena-pick choose; otherwise one of the variant's arenas
     * @param player if in a party, must lead it: the party's online members join the same match with them
     */
    public void join(Player player, String gameId, Optional<String> variant, Optional<String> arena) {
        var group = group(player, player);
        if (group.isEmpty()) {
            return;
        }
        if (games.get().find(gameId).flatMap(game -> game.variant(variant)).isPresent()) {
            var permission = PlayPermissions.of(gameId, variant);
            var denied = group.get().stream().filter(member -> !member.hasPermission(permission)).findFirst();
            if (denied.isPresent()) {
                messages.send(player, "join.not-allowed", Placeholder.component("player", denied.get().name()));
                return;
            }
        }
        join(group.get(), gameId, variant, arena, player);
    }

    /**
     * Puts the player in this match, with their party if they lead one, such as when staff add them
     * to the match of a schedule's call. Called directly by a source, it does not ask whether any of
     * them may join: being let in is up to whoever offers the match. Use {@link #joinIfAllowed} to ask.
     *
     * @param feedback hears why they can't join, such as the staff member who added them
     * @return whether they joined; if not, the feedback audience heard why
     */
    public boolean join(Player player, LiveMatch match, Audience feedback) {
        var group = group(player, feedback);
        return group.isPresent() && join(group.get(), match, feedback);
    }

    /**
     * The join action of a public match, all or none: asks whether every member of the player's
     * group, with them, may join it, and only then puts them in. Whoever clicks to join, such as on
     * an onlookers message or a schedule's call, comes through here.
     */
    public void joinIfAllowed(Player player, LiveMatch match) {
        var group = group(player, player);
        if (group.isEmpty()) {
            return;
        }
        var denied = group.get().stream().filter(member -> !match.mayJoin(member)).findFirst();
        if (denied.isPresent()) {
            messages.send(player, "join.not-allowed", Placeholder.component("player", denied.get().name()));
            return;
        }
        join(group.get(), match, player);
    }

    /** Puts the group in the match, all or none; the first is who asked, and the feedback audience hears why they can't. */
    private boolean join(List<Player> group, LiveMatch match, Audience feedback) {
        return join(group, match.variant(), match.banScopes(), feedback,
                () -> messages.send(feedback, "join.match-full", Placeholder.parsed("game", match.variant().name())),
                () -> Optional.of(match).filter(candidate -> candidate.isJoinable() && candidate.hasRoom(group.size()))).isPresent();
    }

    /** The player and the online members of their party; empty, and the feedback audience is told, if they are in a party they don't lead. */
    private Optional<List<Player>> group(Player player, Audience feedback) {
        var id = player.getUniqueId();
        var party = parties.partyOf(id);
        if (party.isPresent() && !parties.isLeader(id)) {
            messages.send(feedback, "join.party-leader-only");
            return Optional.empty();
        }
        var group = new ArrayList<Player>();
        group.add(player);
        party.ifPresent(members -> members.stream().filter(member -> !member.equals(id))
                .map(plugin.getServer()::getPlayer).filter(Objects::nonNull).forEach(group::add));
        return Optional.of(group);
    }

    /**
     * An admin puts a player in a match of the game; the admin hears why if that can't be done. The
     * player's party is not moved with them and their permission is not asked: this is an override,
     * like adding past the maximum.
     */
    public void join(CommandSender sender, Player player, String gameId, Optional<String> variant, Optional<String> arena) {
        join(List.of(player), gameId, variant, arena, sender).ifPresent(match -> messages.send(sender, "match.admin.added",
                Placeholder.component("player", player.name()), Placeholder.unparsed("match", match.arena().id())));
    }

    /**
     * Puts the players in one match, all or none.
     *
     * @param group the first is who asked
     * @param feedback hears why they can't join
     */
    private Optional<LiveMatch> join(List<Player> group, String gameId, Optional<String> variantId, Optional<String> arenaId, Audience feedback) {
        var game = games.get().find(gameId);
        if (game.isEmpty()) {
            if (!doctor.unavailable(feedback, gameId)) {
                messages.send(feedback, "join.unknown-game", Placeholder.unparsed("game", gameId));
            }
            return Optional.empty();
        }
        var variant = game.get().variant(variantId);
        if (variant.isEmpty()) {
            messages.send(feedback, "join.unknown-variant", Placeholder.parsed("game", game.get().name()),
                    Placeholder.unparsed("variant", variantId.orElseThrow()),
                    Placeholder.unparsed("variants", String.join(", ", game.get().variants().keySet())));
            return Optional.empty();
        }
        var v = variant.get();
        var pinned = arenaId.filter(id -> !v.arenas().isEmpty()).flatMap(v::arena);
        if (arenaId.isPresent() && !v.arenas().isEmpty() && pinned.isEmpty()) {
            messages.send(feedback, "join.unknown-arena", Placeholder.parsed("game", v.name()),
                    Placeholder.unparsed("arena", arenaId.get()),
                    Placeholder.unparsed("arenas", String.join(", ", v.arenas().stream().map(Arena::id).toList())));
            return Optional.empty();
        }
        // Not ready when none of its arenas can host it; busy when those that can are in use.
        Runnable noMatch;
        if (pinned.isPresent()) {
            var arena = pinned.get();
            noMatch = () -> {
                var gathering = running.running().stream().anyMatch(match -> match.isPublic()
                        && match.variant().key().equals(v.key()) && match.arena().id().equals(arena.id())
                        && (!match.isJoinable() || !match.hasRoom(group.size())));
                if (gathering) {
                    messages.send(feedback, "join.match-full", Placeholder.parsed("game", v.name()));
                } else {
                    messages.send(feedback, "join.arena-busy", Placeholder.unparsed("arena", arena.id()));
                }
            };
        } else {
            noMatch = () -> {
                messages.send(feedback, v.arenas().isEmpty() ? "join.not-ready" : "join.no-free-arena", Placeholder.parsed("game", v.name()));
                doctor.explain(feedback, v);
            };
        }
        return join(group, v, Set.of(MiniGamiBans.game(v.game())), feedback, noMatch, () -> matchToJoin(v, group.size(), pinned));
    }

    /**
     * Puts the players in one match of the variant, all or none.
     *
     * @param banScopes a ban in any of these keeps a player, and so the group, out
     * @param noMatch tells why when {@code match} finds none to join
     * @param match the match to join, asked only once the players may join one
     */
    private Optional<LiveMatch> join(List<Player> group, Variant variant, Set<String> banScopes, Audience feedback, Runnable noMatch,
            Supplier<Optional<LiveMatch>> match) {
        for (var player : group) {
            if (running.find(player.getUniqueId()).isPresent()) {
                messages.send(feedback, "join.already-in-match", Placeholder.component("player", player.name()));
                return Optional.empty();
            }
            if (bans.keepsOut(feedback, player, banScopes)) {
                return Optional.empty();
            }
        }
        var teamSize = variant.teams().map(setup -> OptionalInt.of(setup.largestTeam(variant.maxPlayers()))).orElse(OptionalInt.empty());
        var fit = PartyJoin.check(group.size(), variant.maxPlayers(), teamSize);
        if (fit != PartyJoin.OK) {
            messages.send(feedback, fit == PartyJoin.TOO_BIG_FOR_GAME ? "join.party-too-big" : "join.party-too-big-for-team",
                    Formatter.number("size", group.size()), Formatter.number("max", variant.maxPlayers()),
                    Formatter.number("team", teamSize.orElse(0)));
            return Optional.empty();
        }
        var target = match.get();
        if (target.isEmpty()) {
            noMatch.run();
            return Optional.empty();
        }
        var joined = new ArrayList<Player>();
        for (var player : group) {
            try {
                target.get().join(player);
                joined.add(player);
            } catch (IllegalStateException e) {
                plugin.getLogger().log(Level.WARNING, player.getName() + " could not join", e);
                messages.send(feedback, "join.failed", Placeholder.component("player", player.name()));
                joined.forEach(target.get()::leave);
                return Optional.empty();
            }
        }
        return target;
    }

    /** The games and variants the sender can join, with how many play each; a player can click one to join. */
    public void list(CommandSender sender) {
        var joinable = gameIds(sender).stream().map(id -> games.get().find(id).orElseThrow())
                .map(game -> Map.entry(game, game.all().stream()
                        .filter(variant -> !variant.arenas().isEmpty() && sender.hasPermission(PlayPermissions.of(game.id(), variant.id()))).toList()))
                .filter(entry -> !entry.getValue().isEmpty()).toList();
        if (joinable.isEmpty()) {
            messages.send(sender, "list.none");
            return;
        }
        messages.send(sender, "list.header");
        for (var entry : joinable) {
            for (var variant : entry.getValue()) {
                var players = running.running().stream().filter(match -> match.variant().key().equals(variant.key()))
                        .mapToInt(match -> match.members().size()).sum();
                messages.send(sender, variant.id().isEmpty() ? "list.game" : "list.variant", Placeholder.parsed("game", variant.name()),
                        Formatter.number("players", players),
                        Clicks.tag("join", player -> join(player, entry.getKey().id(), variant.id(), Optional.empty())));
            }
        }
    }

    /** A new public match of the variant in a free arena, picked as the game's arena-pick says, rather than one already gathering players; empty if no arena is free. */
    public Optional<LiveMatch> open(Variant variant) {
        return running.open(variant, opening());
    }

    private Opening opening() {
        return Opening.publicMatch(parties::all, this::joinIfAllowed);
    }

    /** The variant's public match that is still gathering players and has room for this many in the pinned arena, or a new one there or in a free arena. */
    private Optional<LiveMatch> matchToJoin(Variant variant, int players, Optional<Arena> pinned) {
        return running.running().stream()
                .filter(match -> match.isPublic() && match.variant().key().equals(variant.key()) && match.isJoinable() && match.hasRoom(players)
                        && pinned.map(arena -> match.arena().id().equals(arena.id())).orElse(true))
                .findFirst()
                .or(() -> pinned.map(arena -> running.open(variant, arena, opening())).orElseGet(() -> running.open(variant, opening())));
    }
}
