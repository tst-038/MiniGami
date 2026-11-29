package io.github.tst_038.minigami.api.region;

import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.DyeColor;
import org.bukkit.Material;

/**
 * Which block materials come in the 16 dye colours, by name: {@code RED_WOOL} is the {@code WOOL} family in
 * {@link DyeColor#RED}. Plain glass, glass panes and terracotta have no colour but take one. Glazed terracotta is
 * left out, as its pattern changes with the colour.
 */
public final class DyedMaterials {

    private static final Set<String> FAMILIES = Set.of(
            "WOOL", "CARPET", "STAINED_GLASS", "STAINED_GLASS_PANE", "CONCRETE", "CONCRETE_POWDER", "TERRACOTTA");
    /** The family each undyed material joins once it is dyed. */
    private static final Map<Material, String> UNDYED = Map.of(
            Material.GLASS, "STAINED_GLASS", Material.GLASS_PANE, "STAINED_GLASS_PANE", Material.TERRACOTTA, "TERRACOTTA");
    /**
     * The dye that looks like each named text colour, such as a team's, a different one for each: with one blue dye
     * short and one purple to spare, dark blue paints purple and dark purple magenta.
     */
    private static final Map<TextColor, DyeColor> DYES = Map.ofEntries(
            Map.entry(NamedTextColor.RED, DyeColor.RED), Map.entry(NamedTextColor.DARK_RED, DyeColor.BROWN),
            Map.entry(NamedTextColor.BLUE, DyeColor.BLUE), Map.entry(NamedTextColor.DARK_BLUE, DyeColor.PURPLE),
            Map.entry(NamedTextColor.GREEN, DyeColor.LIME), Map.entry(NamedTextColor.DARK_GREEN, DyeColor.GREEN),
            Map.entry(NamedTextColor.YELLOW, DyeColor.YELLOW), Map.entry(NamedTextColor.GOLD, DyeColor.ORANGE),
            Map.entry(NamedTextColor.AQUA, DyeColor.LIGHT_BLUE), Map.entry(NamedTextColor.DARK_AQUA, DyeColor.CYAN),
            Map.entry(NamedTextColor.LIGHT_PURPLE, DyeColor.PINK), Map.entry(NamedTextColor.DARK_PURPLE, DyeColor.MAGENTA),
            Map.entry(NamedTextColor.WHITE, DyeColor.WHITE), Map.entry(NamedTextColor.GRAY, DyeColor.LIGHT_GRAY),
            Map.entry(NamedTextColor.DARK_GRAY, DyeColor.GRAY), Map.entry(NamedTextColor.BLACK, DyeColor.BLACK));

    private DyedMaterials() {
    }

    /** The colour of a dyed material, or empty when it has none. */
    public static Optional<DyeColor> dyeOf(Material material) {
        return Arrays.stream(DyeColor.values()).filter(dye -> family(material.name(), dye).isPresent()).findFirst();
    }

    /** The dye that looks like a named text colour, or empty for none or any other colour. */
    public static Optional<DyeColor> dyeLike(TextColor color) {
        return Optional.ofNullable(color).map(DYES::get);
    }

    /**
     * The dye for a team of the given colour, among teams that already took {@code taken}: the one that looks
     * like it if free, otherwise the closest free dye, so teams that look alike still paint apart. Any colour
     * works, not just named ones; without a colour it is the first free dye. Only once all are taken may two
     * teams share one.
     */
    public static DyeColor dyeFor(TextColor color, Collection<DyeColor> taken) {
        var closest = Comparator.comparingDouble((DyeColor dye) -> color == null ? 0 : distance(color, dye));
        var preferred = dyeLike(color).orElseGet(() -> Arrays.stream(DyeColor.values()).min(closest).orElseThrow());
        return taken.contains(preferred)
                ? Arrays.stream(DyeColor.values()).filter(dye -> !taken.contains(dye)).min(closest).orElse(preferred)
                : preferred;
    }

    /** How different the colours look, weighting red, green and blue the way eyes do ("redmean"). */
    private static double distance(TextColor color, DyeColor dye) {
        var other = dye.getColor();
        double meanRed = (color.red() + other.getRed()) / 2.0;
        int red = color.red() - other.getRed();
        int green = color.green() - other.getGreen();
        int blue = color.blue() - other.getBlue();
        return (2 + meanRed / 256) * red * red + 4 * green * green + (2 + (255 - meanRed) / 256) * blue * blue;
    }

    /** The same family in the given colour, or empty when the material can't be dyed. */
    public static Optional<Material> recolour(Material material, DyeColor dye) {
        var family = Optional.ofNullable(UNDYED.get(material))
                .or(() -> dyeOf(material).flatMap(old -> family(material.name(), old)));
        return family.map(name -> Material.getMaterial(dye.name() + "_" + name));
    }

    private static Optional<String> family(String materialName, DyeColor dye) {
        var prefix = dye.name() + "_";
        return materialName.startsWith(prefix) && FAMILIES.contains(materialName.substring(prefix.length()))
                ? Optional.of(materialName.substring(prefix.length()))
                : Optional.empty();
    }
}
