package io.github.tst_038.minigami.paper.sky;

import io.github.tst_038.minigami.api.config.ConfigReader;
import io.github.tst_038.minigami.api.config.setting.Kind;
import io.github.tst_038.minigami.api.config.setting.Setting;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.random.RandomGenerator;

/**
 * The skies a game's matches may show, from its {@code daytime} and {@code weather} keys: {@code daytime: night} or
 * {@code daytime: [day, sunset, 18000]}, and {@code weather: storm} or {@code weather: [sun, storm]}. Each match
 * rolls one, which all its players see.
 *
 * @param times times of day in ticks, each from 0 to 23999; empty: the world's own
 * @param weathers weathers; empty: the world's own
 */
public record SkyChoices(List<Integer> times, List<Weather> weathers) {

    /** Every match shows the world's own sky. */
    public static final SkyChoices WORLDS = new SkyChoices(List.of(), List.of());

    public static final Setting<List<String>> DAYTIME = Setting.of("daytime", Kind.stringsOrOne().offering(TimeOfDay.names()),
            "the time of day players see, fixed; with a list, one of them at random per match; a name ("
                    + String.join(", ", TimeOfDay.names()) + ") or ticks from 0 to 23999. Only their view changes, never the world's time."
                    + " Left out or [], the world's time").orElse(List.of());

    public static final Setting<List<String>> WEATHER = Setting.of("weather", Kind.stringsOrOne().offering(Weather.names()),
            "the weather players see, fixed; with a list, one of them at random per match; one of ("
                    + String.join(", ", Weather.names()) + "). Only their view changes, never the world's weather."
                    + " Left out or [], the world's weather").orElse(List.of());

    public SkyChoices {
        times = List.copyOf(times);
        weathers = List.copyOf(weathers);
    }

    /** Reads {@code daytime} and {@code weather}; a value that is no time of day or weather is a problem and left out. */
    public static SkyChoices read(ConfigReader config) {
        var times = new ArrayList<Integer>();
        for (var text : config.read(DAYTIME)) {
            TimeOfDay.parse(text).ifPresentOrElse(times::add, () -> config.problem(DAYTIME.key(),
                    "unknown time of day '" + text + "'; use ticks from 0 to " + (TimeOfDay.TICKS_PER_DAY - 1) + " or one of: " + String.join(", ", TimeOfDay.names())));
        }
        var weathers = new ArrayList<Weather>();
        for (var text : config.read(WEATHER)) {
            Weather.parse(text).ifPresentOrElse(weathers::add, () -> config.problem(WEATHER.key(),
                    "unknown weather '" + text + "'; use one of: " + String.join(", ", Weather.names())));
        }
        return new SkyChoices(times, weathers);
    }

    /** The sky of one match. */
    public Sky roll(RandomGenerator random) {
        var time = times.isEmpty() ? OptionalInt.empty() : OptionalInt.of(times.get(random.nextInt(times.size())));
        var weather = weathers.isEmpty() ? Optional.<Weather>empty() : Optional.of(weathers.get(random.nextInt(weathers.size())));
        return new Sky(time, weather);
    }
}
