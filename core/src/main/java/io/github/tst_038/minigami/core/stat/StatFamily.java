package io.github.tst_038.minigami.core.stat;

import java.util.Optional;
import java.util.OptionalInt;
import java.util.regex.Pattern;

/**
 * Stats of one kind numbered from 1, as many as the arena has room for, such as a race's fastest time through each section of
 * its course: {@code section-1}, {@code section-2} and so on. A game declares the family, as it can't know how many an arena
 * makes; each member is a stat of its own, kept, shown and ranked like one.
 *
 * @param kind how every member combines, shows and is scoped; its id is the family's, the key of the members' display name in the
 *     messages, which gets their number
 */
public record StatFamily(Stat kind) {

    /** The family's id, which its members' ids begin with. */
    public String id() {
        return kind.id();
    }

    /** The member with this number, from 1, such as {@code section-2}. */
    public Stat member(int number) {
        if (number < 1) {
            throw new IllegalArgumentException("A member of " + id() + " is numbered from 1, not " + number);
        }
        return new Stat(id() + "-" + number, kind.aggregate(), kind.unit(), kind.scope());
    }

    /** The member a stat id names, as the family declares it; empty if it names none. */
    public Optional<Stat> member(String statId) {
        var number = number(statId);
        return number.isPresent() ? Optional.of(member(number.getAsInt())) : Optional.empty();
    }

    /** The number of the member a stat id names, such as 2 for {@code section-2}; empty if it names none. */
    public OptionalInt number(String statId) {
        var matcher = Pattern.compile(Pattern.quote(id()) + "-([1-9][0-9]{0,8})").matcher(statId);
        return matcher.matches() ? OptionalInt.of(Integer.parseInt(matcher.group(1))) : OptionalInt.empty();
    }
}
