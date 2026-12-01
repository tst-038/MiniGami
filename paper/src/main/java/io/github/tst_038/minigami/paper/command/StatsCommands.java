package io.github.tst_038.minigami.paper.command;

import static io.github.tst_038.minigami.paper.command.Nodes.ADMIN;
import static io.github.tst_038.minigami.paper.command.Nodes.bySender;
import static io.github.tst_038.minigami.paper.command.Nodes.string;
import static io.github.tst_038.minigami.paper.command.Nodes.suggest;

import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import io.github.tst_038.minigami.api.message.Messages;
import io.github.tst_038.minigami.core.stat.Stat;
import io.github.tst_038.minigami.paper.stats.StatsAdmin;
import io.github.tst_038.minigami.paper.stats.StatsFocus;
import io.github.tst_038.minigami.paper.stats.StatsView;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Optional;
import org.bukkit.entity.Player;

/**
 * {@code /mg stats [player] [game] [stat]}, {@code /mg stats <player> <game> arena <arena>}, {@code /mg leaderboard <game> [stat] [variant]}
 * and {@code /mg leaderboard <game> <stat> arena <arena> [variant]}, for everyone. The word {@code arena} comes before an arena, so a
 * stat or variant can't be called that.
 */
final class StatsCommands {

    private static final String CONFIRM = "confirm";
    private static final String ARENA = "arena";

    private StatsCommands() {
    }

    static ArgumentBuilder<CommandSourceStack, ?> stats(StatsView view, Messages messages) {
        return Commands.literal("stats")
                .executes(bySender((sender, context) -> {
                    if (context.getSource().getExecutor() instanceof Player player) {
                        view.show(sender, player, StatsFocus.EVERY_GAME);
                    } else {
                        messages.send(sender, "stats.name-a-player");
                    }
                }))
                .then(Commands.argument("player", StringArgumentType.word())
                        .suggests(suggest(view::onlineNames))
                        .executes(bySender((sender, context) -> view.show(sender, string(context, "player"), StatsFocus.EVERY_GAME)))
                        .then(Commands.argument("game", StringArgumentType.word())
                                .suggests(suggest(view::gameIds))
                                .executes(bySender((sender, context) ->
                                        view.show(sender, string(context, "player"), StatsFocus.game(string(context, "game")))))
                                .then(Commands.literal(ARENA).then(arena(view).executes(bySender((sender, context) -> view.show(sender,
                                        string(context, "player"), StatsFocus.arena(string(context, "game"), string(context, ARENA)))))))
                                .then(Commands.argument("stat", StringArgumentType.word())
                                        .suggests(suggest(context -> view.boardStats(string(context, "game"))))
                                        .executes(bySender((sender, context) -> view.show(sender, string(context, "player"),
                                                StatsFocus.stat(string(context, "game"), string(context, "stat"))))))));
    }

    static ArgumentBuilder<CommandSourceStack, ?> leaderboard(StatsView view) {
        return Commands.literal("leaderboard")
                .then(Commands.argument("game", StringArgumentType.word())
                        .suggests(suggest(view::gameIds))
                        .executes(bySender((sender, context) -> view.top(sender, string(context, "game"), Stat.WINS, Optional.empty(), Optional.empty())))
                        .then(Commands.argument("stat", StringArgumentType.word())
                                .suggests(suggest(context -> view.boardStats(string(context, "game"))))
                                .executes(bySender((sender, context) ->
                                        view.top(sender, string(context, "game"), string(context, "stat"), Optional.empty(), Optional.empty())))
                                .then(Commands.literal(ARENA).then(arena(view)
                                        .executes(bySender((sender, context) -> view.top(sender, string(context, "game"), string(context, "stat"),
                                                Optional.empty(), Optional.of(string(context, ARENA)))))
                                        .then(variant(view).executes(bySender((sender, context) -> view.top(sender, string(context, "game"),
                                                string(context, "stat"), Optional.of(string(context, "variant")), Optional.of(string(context, ARENA))))))))
                                .then(variant(view).executes(bySender((sender, context) -> view.top(sender, string(context, "game"),
                                        string(context, "stat"), Optional.of(string(context, "variant")), Optional.empty()))))));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> arena(StatsView view) {
        return Commands.argument(ARENA, StringArgumentType.word()).suggests(suggest(context -> view.arenaIds(string(context, "game"))));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> variant(StatsView view) {
        return Commands.argument("variant", StringArgumentType.word()).suggests(suggest(context -> view.variantIds(string(context, "game"))));
    }

    /** {@code /mga stats add|set <player> <game> <stat> <amount>}, and {@code reset <player> [game]} and {@code reset-game <game> [variant]}, which ask for {@code confirm}. */
    static ArgumentBuilder<CommandSourceStack, ?> admin(StatsAdmin admin, StatsView view, Messages messages) {
        return Commands.literal("stats")
                .requires(ADMIN)
                .then(Commands.literal("add").then(edit(view, LongArgumentType.longArg(),
                        (sender, context) -> admin.add(sender, string(context, "player"), string(context, "game"), string(context, "stat"),
                                LongArgumentType.getLong(context, "amount")))))
                .then(Commands.literal("set").then(edit(view, LongArgumentType.longArg(0),
                        (sender, context) -> admin.set(sender, string(context, "player"), string(context, "game"), string(context, "stat"),
                                LongArgumentType.getLong(context, "amount")))))
                .then(Commands.literal("reset")
                        .then(player(view)
                                .executes(bySender((sender, context) -> messages.send(sender, "stats.admin.confirm")))
                                .then(Commands.literal(CONFIRM).executes(bySender((sender, context) ->
                                        admin.resetPlayer(sender, string(context, "player"), Optional.empty()))))
                                .then(game(view)
                                        .executes(bySender((sender, context) -> messages.send(sender, "stats.admin.confirm")))
                                        .then(Commands.literal(CONFIRM).executes(bySender((sender, context) ->
                                                admin.resetPlayer(sender, string(context, "player"), Optional.of(string(context, "game")))))))))
                .then(Commands.literal("reset-game")
                        .then(game(view)
                                .executes(bySender((sender, context) -> messages.send(sender, "stats.admin.confirm")))
                                .then(Commands.literal(CONFIRM).executes(bySender((sender, context) ->
                                        admin.resetGame(sender, string(context, "game"), Optional.empty()))))
                                .then(variant(view)
                                        .executes(bySender((sender, context) -> messages.send(sender, "stats.admin.confirm")))
                                        .then(Commands.literal(CONFIRM).executes(bySender((sender, context) ->
                                                admin.resetGame(sender, string(context, "game"), Optional.of(string(context, "variant")))))))));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> player(StatsView view) {
        return Commands.argument("player", StringArgumentType.word()).suggests(suggest(view::onlineNames));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> game(StatsView view) {
        return Commands.argument("game", StringArgumentType.word()).suggests(suggest(view::gameIds));
    }

    /** {@code <player> <game> <stat> <amount>}, run by the action. */
    private static ArgumentBuilder<CommandSourceStack, ?> edit(StatsView view, com.mojang.brigadier.arguments.ArgumentType<Long> amount,
            Nodes.Action<org.bukkit.command.CommandSender> action) {
        return player(view).then(game(view).then(Commands.argument("stat", StringArgumentType.word())
                .suggests(suggest(context -> view.boardStats(string(context, "game"))))
                .then(Commands.argument("amount", amount).executes(bySender(action)))));
    }
}
