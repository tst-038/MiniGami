package io.github.tst_038.minigami.paper.sky;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * The weather a player sees: the sun, or downfall, which falls as snow in a cold biome.
 */
public enum Weather {
    SUN,
    STORM;

    public String configName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static String[] names() {
        return Arrays.stream(values()).map(Weather::configName).toArray(String[]::new);
    }

    /** A name such as {@code storm}; empty for anything else. */
    public static Optional<Weather> parse(String text) {
        for (var weather : values()) {
            if (weather.configName().equals(text)) {
                return Optional.of(weather);
            }
        }
        return Optional.empty();
    }
}
