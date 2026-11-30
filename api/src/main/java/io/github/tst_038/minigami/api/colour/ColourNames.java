package io.github.tst_038.minigami.api.colour;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.DyeColor;

/**
 * Reads a colour written in config. Accepted, in any case:
 * <ul>
 *   <li>{@code #rrggbb}</li>
 *   <li>a text colour name such as {@code red} or {@code dark_blue}, the same as {@code <red>} in MiniMessage</li>
 *   <li>{@code <dye>_dye} such as {@code red_dye}: the dye's own colour</li>
 *   <li>a dye name that is no text colour name, such as {@code light_blue} or {@code lime}: the same as {@code <name>_dye}</li>
 * </ul>
 * Seven names are both a text colour and a dye (red, blue, green, yellow, white, gray, black) and look different; bare, they
 * mean the text colour, so existing values keep their colour, and {@code _dye} gives the dye.
 */
public final class ColourNames {

    private static final Pattern HEX = Pattern.compile("#[0-9a-f]{6}");
    private static final String DYE_SUFFIX = "_dye";
    private static final String HEX_HINT = "#rrggbb";

    /** The 16 text colours, in the order of their codes (0 to f), the order players know them in. */
    public static final List<NamedTextColor> TEXT_COLOURS = List.of(NamedTextColor.BLACK, NamedTextColor.DARK_BLUE, NamedTextColor.DARK_GREEN,
            NamedTextColor.DARK_AQUA, NamedTextColor.DARK_RED, NamedTextColor.DARK_PURPLE, NamedTextColor.GOLD, NamedTextColor.GRAY,
            NamedTextColor.DARK_GRAY, NamedTextColor.BLUE, NamedTextColor.GREEN, NamedTextColor.AQUA, NamedTextColor.RED,
            NamedTextColor.LIGHT_PURPLE, NamedTextColor.YELLOW, NamedTextColor.WHITE);

    private ColourNames() {
    }

    /** The colour the text names, or empty when it is none of the accepted forms. */
    public static Optional<TextColor> parse(String text) {
        var name = text.strip().toLowerCase(Locale.ROOT);
        if (HEX.matcher(name).matches()) {
            return Optional.of(TextColor.fromHexString(name));
        }
        var named = NamedTextColor.NAMES.value(name);
        if (named != null) {
            return Optional.of(named);
        }
        return dye(name.endsWith(DYE_SUFFIX) ? name.substring(0, name.length() - DYE_SUFFIX.length()) : name).map(ColourNames::of);
    }

    /** The dye whose own colour this is exactly, such as the one a team of the default palette has; empty for any other colour. */
    public static Optional<DyeColor> dyeOf(TextColor colour) {
        return Arrays.stream(DyeColor.values()).filter(dye -> of(dye).equals(colour)).findFirst();
    }

    /** The values worth offering for completion: every text colour, every {@code _dye} and a hex hint, in that order. */
    public static List<String> names() {
        var names = new ArrayList<>(textColourNames());
        names.addAll(dyeNames());
        names.add(HEX_HINT);
        return names;
    }

    /** What a bad value should say it could have been. */
    public static String accepted() {
        return "a text colour (" + String.join(", ", textColourNames()) + "), a dye as <dye>_dye (" + String.join(", ", dyeNames())
                + "), the name of a dye that is no text colour (" + String.join(", ", dyeOnlyNames()) + ") or " + HEX_HINT;
    }

    // DyeColor.getColor() is the colour dyed leather, banners and wool show, the closest the platform has to a dye "as it looks".
    private static TextColor of(DyeColor dye) {
        return TextColor.color(dye.getColor().asRGB());
    }

    private static Optional<DyeColor> dye(String name) {
        return Arrays.stream(DyeColor.values()).filter(dye -> dye.name().toLowerCase(Locale.ROOT).equals(name)).findFirst();
    }

    private static List<String> textColourNames() {
        return TEXT_COLOURS.stream().map(NamedTextColor.NAMES::keyOrThrow).toList();
    }

    // Dyes in the order of DyeColor, which is the order of their ids.
    private static List<String> dyeNames() {
        return Arrays.stream(DyeColor.values()).map(dye -> dye.name().toLowerCase(Locale.ROOT) + DYE_SUFFIX).toList();
    }

    private static List<String> dyeOnlyNames() {
        return Arrays.stream(DyeColor.values()).map(dye -> dye.name().toLowerCase(Locale.ROOT))
                .filter(name -> NamedTextColor.NAMES.value(name) == null).toList();
    }
}
