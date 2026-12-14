package io.github.tst_038.minigami.paper.match;

import io.github.tst_038.minigami.api.ban.MiniGamiPlayerBannedEvent;
import io.github.tst_038.minigami.api.board.MiniGamiBoards;
import io.github.tst_038.minigami.api.command.PlayerTargets;
import io.github.tst_038.minigami.api.message.Messages;
import io.github.tst_038.minigami.core.record.RunRecords;
import io.github.tst_038.minigami.paper.arena.Arena;
import io.github.tst_038.minigami.paper.arena.ArenaMaps;
import io.github.tst_038.minigami.paper.ban.PluginBans;
import io.github.tst_038.minigami.paper.game.Variant;
import io.github.tst_038.minigami.paper.hud.MatchValues;
import io.github.tst_038.minigami.paper.session.PlayerSessions;
import io.github.tst_038.minigami.paper.stats.CourseStats;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.random.RandomGenerator;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import io.github.tst_038.minigami.paper.config.Settings.PlayerColours;

/**
 * The matches on the server, whoever opened them. An arena hosts one match at a time and gets its
 * saved map pasted back after it. Match sources, such as {@link PublicMatches} for {@code /mg join},
 * open matches here and put players in them.
 *
 * <p>Not thread-safe: use it from the server thread only.
 */
public final class RunningMatches implements Listener {

    private final Plugin plugin;
    private final Supplier<Optional<Location>> lobby;
    private final Supplier<PlayerColours> playerColours;
    private final PlayerSessions sessions;
    private final Messages messages;
    private final ActiveMatches matches;
    private final ArenaMaps maps;
    private final MatchValues values;
    private final MiniGamiBoards boards;
    private final PluginBans bans;
    private final RunRecords runs;
    private final CourseStats courseStats;
    private final RandomGenerator random;
    /** Per arena id, its match from opening until its scope has closed. */
    private final Map<String, LiveMatch> byArena = new LinkedHashMap<>();

    /**
     * @param lobby the lobby currently set
     * @param playerColours where matches show team colours, as currently set; a match keeps what it opened with
     */
    public RunningMatches(Plugin plugin, Supplier<Optional<Location>> lobby, Supplier<PlayerColours> playerColours, PlayerSessions sessions, Messages messages,
            ActiveMatches matches, ArenaMaps maps, MatchValues values, MiniGamiBoards boards, PluginBans bans, RunRecords runs, CourseStats courseStats,
            RandomGenerator random) {
        this.plugin = plugin;
        this.runs = runs;
        this.courseStats = courseStats;
        this.random = random;
        this.bans = bans;
        this.lobby = lobby;
        this.playerColours = playerColours;
        this.sessions = sessions;
        this.messages = messages;
        this.matches = matches;
        this.maps = maps;
        this.values = values;
        this.boards = boards;
    }

    /**
     * Opens a match of the variant in a free arena, chosen as the variant's arena-pick says, waiting for players.
     *
     * @return empty if every arena of the variant is in use or being reset
     */
    public Optional<LiveMatch> open(Variant variant, Opening opening) {
        return variant.arenaPick().pick(variant.arenas(), this::isFree, random).map(arena -> host(variant, arena, opening));
    }

    /**
     * Opens a match of the variant in this arena, waiting for players.
     *
     * @throws IllegalArgumentException if the arena isn't one of the variant's
     * @return empty if the arena is in use or being reset
     */
    public Optional<LiveMatch> open(Variant variant, Arena arena, Opening opening) {
        if (!variant.arenas().contains(arena)) {
            throw new IllegalArgumentException("Arena " + arena.id() + " is not one of " + variant.key() + "'s arenas");
        }
        if (!isFree(arena)) {
            return Optional.empty();
        }
        return Optional.of(host(variant, arena, opening));
    }

    private boolean isFree(Arena arena) {
        return !byArena.containsKey(arena.id()) && !maps.isResetting(arena.id());
    }

    private LiveMatch host(Variant variant, Arena arena, Opening opening) {
        var match = new LiveMatch(plugin, variant, arena, opening, lobby.get(), playerColours.get(), sessions, messages, values, maps, boards, runs, courseStats);
        // Registered first so they run last, once the match has let go of the arena and its players.
        match.match().scope().register(() -> byArena.remove(arena.id(), match));
        match.match().scope().register(() -> maps.reset(arena, Optional.empty()));
        try {
            maps.setUp(arena);
            match.start();
        } catch (RuntimeException e) {
            match.match().dispose();
            throw e;
        }
        matches.add(match.match());
        byArena.put(arena.id(), match);
        return match;
    }

    public boolean isArenaInUse(String arenaId) {
        return running().stream().anyMatch(match -> match.arena().id().equals(arenaId));
    }

    public boolean isGameInUse(String gameId) {
        return running().stream().anyMatch(match -> match.variant().game().equals(gameId));
    }

    /** The player leaves their match, or hears they are in none. */
    public void leave(Player player) {
        find(player.getUniqueId()).ifPresentOrElse(match -> match.leave(player), () -> messages.send(player, "leave.not-in-match"));
    }

    /** Staff take players out of their matches. */
    public void leave(CommandSender by, List<Player> players) {
        PlayerTargets.each(messages, by, players, (feedback, player) -> {
            var playerTag = Placeholder.component("player", player.name());
            var left = find(player.getUniqueId()).filter(match -> match.leave(player)).isPresent();
            messages.send(feedback, left ? "leave.removed" : "leave.other-not-in-match", playerTag);
            return left;
        }, "players.none", "leave.removed-several");
    }

    /** Starts the sender's own match, or else the first one waiting for players. */
    public void forceStart(CommandSender sender) {
        var own = sender instanceof Player player ? find(player.getUniqueId()) : Optional.<LiveMatch>empty();
        var match = own.or(() -> running().stream().filter(LiveMatch::isJoinable).findFirst())
                .filter(candidate -> candidate.isJoinable() && candidate.match().roster().size() > 0);
        if (match.isEmpty()) {
            messages.send(sender, "start.nothing-to-start");
            return;
        }
        match.get().forceStart();
        messages.send(sender, "start.started");
    }

    /** The plugin version, what is running, and how many listeners the plugin has, to spot leaks after matches end. */
    public void debug(CommandSender sender) {
        messages.send(sender, "debug.summary", Placeholder.unparsed("version", plugin.getPluginMeta().getVersion()),
                Formatter.number("matches", matches.all().size()),
                Formatter.number("listeners", HandlerList.getRegisteredListeners(plugin).size()),
                Formatter.number("snapshots", sessions.pending()));
        for (var live : running()) {
            var match = live.match();
            messages.send(sender, "debug.match",
                    Placeholder.unparsed("gametype", live.variant().gametype().id()),
                    Placeholder.unparsed("game", live.variant().key()),
                    Placeholder.unparsed("arena", live.arena().id()),
                    Placeholder.unparsed("phase", match.currentPhase().map(phase -> phase.id()).orElse("-")),
                    Formatter.number("members", live.members().size()),
                    Formatter.number("alive", match.roster().alive().size()),
                    Formatter.number("tick", match.clock().elapsedTicks()));
        }
    }

    /**
     * A player who quits leaves their match, or is away from it if the game gives them time to come back. Bukkit saves the player after this event, so their restored state is
     * what gets saved.
     */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        find(event.getPlayer().getUniqueId()).ifPresent(match -> match.quit(event.getPlayer()));
    }

    /**
     * A participant who quit with time to come back is put back in their match, and taken out at once if they were banned from
     * it meanwhile, which gives them their own state back.
     */
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        var player = event.getPlayer();
        running().stream().filter(match -> match.isAway(player.getUniqueId())).findFirst().ifPresent(match -> {
            try {
                match.rejoin(player);
                if (bans.keepsOut(player, player, match.banScopes())) {
                    match.leave(player);
                }
            } catch (IllegalStateException e) {
                plugin.getLogger().log(Level.WARNING, player.getName() + " could not be brought back into their match", e);
                messages.send(player, "join.failed", Placeholder.component("player", player.name()));
            }
        });
    }

    /** A player banned from the match they are in leaves it. */
    @EventHandler
    public void onBanned(MiniGamiPlayerBannedEvent event) {
        var ban = event.getBan();
        event.getPlayer().ifPresent(player -> find(player.getUniqueId())
                .filter(match -> match.banScopes().stream().anyMatch(ban::covers)).ifPresent(match -> match.leave(player)));
    }

    /** The matches that haven't finished, oldest first. */
    Collection<LiveMatch> running() {
        return byArena.values().stream().filter(match -> !match.match().isFinished()).toList();
    }

    /** The match the player is in. */
    public Optional<LiveMatch> find(UUID id) {
        return running().stream().filter(match -> match.isMember(id)).findFirst();
    }
}
