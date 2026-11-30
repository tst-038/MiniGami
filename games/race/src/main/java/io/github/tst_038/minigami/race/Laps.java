package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.feature.ArenaLayout;
import io.github.tst_038.minigami.api.feature.Feature;
import io.github.tst_038.minigami.api.feature.MatchContext;
import io.github.tst_038.minigami.api.region.Region;
import io.github.tst_038.minigami.core.diagnosis.Diagnosis;
import io.github.tst_038.minigami.core.stat.Stat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;

/**
 * Follows every racer round the course: the gates they pass, their laps, times and speed, and their place. What a lap
 * and a finish lead to, and how racers stand, is up to the kind of race ({@link RaceMode}).
 *
 * <p>Every gate that counted is a split of the racer's run, compared with the same split of their best run on the course
 * as they pass it. A finished run is offered as their new best.
 *
 * <p>Track points between the gates only tell where racers are in the race order ({@link TrackPosition}); nothing else
 * counts them.
 *
 * <p>Every section of a lap ridden cleanly ({@link Racer#rodeCleanly}) is offered as the racer's fastest through it.
 *
 * <p>Tells everyone else when a racer begins a lap, as the game's {@code announce} setting says.
 *
 * <p>Shows {@code %lap%}, {@code %checkpoint%} and {@code %place%} in the HUD.
 */
final class Laps implements Feature {

    static final long MILLIS_PER_TICK = 50;

    private final RaceRun run;
    private final RaceMode mode;

    Laps(RaceRun run, RaceMode mode) {
        this.run = run;
        this.mode = mode;
    }

    @Override
    public void enable(MatchContext context) {
        context.scope().register(context.clock().repeat(1, () -> context.players().forEach(player -> move(context, player))));
        // A teleport is no movement: whatever put the racer there, the way there doesn't pass gates.
        context.on(PlayerTeleportEvent.class, event -> run.racer(event.getPlayer().getUniqueId())
                .ifPresent(racer -> racer.interrupt(context.clock().elapsedTicks())));
        context.showText("lap", id -> hud(context, id, "race.hud-lap"));
        context.showText("checkpoint", id -> hud(context, id, "race.hud-checkpoint"));
        context.showText("place", id -> hud(context, id, "race.hud-place"));
        context.messages().send(context.audience(), "race.go", Formatter.number("laps", run.settings().laps()),
                Formatter.number("checkpoints", run.course().checkpoints()));
    }

    @Override
    public void diagnose(ArenaLayout arena, Diagnosis diagnosis) {
        Course.problems(ids(arena, Course.CHECKPOINT), ids(arena, Course.TRACK_POINT))
                .forEach(problem -> diagnosis.blocking(problem.code(), problem.values()));
    }

    private static List<String> ids(ArenaLayout arena, String group) {
        return arena.regions(group).stream().map(Region::id).toList();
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
                passAlong(context, player, racer, start, at);
            });
        });
    }

    private void measure(MatchContext context, UUID id, Racer racer, double blocks) {
        racer.speed().moved(blocks);
        racer.speed().blocksPerSecond().ifPresent(speed -> context.count(id, Race.TOP_SPEED, Math.round(speed * 100)));
    }

    /**
     * Passes the gates and track points the move entered in the order it entered them, until a gate sends the racer back or
     * ends their race. A track point counts only in its own section, as the racer rides it when they enter the track point.
     */
    private void passAlong(MatchContext context, Player player, Racer racer, Point from, Point to) {
        for (var entry : run.course().entered(from, to)) {
            switch (entry) {
                case Course.GateEntry gate -> {
                    if (!pass(context, player, racer, gate.gate())) {
                        return;
                    }
                }
                case Course.TrackPointEntry trackPoint -> {
                    if (trackPoint.gate() == racer.progress().nextGate()) {
                        racer.trackPoints().pass(trackPoint.index(), run.reached());
                    }
                }
            }
        }
    }

    /** @return whether the racer goes on from here, rather than being sent back or having finished */
    private boolean pass(MatchContext context, Player player, Racer racer, int gate) {
        var id = player.getUniqueId();
        var pass = racer.progress().pass(gate, context.clock().elapsedTicks());
        // Before the lap or finish below can end the race, after which nothing counts.
        if (pass instanceof Progress.Pass.Through through) {
            rode(context, id, racer, through.section());
        }
        return switch (pass) {
            case Progress.Pass.Ignored ignored -> true;
            case Progress.Pass.Missed missed -> {
                run.sendBack(player, context.clock().elapsedTicks());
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
                announceLap(context, player, lap);
                mode.lapped(context, player, lap.lap());
                // The lap may have ended the race.
                yield !context.scope().isClosed();
            }
            case Progress.Pass.Finished finished -> {
                var gap = passed(context, player, racer);
                lapped(context, id, finished.lapTicks());
                context.count(id, Race.FINISHES);
                context.count(id, Race.BEST_TIME, finished.raceTicks() * MILLIS_PER_TICK);
                finishRun(context, player, racer, finished.raceTicks(), gap);
                mode.finished(context, player, finished.raceTicks());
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
        racer.trackPoints().gate(run.reached());
        context.addPoints(player.getUniqueId(), 1);
        var gap = racer.splits().split(racer.progress().reachedTicks() * MILLIS_PER_TICK);
        return Placeholder.component("delta", gap.isEmpty() ? Component.empty()
                : context.messages().render(gap.getAsLong() > 0 ? "race.delta-behind" : "race.delta-ahead",
                        Placeholder.unparsed("gap", millis(Math.abs(gap.getAsLong())))));
    }

    /** Offers the finished run as the racer's best on the course, and tells them when it is a personal best. */
    private void finishRun(MatchContext context, Player player, Racer racer, long raceTicks, TagResolver gap) {
        context.offerRun(player.getUniqueId(), racer.splits().run());
        if (racer.splits().personalBest()) {
            context.messages().send(player, "race.personal-best", time(raceTicks), gap);
        }
    }

    /** Keeps the time through the section if it is the racer's fastest there and they rode it cleanly. */
    private void rode(MatchContext context, UUID id, Racer racer, Progress.Section section) {
        if (racer.rodeCleanly(section)) {
            context.count(id, Race.SECTIONS.member(section.number()), section.ticks() * MILLIS_PER_TICK);
        }
    }

    /** Tells everyone else of the lap the racer begins, as the announcements of the game say. */
    private void announceLap(MatchContext context, Player player, Progress.Pass.Lap lap) {
        int begun = lap.lap() + 1;
        lapAnnouncement(run.settings(), begun).ifPresent(key -> context.messages().send(
                context.audience().filterAudience(member -> !member.equals(player)), key,
                Placeholder.component("player", context.playerName(player)), Formatter.number("lap", begun),
                Formatter.number("laps", run.settings().laps()), Formatter.number("place", mode.place(player.getUniqueId())), time(lap.lapTicks())));
    }

    /** The message telling of a racer beginning this lap, from 2: the final lap's own if it is the last and that is announced, else any lap's if laps are. */
    static Optional<String> lapAnnouncement(RaceSettings settings, int lap) {
        if (lap == settings.laps() && settings.announces(RaceSettings.Announcement.FINAL_LAP)) {
            return Optional.of("race.final-lap");
        }
        return settings.announces(RaceSettings.Announcement.LAPS) ? Optional.of("race.lap-started") : Optional.empty();
    }

    private void lapped(MatchContext context, UUID id, long lapTicks) {
        context.count(id, Race.LAPS);
        context.count(id, Race.FASTEST_LAP, lapTicks * MILLIS_PER_TICK);
    }



    private Component hud(MatchContext context, UUID viewer, String key) {
        return run.racer(viewer).map(racer -> context.messages().render(key,
                Formatter.number("lap", racer.progress().lap()), Formatter.number("laps", run.settings().laps()),
                Formatter.number("checkpoint", racer.progress().checkpointsPassed()), Formatter.number("checkpoints", run.course().checkpoints()),
                Formatter.number("place", mode.place(viewer)), Formatter.number("racers", run.racers()))).orElse(Component.empty());
    }

    /** {@code %time%}: this many ticks as a race time. */
    static TagResolver time(long ticks) {
        return Placeholder.unparsed("time", millis(ticks * MILLIS_PER_TICK));
    }

    /** A time in milliseconds as racers see it. */
    static String millis(long millis) {
        return Stat.Unit.MILLIS.format(millis);
    }

    private static Point point(Player player) {
        var at = player.getLocation();
        return new Point(at.getX(), at.getY(), at.getZ());
    }
}
