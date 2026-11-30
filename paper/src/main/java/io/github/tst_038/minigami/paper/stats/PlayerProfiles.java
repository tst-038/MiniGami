package io.github.tst_038.minigami.paper.stats;

import io.github.tst_038.minigami.core.stat.Period;
import io.github.tst_038.minigami.core.stat.Stat;
import io.github.tst_038.minigami.paper.stats.Profile.ArenaId;
import io.github.tst_038.minigami.paper.stats.Profile.VariantId;
import io.github.tst_038.minigami.core.storage.Storage;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * The profiles of the players online, loaded from storage in the background when they join and
 * dropped when they quit, so showing stats never waits on the database. Each has a profile per {@link Period}; the ones of a week
 * or month count the days from its first up to today, so they are loaded again when the date changes. Also remembers the name
 * each player joined with, so offline players can be found by name. Used on the server thread; {@link #of} on any.
 */
public final class PlayerProfiles implements Listener {

    /** A player found by name, with the name as they last joined with it. */
    public record Named(UUID id, String name, Profile profile) {
    }

    private final Storage storage;
    private final Executor serverThread;
    private final Clock clock;
    private final Logger logger;
    /** Who a load is for; a load that finishes after they quit is thrown away. */
    private final Set<UUID> online = new HashSet<>();
    private final Map<UUID, Map<Period, Profile>> profiles = new ConcurrentHashMap<>();

    public PlayerProfiles(Storage storage, Executor serverThread, Clock clock, Logger logger) {
        this.storage = storage;
        this.serverThread = serverThread;
        this.clock = clock;
        this.logger = logger;
    }

    /** Their profile of all time; empty while it is still loading, or if it couldn't be. */
    public Optional<Profile> of(UUID id) {
        return of(id, Period.ALL_TIME);
    }

    /** Empty while it is still loading, or if it couldn't be. */
    public Optional<Profile> of(UUID id, Period period) {
        return Optional.ofNullable(profiles.get(id)).map(byPeriod -> byPeriod.get(period));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        join(event.getPlayer().getUniqueId(), event.getPlayer().getName());
    }

    /** Remembers their name and loads their profile. */
    public void join(UUID id, String name) {
        var seen = clock.millis();
        storage.submit(connection -> {
            saveName(connection, id, name, seen);
            return null;
        }).exceptionally(failure -> {
            logger.log(Level.SEVERE, "Could not save the name of " + id, failure);
            return null;
        });
        load(id);
    }

    /**
     * Looks a player up by the name they last joined with, in any case, and reads their profile;
     * completes on the server thread. Empty if nobody joined with that name.
     */
    public CompletableFuture<Optional<Named>> find(String name) {
        return storage.submit(connection -> {
            var found = findName(connection, name);
            return found.isEmpty() ? Optional.<Named>empty()
                    : Optional.of(new Named(found.get().id(), found.get().name(), read(connection, found.get().id())));
        }).thenApplyAsync(found -> found, serverThread);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        forget(event.getPlayer().getUniqueId());
    }

    void forget(UUID id) {
        online.remove(id);
        profiles.remove(id);
    }

    /**
     * Loads the player's profile again, replacing the one in the cache when done. Storage runs its
     * work in order, so a load asked for after a write sees it.
     */
    void load(UUID id) {
        online.add(id);
        storage.submit(connection -> readAll(connection, id)).whenCompleteAsync((profile, failure) -> {
            if (failure != null) {
                logger.log(Level.SEVERE, "Could not load the stats of " + id, failure);
            } else if (online.contains(id)) {
                profiles.put(id, profile);
            }
        }, serverThread);
    }

    /** Reloads those of the players who are online. */
    void reload(Set<UUID> ids) {
        ids.stream().filter(online::contains).forEach(this::load);
    }

    /** Reloads every player who is online; the week and month of each change with the date. */
    public void reloadOnline() {
        reload(Set.copyOf(online));
    }

    private record NameRow(UUID id, String name) {
    }

    private static void saveName(Connection connection, UUID id, String name, long seen) throws SQLException {
        try (var update = connection.prepareStatement("UPDATE player_names SET name = ?, name_key = ?, seen_at = ? WHERE player = ?")) {
            update.setString(1, name);
            update.setString(2, name.toLowerCase(Locale.ROOT));
            update.setLong(3, seen);
            update.setString(4, id.toString());
            if (update.executeUpdate() > 0) {
                return;
            }
        }
        try (var insert = connection.prepareStatement("INSERT INTO player_names (player, name, name_key, seen_at) VALUES (?, ?, ?, ?)")) {
            insert.setString(1, id.toString());
            insert.setString(2, name);
            insert.setString(3, name.toLowerCase(Locale.ROOT));
            insert.setLong(4, seen);
            insert.executeUpdate();
        }
    }

    private static Optional<NameRow> findName(Connection connection, String name) throws SQLException {
        try (var select = connection.prepareStatement("SELECT player, name FROM player_names WHERE name_key = ? ORDER BY seen_at DESC")) {
            select.setString(1, name.toLowerCase(Locale.ROOT));
            try (var rows = select.executeQuery()) {
                return rows.next() ? Optional.of(new NameRow(UUID.fromString(rows.getString(1)), rows.getString(2))) : Optional.empty();
            }
        }
    }

    private static VariantId variantId(String game, String variant) {
        return new VariantId(game, variant.isEmpty() ? Optional.empty() : Optional.of(variant));
    }

    /** A profile per period, all read as of the same day. */
    private Map<Period, Profile> readAll(Connection connection, UUID id) throws SQLException {
        var today = LocalDate.now(clock);
        var all = new EnumMap<Period, Profile>(Period.class);
        for (var period : Period.values()) {
            var first = period.firstDay(today);
            all.put(period, first.isPresent() ? read(connection, id, first.get()) : read(connection, id));
        }
        return all;
    }

    /**
     * What they did from that day on, made one from the days the way each stat combines. Only played, wins and the stats are kept per
     * day, so the places, the matches left and the time played are 0 in it.
     */
    private static Profile read(Connection connection, UUID id, LocalDate first) throws SQLException {
        var amounts = new HashMap<VariantId, Map<Stat, Long>>();
        try (var select = connection.prepareStatement("SELECT game, variant, stat, aggregate, unit, " + StatRows.COMBINED_AMOUNT
                + " FROM player_daily_stats WHERE player = ? AND day >= ? GROUP BY game, variant, stat, aggregate, unit")) {
            select.setString(1, id.toString());
            select.setLong(2, first.toEpochDay());
            try (var rows = select.executeQuery()) {
                while (rows.next()) {
                    amounts.computeIfAbsent(variantId(rows.getString(1), rows.getString(2)), key -> new HashMap<>())
                            .put(StatRows.stat(rows.getString(3), rows.getString(4), rows.getString(5)), rows.getLong(6));
                }
            }
        }
        var byVariant = new HashMap<VariantId, Totals>();
        amounts.forEach((key, byStat) -> byVariant.put(key, ofStats(byStat)));
        return new Profile(byVariant, Map.of());
    }

    /**
     * Totals from rows that keep played and wins as stats, as the days and arenas do: the places, the matches left and the time
     * played are 0 in them.
     */
    private static Totals ofStats(Map<Stat, Long> byStat) {
        var stats = new HashMap<Stat, Long>();
        byStat.forEach((stat, amount) -> {
            if (amount > 0 && !stat.keptByMiniGami()) {
                stats.put(stat, amount);
            }
        });
        return new Totals(byStat.getOrDefault(new Stat(Stat.PLAYED), 0L), byStat.getOrDefault(new Stat(Stat.WINS), 0L), 0, 0, 0,
                Duration.ZERO, stats);
    }

    private static Map<ArenaId, Totals> readArenas(Connection connection, UUID id) throws SQLException {
        var amounts = new HashMap<ArenaId, Map<Stat, Long>>();
        try (var select = connection.prepareStatement("SELECT game, variant, arena, stat, aggregate, unit, amount FROM player_arena_stats WHERE player = ?")) {
            select.setString(1, id.toString());
            try (var rows = select.executeQuery()) {
                while (rows.next()) {
                    amounts.computeIfAbsent(new ArenaId(variantId(rows.getString(1), rows.getString(2)), rows.getString(3)), key -> new HashMap<>())
                            .put(StatRows.stat(rows.getString(4), rows.getString(5), rows.getString(6)), rows.getLong(7));
                }
            }
        }
        var byArena = new HashMap<ArenaId, Totals>();
        amounts.forEach((key, byStat) -> byArena.put(key, ofStats(byStat)));
        return byArena;
    }

    private static Profile read(Connection connection, UUID id) throws SQLException {
        var stats = new HashMap<VariantId, Map<Stat, Long>>();
        try (var select = connection.prepareStatement("SELECT game, variant, stat, aggregate, unit, amount FROM player_stat_totals WHERE player = ?")) {
            select.setString(1, id.toString());
            try (var rows = select.executeQuery()) {
                while (rows.next()) {
                    stats.computeIfAbsent(variantId(rows.getString(1), rows.getString(2)), key -> new HashMap<>())
                            .put(StatRows.stat(rows.getString(3), rows.getString(4), rows.getString(5)), rows.getLong(6));
                }
            }
        }
        var byVariant = new HashMap<VariantId, Totals>();
        try (var select = connection.prepareStatement(
                "SELECT game, variant, played, wins, placed, place_sum, left_matches, seconds_played FROM player_totals WHERE player = ?")) {
            select.setString(1, id.toString());
            try (var rows = select.executeQuery()) {
                while (rows.next()) {
                    var key = variantId(rows.getString(1), rows.getString(2));
                    byVariant.put(key, new Totals(rows.getLong(3), rows.getLong(4), rows.getLong(5), rows.getLong(6), rows.getLong(7),
                            Duration.ofSeconds(rows.getLong(8)), stats.getOrDefault(key, Map.of())));
                }
            }
        }
        // Stats can exist without a match record, from an admin edit for instance: they still show, on totals of nothing played.
        stats.forEach((key, amounts) -> byVariant.computeIfAbsent(key, ignored -> new Totals(0, 0, 0, 0, 0, Duration.ZERO, amounts)));
        return new Profile(byVariant, readArenas(connection, id));
    }
}
