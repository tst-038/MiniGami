package io.github.tst_038.minigami.paper.permission;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.TreeMap;
import java.util.TreeSet;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.PluginManager;

/**
 * Who may play: {@code minigami.play.<game>} per game and {@code minigami.play.<game>.<variant>} per
 * variant, all children of {@code minigami.play.*}; {@code minigami.night.join.<night>} per game night,
 * children of {@code minigami.night.join}; and {@code minigami.schedule.join.<schedule>} per schedule,
 * children of {@code minigami.schedule.join}.
 *
 * <p>Each game node is a child of {@code minigami.play.*}, and each variant node is a child of its own
 * game's node. Everyone has them all until a permissions plugin takes them away; denying a game node
 * also denies its variants through child expansion, while denying a single variant leaves its game and
 * the other variants playable. The game itself counts as a variant and uses the game's own node, so
 * playing it needs {@code minigami.play.<game>}.
 *
 * <p>Games, nights and schedules come and go with the config, so their permissions are registered here
 * rather than in the plugin file; registered, they default to true like the rest. Use it from the server
 * thread only.
 */
public final class PlayPermissions {

    public static final String ALL_GAMES = "minigami.play.*";
    public static final String NIGHTS = "minigami.night.join";
    public static final String SCHEDULES = "minigami.schedule.join";

    private static final String GAMES_PREFIX = "minigami.play.";

    private final PluginManager plugins;
    private final Map<String, Permission> registered = new HashMap<>();

    public PlayPermissions(PluginManager plugins) {
        this.plugins = plugins;
    }

    public static String of(String gameId) {
        return GAMES_PREFIX + gameId;
    }

    /** @param variantId empty for the game itself, which uses the game's node */
    public static String of(String gameId, Optional<String> variantId) {
        return variantId.map(variant -> of(gameId) + "." + variant).orElseGet(() -> of(gameId));
    }

    public static String night(String nightId) {
        return NIGHTS + "." + nightId;
    }

    public static String schedule(String scheduleId) {
        return SCHEDULES + "." + scheduleId;
    }

    /** Registers the nodes of every loaded game and its variants, and drops those no longer loaded. */
    public void sync(Map<String, ? extends Collection<String>> variantIdsByGame) {
        var wanted = new LinkedHashMap<String, Node>();
        gameTree(variantIdsByGame).forEach((name, parent) -> wanted.put(name, new Node(parent, describe(name))));
        register(GAMES_PREFIX, wanted);
    }

    /** As {@link #sync}, for game nights. */
    public void syncNights(Collection<String> nightIds) {
        var wanted = new LinkedHashMap<String, Node>();
        new TreeSet<>(nightIds).forEach(id -> wanted.put(night(id), new Node(NIGHTS, "Join the game night " + id)));
        register(NIGHTS + ".", wanted);
    }

    /** As {@link #sync}, for schedules. */
    public void syncSchedules(Collection<String> scheduleIds) {
        var wanted = new LinkedHashMap<String, Node>();
        new TreeSet<>(scheduleIds).forEach(id -> wanted.put(schedule(id), new Node(SCHEDULES, "Hear and join the games of the schedule " + id)));
        register(SCHEDULES + ".", wanted);
    }

    /**
     * Each game's node (parent {@link #ALL_GAMES}), followed directly by its variants' nodes (parent =
     * the game's node), as node name to parent name.
     */
    static SequencedMap<String, String> gameTree(Map<String, ? extends Collection<String>> variantsByGame) {
        var tree = new LinkedHashMap<String, String>();
        new TreeMap<>(variantsByGame).forEach((game, variants) -> {
            var gameNode = of(game);
            tree.put(gameNode, ALL_GAMES);
            new TreeSet<>(variants).forEach(variant -> tree.put(of(game, Optional.of(variant)), gameNode));
        });
        return tree;
    }

    private static String describe(String name) {
        var gameName = name.substring(GAMES_PREFIX.length());
        var dot = gameName.indexOf('.');
        if (dot < 0) {
            return "Join " + gameName + " and its variants";
        }
        return "Join the variant " + gameName.substring(dot + 1) + " of " + gameName.substring(0, dot);
    }

    private void register(String prefix, SequencedMap<String, Node> wanted) {
        var lost = new LinkedHashSet<Permission>();
        for (String gone : List.copyOf(registered.keySet())) {
            if (!gone.startsWith(prefix) || wanted.containsKey(gone)) {
                continue;
            }
            var parent = registered.remove(gone);
            plugins.removePermission(gone);
            if (parent != null) {
                parent.getChildren().remove(gone);
                lost.add(parent);
            }
        }
        Permission root = wanted.isEmpty() ? null : plugins.getPermission(wanted.firstEntry().getValue().parent());
        for (var entry : wanted.entrySet()) {
            var name = entry.getKey();
            if (registered.containsKey(name)) {
                continue;
            }
            var node = entry.getValue();
            var parent = plugins.getPermission(node.parent());
            var permission = new Permission(name, node.description(), PermissionDefault.TRUE);
            plugins.addPermission(permission);
            permission.addParent(parent, true);
            registered.put(name, parent);
        }
        if (root != null) {
            root.recalculatePermissibles();
        }
        lost.forEach(Permission::recalculatePermissibles);
    }

    private record Node(String parent, String description) {
    }
}
