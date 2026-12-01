package io.github.tst_038.minigami.paper.sky;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Random;
import java.util.UUID;
import org.bukkit.Server;
import org.bukkit.WeatherType;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

class SkyTest {

    /** A player's own view of the sky, as the server keeps it; {@code online} decides whether the server finds them. */
    private static final class View {
        long offset;
        boolean relative = true;
        WeatherType weather;
        boolean online = true;
        int timeSets;
        int weatherSets;
        int weatherResets;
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
                    timeSets++;
                    yield null;
                }
                case "getPlayerWeather" -> weather;
                case "setPlayerWeather" -> {
                    weather = (WeatherType) args[0];
                    weatherSets++;
                    yield null;
                }
                case "resetPlayerWeather" -> {
                    weather = null;
                    weatherResets++;
                    yield null;
                }
                default -> throw new UnsupportedOperationException(method.getName());
            });
        }
    }

    @Test
    void showsAFixedTimeAndGivesBackTheWorldsTime() throws Exception {
        var view = new View();

        var restore = new Sky(OptionalInt.of(18000), Optional.empty()).show(view.player);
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

        new Sky(OptionalInt.of(13000), Optional.empty()).show(fixed.player).close();
        new Sky(OptionalInt.of(13000), Optional.empty()).show(ahead.player).close();

        assertEquals(6000, fixed.offset);
        assertEquals(false, fixed.relative);
        assertEquals(3000, ahead.offset);
        assertTrue(ahead.relative);
    }

    @Test
    void showsStormAndGivesBackTheWorldsWeather() throws Exception {
        var view = new View();

        var restore = new Sky(OptionalInt.empty(), Optional.of(Weather.STORM)).show(view.player);
        assertEquals(WeatherType.DOWNFALL, view.weather);
        restore.close();
        assertNull(view.weather);
        assertEquals(1, view.weatherResets);
    }

    @Test
    void givesBackAWeatherAnotherPluginSet() throws Exception {
        var view = new View();
        view.weather = WeatherType.CLEAR;

        new Sky(OptionalInt.empty(), Optional.of(Weather.STORM)).show(view.player).close();

        assertEquals(WeatherType.CLEAR, view.weather);
        assertEquals(0, view.weatherResets);
    }

    @Test
    void sunShowsClear() throws Exception {
        var view = new View();
        view.weather = WeatherType.DOWNFALL;

        new Sky(OptionalInt.empty(), Optional.of(Weather.SUN)).show(view.player).close();

        assertEquals(WeatherType.DOWNFALL, view.weather);
    }

    @Test
    void aTimeOnlySkyLeavesTheWeatherAlone() throws Exception {
        var view = new View();
        view.weather = WeatherType.CLEAR;
        var sky = new Sky(OptionalInt.of(18000), Optional.empty());

        sky.show(view.player).close();
        sky.apply(view.player);

        assertEquals(WeatherType.CLEAR, view.weather);
        assertEquals(0, view.weatherSets);
        assertEquals(0, view.weatherResets);
    }

    @Test
    void aWeatherOnlySkyLeavesTheTimeAlone() throws Exception {
        var view = new View();
        view.offset = 6000;
        var sky = new Sky(OptionalInt.empty(), Optional.of(Weather.STORM));

        sky.show(view.player).close();
        sky.apply(view.player);

        assertEquals(6000, view.offset);
        assertEquals(0, view.timeSets);
    }

    @Test
    void givesBackOnlyOnceSoALaterShowIsNotUndone() throws Exception {
        var view = new View();
        var sky = new Sky(OptionalInt.of(13000), Optional.of(Weather.STORM));

        var first = sky.show(view.player);
        first.close();
        var second = sky.show(view.player);
        // The match scope closes the first restore again at the end.
        first.close();
        assertEquals(13000, view.offset);
        assertEquals(WeatherType.DOWNFALL, view.weather);
        second.close();
        assertEquals(0, view.offset);
        assertNull(view.weather);
    }

    @Test
    void anOfflinePlayerIsLeftAlone() throws Exception {
        var view = new View();
        var restore = new Sky(OptionalInt.of(13000), Optional.of(Weather.STORM)).show(view.player);
        view.online = false;

        restore.close();

        assertEquals(13000, view.offset);
        assertEquals(WeatherType.DOWNFALL, view.weather);
        assertEquals(1, view.timeSets);
        assertEquals(1, view.weatherSets);
    }

    @Test
    void theWorldsSkyChangesNothing() throws Exception {
        var view = new View();
        view.offset = 6000;
        view.weather = WeatherType.CLEAR;

        Sky.WORLDS.show(view.player).close();
        Sky.WORLDS.apply(view.player);

        assertEquals(6000, view.offset);
        assertEquals(WeatherType.CLEAR, view.weather);
        assertEquals(0, view.timeSets);
        assertEquals(0, view.weatherSets);
    }

    @Test
    void aMatchRollsOnlyTheListedTimes() {
        var choices = new SkyChoices(List.of(1000, 13000, 18000), List.of());
        var random = new Random(1);
        var rolled = new HashSet<Integer>();
        for (int i = 0; i < 200; i++) {
            rolled.add(choices.roll(random).time().orElseThrow());
        }
        assertEquals(new HashSet<>(choices.times()), rolled);
        assertEquals(Sky.WORLDS, SkyChoices.WORLDS.roll(random));
    }

    @Test
    void aMatchRollsOnlyTheListedWeathers() {
        var choices = new SkyChoices(List.of(1000), List.of(Weather.SUN, Weather.STORM));
        var random = new Random(1);
        var rolled = new HashSet<Weather>();
        for (int i = 0; i < 200; i++) {
            var sky = choices.roll(random);
            assertEquals(OptionalInt.of(1000), sky.time());
            rolled.add(sky.weather().orElseThrow());
        }
        assertEquals(new HashSet<>(choices.weathers()), rolled);
    }

    @Test
    void eachListIsRolledOnItsOwn() {
        var random = new Random(2);

        var time = new SkyChoices(List.of(1000, 18000), List.of()).roll(random);
        assertTrue(time.weather().isEmpty());
        assertTrue(List.of(1000, 18000).contains(time.time().orElseThrow()));

        var weather = new SkyChoices(List.of(), List.of(Weather.STORM)).roll(random);
        assertTrue(weather.time().isEmpty());
        assertEquals(Optional.of(Weather.STORM), weather.weather());
    }

    @Test
    void namesAreTheTwoWeathers() {
        assertArrayEquals(new String[] {"sun", "storm"}, Weather.names());
        assertEquals(Optional.of(Weather.SUN), Weather.parse("sun"));
        assertEquals(Optional.of(Weather.STORM), Weather.parse("storm"));
        assertEquals(Optional.empty(), Weather.parse("Sun"));
        assertEquals(Optional.empty(), Weather.parse("thunder"));
        assertEquals(Optional.empty(), Weather.parse(""));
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
