package io.github.tst_038.minigami.api.colour;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.DyeColor;
import org.junit.jupiter.api.Test;

class ColourNamesTest {

    @Test
    void hexIsThatColour() {
        assertEquals(Optional.of(TextColor.color(0x1a2b3c)), ColourNames.parse("#1a2b3c"));
        assertEquals(Optional.empty(), ColourNames.parse("#1a2b3"));
        assertEquals(Optional.empty(), ColourNames.parse("1a2b3c"));
    }

    @Test
    void everyTextColourNameMeansThatTextColour() {
        NamedTextColor.NAMES.keys().forEach(name -> assertEquals(Optional.of(NamedTextColor.NAMES.value(name)), ColourNames.parse(name), name));
    }

    @Test
    void aDyeSuffixAlwaysMeansTheDye() {
        for (var dye : DyeColor.values()) {
            var expected = Optional.of(TextColor.color(dye.getColor().asRGB()));
            assertEquals(expected, ColourNames.parse(dye.name().toLowerCase() + "_dye"), dye.name());
        }
    }

    @Test
    void aDyeNameThatIsNoTextColourIsTheDye() {
        for (var name : new String[] {"light_blue", "lime", "orange", "magenta", "purple", "pink", "light_gray", "cyan", "brown"}) {
            assertEquals(ColourNames.parse(name + "_dye"), ColourNames.parse(name), name);
            assertTrue(ColourNames.parse(name).isPresent(), name);
        }
    }

    @Test
    void theSevenSharedNamesStayTheTextColourAndTheDyeNeedsItsSuffix() {
        for (var name : new String[] {"red", "blue", "green", "yellow", "white", "gray", "black"}) {
            assertEquals(Optional.of(NamedTextColor.NAMES.value(name)), ColourNames.parse(name), name);
            assertNotEquals(ColourNames.parse(name), ColourNames.parse(name + "_dye"), name);
        }
    }

    @Test
    void caseAndSurroundingSpacesDoNotMatter() {
        assertEquals(ColourNames.parse("light_blue_dye"), ColourNames.parse(" Light_Blue_DYE "));
        assertEquals(Optional.of(NamedTextColor.DARK_RED), ColourNames.parse("DARK_RED"));
        assertEquals(Optional.of(TextColor.color(0xabcdef)), ColourNames.parse("#ABCDEF"));
    }

    @Test
    void anythingElseIsNoColour() {
        for (var bad : new String[] {"", "teal", "dye", "_dye", "red_dyes", "dark_red_dye", "grey", "#12345g"}) {
            assertEquals(Optional.empty(), ColourNames.parse(bad), bad);
        }
    }

    @Test
    void completionOffersTextColoursInCodeOrderThenDyesThenAHexHint() {
        assertEquals(List.of("black", "dark_blue", "dark_green", "dark_aqua", "dark_red", "dark_purple", "gold", "gray", "dark_gray", "blue", "green", "aqua",
                "red", "light_purple", "yellow", "white", "white_dye", "orange_dye", "magenta_dye", "light_blue_dye", "yellow_dye", "lime_dye", "pink_dye",
                "gray_dye", "light_gray_dye", "cyan_dye", "purple_dye", "blue_dye", "brown_dye", "green_dye", "red_dye", "black_dye", "#rrggbb"),
                ColourNames.names());
    }

    @Test
    void aBadValueListsWhatItCouldHaveBeenInTheSameOrder() {
        assertEquals("a text colour (black, dark_blue, dark_green, dark_aqua, dark_red, dark_purple, gold, gray, dark_gray, blue, green, aqua, red, "
                + "light_purple, yellow, white), a dye as <dye>_dye (white_dye, orange_dye, magenta_dye, light_blue_dye, yellow_dye, lime_dye, pink_dye, "
                + "gray_dye, light_gray_dye, cyan_dye, purple_dye, blue_dye, brown_dye, green_dye, red_dye, black_dye), the name of a dye that is no text "
                + "colour (orange, magenta, light_blue, lime, pink, light_gray, cyan, purple, brown) or #rrggbb", ColourNames.accepted());
    }

    @Test
    void theTextColoursAreAllSixteenOnce() {
        assertEquals(Set.copyOf(NamedTextColor.NAMES.values()), Set.copyOf(ColourNames.TEXT_COLOURS));
        assertEquals(16, ColourNames.TEXT_COLOURS.size());
    }

    @Test
    void aDyesOwnColourGivesBackThatDyeAndNoOtherColourDoes() {
        assertEquals(Optional.of(DyeColor.GREEN), ColourNames.dyeOf(ColourNames.parse("green_dye").orElseThrow()));
        assertEquals(Optional.of(DyeColor.LIGHT_BLUE), ColourNames.dyeOf(ColourNames.parse("light_blue").orElseThrow()));
        assertEquals(Optional.empty(), ColourNames.dyeOf(NamedTextColor.GREEN), "the green text colour is no dye's colour");
        assertEquals(Optional.empty(), ColourNames.dyeOf(ColourNames.parse("#5e7c17").orElseThrow()));
    }
}
