package io.github.tst_038.minigami.paper.stats;

import io.github.tst_038.minigami.core.stat.Stat;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/** A stat's amount in a message, as players read it. */
public final class StatText {

    private StatText() {
    }

    /**
     * The amount under the key: a number as the locale writes it for a stat that counts, otherwise in the stat's unit, such as a lap
     * time; {@code -} for one that has none yet.
     */
    public static TagResolver amount(String key, Stat stat, long amount) {
        return stat.unit() == Stat.Unit.COUNT && stat.has(amount) ? Formatter.number(key, amount) : Placeholder.unparsed(key, stat.format(amount));
    }
}
