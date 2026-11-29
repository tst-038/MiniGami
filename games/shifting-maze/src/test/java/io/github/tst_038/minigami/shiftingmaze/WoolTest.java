package io.github.tst_038.minigami.shiftingmaze;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.tst_038.minigami.api.feature.FakeMatch;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class WoolTest {

    @Test
    void aTeamsKeysStandOnWoolOfItsDyeOrTheNearestDyeForAColourNoDyeHas() {
        var match = new FakeMatch();
        match.teamColours.put("green", TextColor.color(DyeColor.GREEN.getColor().asRGB()));
        match.teamColours.put("light_blue", TextColor.color(DyeColor.LIGHT_BLUE.getColor().asRGB()));
        match.teamColours.put("navy", TextColor.color(0x3050D0));
        match.teamColours.put("text-green", NamedTextColor.GREEN);
        var run = new MazeRun(MazeSettings.defaults(), 7);

        assertEquals(Material.GREEN_WOOL, run.wool(match, "green"));
        assertEquals(Material.LIGHT_BLUE_WOOL, run.wool(match, "light_blue"));
        assertEquals(Material.BLUE_WOOL, run.wool(match, "navy"));
        assertEquals(Material.LIME_WOOL, run.wool(match, "text-green"));
    }
}
