package io.github.tst_038.minigami.paper.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.tst_038.minigami.api.colour.ColourNames;
import io.github.tst_038.minigami.api.message.Messages;
import io.github.tst_038.minigami.paper.config.Settings;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class TeamPaletteTest {

    private static TeamPalette palette(String... idsAndColours) {
        var colours = new LinkedHashMap<String, TextColor>();
        for (int i = 0; i < idsAndColours.length; i += 2) {
            colours.put(idsAndColours[i], ColourNames.parse(idsAndColours[i + 1]).orElseThrow());
        }
        return new TeamPalette(colours);
    }

    private static Messages messages(String yaml) throws Exception {
        var texts = new YamlConfiguration();
        texts.loadFromString(yaml);
        return new Messages(texts, Logger.getAnonymousLogger());
    }

    @Test
    void theBundledPaletteAndNamesLoadWithoutWarnings() throws Exception {
        String bundled;
        try (var in = getClass().getResourceAsStream("/messages/en.yml")) {
            bundled = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertEquals(List.of(), Settings.DEFAULTS.teamPalette().warnings(messages(bundled)));
    }

    @Test
    void aTeamWithoutANameIsAWarningThatSaysHowToNameIt() throws Exception {
        var warnings = palette("red", "red_dye", "navy", "#001f5b").warnings(messages("team: { red: Red }"));

        assertEquals(List.of("Team navy of the team-palette has no name; set one with /mga messages set team.navy <name>"), warnings);
    }

    @Test
    void aNameThatSetsAColourOtherThanItsTeamsIsAWarning() throws Exception {
        var teams = palette("red", "red_dye", "blue", "blue_dye", "green", "green_dye", "yellow", "yellow_dye");

        var warnings = teams.warnings(messages("team: { red: '<red>Red', blue: 'Blue <gray>Team', green: '<bold>Green', yellow: '<#fed83d>Yellow' }"));

        assertEquals(List.of("team.red sets its own colour; remove the colour tag so the name shows the team's colour, #B02E26",
                "team.blue sets its own colour; remove the colour tag so the name shows the team's colour, #3C44AA"), warnings);
    }

    @Test
    void twoTeamsWithTheSameNearestDyeAreAWarning() throws Exception {
        var names = "team: { red: Red, crimson: Crimson, sky: Sky, blue: Blue, also-blue: Blue }";

        // #a02020 is nearest to the red dye (#b02e26), which the red team has exactly.
        assertEquals(List.of("Teams red and crimson of the team-palette have the same nearest dye, red, so their blocks can't both take it;"
                + " give crimson a colour nearer another dye"), palette("crimson", "#a02020", "red", "red_dye").warnings(messages(names)));
        assertEquals(List.of("Teams blue and also-blue of the team-palette have the same nearest dye, blue, so their blocks can't both take it;"
                + " give also-blue a colour nearer another dye"), palette("blue", "blue_dye", "also-blue", "blue_dye").warnings(messages(names)));
        assertEquals(List.of(), palette("red", "red_dye", "sky", "light_blue").warnings(messages(names)));
    }

    @Test
    void aTeamMovedOffItsNearestDyeToMakeRoomSharesItWithNoOne() throws Exception {
        // #ad1668 is nearest red, which the red team has, and takes magenta instead; #d304ed, nearest magenta, then gets purple.
        var names = "team: { red: Red, rose: Rose, violet: Violet }";

        assertEquals(List.of("Teams red and rose of the team-palette have the same nearest dye, red, so their blocks can't both take it;"
                + " give rose a colour nearer another dye"), palette("red", "red_dye", "rose", "#ad1668", "violet", "#d304ed").warnings(messages(names)));
    }

    @Test
    void aPaletteHasTwoToSixteenTeamsWithValidIds() {
        assertThrows(IllegalArgumentException.class, () -> palette("red", "red_dye"));
        assertThrows(IllegalArgumentException.class, () -> new TeamPalette(new LinkedHashMap<>(Map.of("Red", ColourNames.parse("red").orElseThrow(),
                "blue", ColourNames.parse("blue").orElseThrow()))));
    }

    @Test
    void teamsAreInPaletteOrder() {
        var teams = palette("navy", "#001f5b", "red", "red_dye");

        assertEquals(List.of("navy", "red"), teams.ids());
        assertEquals("red", teams.id(1));
        assertEquals(TextColor.color(0x001F5B), teams.colour(0));
    }
}
