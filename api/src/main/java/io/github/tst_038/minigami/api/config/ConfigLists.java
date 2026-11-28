package io.github.tst_038.minigami.api.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.configuration.ConfigurationSection;

/**
 * One entry at a time onto or off a list-valued key, as {@code add} and {@code remove} do, so a long list never has to be typed in
 * one command. Entries are matched as {@link ConfigValues#show} writes them, the form {@link #items} suggests.
 */
public final class ConfigLists {

    private ConfigLists() {
    }

    /**
     * The key's list with the value at its end: a missing key starts a list, a single value such as {@code region: a} becomes the
     * first entry. Whether the key may be a list at all is for the file's check to say.
     *
     * @throws FileEditor.Refusal {@code edit.not-a-list} if the key holds a section
     */
    public static List<Object> added(ConfigurationSection config, String key, Object value) {
        var current = config.get(key);
        var list = new ArrayList<Object>();
        switch (current) {
            case null -> { }
            case List<?> entries -> list.addAll(entries);
            case ConfigurationSection _, Map<?, ?> _ -> throw notAList(key);
            default -> list.add(current);
        }
        list.add(value);
        return list;
    }

    /**
     * The key's list without the first entry matching the typed text, as written or read as YAML; duplicates past it stay.
     *
     * @throws FileEditor.Refusal {@code edit.not-a-list} if the key holds no list, {@code edit.not-in-list} if no entry matches
     */
    public static List<Object> removed(ConfigurationSection config, String key, String text) {
        if (!(config.get(key) instanceof List<?> entries)) {
            throw notAList(key);
        }
        var typed = text.strip();
        var parsed = ConfigValues.parse(text).map(ConfigValues::show).orElse(typed);
        var list = new ArrayList<Object>(entries);
        for (int i = 0; i < list.size(); i++) {
            var shown = ConfigValues.show(list.get(i));
            if (shown.equals(typed) || shown.equals(parsed)) {
                list.remove(i);
                return list;
            }
        }
        throw new FileEditor.Refusal("edit.not-in-list", Placeholder.unparsed("key", key), Placeholder.unparsed("value", typed));
    }

    /** The key's entries as {@code remove} takes them; none if it holds no list. */
    public static List<String> items(ConfigurationSection config, String key) {
        return config.get(key) instanceof List<?> entries ? entries.stream().map(ConfigValues::show).toList() : List.of();
    }

    /** The keys holding a list, at any depth. */
    public static List<String> keys(ConfigurationSection config) {
        return config.getKeys(true).stream().filter(config::isList).sorted().toList();
    }

    private static FileEditor.Refusal notAList(String key) {
        return new FileEditor.Refusal("edit.not-a-list", Placeholder.unparsed("key", key));
    }
}
