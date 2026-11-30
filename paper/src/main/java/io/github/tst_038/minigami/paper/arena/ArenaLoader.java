package io.github.tst_038.minigami.paper.arena;

import io.github.tst_038.minigami.api.config.ConfigLocations;
import io.github.tst_038.minigami.api.config.ConfigReader;
import io.github.tst_038.minigami.api.config.YamlFiles;
import io.github.tst_038.minigami.api.loot.LootPoint;
import io.github.tst_038.minigami.api.region.Region;
import io.github.tst_038.minigami.api.region.TeamRegion;
import io.github.tst_038.minigami.api.registry.IdRegistry;
import io.github.tst_038.minigami.api.config.ConfigValues;
import io.github.tst_038.minigami.paper.game.TeamPalette;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import org.bukkit.Location;
import org.bukkit.World;

/**
 * Turns {@code arenas/<id>/arena.yml} files into arenas; the folder also holds the arena's saved map:
 *
 * <pre>
 * world: world
 * name: "<gold>Sky Castle"
 * spawns:
 *   - { x: 0.5, y: 64, z: 0.5, yaw: 90, pitch: 0 }
 *   - { x: 9.5, y: 64, z: 0.5, team: red }
 * waiting-spot: { x: 0.5, y: 70, z: 0.5 }
 * spectator-spot: { x: 0.5, y: 90, z: 0.5 }
 * respawning-spot: { x: 0.5, y: 90, z: 0.5 }
 * regions:
 *   hill: { from: { x: -3, y: 64, z: -3 }, to: { x: 3, y: 67, z: 3 } }
 * map: { from: { x: -20, y: 60, z: -20 }, to: { x: 20, y: 80, z: 20 } }
 * loot:
 *   - { x: 12, y: 61, z: 11, table: castle/a }
 *   - { x: 3, y: 64, z: 9, table: { ice/rare: 70, ice/op: 30 }, chance: 50 }
 * </pre>
 *
 * The name (MiniMessage) is what players see instead of the id. Yaw, pitch, the spawns, the waiting spot, the spectator spot (where players who are out watch from), the respawning spot (where players wait for a delayed respawn), the
 * regions, the loot points and the map are optional. A spawn with a team is only used by that team in games with teams; spawns
 * without one are for everyone. A region is the box of
 * blocks between its two corners, both included. {@code map} is the box the arena's saved map is
 * pasted back into; saving the map sets it.
 */
public final class ArenaLoader {

    /** An arena's own folder, {@code arenas/<id>/}, holds this file. */
    public static final String FILE = "arena.yml";
    /** Where an arena's file is inside {@code arenas/}. */
    public static final String LAYOUT = "%s/" + FILE;

    private ArenaLoader() {
    }

    /**
     * Looks up worlds, so run it on the server thread.
     *
     * @param palette the teams games hand out, which spawn tags are offered
     */
    public static YamlFiles.Loaded<Arena> load(YamlFiles files, Function<String, World> worlds, TeamPalette palette) {
        return files.parse(Arena::id, (id, config) -> parse(id, config, worlds, palette));
    }

    private static Arena parse(String id, ConfigReader config, Function<String, World> worlds, TeamPalette palette) {
        var world = ConfigLocations.world(config, "world", worlds);
        var spawns = config.has("spawns")
                ? config.sections("spawns").stream().map(spawn -> spawn(spawn, world, palette)).toList()
                : List.<Arena.Spawn>of();
        config.suggest("waiting-spot", List.of(ConfigValues.HERE));
        var waitingSpot = config.has("waiting-spot")
                ? Optional.of(ConfigLocations.read(config.section("waiting-spot"), world))
                : Optional.<Location>empty();
        config.suggest("spectator-spot", List.of(ConfigValues.HERE));
        var spectatorSpot = config.has("spectator-spot")
                ? Optional.of(ConfigLocations.read(config.section("spectator-spot"), world))
                : Optional.<Location>empty();
        config.suggest("respawning-spot", List.of(ConfigValues.HERE));
        var respawningSpot = config.has("respawning-spot")
                ? Optional.of(ConfigLocations.read(config.section("respawning-spot"), world))
                : Optional.<Location>empty();
        var map = config.has("map") ? Optional.of(Region.read("map", config.section("map"), world)) : Optional.<Region>empty();
        return new Arena(id, world, spawns, waitingSpot, spectatorSpot, regions(config, world), map, LootPoint.read(config, world), List.of(), respawningSpot,
                config.has("name") ? Optional.of(config.text("name")) : Optional.empty());
    }

    private static Map<String, Region> regions(ConfigReader config, World world) {
        var regions = new LinkedHashMap<String, Region>();
        if (!config.has("regions")) {
            return regions;
        }
        var section = config.section("regions");
        for (String name : section.keys()) {
            var region = section.section(name);
            if (!IdRegistry.isValid(name) || name.equals(TeamRegion.KEYWORD)) {
                section.problem(name, "can't be a region name: use lower case letters, digits and dashes, and not \"" + TeamRegion.KEYWORD + "\"");
                region.keys();
                continue;
            }
            regions.put(name, Region.read(name, region, world));
        }
        return regions;
    }

    private static Arena.Spawn spawn(ConfigReader config, World world, TeamPalette palette) {
        var location = ConfigLocations.read(config, world);
        // A role's id works too; roles belong to games, which are loaded after arenas. So does a team the palette no longer
        // has: the games that play here report such a spawn, rather than the arena being left out.
        config.suggest("team", palette.ids());
        if (!config.has("team")) {
            return new Arena.Spawn(location, Optional.empty());
        }
        var team = config.string("team");
        if (!TeamPalette.isValidId(team)) {
            config.problem("team", "'" + team + "' can't name a team (" + String.join(", ", palette.ids())
                    + ") or a role: use lower case letters, digits, dashes and underscores");
        }
        return new Arena.Spawn(location, Optional.of(team));
    }
}
