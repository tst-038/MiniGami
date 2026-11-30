package io.github.tst_038.minigami.paper.stats;

import io.github.tst_038.minigami.core.stat.Period;
import io.github.tst_038.minigami.core.stat.Stat;
import java.util.Optional;
import java.util.UUID;

/**
 * Stats as placeholder text, read from the cached leaderboards and profiles so it never waits on
 * the database. Ids never hold an underscore, so it splits the parts:
 * <ul>
 * <li>{@code top_<game>[_<variant>]_<stat>_<place>_name} and {@code …_value}: a place on a leaderboard</li>
 * <li>{@code stat_<game>[_<variant>]_<stat>}: the viewer's own amount; {@code wins} and {@code played} work too</li>
 * </ul>
 * A leading {@code weekly_} or {@code monthly_} makes either form count this week or this month only, such as
 * {@code weekly_top_<game>_<stat>_<place>_name} and {@code monthly_stat_<game>_<stat>}. A leading {@code arena_<arena>_} instead
 * makes either form count that arena only, of all time, such as {@code arena_<arena>_top_<game>_<stat>_<place>_value}.
 * Without a variant the game's variants are added up. A stat the game keeps per course, such as a fastest lap, only has the
 * {@code arena_<arena>_} forms, without one it isn't ours, and there it is never added up: without a variant it is the game's own,
 * such as {@code arena_<arena>_stat_<game>_section-2}, with one the variant's. Any thread.
 */
public final class StatPlaceholders {

    private static final String WEEKLY = "weekly_";
    private static final String MONTHLY = "monthly_";
    private static final String ARENA = "arena_";

    private final Leaderboards leaderboards;
    private final PlayerProfiles profiles;

    public StatPlaceholders(Leaderboards leaderboards, PlayerProfiles profiles) {
        this.leaderboards = leaderboards;
        this.profiles = profiles;
    }

    /**
     * @param viewer who the text is for; empty if nobody in particular
     * @return {@code null} if it isn't one of ours, so it stays visible as typed; empty text for a place nobody has
     *     or a profile still loading
     */
    public String resolve(Optional<UUID> viewer, String params) {
        var period = Period.ALL_TIME;
        Optional<String> arena = Optional.empty();
        if (params.startsWith(ARENA)) {
            var end = params.indexOf('_', ARENA.length());
            if (end < 0) {
                return null;
            }
            arena = Optional.of(params.substring(ARENA.length(), end));
            params = params.substring(end + 1);
        } else if (params.startsWith(WEEKLY)) {
            period = Period.WEEK;
            params = params.substring(WEEKLY.length());
        } else if (params.startsWith(MONTHLY)) {
            period = Period.MONTH;
            params = params.substring(MONTHLY.length());
        }
        var parts = params.split("_", -1);
        if (parts[0].equals("top") && (parts.length == 5 || parts.length == 6)) {
            return top(period, arena, parts);
        }
        if (parts[0].equals("stat") && (parts.length == 3 || parts.length == 4)) {
            return own(viewer, period, arena, parts);
        }
        return null;
    }

    private String top(Period period, Optional<String> arena, String[] parts) {
        var length = parts.length;
        var field = parts[length - 1];
        int place;
        try {
            place = Integer.parseInt(parts[length - 2]);
        } catch (NumberFormatException e) {
            return null;
        }
        if (place < 1 || !(field.equals("name") || field.equals("value"))) {
            return null;
        }
        var variant = length == 6 ? Optional.of(parts[2]) : Optional.<String>empty();
        var stat = parts[length - 3];
        if (arena.isEmpty() && perCourse(parts[1], stat)) {
            return null;
        }
        var board = arena.isPresent() ? leaderboards.arenaTop(parts[1], variant, arena.get(), stat) : leaderboards.top(period, parts[1], variant, stat);
        if (place > board.size()) {
            return "";
        }
        var entry = board.get(place - 1);
        return field.equals("name") ? entry.name().orElse("") : stat(parts[1], stat).format(entry.amount());
    }

    private String own(Optional<UUID> viewer, Period period, Optional<String> arena, String[] parts) {
        if (arena.isEmpty() && perCourse(parts[1], parts[parts.length - 1])) {
            return null;
        }
        var profile = viewer.flatMap(id -> profiles.of(id, period));
        if (profile.isEmpty()) {
            return "";
        }
        var game = parts[1];
        var variant = parts.length == 4 ? Optional.of(parts[2]) : Optional.<String>empty();
        var stat = parts[parts.length - 1];
        var totals = arena.isPresent()
                ? variant.isPresent() || perCourse(game, stat) ? profile.get().arena(game, variant, arena.get()) : profile.get().arena(game, arena.get())
                : variant.isPresent() ? profile.get().variant(game, variant) : profile.get().game(game);
        return switch (stat) {
            case Stat.WINS -> Long.toString(totals.wins());
            case Stat.PLAYED -> Long.toString(totals.played());
            default -> {
                var kept = stat(game, stat);
                yield kept.format(totals.stat(kept));
            }
        };
    }

    private boolean perCourse(String game, String stat) {
        return stat(game, stat).scope() == Stat.Scope.COURSE;
    }

    /** The stat as its game declares it or as stored, so its amount shows in its unit; one nobody has an amount of yet is added up and shows as a number. */
    private Stat stat(String game, String stat) {
        return leaderboards.stat(game, stat).orElseGet(() -> new Stat(stat));
    }
}
