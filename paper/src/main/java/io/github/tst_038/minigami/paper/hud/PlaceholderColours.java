package io.github.tst_038.minigami.paper.hud;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

/** The legacy text format of placeholder values: {@code §x§r§r§g§g§b§b} keeps a hex colour instead of rounding it to one of the 16 legacy colours. */
public final class PlaceholderColours {

    public static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .character(LegacyComponentSerializer.SECTION_CHAR).hexColors().useUnusualXRepeatedCharacterHexFormat().build();

    private PlaceholderColours() {
    }
}
