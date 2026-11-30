package io.github.tst_038.minigami.core.stat;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Something counted per participant during a match, such as kills or seconds on the hill. Stats belong
 * to the game: a game keeps those its game declares and those of the stat groups it lists, so a game
 * only keeps what makes sense for it. Storage and leaderboards take any stat without knowing it in advance.
 *
 * <p>A stat is known by its id: two stats with the same id are equal, whatever they say about combining and showing amounts,
 * so a stat can be looked up by {@code new Stat(id)}. What it says about them comes from where it is declared, or from storage.
 * Its {@link Scope} comes only from where it is declared: storage keeps every stat per variant on an arena too, but doesn't say which only
 * mean something there.
 */
public final class Stat {

    private static final Pattern VALID_ID = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");

    /** The participant's points at the end, as the win condition ranked them. Filled in by the engine for games that score. */
    public static final Stat POINTS = new Stat("points");

    /**
     * The id of the matches a participant won, which MiniGami keeps itself from the results: no match counts a stat by this id.
     * An id rather than a {@code Stat}, as it is what storage and the boards are keyed by and what a {@code case} can match.
     */
    public static final String WINS = "wins";

    /** The id of the matches a participant played, which MiniGami keeps itself like {@link #WINS}. */
    public static final String PLAYED = "played";

    /** How the amounts of a stat make one: within a match, over matches, days and variants, and which is best on a board. */
    public enum Aggregate {
        /** Added up, such as kills; the most is best. */
        SUM,
        /** The lowest is kept, such as the fastest lap time; the lowest is best. */
        LOWEST,
        /** The highest is kept, such as a top speed; the highest is best. */
        HIGHEST;

        public long combine(long kept, long offered) {
            return switch (this) {
                case SUM -> kept + offered;
                case LOWEST -> Math.min(kept, offered);
                case HIGHEST -> Math.max(kept, offered);
            };
        }

        /** As storage writes it. */
        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Aggregate ofKey(String key) {
            return valueOf(key.toUpperCase(Locale.ROOT));
        }
    }

    /** What an amount is, and so how it shows. */
    public enum Unit {
        /** A plain number, such as kills. */
        COUNT,
        /** A duration in milliseconds, shown as {@code 1:23.456}. */
        MILLIS,
        /** Hundredths of something, such as of a block per second, shown as {@code 12.34}. */
        HUNDREDTHS;

        public String format(long amount) {
            var sign = amount < 0 ? "-" : "";
            var size = Math.abs(amount);
            return switch (this) {
                case COUNT -> Long.toString(amount);
                case MILLIS -> "%s%d:%02d.%03d".formatted(sign, size / 60_000, size / 1000 % 60, size % 1000);
                case HUNDREDTHS -> "%s%d.%02d".formatted(sign, size / 100, size % 100);
            };
        }

        /** As storage writes it. */
        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Unit ofKey(String key) {
            return valueOf(key.toUpperCase(Locale.ROOT));
        }
    }

    /** Over what a stat's amounts mean something together. */
    public enum Scope {
        /** Over the whole game, every arena together, such as kills or laps ridden. */
        GAME,
        /**
         * On one course only: one arena in one variant of the game, the game itself counting as a variant of its own. Such as a
         * fastest lap, which only compares on the same track ridden the same way: kept, shown and ranked per variant on an arena,
         * never as one amount over the game, over an arena's variants or over the days.
         */
        COURSE
    }

    private final String id;
    private final Aggregate aggregate;
    private final Unit unit;
    private final Scope scope;

    /** A stat whose amounts are added up and shown as a number. */
    public Stat(String id) {
        this(id, Aggregate.SUM, Unit.COUNT);
    }

    /**
     * A stat over the whole game.
     *
     * @param id lower case letters, digits and dashes; also the key of its display name in the messages
     */
    public Stat(String id, Aggregate aggregate, Unit unit) {
        this(id, aggregate, unit, Scope.GAME);
    }

    /** @param id lower case letters, digits and dashes; also the key of its display name in the messages */
    public Stat(String id, Aggregate aggregate, Unit unit, Scope scope) {
        if (!VALID_ID.matcher(id).matches()) {
            throw new IllegalArgumentException("Invalid stat id '" + id + "': use lower case letters, digits and dashes");
        }
        this.id = id;
        this.aggregate = aggregate;
        this.unit = unit;
        this.scope = scope;
    }

    /** A stat that keeps a participant's lowest amount, such as their fastest time. */
    public static Stat lowest(String id, Unit unit) {
        return new Stat(id, Aggregate.LOWEST, unit);
    }

    /** A stat that keeps a participant's highest amount, such as their top speed. */
    public static Stat highest(String id, Unit unit) {
        return new Stat(id, Aggregate.HIGHEST, unit);
    }

    public String id() {
        return id;
    }

    public Aggregate aggregate() {
        return aggregate;
    }

    public Unit unit() {
        return unit;
    }

    public Scope scope() {
        return scope;
    }

    /** This stat, kept per course only, such as {@code Stat.lowest("fastest-lap", Unit.MILLIS).perCourse()}. */
    public Stat perCourse() {
        return new Stat(id, aggregate, unit, Scope.COURSE);
    }

    /** Whether MiniGami keeps this stat itself from the results of the matches ({@link #WINS} and {@link #PLAYED}), so nothing may count it. */
    public boolean keptByMiniGami() {
        return id.equals(WINS) || id.equals(PLAYED);
    }

    /**
     * Whether the amount is one: always for a stat that is added up, but one that keeps the lowest or highest has none until it is
     * offered one, and 0 is what it has until then.
     */
    public boolean has(long amount) {
        return aggregate == Aggregate.SUM || amount != 0;
    }

    /** The amount as players read it, in the stat's unit; {@code -} if it has none, as {@link #has} tells. */
    public String format(long amount) {
        return has(amount) ? unit.format(amount) : "-";
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Stat stat && stat.id.equals(id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return id;
    }
}
