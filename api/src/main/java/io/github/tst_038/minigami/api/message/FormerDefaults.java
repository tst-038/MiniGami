package io.github.tst_038.minigami.api.message;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * The texts earlier releases shipped for a key, so that a server's messages file, which keeps the texts it was installed with,
 * follows a new default where the admin never edited the text: a text equal to a former default of its key is replaced by the
 * current one, any other text is the admin's and stays.
 *
 * <p>Read from a file with the full key as the name of a list, such as {@code stats.variant: ["<gray> - %variant%…"]}.
 */
public final class FormerDefaults {

    private static final Pattern PERCENT_NAME = Pattern.compile("%([a-z0-9_-]+)%");

    private final Map<String, List<String>> byKey;

    private FormerDefaults(Map<String, List<String>> byKey) {
        this.byKey = byKey;
    }

    /** No former texts: nothing is replaced, nothing is warned about. */
    public static FormerDefaults none() {
        return new FormerDefaults(Map.of());
    }

    public static FormerDefaults read(Reader reader) {
        var file = new YamlConfiguration();
        // Keys are full paths with dots, so a dot must not start a section.
        file.options().pathSeparator('/');
        try {
            file.load(reader);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (InvalidConfigurationException e) {
            throw new IllegalArgumentException("Former defaults can't be read: " + e.getMessage(), e);
        }
        var byKey = new TreeMap<String, List<String>>();
        file.getKeys(false).forEach(key -> byKey.put(key, List.copyOf(file.getStringList(key))));
        return new FormerDefaults(byKey);
    }

    /** The texts earlier releases had for the key, oldest first. */
    public List<String> of(String key) {
        return byKey.getOrDefault(key, List.of());
    }

    /**
     * Replaces each text of {@code texts} that is a former default of its key with the key's text in {@code current}, along with
     * the comment that explains it, which an older file lacks the new wording of. Keys {@code current} lacks are left alone.
     *
     * @return the keys replaced, sorted
     */
    public List<String> upgrade(ConfigurationSection texts, ConfigurationSection current) {
        var replaced = outdated(texts, current);
        for (var key : replaced) {
            texts.set(key, current.getString(key));
            texts.setComments(key, current.getComments(key));
        }
        return replaced;
    }

    /** The keys {@link #upgrade} would replace, without changing anything. */
    public List<String> outdated(ConfigurationSection texts, ConfigurationSection current) {
        var keys = new ArrayList<String>();
        byKey.forEach((key, former) -> {
            if (texts.isString(key) && current.isString(key) && !texts.getString(key).equals(current.getString(key))
                    && former.contains(texts.getString(key))) {
                keys.add(key);
            }
        });
        return keys;
    }

    /**
     * One line per edited text that uses a {@code %name%} which an earlier default of its key had and the current one lacks, so
     * it is now printed as it is. Names no former default had are left out, since they may be PlaceholderAPI's. Meant for texts
     * after {@link #upgrade}.
     */
    public List<String> lostPlaceholders(ConfigurationSection texts, ConfigurationSection current) {
        var lines = new ArrayList<String>();
        byKey.forEach((key, former) -> {
            if (!texts.isString(key) || !current.isString(key)) {
                return;
            }
            var lost = new LinkedHashSet<>(names(texts.getString(key)));
            lost.retainAll(former.stream().flatMap(text -> names(text).stream()).toList());
            lost.removeAll(names(current.getString(key)));
            // Filled in every message.
            lost.remove("prefix");
            if (!lost.isEmpty()) {
                lines.add(key + " uses " + String.join(", ", lost.stream().map(name -> "%" + name + "%").toList())
                        + ", which its default text no longer has; see it with /mga messages info " + key);
            }
        });
        return lines;
    }

    private static Set<String> names(String text) {
        var names = new LinkedHashSet<String>();
        PERCENT_NAME.matcher(text).results().forEach(found -> names.add(found.group(1)));
        return names;
    }
}
