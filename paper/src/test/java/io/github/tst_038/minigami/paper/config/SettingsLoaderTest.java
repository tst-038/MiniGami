package io.github.tst_038.minigami.paper.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.api.config.ConfigProblem;
import io.github.tst_038.minigami.core.colour.ColourMatch;
import io.github.tst_038.minigami.paper.game.Start;
import io.github.tst_038.minigami.paper.game.TeamPalette;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import io.github.tst_038.minigami.api.config.ConfigLocations;
import org.bukkit.Location;
import org.bukkit.DyeColor;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.junit.jupiter.api.Test;

class SettingsLoaderTest {

    private final World world = (World) Proxy.newProxyInstance(World.class.getClassLoader(), new Class<?>[] {World.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "getName" -> "world";
                case "equals" -> proxy == args[0];
                case "hashCode" -> 1;
                default -> throw new UnsupportedOperationException(method.getName());
            });

    private SettingsLoader.Loaded load(String yaml) {
        return SettingsLoader.load(yaml, name -> name.equals("world") ? world : null);
    }

    @Test
    void readsTheLobby() {
        var loaded = load("lobby: { world: world, x: 0.5, y: 64, z: 0.5, yaw: 180 }");

        assertEquals(List.of(), loaded.problems());
        assertEquals(Optional.of(new Location(world, 0.5, 64, 0.5, 180, 0)), loaded.settings().lobby());
    }

    @Test
    void aLobbyWrittenToTheBundledFileLoadsBackAndKeepsItsComments() throws Exception {
        var config = new YamlConfiguration();
        try (var bundled = getClass().getClassLoader().getResourceAsStream(SettingsLoader.FILE)) {
            config.loadFromString(new String(bundled.readAllBytes(), StandardCharsets.UTF_8));
        }
        config.set("lobby", ConfigLocations.writeWithWorld(new Location(world, 1.5, 70, -2.5, 90, 10)));

        var saved = config.saveToString();

        assertTrue(saved.contains("Set it in-game with /mga lobby set"), saved);
        assertEquals(Optional.of(new Location(world, 1.5, 70, -2.5, 90, 10)), load(saved).settings().lobby());
    }

    @Test
    void timingsDefaultToHowTheyWereBeforeTheyCouldBeSet() {
        var settings = load("").settings();

        assertEquals(Start.DEFAULT, settings.start());
        assertEquals(60, settings.partyInviteSeconds());
        assertEquals(Settings.LeaderboardSettings.DEFAULT, settings.leaderboards());
    }

    @Test
    void readsTheTimings() {
        var loaded = load("{start: {seconds: 45}, parties: {invite-seconds: 120}, leaderboards: {size: 5, refresh-seconds: 60}}");

        assertEquals(List.of(), loaded.problems());
        assertEquals(new Start(45, 3), loaded.settings().start());
        assertEquals(120, loaded.settings().partyInviteSeconds());
        assertEquals(new Settings.LeaderboardSettings(5, 60), loaded.settings().leaderboards());
    }

    @Test
    void theBundledFileMatchesTheDefaults() throws Exception {
        try (var bundled = getClass().getClassLoader().getResourceAsStream(SettingsLoader.FILE)) {
            var loaded = load(new String(bundled.readAllBytes(), StandardCharsets.UTF_8));
            assertEquals(List.of(), loaded.problems());
            assertEquals(Start.DEFAULT, loaded.settings().start());
            assertEquals(Settings.LeaderboardSettings.DEFAULT, loaded.settings().leaderboards());
            assertEquals(Settings.PlayerColours.DEFAULT, loaded.settings().playerColours());
        }
    }

    @Test
    void playerColoursAreOnUnlessTheFileTurnsThemOff() {
        assertEquals(new Settings.PlayerColours(true, true, true), load("").settings().playerColours());

        var loaded = load("player-colours: { name-tag: false }");

        assertEquals(List.of(), loaded.problems());
        assertEquals(new Settings.PlayerColours(false, true, true), loaded.settings().playerColours());
        assertEquals(new Settings.PlayerColours(true, false, true), load("player-colours: { tab-list: false }").settings().playerColours());
        assertEquals(new Settings.PlayerColours(true, true, false), load("player-colours: { chat: false }").settings().playerColours());
        assertEquals(new Settings.PlayerColours(false, false, false),
                load("player-colours: { name-tag: false, tab-list: false, chat: false }").settings().playerColours());
    }

    @Test
    void aPlayerColoursSwitchThatIsNoBooleanIsReported() {
        assertFalse(load("player-colours: { chat: maybe }").problems().isEmpty());
    }

    @Test
    void theBundledFileHasNoLobby() {
        var loaded = load("# lobby: { world: world, x: 0.5, y: 64, z: 0.5 }");

        assertEquals(List.of(), loaded.problems());
        assertEquals(Optional.empty(), loaded.settings().lobby());
    }

    @Test
    void theHudOverlaysTheBundledOne() {
        var hud = load("hud: { titles: false }").settings().hud();

        assertEquals(false, hud.get("titles"));
        assertEquals("<gray>Game: <white>%game%", hud.getStringList("sidebar.waiting").get(1));
    }

    @Test
    void invalidFileFallsBackToDefaultsWithEveryProblem() {
        var loaded = load("lobby: { world: wrld, x: 1, y: 64 }\nlobbby: 1");

        assertEquals(Settings.DEFAULTS, loaded.settings());
        assertEquals(List.of(
                "config.yml: lobby.world: no loaded world 'wrld'",
                "config.yml: lobby.z: is missing",
                "config.yml: lobbby: unknown key"), loaded.problems().stream().map(ConfigProblem::toString).toList());
    }

    @Test
    void brokenYamlFallsBackToDefaults() {
        var loaded = load("lobby: [unclosed");

        assertEquals(Settings.DEFAULTS, loaded.settings());
        assertTrue(loaded.problems().getFirst().toString().startsWith("config.yml: can't be read"));
    }

    @Test
    void theDefaultPaletteIsTheSixteenDyesWithTheFirstFourIdsAsBefore() {
        var palette = Settings.DEFAULTS.teamPalette();

        assertEquals(List.of("red", "blue", "green", "yellow", "light_blue", "magenta", "white", "gray", "orange", "lime", "pink", "light_gray",
                "brown", "purple", "cyan", "black"), palette.ids());
        palette.ids().forEach(id -> assertEquals(Optional.of(dye(DyeColor.valueOf(id.toUpperCase(Locale.ROOT)))), palette.colour(id), id));
        assertEquals(TextColor.color(0x5E7C16), palette.colour(2), "team 3 is the green dye, darker than the green text colour");
        assertEquals(Settings.DEFAULTS.teamPalette(), load("").settings().teamPalette());
    }

    @Test
    void afterTheFirstFourEachDefaultTeamIsTheDyeMostUnlikeAllBeforeItAndBlackComesLast() {
        var ids = Settings.DEFAULTS.teamPalette().ids();
        var order = new ArrayList<>(ids.subList(0, 4).stream().map(id -> DyeColor.valueOf(id.toUpperCase(Locale.ROOT))).toList());
        var rest = new ArrayList<>(Arrays.asList(DyeColor.values()));
        rest.removeAll(order);
        rest.remove(DyeColor.BLACK);
        while (!rest.isEmpty()) {
            var next = rest.stream().max(Comparator.comparingDouble(dye -> order.stream().mapToDouble(earlier -> distance(dye, earlier)).min().orElseThrow()))
                    .orElseThrow();
            order.add(next);
            rest.remove(next);
        }
        order.add(DyeColor.BLACK);

        assertEquals(order.stream().map(dye -> dye.name().toLowerCase(Locale.ROOT)).toList(), ids);
    }

    @Test
    void aPaletteInTheFileReplacesTheBundledOneWhole() {
        var loaded = load("team-palette: { navy: '#001f5b', red: red, light_blue: light_blue }");

        assertEquals(List.of(), loaded.problems());
        var palette = loaded.settings().teamPalette();
        assertEquals(List.of("navy", "red", "light_blue"), palette.ids());
        assertEquals(Optional.of(TextColor.color(0x001F5B)), palette.colour("navy"));
        assertEquals(Optional.of(NamedTextColor.RED), palette.colour("red"), "a bare text colour name keeps its text meaning");
        assertEquals(Optional.of(dye(DyeColor.LIGHT_BLUE)), palette.colour("light_blue"));
    }

    @Test
    void aBadPaletteIsAProblemAndTheDefaultsApply() {
        var loaded = load("team-palette: { Red: red_dye, blue: sky, green_: green_dye }");

        assertEquals(Settings.DEFAULTS, loaded.settings());
        var problems = loaded.problems().stream().map(ConfigProblem::toString).sorted(String.CASE_INSENSITIVE_ORDER).toList();
        assertEquals(3, problems.size(), problems.toString());
        assertEquals("config.yml: team-palette.blue: unknown colour 'sky'; use a text colour (black, dark_blue, dark_green, dark_aqua, dark_red, "
                + "dark_purple, gold, gray, dark_gray, blue, green, aqua, red, light_purple, yellow, white), a dye as <dye>_dye (white_dye, orange_dye, "
                + "magenta_dye, light_blue_dye, yellow_dye, lime_dye, pink_dye, gray_dye, light_gray_dye, cyan_dye, purple_dye, blue_dye, brown_dye, "
                + "green_dye, red_dye, black_dye), the name of a dye that is no text colour (orange, magenta, light_blue, lime, pink, light_gray, cyan, "
                + "purple, brown) or #rrggbb", problems.get(0));
        assertEquals("config.yml: team-palette.green_: can't be a team id: use lower case letters, digits, dashes and underscores", problems.get(1));
        assertEquals("config.yml: team-palette.Red: can't be a team id: use lower case letters, digits, dashes and underscores", problems.get(2));
    }

    @Test
    void aPaletteHasTwoToSixteenTeams() {
        var one = load("team-palette: { red: red_dye }");
        var seventeen = new StringBuilder("team-palette:\n");
        for (int i = 1; i <= 17; i++) {
            seventeen.append("  team-").append(i).append(": '#0000").append(String.format("%02x", i)).append("'\n");
        }

        assertEquals(List.of("config.yml: team-palette: has 1 teams; it needs 2 to 16, as there are 16 dyes and 16 text colours for teams to differ by"),
                one.problems().stream().map(ConfigProblem::toString).toList());
        assertEquals(List.of("config.yml: team-palette: has 17 teams; it needs 2 to 16, as there are 16 dyes and 16 text colours for teams to differ by"),
                load(seventeen.toString()).problems().stream().map(ConfigProblem::toString).toList());
    }

    @Test
    void aTeamIdTwiceInThePaletteIsAProblem() {
        var loaded = load("team-palette:\n  red: red_dye\n  blue: blue_dye\n  red: orange_dye\n");

        assertEquals(Settings.DEFAULTS, loaded.settings());
        assertEquals(List.of("config.yml: team-palette.red: is in the palette twice; give each team its own id"),
                loaded.problems().stream().map(ConfigProblem::toString).toList());
    }

    @Test
    void teamIdsAreLowerCaseWordsPartedByDashesOrUnderscores() {
        assertTrue(TeamPalette.isValidId("light_blue"));
        assertTrue(TeamPalette.isValidId("team-2"));
        assertEquals(false, TeamPalette.isValidId("Light_Blue"));
        assertEquals(false, TeamPalette.isValidId("_red"));
        assertEquals(false, TeamPalette.isValidId("red blue"));
    }

    private static TextColor dye(DyeColor dye) {
        return TextColor.color(dye.getColor().asRGB());
    }

    // The distance teams are matched to colours with, so the order follows what MiniGami itself calls near.
    private static double distance(DyeColor one, DyeColor other) {
        return ColourMatch.distance(one.getColor().asRGB(), other.getColor().asRGB());
    }
}
