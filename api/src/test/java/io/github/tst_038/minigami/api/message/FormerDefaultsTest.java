package io.github.tst_038.minigami.api.message;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.StringReader;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class FormerDefaultsTest {

    private static final FormerDefaults FORMER = FormerDefaults.read(new StringReader("""
            stats.variant:
              - "<gray> - %variant%<gray>: %played% played, %wins% won"
              - "<gray> - %variant%<gray>: %played% played, %wins% won, %losses% lost"
            stats.stat:
              - "<gray> - %stat%: <white>%amount%"
            """));

    private static YamlConfiguration yaml(String text) throws Exception {
        var config = new YamlConfiguration();
        config.loadFromString(text);
        return config;
    }

    private static final String CURRENT = """
            stats:
              # %variant%: the variant
              variant: "<yellow> %variant%"
              stat: "<gray>   %stat%: <white>%amount%"
            """;

    @Test
    void readsTheTextsPerKeyWithTheDotsInTheKey() {
        assertEquals(2, FORMER.of("stats.variant").size());
        assertEquals(List.of(), FORMER.of("stats.other"));
    }

    @Test
    void anUneditedFormerTextIsReplacedByTheCurrentOneAndAnEditedTextStays() throws Exception {
        var texts = yaml("""
                stats:
                  variant: "<gray> - %variant%<gray>: %played% played, %wins% won, %losses% lost"
                  stat: "<red>%stat% is %amount%"
                """);

        var replaced = FORMER.upgrade(texts, yaml(CURRENT));

        assertEquals(List.of("stats.variant"), replaced);
        assertEquals("<yellow> %variant%", texts.getString("stats.variant"));
        assertEquals(List.of("%variant%: the variant"), texts.getComments("stats.variant"));
        assertEquals("<red>%stat% is %amount%", texts.getString("stats.stat"));
    }

    @Test
    void aTextThatAlreadyIsTheCurrentOneIsNotReported() throws Exception {
        var texts = yaml(CURRENT);

        assertEquals(List.of(), FORMER.upgrade(texts, yaml(CURRENT)));
    }

    @Test
    void aKeyTheCurrentTextsLackIsLeftAlone() throws Exception {
        var texts = yaml("stats: { stat: \"<gray> - %stat%: <white>%amount%\" }");

        assertEquals(List.of(), FORMER.upgrade(texts, yaml("stats: { variant: x }")));
        assertEquals("<gray> - %stat%: <white>%amount%", texts.getString("stats.stat"));
    }

    @Test
    void anEditedTextWithAPlaceholderTheDefaultLostIsWarnedAbout() throws Exception {
        var texts = yaml("stats: { variant: \"<aqua>%variant%: %played% games, %player_name%\" }");

        assertEquals(List.of("stats.variant uses %played%, which its default text no longer has; see it with /mga messages info stats.variant"),
                FORMER.lostPlaceholders(texts, yaml(CURRENT)));
    }

    @Test
    void placeholderApiNamesAndNamesTheDefaultStillHasAreNotWarnedAbout() throws Exception {
        var texts = yaml("stats: { variant: \"%prefix%<aqua>%variant% %player_name% %wins_total%\", stat: \"%stat%\" }");

        assertEquals(List.of(), FORMER.lostPlaceholders(texts, yaml(CURRENT)));
    }
}
