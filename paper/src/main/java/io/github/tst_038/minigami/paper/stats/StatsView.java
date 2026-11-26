package io.github.tst_038.minigami.paper.stats;

import io.github.tst_038.minigami.api.message.Messages;
import io.github.tst_038.minigami.api.registry.IdRegistry;
import io.github.tst_038.minigami.core.stat.Stat;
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
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Shows a player's stats, per game or for one game and its variants, and the leaderboards. A player online comes
 * from the profile cache; anyone else is looked up by name in the background. A stat's display
 * name is the message {@code stats.name.<stat>}.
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
        game.all().forEach(variant -> variant.stats().forEach(stat -> stats.add(stat.id())));
        return stats;
    }

    /**
     * The game's stat by its id: as a loaded game declares it, otherwise as storage has it, such as for a game another plugin keeps
     * stats for. It says how its amounts make one and show.
     */
    public Stat stat(String gameId, String statId) {
        return games.get().find(gameId).stream().flatMap(game -> game.all().stream()).flatMap(variant -> variant.stats().stream())
                .filter(stat -> stat.id().equals(statId)).findFirst()
                .or(() -> leaderboards.stat(gameId, statId))
                .orElseGet(() -> new Stat(statId));
    }

    /** Empty for a game that isn't loaded. */
    public Set<String> variantIds(String gameId) {
        return games.get().find(gameId).map(game -> game.variants().keySet()).orElse(Set.of());
    }

    /** @param gameId empty for the totals of every game they played */
    public void show(CommandSender sender, Player target, Optional<String> gameId) {
        show(sender, target, gameId, Optional.empty());
    }

    /** @param stat empty for all of them; only with a game */
    public void show(CommandSender sender, Player target, Optional<String> gameId, Optional<String> stat) {
        profiles.of(target.getUniqueId()).ifPresentOrElse(
                profile -> show(sender, target.getName(), profile, gameId, stat),
                () -> messages.send(sender, "stats.loading", Placeholder.unparsed("player", target.getName())));
    }

    /** @param name of a player online or not, in any case */
    public void show(CommandSender sender, String name, Optional<String> gameId) {
        show(sender, name, gameId, Optional.empty());
    }

    /** @param stat empty for all of them; only with a game */
    public void show(CommandSender sender, String name, Optional<String> gameId, Optional<String> stat) {
        if (gameId.isPresent() && !knownGame(sender, gameId.get())) {
            return;
        }
        if (stat.isPresent() && !boardStats(gameId.orElseThrow()).contains(stat.get())) {
            messages.send(sender, "stats.unknown-stat", gameName(gameId.get()), Placeholder.unparsed("stat", stat.get()));
            return;
        }
        var online = server.getPlayerExact(name);
        if (online != null && profiles.of(online.getUniqueId()).isPresent()) {
            show(sender, online, gameId, stat);
            return;
        }
        profiles.find(name).whenComplete((found, failure) -> {
            if (failure != null) {
                logger.log(Level.SEVERE, "Could not look up the stats of " + name, failure);
                messages.send(sender, "stats.failed");
            } else if (found.isEmpty()) {
                messages.send(sender, "stats.unknown-player", Placeholder.unparsed("player", name));
            } else {
                show(sender, found.get().name(), found.get().profile(), gameId, stat);
            }
        });
    }

    /** @param variantId empty for the whole game, its variants added up */
    public void top(CommandSender sender, String gameId, String stat, Optional<String> variantId) {
        if (!knownGame(sender, gameId)) {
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
        if (!boardStats(gameId).contains(stat)) {
            messages.send(sender, "stats.unknown-stat", gameName, Placeholder.unparsed("stat", stat));
            return;
        }
        messages.send(sender, "stats.top-header", gameName, Placeholder.component("stat", statName(stat)));
        var kept = stat(gameId, stat);
        var entries = leaderboards.top(gameId, variantId, stat);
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

    private void show(CommandSender sender, String name, Profile profile, Optional<String> gameId, Optional<String> only) {
        var player = Placeholder.unparsed("player", name);
        // Checked here, after a lookup, since a reload may have removed the game in the meantime.
        if (gameId.isPresent() && !knownGame(sender, gameId.get())) {
            return;
        }
        if (gameId.isPresent()) {
            var id = gameId.get();
            var game = games.get().find(id);
            var totals = profile.game(id);
            messages.send(sender, "stats.game-header", player, gameName(id));
            // A game that is only stored has no record to show until it has been played, as its stats come from another plugin.
            if (only.isEmpty() && (game.isPresent() || totals.played() > 0)) {
                sendRecord(sender, totals, true);
            }
            var stats = game.map(StatsView::statIds).orElseGet(TreeSet::new);
            totals.stats().keySet().forEach(stat -> stats.add(stat.id()));
            only.ifPresent(stat -> {
                stats.clear();
                stats.add(stat);
            });
            stats.forEach(stat -> messages.send(sender, "stats.stat",
                    Placeholder.component("stat", statName(stat)), StatText.amount("amount", stat(id, stat), amount(totals, stat))));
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
            var kept = totals.stats().keySet().stream().sorted(Comparator.comparing(Stat::id)).map(stat -> messages.render("stats.stat-inline",
                    Placeholder.component("stat", statName(stat.id())), StatText.amount("amount", stat, totals.stat(stat)))).toList();
            if (!kept.isEmpty()) {
                messages.send(sender, "stats.game-stats", Placeholder.component("stats", Component.join(JoinConfiguration.separator(messages.render("stats.separator")), kept)));
            }
        });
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

    private Component statName(String stat) {
        return messages.render("stats.name." + stat);
    }

    private boolean knownGame(CommandSender sender, String gameId) {
        var known = gameIds().contains(gameId);
        if (!known) {
            messages.send(sender, "stats.unknown-game", Placeholder.unparsed("game", gameId));
        }
        return known;
    }

    /** The name of a loaded game, which may be written in MiniMessage; the id of one that is only stored. */
    private TagResolver.Single gameName(String gameId) {
        return games.get().find(gameId).map(game -> Placeholder.parsed("game", game.name())).orElseGet(() -> Placeholder.unparsed("game", gameId));
    }
}
