package io.github.tst_038.minigami.api.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ConfigListsTest {

    private static YamlConfiguration yaml(String text) throws Exception {
        var config = new YamlConfiguration();
        config.loadFromString(text);
        return config;
    }

    @Test
    void addPutsTheValueAtTheEnd() throws Exception {
        assertEquals(List.of("spleef", "koth"), ConfigLists.added(yaml("games: [spleef]"), "games", "koth"));
    }

    @Test
    void addStartsAMissingListAndTurnsASingleValueIntoOne() throws Exception {
        assertEquals(List.of("a"), ConfigLists.added(yaml("other: 1"), "region", "a"));
        assertEquals(List.of("a", "b"), ConfigLists.added(yaml("region: a"), "region", "b"));
    }

    @Test
    void addRefusesASection() throws Exception {
        var refusal = assertThrows(FileEditor.Refusal.class, () -> ConfigLists.added(yaml("point:\n  x: 1"), "point", "a"));
        assertEquals("edit.not-a-list", refusal.key());
    }

    @Test
    void removeTakesTheFirstMatchOnly() throws Exception {
        assertEquals(List.of("koth", "spleef"), ConfigLists.removed(yaml("games: [spleef, koth, spleef]"), "games", "spleef"));
    }

    @Test
    void removeMatchesASectionAsItIsShown() throws Exception {
        var config = yaml("games: [spleef, { game: spleef, variant: decay }]");
        var shown = ConfigLists.items(config, "games").get(1);

        assertEquals(List.of("spleef"), ConfigLists.removed(config, "games", shown));
        assertEquals(List.of("spleef"), ConfigLists.removed(config, "games", "{game: spleef,variant: decay}"));
    }

    @Test
    void removeRefusesWhatTheListLacks() throws Exception {
        assertEquals("edit.not-in-list", assertThrows(FileEditor.Refusal.class,
                () -> ConfigLists.removed(yaml("games: [spleef]"), "games", "koth")).key());
        assertEquals("edit.not-a-list", assertThrows(FileEditor.Refusal.class,
                () -> ConfigLists.removed(yaml("games: spleef"), "games", "spleef")).key());
    }

    @Test
    void itemsAndKeysListWhatRemoveCompletes() throws Exception {
        var config = yaml("games: [spleef, { game: koth }]\nrewards:\n  taking-part: [{ chance: 25 }]\nwhen: x");

        assertEquals(List.of("spleef", "{game: koth}"), ConfigLists.items(config, "games"));
        assertEquals(List.of(), ConfigLists.items(config, "when"));
        assertEquals(List.of("games", "rewards.taking-part"), ConfigLists.keys(config));
    }
}
