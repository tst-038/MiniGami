package io.github.tst_038.minigami.paper.game;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.regex.Pattern;
import net.kyori.adventure.text.format.TextColor;

/**
 * The teams games hand out, in order: the first team of a match is the first one here. Each is an id, which spawn tags and
 * the name {@code team.<id>} in messages use, and its colour. Read from {@code team-palette} in {@code config.yml}.
 *
 * @param colours each team's colour by its id, in the order teams are handed out
 */
public record TeamPalette(SequencedMap<String, TextColor> colours) {

    public static final int MIN = 2;
    /** As many as there are dyes and legacy text colours, so the teams of a match can always differ in both. */
    public static final int MAX = 16;

    // Like other ids, with underscores too, as the dye names have them (light_blue).
    private static final Pattern ID = Pattern.compile("[a-z0-9]+([_-][a-z0-9]+)*");

    public TeamPalette {
        if (colours.size() < MIN || colours.size() > MAX) {
            throw new IllegalArgumentException("A team palette has " + MIN + " to " + MAX + " teams, not " + colours.size());
        }
        colours.keySet().stream().filter(id -> !isValidId(id)).findFirst().ifPresent(id -> {
            throw new IllegalArgumentException("Not a team id: " + id);
        });
        colours = Collections.unmodifiableSequencedMap(new LinkedHashMap<>(colours));
    }

    /** Whether the text can be a team's id: lower case letters and digits, parted by dashes or underscores. A role's id is one too. */
    public static boolean isValidId(String id) {
        return ID.matcher(id).matches();
    }

    public List<String> ids() {
        return List.copyOf(colours.keySet());
    }

    public int size() {
        return colours.size();
    }

    public boolean has(String id) {
        return colours.containsKey(id);
    }

    /** The team handed out at this place, starting at 0. */
    public String id(int index) {
        return ids().get(index);
    }

    /** The colour of the team handed out at this place, starting at 0. */
    public TextColor colour(int index) {
        return List.copyOf(colours.values()).get(index);
    }

    public Optional<TextColor> colour(String id) {
        return Optional.ofNullable(colours.get(id));
    }
}
