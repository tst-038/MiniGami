package io.github.tst_038.minigami.paper.sky;

import java.util.ArrayList;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.WeatherType;
import org.bukkit.entity.Player;

/**
 * What the players of one match see of the sky, whatever the world shows everyone else. Only their own view
 * changes, never the world, so an arena can share its world with others.
 *
 * @param time a fixed time of day in ticks; empty: the world's own
 * @param weather a fixed weather; empty: the world's own
 */
public record Sky(OptionalInt time, Optional<Weather> weather) {

    /** The world's own sky. */
    public static final Sky WORLDS = new Sky(OptionalInt.empty(), Optional.empty());

    private static final SkyPart<PlayerTime> TIME = new SkyPart<>(
            player -> new PlayerTime(player.getPlayerTimeOffset(), player.isPlayerTimeRelative()),
            (player, value) -> player.setPlayerTime(value.offset(), false),
            (player, value) -> player.setPlayerTime(value.offset(), value.relative()));

    private static final SkyPart<WeatherType> WEATHER = new SkyPart<>(
            Player::getPlayerWeather,
            Player::setPlayerWeather,
            (player, value) -> {
                if (value == null) {
                    player.resetPlayerWeather();
                } else {
                    player.setPlayerWeather(value);
                }
            });

    /**
     * Shows it to the player and returns what gives them back the view they had before, such as a time or weather
     * another plugin set for them. That runs once, and only if they are online then: a new login shows the
     * world's own sky anyway.
     */
    public AutoCloseable show(Player player) {
        var restores = new ArrayList<AutoCloseable>(2);
        time.ifPresent(ticks -> restores.add(TIME.show(player, new PlayerTime(ticks, false))));
        weather.ifPresent(value -> restores.add(WEATHER.show(player, viewed(value))));
        if (restores.isEmpty()) {
            return () -> { };
        }
        var open = new AtomicBoolean(true);
        return () -> {
            if (open.getAndSet(false)) {
                for (var restore : restores) {
                    restore.close();
                }
            }
        };
    }

    /** Shows it again to a player it is already {@link #show shown} to, such as after a respawn. */
    public void apply(Player player) {
        time.ifPresent(ticks -> player.setPlayerTime(ticks, false));
        weather.ifPresent(value -> player.setPlayerWeather(viewed(value)));
    }

    private static WeatherType viewed(Weather weather) {
        return switch (weather) {
            case SUN -> WeatherType.CLEAR;
            case STORM -> WeatherType.DOWNFALL;
        };
    }

    private record PlayerTime(long offset, boolean relative) {
    }
}
