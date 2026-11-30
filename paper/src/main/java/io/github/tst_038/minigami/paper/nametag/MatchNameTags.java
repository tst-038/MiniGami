package io.github.tst_038.minigami.paper.nametag;

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent;
import io.github.tst_038.minigami.core.nametag.NameTags;
import io.github.tst_038.minigami.core.nametag.TagVisibility;
import io.github.tst_038.minigami.core.scope.Scope;
import io.papermc.paper.event.player.PlayerTrackEntityEvent;
import io.papermc.paper.event.player.PlayerUntrackEntityEvent;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffectType;

/**
 * A match's name tags: one on each player the match says wears one, shown to each viewer {@link TagVisibility} lets see it,
 * and only while the viewer's client knows the player, so a tag never floats where its player is hidden, as from a vanish
 * plugin. Everything is driven by events; nothing runs per tick, as the client moves a tag with its player itself.
 *
 * <p>Viewers are anyone on the server, not only the match's players, so the listeners are its own rather than the match
 * context's. They and every tag go with the match's scope.
 *
 * <p>A player with a passenger can't be teleported to another world, so whoever moves a wearer there takes the tag off
 * first with {@link #detach}; it comes back once they arrive.
 */
public final class MatchNameTags {

    /**
     * What a player wears while the match gives them a tag.
     *
     * @param team their team in the match
     * @param rule who sees the tags of the team
     * @param name the text, in the team colour
     */
    public record Wearing(String team, NameTags rule, Component name) {
    }

    private final Plugin plugin;
    private final Scope scope;
    private final Function<UUID, Optional<Wearing>> wearing;
    private final Function<UUID, Optional<String>> teams;
    private final Map<UUID, NameTag> tags = new HashMap<>();
    /** The owner of each display, to know one of ours when it is dismounted. */
    private final Map<UUID, UUID> owners = new HashMap<>();
    /** Players whose tag is being made again right now, so a display removed as it is made doesn't start another. */
    private final Set<UUID> rebuilding = new HashSet<>();

    /**
     * @param scope the match's; the tags and listeners go with it
     * @param wearing what a player wears now; empty for one who wears no tag, such as someone out, waiting to respawn or outside the match
     * @param teams a viewer's team in this match; empty for anyone outside it
     */
    public MatchNameTags(Plugin plugin, Scope scope, Function<UUID, Optional<Wearing>> wearing, Function<UUID, Optional<String>> teams) {
        this.plugin = plugin;
        this.scope = scope;
        this.wearing = wearing;
        this.teams = teams;
    }

    public void start() {
        on(PlayerTrackEntityEvent.class, EventPriority.MONITOR, event -> {
            if (event.getEntity() instanceof Player owner) {
                var tag = tags.get(owner.getUniqueId());
                if (tag != null) {
                    show(tag, event.getPlayer(), isSpectator(event.getPlayer().getGameMode()));
                }
            }
        });
        on(PlayerUntrackEntityEvent.class, EventPriority.MONITOR, event -> {
            var tag = tags.get(event.getEntity().getUniqueId());
            if (tag != null) {
                tag.show(plugin, event.getPlayer(), false);
            }
        });
        on(PlayerToggleSneakEvent.class, EventPriority.MONITOR, event -> restate(event.getPlayer(), event.isSneaking(), isInvisible(event.getPlayer())));
        on(EntityPotionEffectEvent.class, EventPriority.MONITOR, event -> {
            if (event.getEntity() instanceof Player player && PotionEffectType.INVISIBILITY.equals(event.getModifiedType())) {
                // Asked before the effect changes, so the new state comes from the event.
                var invisible = switch (event.getAction()) {
                    case ADDED, CHANGED -> true;
                    case REMOVED, CLEARED -> false;
                };
                restate(player, player.isSneaking(), invisible);
            }
        });
        on(PlayerGameModeChangeEvent.class, EventPriority.MONITOR, event -> update(event.getPlayer(), event.getNewGameMode()));
        on(PlayerDeathEvent.class, EventPriority.MONITOR, event -> detach(event.getEntity().getUniqueId()));
        on(PlayerPostRespawnEvent.class, EventPriority.MONITOR, event -> update(event.getPlayer()));
        on(PlayerChangedWorldEvent.class, EventPriority.MONITOR, event -> update(event.getPlayer()));
        // Our display stays on its player: a plugin that ejects passengers, or /ride, doesn't get to take it off.
        on(EntityDismountEvent.class, EventPriority.HIGHEST, event -> {
            if (event.isCancellable() && keeps(event)) {
                event.setCancelled(true);
            }
        });
        // The two below never add or remove a passenger: vanilla may be ejecting this player's passengers by index right now.
        // A display someone else removed (/kill, another plugin) is made again next tick. Ours are no longer in owners by then.
        on(EntityRemoveEvent.class, EventPriority.MONITOR, event -> {
            var owner = owners.get(event.getEntity().getUniqueId());
            if (owner == null) {
                return;
            }
            var tag = forget(owner);
            var player = plugin.getServer().getPlayer(owner);
            var again = player != null && rebuilds(event.getCause(), rebuilding.contains(owner));
            if (player != null && !again && rebuilds(event.getCause(), false)) {
                plugin.getLogger().warning("The name tag of " + player.getName() + " was removed (" + event.getCause()
                        + ") while it was being made again, so they have none for now; another plugin removes text displays as they appear");
            }
            nextTick(() -> {
                tag.remove();
                if (again && player.isConnected()) {
                    rebuilding.add(owner);
                    try {
                        update(player);
                    } finally {
                        rebuilding.remove(owner);
                    }
                }
            });
        });
        // One that comes off anyway, as its player leaves the world, is removed rather than left floating.
        on(EntityDismountEvent.class, EventPriority.MONITOR, event -> {
            var owner = owners.get(event.getEntity().getUniqueId());
            if (owner != null) {
                nextTick(forget(owner)::remove);
            }
        });
    }

    /**
     * Whether a tag whose display someone else removed is made again. Not when its chunk or its player's connection goes: the
     * world is unloading there, and the player's own events bring the tag back when they return. Nor when it is removed while
     * it is being made again, which would make it again without end.
     *
     * @param rebuilding whether this player's tag is being made again further up the same call
     */
    static boolean rebuilds(EntityRemoveEvent.Cause cause, boolean rebuilding) {
        return !rebuilding && cause != EntityRemoveEvent.Cause.UNLOAD && cause != EntityRemoveEvent.Cause.PLAYER_QUIT;
    }

    /** Removal clears a display's validity before it is dismounted, so our own removals pass, as do those of a player leaving or dying. */
    private boolean keeps(EntityDismountEvent event) {
        var owner = owners.get(event.getEntity().getUniqueId());
        return owner != null && event.getEntity().isValid() && event.getDismounted() instanceof Player player && player.getUniqueId().equals(owner)
                && player.isValid() && player.isConnected();
    }

    /** Puts the tag on the player, changes it, or takes it off, as the match says now; and shows them the tags they may see. */
    public void update(Player player) {
        update(player, player.getGameMode());
    }

    /** @param mode the game mode the player has, or is about to get */
    private void update(Player player, GameMode mode) {
        if (scope.isClosed()) {
            return;
        }
        var id = player.getUniqueId();
        var wears = isSpectator(mode) || player.isDead() ? Optional.<Wearing>empty() : wearing.apply(id);
        if (wears.isEmpty()) {
            detach(id);
        } else {
            wear(player, wears.get());
        }
        var spectator = isSpectator(mode);
        for (var tag : List.copyOf(tags.values())) {
            var owner = plugin.getServer().getPlayer(tag.owner());
            if (owner != null && owner.isTrackedBy(player)) {
                show(tag, player, spectator);
            }
        }
    }

    private void wear(Player player, Wearing wears) {
        var id = player.getUniqueId();
        var state = new TagVisibility.Owner(id, wears.team(), wears.rule(), isInvisible(player), player.isSneaking());
        var tag = tags.get(id);
        if (tag != null && tag.isOn(player)) {
            tag.update(wears.name(), state);
        } else {
            detach(id);
            var attached = NameTag.attach(player, wears.name(), state, scope);
            if (attached.isEmpty()) {
                return;
            }
            tag = attached.get();
            tags.put(id, tag);
            for (var display : tag.displays()) {
                owners.put(display, id);
            }
        }
        showToTrackers(player, tag);
    }

    /** Takes the player's tag off, if they wear one. */
    public void detach(UUID id) {
        var tag = forget(id);
        if (tag != null) {
            tag.remove();
        }
    }

    /** Lets go of the player's tag without touching its displays; null if they wear none. */
    private NameTag forget(UUID id) {
        var tag = tags.remove(id);
        if (tag != null) {
            tag.displays().forEach(owners::remove);
        }
        return tag;
    }

    /** Not on the match clock: that one pauses, and the displays mustn't stay behind meanwhile. */
    private void nextTick(Runnable action) {
        plugin.getServer().getGlobalRegionScheduler().execute(plugin, action);
    }

    /** The owner started or stopped sneaking or being invisible. */
    private void restate(Player owner, boolean sneaking, boolean invisible) {
        var tag = tags.get(owner.getUniqueId());
        if (tag == null) {
            return;
        }
        var state = tag.state();
        tag.update(tag.name(), new TagVisibility.Owner(state.id(), state.team(), state.rule(), invisible, sneaking));
        showToTrackers(owner, tag);
    }

    private void showToTrackers(Player owner, NameTag tag) {
        for (var viewer : owner.getTrackedBy()) {
            show(tag, viewer, isSpectator(viewer.getGameMode()));
        }
    }

    private void show(NameTag tag, Player viewer, boolean spectator) {
        var seen = new TagVisibility.Viewer(viewer.getUniqueId(), teams.apply(viewer.getUniqueId()), spectator);
        tag.show(plugin, viewer, TagVisibility.sees(seen, tag.state()));
    }

    private static boolean isSpectator(GameMode mode) {
        return mode == GameMode.SPECTATOR;
    }

    private static boolean isInvisible(Player player) {
        return player.hasPotionEffect(PotionEffectType.INVISIBILITY);
    }

    private <E extends Event> void on(Class<E> type, EventPriority priority, Consumer<? super E> handler) {
        var listener = new Listener() {};
        plugin.getServer().getPluginManager().registerEvent(type, listener, priority, (ignored, event) -> {
            if (type.isInstance(event)) {
                handler.accept(type.cast(event));
            }
        }, plugin, true);
        scope.register(() -> HandlerList.unregisterAll(listener));
    }
}
