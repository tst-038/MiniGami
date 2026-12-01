package io.github.tst_038.minigami.paper.config;

import io.github.tst_038.minigami.api.config.ConfigLocations;
import io.github.tst_038.minigami.api.config.ConfigProblem;
import io.github.tst_038.minigami.api.config.ConfigReader;
import io.github.tst_038.minigami.api.config.ConfigValues;
import io.github.tst_038.minigami.api.config.InvalidConfigException;
import io.github.tst_038.minigami.api.config.YamlFiles;
import io.github.tst_038.minigami.api.config.setting.Kind;
import io.github.tst_038.minigami.api.config.setting.Setting;
import io.github.tst_038.minigami.paper.config.Settings.LeaderboardSettings;
import io.github.tst_038.minigami.paper.config.Settings.PlayerColours;
import io.github.tst_038.minigami.paper.game.Start;
import io.github.tst_038.minigami.paper.game.TeamPalette;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.function.Function;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;

/** Reads {@code config.yml}. An invalid file means the defaults are used, so the server still starts. */
public final class SettingsLoader {

    public static final String FILE = "config.yml";
    static final int DEFAULT_BLOCKS_PER_TICK = 8192;
    static final int DEFAULT_PARTY_INVITE_SECONDS = 60;

    private static final Setting<Integer> PARTY_INVITE_SECONDS = Setting.of("invite-seconds", Kind.integer(5, 3600),
            "how long a party invite can be accepted").orElse(DEFAULT_PARTY_INVITE_SECONDS);
    private static final Setting<ConfigReader> PARTIES = Setting.of("parties", Kind.section(List.of(PARTY_INVITE_SECONDS)), "parties");
    private static final Setting<Integer> LEADERBOARD_SIZE = Setting.of("size", Kind.integer(1, 100),
            "how many players a leaderboard shows").orElse(LeaderboardSettings.DEFAULT.size());
    private static final Setting<Integer> LEADERBOARD_REFRESH_SECONDS = Setting.of("refresh-seconds", Kind.integer(10, 86_400),
            "how often leaderboards are read again from storage").orElse(LeaderboardSettings.DEFAULT.refreshSeconds());
    private static final Setting<ConfigReader> LEADERBOARDS = Setting.of("leaderboards", Kind.section(List.of(LEADERBOARD_SIZE, LEADERBOARD_REFRESH_SECONDS)),
            "leaderboards");
    private static final Setting<Boolean> NAME_TAG = Setting.of("name-tag", Kind.bool(),
            "whether MiniGami shows its own name tag above players' heads in the team colour").orElse(PlayerColours.DEFAULT.nameTag());
    private static final Setting<Boolean> TAB_LIST = Setting.of("tab-list", Kind.bool(),
            "whether a match shows a player's tab list name in the team colour").orElse(PlayerColours.DEFAULT.tabList());
    private static final Setting<Boolean> CHAT = Setting.of("chat", Kind.bool(),
            "whether a match shows a player's display name, as chat plugins show it, in the team colour").orElse(PlayerColours.DEFAULT.chat());
    private static final Setting<ConfigReader> PLAYER_COLOURS = Setting.of("player-colours", Kind.section(List.of(NAME_TAG, TAB_LIST, CHAT)),
            "where a match shows its players' team colours");
    private static final Setting<Map<String, TextColor>> TEAM_PALETTE = Setting.of("team-palette", Kind.each("team", List::of, Kind.colour()),
            "the teams games hand out, in order: each an id and its colour");

    /**
     * The settings, and why the defaults were used instead if the file is invalid.
     *
     * @param deprecations what the file still loads with but should change, such as a renamed key
     * @param keys the keys the file has and the keys reading it asked for
     */
    public record Loaded(Settings settings, List<ConfigProblem> problems, List<ConfigProblem> deprecations,
            SortedMap<String, List<String>> keys) {
    }

    private SettingsLoader() {
    }

    /** The team palette of the plugin's own {@code config.yml}: what a file without one gets. */
    static TeamPalette bundledPalette() {
        var only = new YamlConfiguration();
        only.set(TEAM_PALETTE.key(), bundled().get(TEAM_PALETTE.key()));
        var reader = ConfigReader.of(FILE, only);
        var palette = palette(reader, bundledText());
        try {
            reader.check();
        } catch (InvalidConfigException e) {
            throw new IllegalStateException("The bundled " + FILE + " has an invalid " + TEAM_PALETTE.key() + ": " + e.problems());
        }
        return palette.orElseThrow(() -> new IllegalStateException("The bundled " + FILE + " has no " + TEAM_PALETTE.key()));
    }

    /**
     * The palette the file sets, which replaces the bundled one as a whole, so it can also have fewer teams; empty when it
     * sets none, or an invalid one, which is then a problem.
     */
    private static Optional<TeamPalette> palette(ConfigReader config, String yaml) {
        var key = TEAM_PALETTE.key();
        if (!config.has(key)) {
            return Optional.empty();
        }
        var twice = writtenTwice(yaml);
        twice.forEach(id -> config.problem(key + "." + id, "is in the palette twice; give each team its own id"));
        var colours = config.read(TEAM_PALETTE);
        var valid = new LinkedHashMap<String, TextColor>();
        colours.forEach((id, colour) -> {
            if (TeamPalette.isValidId(id)) {
                valid.put(id, colour);
            } else {
                config.problem(key + "." + id, "can't be a team id: use lower case letters, digits, dashes and underscores");
            }
        });
        if (colours.size() < TeamPalette.MIN || colours.size() > TeamPalette.MAX) {
            config.problem(key, "has " + colours.size() + " teams; it needs " + TeamPalette.MIN + " to " + TeamPalette.MAX
                    + ", as there are 16 dyes and 16 text colours for teams to differ by");
            return Optional.empty();
        }
        return valid.size() == colours.size() && twice.isEmpty() ? Optional.of(new TeamPalette(valid)) : Optional.empty();
    }

    /** The team ids written twice in the palette, which reading the file would merge into one: the last colour, at the last place. */
    private static Set<String> writtenTwice(String yaml) {
        Node root;
        try {
            root = new Yaml().compose(new StringReader(yaml));
        } catch (YAMLException e) {
            return Set.of();
        }
        if (!(root instanceof MappingNode file)) {
            return Set.of();
        }
        var seen = new HashSet<String>();
        var twice = new LinkedHashSet<String>();
        file.getValue().stream()
                .filter(entry -> entry.getKeyNode() instanceof ScalarNode name && name.getValue().equals(TEAM_PALETTE.key()))
                .map(NodeTuple::getValueNode).filter(MappingNode.class::isInstance).map(MappingNode.class::cast)
                .flatMap(palette -> palette.getValue().stream()).map(NodeTuple::getKeyNode)
                .filter(ScalarNode.class::isInstance).map(id -> ((ScalarNode) id).getValue())
                .filter(id -> !seen.add(id)).forEach(twice::add);
        return twice;
    }

    private static String bundledText() {
        try (var in = SettingsLoader.class.getResourceAsStream("/" + FILE)) {
            return new String(Objects.requireNonNull(in, "bundled " + FILE).readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("The bundled " + FILE + " can't be read", e);
        }
    }

    private static YamlConfiguration bundled() {
        var bundled = new YamlConfiguration();
        try {
            bundled.loadFromString(bundledText());
        } catch (InvalidConfigurationException e) {
            throw new IllegalStateException("The bundled " + FILE + " can't be read", e);
        }
        return bundled;
    }

    /** The HUD of the plugin's own {@code config.yml}, under what the admin's file sets, so a file from before a HUD setting existed still gets it. */
    static ConfigurationSection bundledHud() {
        var bundled = bundled();
        var hud = new YamlConfiguration();
        Optional.ofNullable(bundled.getConfigurationSection("hud")).ifPresent(section -> YamlFiles.overlay(hud, section));
        return hud;
    }

    /** Looks up worlds, so run it on the server thread. */
    public static Loaded load(String yaml, Function<String, World> worlds) {
        var config = new YamlConfiguration();
        try {
            config.loadFromString(yaml);
        } catch (InvalidConfigurationException e) {
            return new Loaded(Settings.DEFAULTS, List.of(new ConfigProblem(FILE, "", "can't be read: " + e.getMessage())),
                    List.of(), Collections.emptySortedMap());
        }
        var reader = ConfigReader.of(FILE, config);
        reader.suggest("lobby", List.of(ConfigValues.HERE));
        var lobby = reader.has("lobby")
                ? Optional.of(ConfigLocations.readWithWorld(reader.section("lobby"), worlds))
                : Optional.<Location>empty();
        int blocksPerTick = reader.has("blocks-per-tick")
                ? reader.integer("blocks-per-tick", 256, 1_000_000) : DEFAULT_BLOCKS_PER_TICK;
        var start = Start.read(reader, Start.DEFAULT);
        int partyInviteSeconds = reader.read(PARTIES).read(PARTY_INVITE_SECONDS);
        var boards = reader.read(LEADERBOARDS);
        var leaderboards = new LeaderboardSettings(boards.read(LEADERBOARD_SIZE), boards.read(LEADERBOARD_REFRESH_SECONDS));
        var palette = palette(reader, yaml).orElse(Settings.DEFAULTS.teamPalette());
        var colours = reader.read(PLAYER_COLOURS);
        var playerColours = new PlayerColours(colours.read(NAME_TAG), colours.read(TAB_LIST), colours.read(CHAT));
        var hud = bundledHud();
        if (reader.has("hud")) {
            reader.section("hud").keys();
            var own = config.getConfigurationSection("hud");
            if (own != null) {
                YamlFiles.overlay(hud, own);
            }
        }
        var keys = YamlFiles.keys(config, reader);
        try {
            reader.check();
            return new Loaded(new Settings(lobby, blocksPerTick, hud, start, partyInviteSeconds, leaderboards, palette, playerColours), List.of(),
                    reader.deprecations(), keys);
        } catch (InvalidConfigException e) {
            return new Loaded(Settings.DEFAULTS, e.problems(), reader.deprecations(), keys);
        }
    }
}
