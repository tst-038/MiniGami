package io.github.tst_038.minigami.api.colour;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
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
    void completionOffersTextColoursDyesAndAHexHint() {
        var names = ColourNames.names();
        assertTrue(names.containsAll(NamedTextColor.NAMES.keys()));
        assertTrue(names.contains("light_blue_dye"));
        assertTrue(names.contains("#rrggbb"));
        assertEquals(NamedTextColor.NAMES.keys().size() + DyeColor.values().length + 1, names.size());
        assertTrue(ColourNames.accepted().contains("#rrggbb"));
        assertTrue(ColourNames.accepted().contains("lime"));
    }
}
