package io.github.tst_038.minigami.paper.sky;

import java.util.Arrays;
import java.util.Locale;
import java.util.OptionalInt;

/** Times of day by name, in ticks: vanilla's {@code /time set} names, and Bedrock's sunrise and sunset. */
public enum TimeOfDay {
    DAY(1000),
    NOON(6000),
    SUNSET(12000),
    NIGHT(13000),
    MIDNIGHT(18000),
    SUNRISE(23000);

    /** Ticks in a Minecraft day; a time of day is below it. */
    public static final int TICKS_PER_DAY = 24000;

    private final int ticks;

    TimeOfDay(int ticks) {
        this.ticks = ticks;
    }

    public int ticks() {
        return ticks;
    }

    public String configName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Every name, in the order of the day. */
    public static String[] names() {
        return Arrays.stream(values()).map(TimeOfDay::configName).toArray(String[]::new);
    }

    /** A name such as {@code night}, or ticks from 0 to 23999; empty for anything else. */
    public static OptionalInt parse(String text) {
        for (var time : values()) {
            if (time.configName().equals(text)) {
                return OptionalInt.of(time.ticks);
            }
        }
        try {
            var ticks = Integer.parseInt(text);
            return ticks >= 0 && ticks < TICKS_PER_DAY ? OptionalInt.of(ticks) : OptionalInt.empty();
        } catch (NumberFormatException e) {
            return OptionalInt.empty();
        }
    }
}
