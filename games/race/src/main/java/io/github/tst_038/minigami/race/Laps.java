package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.feature.ArenaLayout;
import io.github.tst_038.minigami.api.feature.Feature;
import io.github.tst_038.minigami.api.feature.MatchContext;
import io.github.tst_038.minigami.api.region.Region;
import io.github.tst_038.minigami.core.diagnosis.Diagnosis;
import io.github.tst_038.minigami.core.stat.Stat;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;

/**
 * Follows every racer round the course: the gates they pass, their laps, times and speed, and their place. The race is
 * over when everyone still in has finished, or a while after the first did ({@code finish-seconds}).
 *
 * <p>Every gate that counted is a split of the racer's run, compared with the same split of their best run on the course
 * as they pass it. A finished run is offered as their new best.
 *
 * <p>Shows {@code %lap%}, {@code %checkpoint%}, {@code %place%} and, once someone finished, {@code %finish%} (the time
 * left) in the HUD.
 */
final class Laps implements Feature {

    private static final long MILLIS_PER_TICK = 50;

    private final RaceRun run;
    private long deadline = -1;

    Laps(RaceRun run) {
        this.run = run;
    }

    @Override
    public void enable(MatchContext context) {
        context.scope().register(context.clock().repeat(1, () -> context.players().forEach(player -> move(context, player))));
        // A teleport is no movement: whatever put the racer there, the way there doesn't pass gates.
        context.on(PlayerTeleportEvent.class, event -> run.racer(event.getPlayer().getUniqueId()).ifPresent(Racer::interrupt));
        context.showText("lap", id -> hud(context, id, "race.hud-lap"));
        context.showText("checkpoint", id -> hud(context, id, "race.hud-checkpoint"));
        context.showText("place", id -> hud(context, id, "race.hud-place"));
        context.showTimer("finish", () -> deadline < 0 ? -1 : Math.max(0, deadline - context.clock().elapsedTicks()));
        context.messages().send(context.audience(), "race.go", Formatter.number("laps", run.settings().laps()),
                Formatter.number("checkpoints", run.course().checkpoints()));
    }

    @Override
    public void diagnose(ArenaLayout arena, Diagnosis diagnosis) {
        Course.problems(arena.regions(Course.CHECKPOINT).stream().map(Region::id).toList())
                .forEach(problem -> diagnosis.blocking(problem.code(), problem.values()));
    }

    private void move(MatchContext context, Player player) {
        // The race may have ended for everyone earlier this tick.
        if (context.scope().isClosed()) {
            return;
        }
        run.racing(player.getUniqueId()).ifPresent(racer -> {
            var at = point(player);
            var from = racer.last();
            racer.movedTo(at);
            from.ifPresent(start -> {
                measure(context, player.getUniqueId(), racer, start.distanceTo(at));
                passGates(context, player, racer, start, at);
            });
        });
    }

    private void measure(MatchContext context, UUID id, Racer racer, double blocks) {
        racer.speed().moved(blocks);
        racer.speed().blocksPerSecond().ifPresent(speed -> context.count(id, Race.TOP_SPEED, Math.round(speed * 100)));
    }

    /** Passes the gates the move entered in the order it entered them, until one sends the racer back. */
    private void passGates(MatchContext context, Player player, Racer racer, Point from, Point to) {
        var gates = run.course().gates();
        var entered = IntStream.range(0, gates.size()).boxed()
                .flatMap(gate -> gates.get(gate).entry(from, to).stream().mapToObj(along -> Map.entry(gate, along)))
                .sorted(Map.Entry.comparingByValue()).map(Map.Entry::getKey).toList();
        for (int gate : entered) {
            if (!pass(context, player, racer, gate)) {
                return;
            }
        }
    }

    /** @return whether the racer goes on from here, rather than being sent back or having finished */
    private boolean pass(MatchContext context, Player player, Racer racer, int gate) {
        var id = player.getUniqueId();
        return switch (racer.progress().pass(gate, context.clock().elapsedTicks())) {
            case Progress.Pass.Ignored ignored -> true;
            case Progress.Pass.Missed missed -> {
                run.sendBack(player);
                player.sendActionBar(context.messages().render("race.missed", Formatter.number("missed", missed.gates())));
                yield false;
            }
            case Progress.Pass.Counted counted -> {
                var gap = passed(context, player, racer);
                player.sendActionBar(context.messages().render("race.checkpoint", Formatter.number("checkpoint", counted.gate() + 1),
                        Formatter.number("checkpoints", run.course().checkpoints()), gap));
                yield true;
            }
            case Progress.Pass.Lap lap -> {
                var gap = passed(context, player, racer);
                lapped(context, id, lap.lapTicks());
                context.messages().send(player, "race.lap", Formatter.number("lap", lap.lap()), Formatter.number("laps", run.settings().laps()),
                        time(lap.lapTicks()), gap);
                yield true;
            }
            case Progress.Pass.Finished finished -> {
                var gap = passed(context, player, racer);
                lapped(context, id, finished.lapTicks());
                context.count(id, Race.FINISHES);
                context.count(id, Race.BEST_TIME, finished.raceTicks() * MILLIS_PER_TICK);
                context.messages().send(context.audience(), "race.finished", Placeholder.component("player", context.playerName(player)),
                        Formatter.number("place", run.finish()), time(finished.raceTicks()));
                finishRun(context, player, racer, finished.raceTicks(), gap);
                afterFinish(context);
                yield false;
            }
        };
    }

    /**
     * A gate that counted: a point for it, a split of the run, and the racer goes back here from now on.
     *
     * @return {@code %delta%}: how the split compares with the same split of their best run
     */
    private TagResolver passed(MatchContext context, Player player, Racer racer) {
        racer.passed(RaceRun.spotOf(player));
        context.addPoints(player.getUniqueId(), 1);
        var gap = racer.splits().split(racer.progress().reachedTicks() * MILLIS_PER_TICK);
        return Placeholder.component("delta", gap.isEmpty() ? Component.empty()
                : context.messages().render(gap.getAsLong() > 0 ? "race.delta-behind" : "race.delta-ahead",
                        Placeholder.unparsed("gap", Stat.Unit.MILLIS.format(Math.abs(gap.getAsLong())))));
    }

    /** Offers the finished run as the racer's best on the course, and tells them when it is a personal best. */
    private void finishRun(MatchContext context, Player player, Racer racer, long raceTicks, TagResolver gap) {
        context.offerRun(player.getUniqueId(), racer.splits().run());
        if (racer.splits().personalBest()) {
            context.messages().send(player, "race.personal-best", time(raceTicks), gap);
        }
    }

    private void lapped(MatchContext context, UUID id, long lapTicks) {
        context.count(id, Race.LAPS);
        context.count(id, Race.FASTEST_LAP, lapTicks * MILLIS_PER_TICK);
    }

    /** Ends the race once everyone is in, and gives the others their last seconds after the first finisher. */
    private void afterFinish(MatchContext context) {
        if (run.allFinished(context)) {
            context.endPhase();
            return;
        }
        int seconds = run.settings().finishSeconds();
        if (deadline < 0 && seconds > 0) {
            long ticks = seconds * 20L;
            deadline = context.clock().elapsedTicks() + ticks;
            context.scope().register(context.clock().schedule(ticks, context::endPhase));
            context.messages().send(context.audience(), "race.closing", Formatter.number("seconds", seconds));
        }
    }

    private Component hud(MatchContext context, UUID viewer, String key) {
        return run.racer(viewer).map(racer -> context.messages().render(key,
                Formatter.number("lap", racer.progress().lap()), Formatter.number("laps", run.settings().laps()),
                Formatter.number("checkpoint", racer.progress().checkpointsPassed()), Formatter.number("checkpoints", run.course().checkpoints()),
                Formatter.number("place", run.place(viewer)), Formatter.number("racers", run.racers()))).orElse(Component.empty());
    }

    private static TagResolver time(long ticks) {
        return Placeholder.unparsed("time", Stat.Unit.MILLIS.format(ticks * MILLIS_PER_TICK));
    }

    private static Point point(Player player) {
        var at = player.getLocation();
        return new Point(at.getX(), at.getY(), at.getZ());
    }
}
