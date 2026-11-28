package io.github.tst_038.minigami.paper.command;

import static io.github.tst_038.minigami.paper.command.Nodes.ADMIN;
import static io.github.tst_038.minigami.paper.command.Nodes.PLAYER;
import static io.github.tst_038.minigami.paper.command.Nodes.byPlayer;
import static io.github.tst_038.minigami.paper.command.Nodes.bySender;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.ArgumentBuilder;
import io.github.tst_038.minigami.api.command.EditCommands;
import io.github.tst_038.minigami.api.message.MessageEditor;
import io.github.tst_038.minigami.api.message.Messages;
import io.github.tst_038.minigami.api.config.ConfigValues;
import io.github.tst_038.minigami.paper.edit.ConfigEditor;
import io.github.tst_038.minigami.paper.edit.ConfigEditor.Kind;
import io.github.tst_038.minigami.paper.info.ConfigInfo;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Optional;
import java.util.function.Supplier;
import org.bukkit.Location;

/** {@code /mga config info|set|unset|add|remove}, {@code /mga messages set|unset|info}, and {@code /mga lobby set|tp} for the one setting admins change most. */
final class ConfigCommands {

    private ConfigCommands() {
    }

    static ArgumentBuilder<CommandSourceStack, ?> config(ConfigEditor editor, ConfigInfo info, Command<CommandSourceStack> help) {
        return Commands.literal("config")
                .requires(ADMIN)
                .executes(help)
                .then(Commands.literal("info").executes(bySender((sender, context) -> info.config(sender))))
                .then(Edits.set(editor, Kind.CONFIG, context -> ""))
                .then(Edits.unset(editor, Kind.CONFIG, context -> ""))
                .then(Edits.add(editor, Kind.CONFIG, context -> ""))
                .then(Edits.remove(editor, Kind.CONFIG, context -> ""));
    }

    static ArgumentBuilder<CommandSourceStack, ?> messages(MessageEditor editor, Command<CommandSourceStack> help) {
        return EditCommands.messages("messages", editor, "/mga messages set ").requires(ADMIN).executes(help);
    }

    /** @param lobby the lobby currently loaded */
    static ArgumentBuilder<CommandSourceStack, ?> lobby(ConfigEditor editor, Supplier<Optional<Location>> lobby, Messages messages,
            Command<CommandSourceStack> help) {
        return Commands.literal("lobby")
                .requires(ADMIN.and(PLAYER))
                .executes(help)
                .then(Commands.literal("set").executes(byPlayer((player, context) ->
                        editor.set(player, Kind.CONFIG, "", "lobby", ConfigValues.HERE))))
                .then(Commands.literal("tp").executes(byPlayer((player, context) -> lobby.get().ifPresentOrElse(
                        player::teleportAsync, () -> messages.send(player, "lobby.none")))));
    }
}
