package io.github.tst_038.minigami.paper.command;

import static io.github.tst_038.minigami.paper.command.Nodes.ADMIN;
import static io.github.tst_038.minigami.paper.command.Nodes.BAN;
import static io.github.tst_038.minigami.paper.command.Nodes.HELPER;
import static io.github.tst_038.minigami.paper.command.Nodes.JOIN_ARENA;
import static io.github.tst_038.minigami.paper.command.Nodes.MOD;
import static io.github.tst_038.minigami.paper.command.Nodes.PLAYER;
import static io.github.tst_038.minigami.paper.command.Nodes.byPlayer;
import static io.github.tst_038.minigami.paper.command.Nodes.bySender;
import static io.github.tst_038.minigami.paper.command.Nodes.joining;
import static io.github.tst_038.minigami.paper.command.Nodes.player;
import static io.github.tst_038.minigami.paper.command.Nodes.players;
import static io.github.tst_038.minigami.paper.command.Nodes.string;
import static io.github.tst_038.minigami.paper.command.Nodes.suggest;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.tst_038.minigami.api.command.PlayerTargets;
import io.github.tst_038.minigami.api.message.MessageEditor;
import io.github.tst_038.minigami.api.message.Messages;
import io.github.tst_038.minigami.paper.arena.ArenaSetup;
import io.github.tst_038.minigami.paper.ban.BanAdmin;
import io.github.tst_038.minigami.paper.arena.LootSetup;
import io.github.tst_038.minigami.paper.arena.TerrainSetup;
import io.github.tst_038.minigami.paper.diagnosis.Doctor;
import io.github.tst_038.minigami.paper.game.Variant;
import io.github.tst_038.minigami.paper.edit.ConfigEditor;
import io.github.tst_038.minigami.paper.edit.GameRenamer;
import io.github.tst_038.minigami.paper.info.ConfigInfo;
import io.github.tst_038.minigami.paper.kit.KitAdmin;
import io.github.tst_038.minigami.paper.loot.LootAdmin;
import io.github.tst_038.minigami.paper.match.MatchAdmin;
import io.github.tst_038.minigami.paper.match.PublicMatches;
import io.github.tst_038.minigami.paper.match.RunningMatches;
import io.github.tst_038.minigami.paper.night.Nights;
import io.github.tst_038.minigami.paper.schedule.Schedules;
import io.github.tst_038.minigami.paper.party.PartyService;
import io.github.tst_038.minigami.paper.session.SnapshotAdmin;
import io.github.tst_038.minigami.paper.stats.PlaceholderGuide;
import io.github.tst_038.minigami.paper.stats.StatsAdmin;
import io.github.tst_038.minigami.paper.stats.StatsView;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * The two commands. {@code /mga} is what players use: list, join, leave, stats, parties, nights and schedules.
 * {@code /mga} is for staff and follows one pattern: {@code /mga <thing> create …} and {@code /mga <thing> <id> <action>};
 * typing a part without the rest lists what can follow. Its parts are hidden from players without the rank they need:
 * {@code minigami.helper}, {@code .mod} or {@code .admin}.
 */
public final class GamesCommand {

    /** The variant word that plays the game itself. */
    public static final String BASE = Variant.DEFAULT_ID;

    private GamesCommand() {
    }

    private static Optional<String> variant(String typed) {
        return BASE.equals(typed) ? Optional.empty() : Optional.of(typed);
    }

    private static Collection<String> playerVariants(PublicMatches publicMatches, CommandContext<CommandSourceStack> context) {
        var ids = new ArrayList<>(publicMatches.variantIds(context.getSource().getSender(), string(context, "game")));
        if (JOIN_ARENA.test(context.getSource())) {
            ids.add(BASE);
        }
        return ids;
    }

    private static Collection<String> staffVariants(PublicMatches publicMatches, CommandContext<CommandSourceStack> context) {
        var ids = new ArrayList<>(publicMatches.variantIds(string(context, "game")));
        ids.add(BASE);
        return ids;
    }

    private static void joinSelf(Messages messages, PublicMatches publicMatches, CommandContext<CommandSourceStack> context, Optional<String> variant, Optional<String> arena) {
        if (context.getSource().getExecutor() instanceof Player player) {
            publicMatches.join(player, string(context, "game"), variant, arena);
        } else {
            messages.send(context.getSource().getSender(), "join.name-a-player");
        }
    }

    /** {@code /mg}: everything a player may do. */
    public static LiteralCommandNode<CommandSourceStack> playerRoot(Messages messages, PublicMatches publicMatches, RunningMatches running, PartyService parties, Nights nights,
            Schedules schedules, StatsView stats) {
        var help = Help.command(messages);
        return Commands.literal("mg")
                .executes(help)
                .then(Commands.literal("list").executes(bySender((sender, context) -> publicMatches.list(sender))))
                .then(Commands.literal("join")
                        .requires(PLAYER)
                        .then(Commands.argument("game", StringArgumentType.word())
                                .suggests(suggest(context -> publicMatches.gameIds(context.getSource().getSender())))
                                .executes(bySender((sender, context) -> joinSelf(messages, publicMatches, context, Optional.empty(), Optional.empty())))
                                .then(Commands.argument("variant", StringArgumentType.word())
                                        .suggests(suggest(context -> playerVariants(publicMatches, context)))
                                        .executes(bySender((sender, context) -> joinSelf(messages, publicMatches, context,
                                                variant(string(context, "variant")), Optional.empty())))
                                        .then(Commands.argument("arena", StringArgumentType.word())
                                                .requires(JOIN_ARENA)
                                                .suggests(suggest(context -> publicMatches.arenaIds(string(context, "game"),
                                                        variant(string(context, "variant")))))
                                                .executes(bySender((sender, context) -> joinSelf(messages, publicMatches, context,
                                                        variant(string(context, "variant")), Optional.of(string(context, "arena")))))))))
                .then(Commands.literal("leave")
                        .requires(PLAYER)
                        .executes(context -> {
                            if (context.getSource().getExecutor() instanceof Player self) {
                                running.leave(self);
                            }
                            return com.mojang.brigadier.Command.SINGLE_SUCCESS;
                        }))
                .then(StatsCommands.stats(stats, messages))
                .then(StatsCommands.leaderboard(stats))
                .then(PartyCommands.node(parties, help))
                .then(NightCommands.forPlayers(nights, help))
                .then(ScheduleCommands.forPlayers(schedules, help))
                .build();
    }

    /** {@code /mga join <game> <players> [variant|default] [arena]}: each player named or picked by a selector, staff passed over, joins the game. */
    private static void sendInto(Messages messages, PublicMatches publicMatches, CommandSender sender, CommandContext<CommandSourceStack> context,
            Optional<String> variant, Optional<String> arena) throws CommandSyntaxException {
        var game = string(context, "game");
        joining(messages, context).ifPresent(players -> players.forEach(player -> publicMatches.join(sender, player, game, variant, arena)));
    }

    /**
     * {@code /mga}: everything for staff.
     *
     * @param games ids of the registered games
     * @param lobby the lobby currently loaded
     * @param reload loads the config again and tells the sender how that went
     */
    public static LiteralCommandNode<CommandSourceStack> adminRoot(Messages messages, PublicMatches publicMatches, RunningMatches running, MatchAdmin matches, ConfigEditor editor, GameRenamer gameRenamer,
            ArenaSetup arenas, LootSetup loot, TerrainSetup terrain, ConfigInfo info, MessageEditor messageEditor, Collection<String> games, SnapshotAdmin snapshots, KitAdmin kits, LootAdmin lootAdmin, Nights nights, Schedules schedules, StatsView stats, StatsAdmin statsAdmin, PlaceholderGuide placeholders, BanAdmin bans, Supplier<Set<String>> banScopes, Doctor doctor, Supplier<Optional<Location>> lobby, Consumer<? super CommandSender> reload) {
        var help = Help.command(messages);
        return Commands.literal("mga")
                .requires(HELPER.or(BAN))
                .executes(help)
                .then(Commands.literal("join")
                        .requires(ADMIN)
                        .then(Commands.argument("game", StringArgumentType.word())
                                .suggests(suggest(context -> publicMatches.gameIds(context.getSource().getSender())))
                                .then(Commands.argument("players", ArgumentTypes.players())
                                        .executes(bySender((sender, context) -> sendInto(messages, publicMatches, sender, context, Optional.empty(), Optional.empty())))
                                        .then(Commands.argument("variant", StringArgumentType.word())
                                                .suggests(suggest(context -> staffVariants(publicMatches, context)))
                                                .executes(bySender((sender, context) -> sendInto(messages, publicMatches, sender, context,
                                                        variant(string(context, "variant")), Optional.empty())))
                                                .then(Commands.argument("arena", StringArgumentType.word())
                                                        .suggests(suggest(context -> publicMatches.arenaIds(string(context, "game"),
                                                                variant(string(context, "variant")))))
                                                        .executes(bySender((sender, context) -> sendInto(messages, publicMatches, sender, context,
                                                                variant(string(context, "variant")), Optional.of(string(context, "arena"))))))))))
                .then(Commands.literal("leave")
                        .requires(HELPER)
                        .then(Commands.argument("players", PlayerTargets.argument())
                                .executes(bySender((sender, context) -> running.leave(sender, players(context))))))
                .then(Commands.literal("start").requires(MOD).executes(bySender((sender, context) -> running.forceStart(sender))))
                .then(BanCommands.ban(bans, banScopes))
                .then(BanCommands.unban(bans))
                .then(BanCommands.list(bans))
                .then(MatchCommands.node(messages, matches, help))
                .then(GameCommands.node(editor, gameRenamer, info, help))
                .then(ArenaCommands.node(editor, arenas, loot, terrain, info, help))
                .then(GameTypeCommands.game(info, () -> games, help))
                .then(GameTypeCommands.options(info, () -> games))
                .then(ConfigCommands.lobby(editor, lobby, messages, help))
                .then(ConfigCommands.config(editor, info, help))
                .then(ConfigCommands.messages(messageEditor, help))
                .then(PlayerCommands.node(snapshots))
                .then(KitCommands.node(kits, help))
                .then(LootCommands.node(lootAdmin, help))
                .then(NightCommands.node(nights, editor, info, help))
                .then(ScheduleCommands.node(messages, schedules, editor, info, help))
                .then(Commands.literal("reload").requires(ADMIN).executes(bySender((sender, context) -> reload.accept(sender))))
                .then(Commands.literal("doctor").requires(ADMIN).executes(bySender((sender, context) -> doctor.show(sender)))
                        .then(Commands.argument("target", StringArgumentType.word()).suggests(suggest(doctor::targets))
                                .executes(bySender((sender, context) -> doctor.show(sender, string(context, "target"))))))
                .then(Commands.literal("debug").requires(ADMIN).executes(bySender((sender, context) -> running.debug(sender))))
                .then(Commands.literal("placeholders")
                        .executes(bySender((sender, context) -> placeholders.show(sender, Optional.empty())))
                        .then(Commands.argument("game", StringArgumentType.word()).suggests(suggest(context -> stats.gameIds()))
                                .executes(bySender((sender, context) -> placeholders.show(sender, Optional.of(string(context, "game")))))))
                .then(StatsCommands.admin(statsAdmin, stats, messages))
                .build();
    }
}
