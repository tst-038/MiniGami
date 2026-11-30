package io.github.tst_038.minigami.paper.nametag;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent;
import io.github.tst_038.minigami.core.nametag.NameTags;
import io.github.tst_038.minigami.core.scope.Scope;
import io.papermc.paper.threadedregions.scheduler.GlobalRegionScheduler;
import java.lang.reflect.Proxy;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.EventException;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.entity.EntityRemoveEvent.Cause;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.EventExecutor;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MatchNameTagsTest {

    @Test
    void aDisplayKilledOrRemovedBySomeoneElseIsMadeAgain() {
        assertTrue(MatchNameTags.rebuilds(Cause.DEATH, false));
        assertTrue(MatchNameTags.rebuilds(Cause.PLUGIN, false));
        assertTrue(MatchNameTags.rebuilds(Cause.DISCARD, false));
        assertTrue(MatchNameTags.rebuilds(Cause.OUT_OF_WORLD, false));
    }

    @Test
    void notWhenItsChunkUnloadsOrItsPlayerQuits() {
        assertFalse(MatchNameTags.rebuilds(Cause.UNLOAD, false));
        assertFalse(MatchNameTags.rebuilds(Cause.PLAYER_QUIT, false));
        var others = EnumSet.allOf(Cause.class);
        others.removeAll(EnumSet.of(Cause.UNLOAD, Cause.PLAYER_QUIT));
        assertEquals(Arrays.stream(Cause.values()).filter(cause -> MatchNameTags.rebuilds(cause, false)).toList(), others.stream().toList());
    }

    @Test
    void neverWhileTheSamePlayersTagIsBeingMadeAgain() {
        for (var cause : Cause.values()) {
            assertFalse(MatchNameTags.rebuilds(cause, true), cause.name());
        }
    }

    private final FakeServer server = new FakeServer();
    private final Scope scope = new Scope();
    private final MatchNameTags tags = new MatchNameTags(server.plugin, scope,
            id -> Optional.of(new MatchNameTags.Wearing("red", NameTags.EVERYONE, Component.text("name"))), id -> Optional.of("red"));

    @AfterEach
    void close() {
        scope.close();
    }

    /** The production crash: a player kicked for flying, as anyone who quits or times out, has their passengers ejected by index. */
    @Test
    void aPlayerWhoDisconnectsLetsGoOfTheTagWithoutChangingThePassengersBeingEjected() {
        var player = server.join(UUID.randomUUID());
        tags.start();
        tags.update(player.player());
        var displays = player.passengers();
        assertEquals(2, displays.size());

        // Kicks, time-outs and plain quits all go through ServerPlayer.disconnect, which ejects before PlayerQuitEvent.
        assertDoesNotThrow(() -> server.disconnect(player));

        assertEquals(List.of(), server.mutationsWhileEjecting);
        assertEquals(List.of(), player.passengers());
        server.tick();
        assertTrue(displays.stream().allMatch(display -> display.removed), "no display is left floating");
    }

    @Test
    void aDisplayAnotherPluginRemovesAsItIsEjectedDoesNotTakeItsSiblingWithIt() {
        var player = server.join(UUID.randomUUID());
        tags.start();
        tags.update(player.player());
        var displays = player.passengers();
        server.alsoOnDismount = event -> server.body(event.getEntity()).remove(Cause.PLUGIN);

        assertDoesNotThrow(() -> server.disconnect(player));

        assertEquals(List.of(), server.mutationsWhileEjecting);
        server.tick();
        assertTrue(displays.stream().allMatch(display -> display.removed));
    }

    @Test
    void aPlayerWhoRejoinsBeforeTheOldTagIsGoneKeepsTheNewOne() {
        var id = UUID.randomUUID();
        var first = server.join(id);
        tags.start();
        tags.update(first.player());
        var old = first.passengers();
        server.disconnect(first);

        var second = server.join(id);
        tags.update(second.player());
        var fresh = second.passengers();
        server.tick();

        assertTrue(old.stream().allMatch(display -> display.removed));
        assertEquals(2, fresh.size());
        assertEquals(fresh, second.passengers());
        assertTrue(fresh.stream().noneMatch(display -> display.removed));
    }

    @Test
    void aDismountTheTagCancelsKeepsItOn() {
        var player = server.join(UUID.randomUUID());
        tags.start();
        tags.update(player.player());
        var displays = player.passengers();

        player.eject();
        server.tick();

        assertEquals(displays, player.passengers());
        assertTrue(displays.stream().noneMatch(display -> display.removed));
    }

    @Test
    void aKilledDisplayIsReplacedOnTheNextTick() {
        var player = server.join(UUID.randomUUID());
        tags.start();
        tags.update(player.player());
        var displays = player.passengers();

        displays.getFirst().remove(Cause.DEATH);

        assertEquals(List.of(displays.getLast()), player.passengers(), "nothing else changes while the display is being removed");
        server.tick();
        assertTrue(displays.stream().allMatch(display -> display.removed));
        assertEquals(2, player.passengers().size());
        assertTrue(player.passengers().stream().noneMatch(displays::contains));
    }

    @Test
    void theTagComesOffOnDeathAndBackOnRespawn() {
        var player = server.join(UUID.randomUUID());
        tags.start();
        tags.update(player.player());
        var displays = player.passengers();

        player.dead = true;
        server.fire(new PlayerDeathEvent(player.player(), server.fake(DamageSource.class, (method, args) -> null), new ArrayList<>(), 0,
                Component.empty(), true));
        assertTrue(displays.stream().allMatch(display -> display.removed));
        assertEquals(List.of(), player.passengers());

        player.dead = false;
        server.fire(new PlayerPostRespawnEvent(player.player(), player.location(), false, false, false, PlayerRespawnEvent.RespawnReason.DEATH));
        assertEquals(2, player.passengers().size());
    }

    @Test
    void theTagComesBackInTheNewWorld() {
        var player = server.join(UUID.randomUUID());
        tags.start();
        tags.update(player.player());
        var from = player.world;

        tags.detach(player.id);
        player.world = server.world();
        server.fire(new PlayerChangedWorldEvent(player.player(), from));

        assertEquals(2, player.passengers().size());
        assertTrue(player.passengers().stream().allMatch(display -> display.world == player.world));
    }

    /**
     * Just enough of a server for the name tags: events by priority, a next-tick queue, and entities that ride each other the way
     * vanilla's do. A passenger list is replaced, never changed, and ejecting reads it by index on every step, as vanilla does.
     */
    private static final class FakeServer {

        private record Handler(Class<?> type, EventPriority priority, Listener listener, EventExecutor executor, boolean ignoreCancelled) {
        }

        interface Answer {
            Object answer(String method, Object[] args);
        }

        private final List<Handler> handlers = new ArrayList<>();
        private final Queue<Runnable> nextTick = new ArrayDeque<>();
        private final Map<UUID, Body> online = new HashMap<>();
        private final Map<Object, Body> bodies = new HashMap<>();
        final List<String> mutationsWhileEjecting = new ArrayList<>();
        /** Another plugin's dismount listener, at HIGH. */
        Consumer<EntityDismountEvent> alsoOnDismount = event -> {};
        final Plugin plugin;

        FakeServer() {
            var pluginManager = fake(PluginManager.class, (method, args) -> {
                if (method.equals("registerEvent")) {
                    handlers.add(new Handler((Class<?>) args[0], (EventPriority) args[2], (Listener) args[1], (EventExecutor) args[3], (Boolean) args[5]));
                }
                return null;
            });
            var scheduler = fake(GlobalRegionScheduler.class, (method, args) -> {
                if (method.equals("execute")) {
                    nextTick.add((Runnable) args[1]);
                    return null;
                }
                throw new UnsupportedOperationException(method);
            });
            var bukkit = fake(Server.class, (method, args) -> switch (method) {
                case "getPluginManager" -> pluginManager;
                case "getGlobalRegionScheduler" -> scheduler;
                case "getPlayer" -> Optional.ofNullable(online.get((UUID) args[0])).map(Body::player).orElse(null);
                default -> throw new UnsupportedOperationException(method);
            });
            plugin = fake(Plugin.class, (method, args) -> switch (method) {
                case "getServer" -> bukkit;
                case "getLogger" -> Logger.getLogger("MatchNameTagsTest");
                default -> throw new UnsupportedOperationException(method);
            });
        }

        Body join(UUID id) {
            var body = new Body(id, world());
            body.proxy = fake(Player.class, body::player);
            bodies.put(body.proxy, body);
            online.put(id, body);
            return body;
        }

        /** ServerPlayer.disconnect: marks the player disconnected, then ejects its passengers; it leaves the world afterwards. */
        void disconnect(Body player) {
            player.connected = false;
            player.eject();
            player.removed = true;
            online.remove(player.id);
        }

        void tick() {
            var due = new ArrayList<>(nextTick);
            nextTick.clear();
            due.forEach(Runnable::run);
        }

        Body body(Entity entity) {
            return bodies.get(entity);
        }

        World world() {
            var world = new World[1];
            world[0] = fake(World.class, (method, args) -> {
                if (!method.equals("spawn")) {
                    throw new UnsupportedOperationException(method);
                }
                var display = new Body(UUID.randomUUID(), world[0]);
                display.proxy = fake(TextDisplay.class, display::display);
                bodies.put(display.proxy, display);
                @SuppressWarnings("unchecked")
                var made = (Consumer<Object>) args[2];
                made.accept(display.proxy);
                return display.proxy;
            });
            return world[0];
        }

        void fire(Event event) {
            for (var priority : EventPriority.values()) {
                for (var handler : List.copyOf(handlers)) {
                    if (handler.priority() == priority && handler.type().isInstance(event)
                            && !(handler.ignoreCancelled() && event instanceof Cancellable cancellable && cancellable.isCancelled())) {
                        try {
                            handler.executor().execute(handler.listener(), event);
                        } catch (EventException e) {
                            throw new IllegalStateException(e);
                        }
                    }
                }
                if (priority == EventPriority.HIGH && event instanceof EntityDismountEvent dismount && !dismount.isCancelled()) {
                    alsoOnDismount.accept(dismount);
                }
            }
        }

        <T> T fake(Class<T> type, Answer answer) {
            return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, (self, method, args) -> switch (method.getName()) {
                case "hashCode" -> System.identityHashCode(self);
                case "equals" -> self == args[0];
                case "toString" -> type.getSimpleName();
                default -> answer.answer(method.getName(), args == null ? new Object[0] : args);
            }));
        }

        /** A player or a display. */
        final class Body {

            final UUID id;
            World world;
            Object proxy;
            Body vehicle;
            List<Body> passengers = List.of();
            boolean removed;
            boolean connected = true;
            boolean dead;
            Component text = Component.empty();
            /** The passenger an eject is dismounting now, if one runs. */
            private Body ejecting;

            Body(UUID id, World world) {
                this.id = id;
                this.world = world;
            }

            Player player() {
                return (Player) proxy;
            }

            List<Body> passengers() {
                return passengers;
            }

            Location location() {
                return new Location(world, 0, 64, 0);
            }

            /** Entity.ejectPassengers in Paper 26.3: by index, last first, reading the list again on every step. */
            void eject() {
                for (int i = passengers.size() - 1; i >= 0; i--) {
                    ejecting = passengers.get(i);
                    ejecting.stopRiding();
                }
                ejecting = null;
            }

            /** Entity.removeVehicle: lets go of the vehicle first, and takes it back if the vehicle keeps it. */
            void stopRiding() {
                if (vehicle != null) {
                    var was = vehicle;
                    vehicle = null;
                    if (!was.removePassenger(this)) {
                        vehicle = was;
                    }
                }
            }

            /** Entity.removePassenger: the event comes before the list changes, and only while the vehicle is in the world. */
            private boolean removePassenger(Body passenger) {
                if (!removed) {
                    var event = new EntityDismountEvent((Entity) passenger.proxy, (Entity) proxy, true);
                    fire(event);
                    if (event.isCancelled()) {
                        return false;
                    }
                }
                if (ejecting != null && ejecting != passenger) {
                    mutationsWhileEjecting.add("removed another passenger while ejecting");
                }
                passengers = passengers.stream().filter(other -> other != passenger).toList();
                return true;
            }

            private boolean addPassenger(Body passenger) {
                if (passenger.vehicle != null) {
                    return false;
                }
                if (ejecting != null) {
                    mutationsWhileEjecting.add("added a passenger while ejecting");
                }
                passenger.vehicle = this;
                var more = new ArrayList<>(passengers);
                more.add(passenger);
                passengers = List.copyOf(more);
                return true;
            }

            /** Entity.setRemoved: the event first, then it is no longer valid, then it lets go of its vehicle. */
            void remove(Cause cause) {
                if (removed) {
                    throw new IllegalStateException("removed twice");
                }
                fire(new EntityRemoveEvent((Entity) proxy, cause));
                removed = true;
                stopRiding();
            }

            private Object player(String method, Object[] args) {
                return switch (method) {
                    case "getUniqueId" -> id;
                    case "getName" -> "player";
                    case "getGameMode" -> GameMode.SURVIVAL;
                    case "isDead" -> dead;
                    case "isValid" -> !removed;
                    case "isConnected" -> connected;
                    case "getLocation" -> location();
                    case "getWorld" -> world;
                    case "hasPotionEffect", "isSneaking", "isTrackedBy" -> false;
                    case "getTrackedBy" -> Set.of();
                    case "addPassenger" -> addPassenger(body((Entity) args[0]));
                    case "eject" -> {
                        eject();
                        yield true;
                    }
                    default -> throw new UnsupportedOperationException(method);
                };
            }

            private Object display(String method, Object[] args) {
                return switch (method) {
                    case "getUniqueId" -> id;
                    case "isValid" -> !removed;
                    case "isDead" -> removed;
                    case "getVehicle" -> vehicle == null ? null : vehicle.proxy;
                    case "getWorld" -> world;
                    case "text" -> {
                        if (args.length == 0) {
                            yield text;
                        }
                        text = (Component) args[0];
                        yield null;
                    }
                    case "remove" -> {
                        remove(Cause.PLUGIN);
                        yield null;
                    }
                    default -> {
                        if (!method.startsWith("set")) {
                            throw new UnsupportedOperationException(method);
                        }
                        yield null;
                    }
                };
            }
        }
    }
}
