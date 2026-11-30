package io.github.tst_038.minigami.paper.sky;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Random;
import java.util.UUID;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

class SkyTest {

    /** A player's own view of the time, as the server keeps it; {@code online} decides whether the server finds them. */
    private static final class View {
        long offset;
        boolean relative = true;
        boolean online = true;
        int sets;
        Player player;

        View() {
            var id = UUID.randomUUID();
            var server = (Server) Proxy.newProxyInstance(Server.class.getClassLoader(), new Class<?>[] {Server.class},
                    (self, method, args) -> method.getName().equals("getPlayer") && args[0].equals(id) && online ? player : null);
            player = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[] {Player.class}, (self, method, args) -> switch (method.getName()) {
                case "getUniqueId" -> id;
                case "getServer" -> server;
                case "getPlayerTimeOffset" -> offset;
                case "isPlayerTimeRelative" -> relative;
                case "setPlayerTime" -> {
                    offset = (long) args[0];
                    relative = (boolean) args[1];
                    sets++;
                    yield null;
                }
                default -> throw new UnsupportedOperationException(method.getName());
            });
        }
    }

    @Test
    void showsAFixedTimeAndGivesBackTheWorldsTime() throws Exception {
        var view = new View();

        var restore = new Sky(OptionalInt.of(18000)).show(view.player);
        assertEquals(18000, view.offset);
        assertEquals(false, view.relative);
        restore.close();
        assertEquals(0, view.offset);
        assertTrue(view.relative);
    }

    @Test
    void givesBackATimeAnotherPluginSet() throws Exception {
        var fixed = new View();
        fixed.offset = 6000;
        fixed.relative = false;
        var ahead = new View();
        ahead.offset = 3000;

        new Sky(OptionalInt.of(13000)).show(fixed.player).close();
        new Sky(OptionalInt.of(13000)).show(ahead.player).close();

        assertEquals(6000, fixed.offset);
        assertEquals(false, fixed.relative);
        assertEquals(3000, ahead.offset);
        assertTrue(ahead.relative);
    }

    @Test
    void givesBackOnlyOnceSoALaterShowIsNotUndone() throws Exception {
        var view = new View();
        var sky = new Sky(OptionalInt.of(13000));

        var first = sky.show(view.player);
        first.close();
        var second = sky.show(view.player);
        // The match scope closes the first restore again at the end.
        first.close();
        assertEquals(13000, view.offset);
        second.close();
        assertEquals(0, view.offset);
    }

    @Test
    void anOfflinePlayerIsLeftAlone() throws Exception {
        var view = new View();
        var restore = new Sky(OptionalInt.of(13000)).show(view.player);
        view.online = false;

        restore.close();

        assertEquals(1, view.sets);
    }

    @Test
    void theWorldsSkyChangesNothing() throws Exception {
        var view = new View();

        Sky.WORLDS.show(view.player).close();
        Sky.WORLDS.apply(view.player);

        assertEquals(0, view.sets);
    }

    @Test
    void aMatchRollsOnlyTheListedTimes() {
        var choices = new SkyChoices(List.of(1000, 13000, 18000));
        var random = new Random(1);
        var rolled = new HashSet<Integer>();
        for (int i = 0; i < 200; i++) {
            rolled.add(choices.roll(random).time().orElseThrow());
        }
        assertEquals(new HashSet<>(choices.times()), rolled);
        assertEquals(Sky.WORLDS, SkyChoices.WORLDS.roll(random));
    }

    @Test
    void namesAndTicksAreTimesOfDay() {
        assertEquals(OptionalInt.of(1000), TimeOfDay.parse("day"));
        assertEquals(OptionalInt.of(23000), TimeOfDay.parse("sunrise"));
        assertEquals(OptionalInt.of(0), TimeOfDay.parse("0"));
        assertEquals(OptionalInt.of(23999), TimeOfDay.parse("23999"));
        assertEquals(OptionalInt.empty(), TimeOfDay.parse("24000"));
        assertEquals(OptionalInt.empty(), TimeOfDay.parse("-1"));
        assertEquals(OptionalInt.empty(), TimeOfDay.parse("Day"));
        assertEquals(OptionalInt.empty(), TimeOfDay.parse("dusk"));
    }
}
