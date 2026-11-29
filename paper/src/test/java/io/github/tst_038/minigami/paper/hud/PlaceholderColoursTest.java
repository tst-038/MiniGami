package io.github.tst_038.minigami.paper.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.junit.jupiter.api.Test;

class PlaceholderColoursTest {

    @Test
    void aHexColourSurvivesAsTheRepeatedCharacterFormat() {
        var text = Component.text("Red", TextColor.fromHexString("#12ab9f"));
        var legacy = PlaceholderColours.LEGACY.serialize(text);
        assertEquals("§x§1§2§a§b§9§fRed", legacy);
        assertEquals(TextColor.fromHexString("#12ab9f"), PlaceholderColours.LEGACY.deserialize(legacy).color());
    }
}
