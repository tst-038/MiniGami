package io.github.tst_038.minigami.api.region;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class DyedMaterialsTest {

    @Test
    void everyFamilyIsRecognised() {
        for (var family : new String[] {"WOOL", "CARPET", "STAINED_GLASS", "STAINED_GLASS_PANE", "CONCRETE",
                "CONCRETE_POWDER", "TERRACOTTA"}) {
            assertEquals(Optional.of(DyeColor.RED), DyedMaterials.dyeOf(Material.valueOf("RED_" + family)), family);
        }
    }

    @Test
    void twoWordColoursAreNotMistakenForTheirLastWord() {
        assertEquals(Optional.of(DyeColor.LIGHT_BLUE), DyedMaterials.dyeOf(Material.LIGHT_BLUE_WOOL));
        assertEquals(Optional.of(DyeColor.LIGHT_GRAY), DyedMaterials.dyeOf(Material.LIGHT_GRAY_STAINED_GLASS_PANE));
        assertEquals(Optional.of(Material.LIGHT_BLUE_CONCRETE_POWDER),
                DyedMaterials.recolour(Material.BLUE_CONCRETE_POWDER, DyeColor.LIGHT_BLUE));
    }

    @Test
    void recolouringKeepsTheFamily() {
        assertEquals(Optional.of(Material.LIME_CARPET), DyedMaterials.recolour(Material.PINK_CARPET, DyeColor.LIME));
    }

    @Test
    void plainGlassPanesAndTerracottaHaveNoColourButTakeOne() {
        assertEquals(Optional.empty(), DyedMaterials.dyeOf(Material.GLASS));
        assertEquals(Optional.of(Material.RED_STAINED_GLASS), DyedMaterials.recolour(Material.GLASS, DyeColor.RED));
        assertEquals(Optional.of(Material.CYAN_STAINED_GLASS_PANE), DyedMaterials.recolour(Material.GLASS_PANE, DyeColor.CYAN));
        assertEquals(Optional.of(Material.BLACK_TERRACOTTA), DyedMaterials.recolour(Material.TERRACOTTA, DyeColor.BLACK));
    }

    @Test
    void otherMaterialsHaveNoColour() {
        for (var material : new Material[] {Material.RED_GLAZED_TERRACOTTA, Material.STONE, Material.RED_BED, Material.AIR}) {
            assertEquals(Optional.empty(), DyedMaterials.dyeOf(material), material.name());
            assertEquals(Optional.empty(), DyedMaterials.recolour(material, DyeColor.BLUE), material.name());
        }
    }

    @Test
    void teamColoursHaveTheDyeThatLooksLikeThem() {
        assertEquals(Optional.of(DyeColor.LIGHT_BLUE), DyedMaterials.dyeLike(NamedTextColor.AQUA));
        assertEquals(Optional.of(DyeColor.LIME), DyedMaterials.dyeLike(NamedTextColor.GREEN));
        assertEquals(Optional.empty(), DyedMaterials.dyeLike(TextColor.color(0x123456)));
        assertEquals(Optional.empty(), DyedMaterials.dyeLike(null));
    }

    @Test
    void everyNamedColourHasItsOwnDye() {
        var dyes = new HashSet<DyeColor>();
        for (var color : NamedTextColor.NAMES.values()) {
            assertTrue(dyes.add(DyedMaterials.dyeLike(color).orElseThrow()), color.toString());
        }
        assertEquals(16, dyes.size());
    }

    @Test
    void aTeamKeepsItsOwnDyeWhileFree() {
        assertEquals(DyeColor.BLUE, DyedMaterials.dyeFor(NamedTextColor.BLUE, Set.of(DyeColor.RED)));
        assertEquals(DyeColor.PURPLE, DyedMaterials.dyeFor(NamedTextColor.DARK_BLUE, Set.of(DyeColor.BLUE)));
        assertEquals(DyeColor.BLUE, DyedMaterials.dyeFor(TextColor.color(0x3344BB), Set.of()));
    }

    @Test
    void teamsThatLookAlikeStillGetDifferentDyes() {
        var first = DyedMaterials.dyeFor(NamedTextColor.BLUE, Set.of());
        assertFalse(first == DyedMaterials.dyeFor(NamedTextColor.BLUE, Set.of(first)));
        var hex = DyedMaterials.dyeFor(TextColor.color(0x3344BB), Set.of(DyeColor.BLUE));
        assertFalse(hex == DyeColor.BLUE);
    }

    @Test
    void noTwoOfAllSixteenTeamsShareADye() {
        var colors = new ArrayList<>(NamedTextColor.NAMES.values());
        for (var order : List.of(List.copyOf(colors), colors.reversed())) {
            var taken = new ArrayList<DyeColor>();
            for (var color : order) {
                taken.add(DyedMaterials.dyeFor(color, taken));
            }
            assertEquals(16, Set.copyOf(taken).size());
        }
        var taken = new ArrayList<DyeColor>();
        for (int i = 0; i < 16; i++) {
            taken.add(DyedMaterials.dyeFor(NamedTextColor.RED, taken));
        }
        assertEquals(16, Set.copyOf(taken).size());
    }

    @Test
    void theReadyFiltersPickWhatTheySay() {
        assertTrue(DyedBlocks.DYED.test(Material.ORANGE_CONCRETE));
        assertFalse(DyedBlocks.DYED.test(Material.GLASS));
        assertTrue(DyedBlocks.GLASS.test(Material.GLASS));
        assertTrue(DyedBlocks.GLASS.test(Material.PURPLE_STAINED_GLASS));
        assertFalse(DyedBlocks.GLASS.test(Material.PURPLE_STAINED_GLASS_PANE));
        assertFalse(DyedBlocks.GLASS.test(Material.WHITE_WOOL));
    }
}
