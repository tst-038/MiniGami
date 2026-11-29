package io.github.tst_038.minigami.paper.game;

import io.github.tst_038.minigami.api.message.Messages;
import io.github.tst_038.minigami.core.colour.ColourMatch;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.DyeColor;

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

    /**
     * What an admin should know about the palette with these messages, for the log at each load; none of it stops a game. A
     * team without a name; a name that sets a colour of its own, which then differs from the team's elsewhere; and two teams
     * with the same nearest dye, whose blocks can't both take it. Not two teams with the same nearest legacy colour: the 16 dyes
     * alone have several such pairs, and a match always gives its teams different legacy colours anyway.
     */
    public List<String> warnings(Messages messages) {
        var warnings = new ArrayList<String>();
        colours.forEach((id, colour) -> {
            var key = "team." + id;
            if (!messages.has(key)) {
                warnings.add("Team " + id + " of the team-palette has no name; set one with /mga messages set " + key + " <name>");
            } else if (setsOwnColour(messages.render(key), colour)) {
                warnings.add(key + " sets its own colour; remove the colour tag so the name shows the team's colour, " + colour.asHexString());
            }
        });
        var dyes = Arrays.stream(DyeColor.values()).map(dye -> dye.getColor().asRGB()).toList();
        var wanted = colours.values().stream().map(TextColor::value).toList();
        var shared = ColourMatch.assign(wanted, dyes);
        var ids = ids();
        for (int i = 0; i < wanted.size(); i++) {
            int nearest = nearestDye(wanted.get(i), dyes);
            // Of the teams nearest one dye, the one the match gives it to keeps it, or else the first; each other one is warned about.
            int holder = shared.indexOf(nearest);
            if (holder < 0 || nearestDye(wanted.get(holder), dyes) != nearest) {
                holder = i;
                for (int j = 0; j < i; j++) {
                    if (nearestDye(wanted.get(j), dyes) == nearest) {
                        holder = j;
                        break;
                    }
                }
            }
            if (holder != i) {
                warnings.add("Teams " + ids.get(holder) + " and " + ids.get(i) + " of the team-palette have the same nearest dye, "
                        + DyeColor.values()[nearest].name().toLowerCase(Locale.ROOT) + ", so their blocks can't both take it; give "
                        + ids.get(i) + " a colour nearer another dye");
            }
        }
        return warnings;
    }

    private static int nearestDye(int colour, List<Integer> dyes) {
        return ColourMatch.assign(List.of(colour), dyes).getFirst();
    }

    /** Whether any part of the name has a colour other than the team's: MiniMessage puts a tag's colour on the text after it. */
    private static boolean setsOwnColour(Component name, TextColor colour) {
        return name.color() != null && !name.color().equals(colour) || name.children().stream().anyMatch(child -> setsOwnColour(child, colour));
    }
}
