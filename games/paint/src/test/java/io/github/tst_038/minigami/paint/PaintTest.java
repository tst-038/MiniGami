package io.github.tst_038.minigami.paint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.api.region.DyedMaterials;
import java.util.List;
import java.util.Set;
import org.bukkit.DyeColor;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class PaintTest {

    @Test
    void playersPaintInAdventureModeOnTheCanvasRegionsAndKeepTheirPaintStats() {
        var paint = new Paint();

        assertEquals(GameMode.ADVENTURE, paint.gameMode("playing"));
        assertEquals(List.of("canvas"), paint.regionGroups());
        assertEquals(Set.of("blocks-painted", "blocks-stolen"), Set.of(Painter.PAINTED.id(), Painter.STOLEN.id()));
        assertEquals(Set.of(Painter.PAINTED, Painter.STOLEN), paint.stats());
    }

    @Test
    void thePainterChangesBlocksSoTheArenaMapIsPutBack() {
        var painter = paintFeature();

        assertTrue(painter.changesBlocks());
        assertEquals(List.of("canvas"), painter.regionGroups());
    }

    @Test
    void everyDyeOfTheTeamColourFamiliesCanBePaintedOverButNoOtherBlock() {
        var painter = new Painter(Set.of(Material.WHITE_CONCRETE), List.of(Material.WHITE_CONCRETE, Material.WHITE_WOOL));

        for (var dye : DyeColor.values()) {
            assertTrue(painter.paints(DyedMaterials.recolour(Material.WHITE_CONCRETE, dye).orElseThrow()), dye.name());
            assertTrue(painter.paints(DyedMaterials.recolour(Material.WHITE_WOOL, dye).orElseThrow()), dye.name());
        }
        assertFalse(painter.paints(Material.RED_TERRACOTTA));
        assertFalse(painter.paints(Material.STONE));
    }

    private static Painter paintFeature() {
        return (Painter) new Paint().features().get("playing").getFirst();
    }
}
