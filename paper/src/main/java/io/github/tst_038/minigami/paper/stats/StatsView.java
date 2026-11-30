package io.github.tst_038.minigami.paper.stats;

import io.github.tst_038.minigami.api.message.Messages;
import io.github.tst_038.minigami.api.registry.IdRegistry;
import io.github.tst_038.minigami.core.stat.Stat;
import io.github.tst_038.minigami.core.stat.StatFamily;
import io.github.tst_038.minigami.paper.game.Game;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Shows a player's stats, per game, for one game and its variants, or for one game on an arena, and the leaderboards, also per arena. A player online comes
 * from the profile cache; anyone else is looked up by name in the background. A stat's display
 * name is the message {@code stats.name.<stat>}; a member of a stat family's is {@code stats.name.<family>} with its {@code %number%}. A stat the
 * game keeps per course, such as a fastest lap, is never shown or ranked over the whole game or over the variants of an arena: it shows per
 * variant on each arena the player played, and its boards need an arena, where no variant is the game's own.
 *
 * <p>Call the public methods from the server thread.
 */
public final class StatsView {

    private final PlayerProfiles profiles;
    private final Leaderboards leaderboards;
    private final Supplier<IdRegistry<Game>> games;
    private final Server server;
    private final Messages messages;
    private final Logger logger;

    public StatsView(PlayerProfiles profiles, Leaderboards leaderboards, Supplier<IdRegistry<Game>> games, Server server, Messages messages, Logger logger) {
        this.profiles = profiles;
        this.leaderboards = leaderboards;
        this.games = games;
        this.server = server;
        this.messages = messages;
        this.logger = logger;
    }

    public List<String> onlineNames() {
        return server.getOnlinePlayers().stream().map(Player::getName).toList();
    }

    /** The games that are loaded, and those that only have stats, such as the ones other plugins keep; the latter once a board has them. */
    public SortedSet<String> gameIds() {
        var ids = new TreeSet<>(games.get().ids());
        ids.addAll(leaderboards.games());
        return ids;
    }

    /**
     * The stats the game has a board for, plus those a loaded game keeps, so a new game can be looked at before anyone played it.
     * Empty for a game that is neither loaded nor has a board.
     */
    public Set<String> boardStats(String gameId) {
        var stats = new TreeSet<>(leaderboards.stats(gameId));
        games.get().find(gameId).ifPresent(game -> {
            stats.add(Stat.WINS);
            stats.add(Stat.PLAYED);
            stats.addAll(statIds(game));
        });
        return stats;
    }

    /** What every variant keeps, since they are counted together under the game. */
    private static Set<String> statIds(Game game) {
        var stats = new TreeSet<String>();
        game.stats().forEach(stat -> stats.add(stat.id()));
        return stats;
    }

    /**
     * Whether the game keeps the stat per course, such as a fastest lap, so it has no amount or board over the whole game, nor over the
     * variants of an arena.
     */
    public boolean perCourse(String gameId, String statId) {
        return stat(gameId, statId).scope() == Stat.Scope.COURSE;
    }

    /** Whether the game has the stat: a board of it, or the loaded game keeps it, as a member of a family too, such as {@code section-7}. */
    public boolean keeps(String gameId, String statId) {
        return boardStats(gameId).contains(statId) || games.get().find(gameId).flatMap(game -> game.stat(statId)).isPresent();
    }

    /** The families of stats the loaded game keeps, by id; none for a game that isn't loaded. */
    public Set<String> statFamilies(String gameId) {
        var families = new TreeSet<String>();
        games.get().find(gameId).ifPresent(game -> game.statFamilies().forEach(family -> families.add(family.id())));
        return families;
    }

    /** The stats the loaded game declares it keeps per course, by id, without its families' members; none for a game that isn't loaded. */
    private Set<String> courseStats(String gameId) {
        var stats = new TreeSet<String>();
        games.get().find(gameId).ifPresent(game -> game.stats().stream().filter(stat -> stat.scope() == Stat.Scope.COURSE).forEach(stat -> stats.add(stat.id())));
        return stats;
    }

    /**
     * The game's stat by its id: as a loaded game declares it, otherwise as storage has it, such as for a game another plugin keeps
     * stats for. It says how its amounts make one and show.
     */
    public Stat stat(String gameId, String statId) {
        return games.get().find(gameId).flatMap(game -> game.stat(statId))
                .or(() -> leaderboards.stat(gameId, statId))
                .orElseGet(() -> new Stat(statId));
    }

    /** Empty for a game that isn't loaded. */
    public Set<String> variantIds(String gameId) {
        return games.get().find(gameId).map(game -> game.variants().keySet()).orElse(Set.of());
    }

    /** The arenas the game has stats on, for any player: an arena counts once a match on it was stored. */
    public Set<String> arenaIds(String gameId) {
        return leaderboards.arenas(gameId);
    }

    public void show(CommandSender sender, Player target, StatsFocus focus) {
        profiles.of(target.getUniqueId()).ifPresentOrElse(
                profile -> show(sender, target.getName(), profile, focus),
                () -> messages.send(sender, "stats.loading", Placeholder.unparsed("player", target.getName())));
    }

    /** @param name of a player online or not, in any case */
    public void show(CommandSender sender, String name, StatsFocus focus) {
        if (!known(sender, focus)) {
            return;
        }
        var online = server.getPlayerExact(name);
        if (online != null && profiles.of(online.getUniqueId()).isPresent()) {
            show(sender, online, focus);
            return;
        }
        profiles.find(name).whenComplete((found, failure) -> {
            if (failure != null) {
                logger.log(Level.SEVERE, "Could not look up the stats of " + name, failure);
                messages.send(sender, "stats.failed");
            } else if (found.isEmpty()) {
                messages.send(sender, "stats.unknown-player", Placeholder.unparsed("player", name));
            } else {
                show(sender, found.get().name(), found.get().profile(), focus);
            }
        });
    }

    /** Whether the game, its arena and its stat are known; tells the sender if not. */
    private boolean known(CommandSender sender, StatsFocus focus) {
        if (focus.game().isEmpty()) {
            return true;
        }
        var gameId = focus.game().get();
        if (!knownGame(sender, gameId) || focus.arena().isPresent() && !knownArena(sender, gameId, focus.arena().get())) {
            return false;
        }
        if (focus.stat().isPresent() && !keeps(gameId, focus.stat().get())) {
            messages.send(sender, "stats.unknown-stat", gameName(gameId), Placeholder.unparsed("stat", focus.stat().get()));
            return false;
        }
        return true;
    }

    /**
     * @param variantId empty for the whole game, its variants added up; for a stat kept per course, the game itself
     * @param arena empty for every arena together
     */
    public void top(CommandSender sender, String gameId, String stat, Optional<String> variantId, Optional<String> arena) {
        if (!knownGame(sender, gameId) || arena.isPresent() && !knownArena(sender, gameId, arena.get())) {
            return;
        }
        var variant = games.get().find(gameId).flatMap(loaded -> loaded.variant(variantId));
        // A game that is only stored has no variants to name, so only the game itself can be asked for.
        if (variantId.isPresent() && variant.isEmpty()) {
            messages.send(sender, "stats.unknown-variant", gameName(gameId), Placeholder.unparsed("variant", variantId.orElseThrow()),
                    Placeholder.unparsed("variants", String.join(", ", variantIds(gameId))));
            return;
        }
        var gameName = variant.map(found -> Placeholder.parsed("game", found.name())).orElseGet(() -> gameName(gameId));
        if (!keeps(gameId, stat)) {
            messages.send(sender, "stats.unknown-stat", gameName, Placeholder.unparsed("stat", stat));
            return;
        }
        if (arena.isEmpty() && perCourse(gameId, stat)) {
            // Without a variant the arenas any of them has a board on, as the hint goes on to the variant.
            var variants = variantId.isPresent() ? List.of(variantId)
                    : Stream.concat(Stream.of(Optional.<String>empty()), variantIds(gameId).stream().map(Optional::of)).toList();
            var arenas = arenaIds(gameId).stream()
                    .filter(on -> variants.stream().anyMatch(each -> !leaderboards.arenaTop(gameId, each, on, stat).isEmpty())).toList();
            messages.send(sender, "stats.arena-stat-top", gameName, Placeholder.component("stat", statName(gameId, stat)),
                    Placeholder.unparsed("command", "/mg leaderboard " + gameId + " " + stat + " arena"),
                    Placeholder.unparsed("arenas", arenas.isEmpty() ? "-" : String.join(", ", arenas)));
            return;
        }
        if (arena.isPresent()) {
            messages.send(sender, "stats.arena-top-header", gameName, Placeholder.component("stat", statName(gameId, stat)),
                    Placeholder.unparsed("arena", arena.get()));
        } else {
            messages.send(sender, "stats.top-header", gameName, Placeholder.component("stat", statName(gameId, stat)));
        }
        var kept = stat(gameId, stat);
        var entries = arena.map(on -> leaderboards.arenaTop(gameId, variantId, on, stat)).orElseGet(() -> leaderboards.top(gameId, variantId, stat));
        if (entries.isEmpty()) {
            messages.send(sender, "stats.top-none");
        }
        for (var position = 0; position < entries.size(); position++) {
            var entry = entries.get(position);
            messages.send(sender, "stats.top-entry", Formatter.number("position", position + 1),
                    entry.name().map(name -> Placeholder.unparsed("player", name))
                            .orElseGet(() -> Placeholder.component("player", messages.render("stats.unknown-name"))),
                    StatText.amount("amount", kept, entry.amount()));
        }
    }

    private void show(CommandSender sender, String name, Profile profile, StatsFocus focus) {
        var player = Placeholder.unparsed("player", name);
        // Checked here, after a lookup, since a reload may have removed the game in the meantime.
        if (focus.game().isPresent() && !knownGame(sender, focus.game().get())) {
            return;
        }
        var only = focus.stat();
        if (focus.game().isPresent() && focus.arena().isPresent()) {
            var id = focus.game().get();
            var arena = focus.arena().get();
            var totals = profile.arena(id, arena);
            messages.send(sender, "stats.arena-header", player, gameName(id), Placeholder.unparsed("arena", arena));
            if (only.isEmpty()) {
                messages.send(sender, "stats.arena-record", totals(totals));
            }
            sendStats(sender, id, totals, only);
            // Without stats kept per course a variant has nothing of its own to show here.
            for (var variant : courseStats(id).isEmpty() && statFamilies(id).isEmpty() ? List.<Optional<String>>of() : profile.variants(id, arena)) {
                var own = profile.arena(id, variant, arena);
                messages.send(sender, "stats.arena-variant", variantName(id, variant), totals(own));
                sendCourseStats(sender, id, own, only);
            }
            return;
        }
        if (focus.game().isPresent()) {
            var id = focus.game().get();
            var game = games.get().find(id);
            var totals = profile.game(id);
            messages.send(sender, "stats.game-header", player, gameName(id));
            if (only.isPresent() && perCourse(id, only.get())) {
                if (profile.arenas(id).isEmpty()) {
                    messages.send(sender, "stats.none");
                }
                sendArenas(sender, name, id, profile, Set.of(only.get()));
                return;
            }
            // A game that is only stored has no record to show until it has been played, as its stats come from another plugin.
            if (only.isEmpty() && (game.isPresent() || totals.played() > 0)) {
                sendRecord(sender, totals, true);
            }
            sendStats(sender, id, totals, only);
            if (only.isEmpty() && game.isPresent() && !game.get().variants().isEmpty()) {
                // shortcut: a variant since removed from the game's file isn't listed, though it still counts in the totals above.
                game.get().all().forEach(variant -> {
                    var played = profile.variant(variant.game(), variant.id());
                    if (played.played() > 0) {
                        messages.send(sender, "stats.variant", Placeholder.parsed("variant", variant.name()));
                        sendRecord(sender, played, false);
                    }
                });
            }
            var courseStats = courseStats(id);
            if (only.isEmpty() && !courseStats.isEmpty() && !profile.arenas(id).isEmpty()) {
                messages.send(sender, "stats.arenas");
                sendArenas(sender, name, id, profile, courseStats);
            }
            return;
        }
        messages.send(sender, "stats.header", player);
        if (profile.games().isEmpty()) {
            messages.send(sender, "stats.none");
        }
        profile.games().forEach(id -> {
            var totals = profile.game(id);
            messages.send(sender, "stats.game-name", gameName(id));
            sendRecord(sender, totals, false);
            var kept = totals.stats().keySet().stream().filter(stat -> !perCourse(id, stat.id())).sorted(Comparator.comparing(Stat::id))
                    .map(stat -> inline(id, stat.id(), totals)).toList();
            if (!kept.isEmpty()) {
                messages.send(sender, "stats.game-stats", Placeholder.component("stats", joined(kept)));
            }
            sendArenas(sender, name, id, profile, courseStats(id));
        });
    }

    /**
     * A line per variant the player played the game in on each arena, with their record there and the stats, which the game keeps per
     * course; a click shows all their stats on that arena. Nothing without stats.
     */
    private void sendArenas(CommandSender sender, String player, String gameId, Profile profile, Set<String> stats) {
        if (stats.isEmpty()) {
            return;
        }
        for (var arena : profile.arenas(gameId)) {
            for (var variant : profile.variants(gameId, arena)) {
                var totals = profile.arena(gameId, variant, arena);
                messages.send(sender, "stats.arena", Placeholder.unparsed("arena", arena), variantName(gameId, variant), totals(totals),
                        Placeholder.component("stats", joined(stats.stream().map(stat -> inline(gameId, stat, totals)).toList())),
                        Placeholder.styling("open", ClickEvent.runCommand("/mg stats " + player + " " + gameId + " arena " + arena)));
            }
        }
    }

    private Component inline(String gameId, String stat, Totals totals) {
        return messages.render("stats.stat-inline", Placeholder.component("stat", statName(gameId, stat)), StatText.amount("amount", stat(gameId, stat), amount(totals, stat)));
    }

    /**
     * The stats kept per course of one variant on an arena, or the one stat only if it is one: a line per stat, then a line per family
     * of stats with every member they have, in order, such as each section of a race's course.
     */
    private void sendCourseStats(CommandSender sender, String gameId, Totals totals, Optional<String> only) {
        var stats = new TreeSet<>(courseStats(gameId));
        totals.stats().keySet().forEach(stat -> stats.add(stat.id()));
        stats.removeIf(stat -> !perCourse(gameId, stat) || only.isPresent() && !only.get().equals(stat));
        var families = games.get().find(gameId).map(Game::statFamilies).orElse(Set.of()).stream().sorted(Comparator.comparing(StatFamily::id)).toList();
        stats.stream().filter(stat -> families.stream().noneMatch(family -> family.number(stat).isPresent())).forEach(stat -> messages.send(sender, "stats.stat",
                Placeholder.component("stat", statName(gameId, stat)), StatText.amount("amount", stat(gameId, stat), amount(totals, stat))));
        for (var family : families) {
            var members = stats.stream().filter(stat -> family.number(stat).isPresent())
                    .sorted(Comparator.comparingInt(stat -> family.number(stat).getAsInt()))
                    .map(stat -> messages.render("stats.family-member", Placeholder.component("stat", statName(gameId, stat)),
                            StatText.amount("amount", stat(gameId, stat), amount(totals, stat))))
                    .toList();
            if (!members.isEmpty()) {
                messages.send(sender, "stats.family", Placeholder.component("stats", joined(members)));
            }
        }
    }

    private Component joined(List<Component> parts) {
        return Component.join(JoinConfiguration.separator(messages.render("stats.separator")), parts);
    }

    /**
     * A line per stat the game keeps or the totals have, or for the one stat only. Not the stats it keeps per course, which only a
     * variant on an arena has.
     */
    private void sendStats(CommandSender sender, String gameId, Totals totals, Optional<String> only) {
        var stats = games.get().find(gameId).map(StatsView::statIds).orElseGet(TreeSet::new);
        totals.stats().keySet().forEach(stat -> stats.add(stat.id()));
        only.ifPresent(stat -> {
            stats.clear();
            stats.add(stat);
        });
        stats.removeIf(stat -> perCourse(gameId, stat));
        stats.forEach(stat -> messages.send(sender, "stats.stat",
                Placeholder.component("stat", statName(gameId, stat)), StatText.amount("amount", stat(gameId, stat), amount(totals, stat))));
    }

    private void sendRecord(CommandSender sender, Totals totals, boolean withLeft) {
        messages.send(sender, "stats.record", totals(totals));
        if (withLeft && totals.left() > 0) {
            messages.send(sender, "stats.left", totals(totals));
        }
    }

    private static long amount(Totals totals, String stat) {
        return switch (stat) {
            case Stat.WINS -> totals.wins();
            case Stat.PLAYED -> totals.played();
            default -> totals.stat(new Stat(stat));
        };
    }

    private static TagResolver totals(Totals totals) {
        var place = totals.averagePlace();
        return TagResolver.resolver(Formatter.number("played", totals.played()), Formatter.number("wins", totals.wins()), Formatter.number("losses", totals.played() - totals.wins()),
                Placeholder.unparsed("place", place.isPresent() ? "%.1f".formatted(place.getAsDouble()) : "-"),
                Formatter.number("left", totals.left()), Formatter.number("minutes", totals.timePlayed().toMinutes()));
    }

    /** A stat's display name; a family member's is its family's, with its number. */
    private Component statName(String gameId, String stat) {
        return games.get().find(gameId).stream().flatMap(game -> game.statFamilies().stream())
                .filter(family -> family.number(stat).isPresent()).findFirst()
                .map(family -> messages.render("stats.name." + family.id(), Formatter.number("number", family.number(stat).getAsInt())))
                .orElseGet(() -> messages.render("stats.name." + stat));
    }

    /** {@code %variant%}: the name of the game itself or its variant, as loaded; the id of one since removed. */
    private TagResolver.Single variantName(String gameId, Optional<String> variant) {
        return games.get().find(gameId).flatMap(game -> game.variant(variant)).map(found -> Placeholder.parsed("variant", found.name()))
                .orElseGet(() -> Placeholder.unparsed("variant", variant.orElse(gameId)));
    }

    private boolean knownGame(CommandSender sender, String gameId) {
        var known = gameIds().contains(gameId);
        if (!known) {
            messages.send(sender, "stats.unknown-game", Placeholder.unparsed("game", gameId));
        }
        return known;
    }

    private boolean knownArena(CommandSender sender, String gameId, String arena) {
        var arenas = arenaIds(gameId);
        var known = arenas.contains(arena);
        if (!known) {
            messages.send(sender, "stats.unknown-arena", gameName(gameId), Placeholder.unparsed("arena", arena),
                    Placeholder.unparsed("arenas", arenas.isEmpty() ? "-" : String.join(", ", arenas)));
        }
        return known;
    }

    /** The name of a loaded game, which may be written in MiniMessage; the id of one that is only stored. */
    private TagResolver.Single gameName(String gameId) {
        return games.get().find(gameId).map(game -> Placeholder.parsed("game", game.name())).orElseGet(() -> Placeholder.unparsed("game", gameId));
    }
}
