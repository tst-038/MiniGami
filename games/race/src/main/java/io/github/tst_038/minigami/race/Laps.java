package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.feature.ArenaLayout;
import io.github.tst_038.minigami.api.feature.Feature;
import io.github.tst_038.minigami.api.feature.MatchContext;
import io.github.tst_038.minigami.api.region.Region;
import io.github.tst_038.minigami.core.diagnosis.Diagnosis;
import io.github.tst_038.minigami.core.roster.Participant;
import io.github.tst_038.minigami.core.stat.Stat;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.function.ToLongFunction;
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
 * as they pass it. A finished run that went the whole course is offered as their new best; one begun from a regroup is not.
 *
 * <p>Track points between the gates only tell where racers are in the race order ({@link TrackPosition}); nothing else
 * counts them.
 *
 * <p>Every section of a lap ridden cleanly ({@link Racer#rodeCleanly}) is offered as the racer's fastest through it.
 *
 * <p>Tells everyone else when a racer begins a lap, as the game's {@code announce} setting says.
 *
 * <p>Shows {@code %lap%}, {@code %checkpoint%}, {@code %place%}, {@code %race-time%} and {@code %lap-time%} in the HUD, and a bar
 * with the times, lap and checkpoint in the action bar all the time ({@code live-bar}), which a one-off action bar replaces for
 * a moment.
 */
final class Laps implements Feature {

    static final long MILLIS_PER_TICK = 50;

    /** How often the live bar is shown again: every other tick, so its tenths of a second look live. */
    static final long BAR_TICKS = 2;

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
        context.showText("lap", id -> hud(context, id, lapsText("race.hud-lap")));
        context.showText("checkpoint", id -> hud(context, id, "race.hud-checkpoint"));
        context.showText("place", id -> hud(context, id, "race.hud-place"));
        // Whole seconds: the HUD refreshes every 5 ticks, which would make tenths skip.
        context.showText("race-time", id -> clock(context, id, racer -> racer.progress().raceTicks(context.clock().elapsedTicks())));
        context.showText("lap-time", id -> clock(context, id, racer -> racer.progress().lapTicks(context.clock().elapsedTicks())));
        context.showLines("sections", id -> sectionLines(context, id));
        if (run.settings().liveBar()) {
            context.scope().register(context.clock().repeat(BAR_TICKS, () -> bar(context)));
        }
        context.messages().send(context.audience(), lapsText("race.go"), laps(),
                Formatter.number("checkpoints", run.course().checkpoints()));
    }

    @Override
    public void diagnose(ArenaLayout arena, int maxPlayers, Diagnosis diagnosis) {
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
                        racer.trackPoints().pass(trackPoint.index(), run.reached(), context.clock().elapsedTicks());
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
                run.flash(context, player, context.messages().render("race.missed", Formatter.number("missed", missed.gates())));
                yield false;
            }
            case Progress.Pass.Counted counted -> {
                var gap = passed(context, player, racer);
                run.flash(context, player, context.messages().render("race.checkpoint", Formatter.number("checkpoint", counted.gate() + 1),
                        Formatter.number("checkpoints", run.course().checkpoints()), gap));
                yield true;
            }
            case Progress.Pass.Lap lap -> {
                var gap = passed(context, player, racer);
                lapped(context, id, lap.lapTicks());
                run.sectionTimes().lapBegun(id);
                context.messages().send(player, lapsText("race.lap"), Formatter.number("lap", lap.lap()), laps(),
                        time(lap.lapTicks()), gap);
                announceLap(context, player, lap);
                mode.lapped(context, player, lap.lap());
                // The race may have ended, and the racer may have been regrouped, which makes this one no longer theirs.
                yield !context.scope().isClosed() && run.racer(id).orElse(null) == racer;
            }
            case Progress.Pass.Finished finished -> {
                var gap = passed(context, player, racer);
                lapped(context, id, finished.lapTicks());
                context.count(id, Race.FINISHES);
                if (racer.wholeRun()) {
                    context.count(id, Race.BEST_TIME, finished.raceTicks() * MILLIS_PER_TICK);
                }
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
        racer.trackPoints().gate(run.reached(), context.clock().elapsedTicks());
        context.addPoints(player.getUniqueId(), 1);
        var gap = racer.splits().split(racer.progress().reachedTicks() * MILLIS_PER_TICK);
        racer.gap(gap);
        return delta(context, gap);
    }

    /** {@code %delta%}: how far ahead of or behind their best run a racer is at a split; empty without one. */
    private static TagResolver delta(MatchContext context, OptionalLong gap) {
        return Placeholder.component("delta", gap.isEmpty() ? Component.empty()
                : context.messages().render(gap.getAsLong() > 0 ? "race.delta-behind" : "race.delta-ahead",
                        Placeholder.unparsed("gap", millis(Math.abs(gap.getAsLong())))));
    }

    /** Shows every racer still going their times, lap and checkpoint, unless a one-off action bar is still being read. */
    private void bar(MatchContext context) {
        long now = context.clock().elapsedTicks();
        for (var player : context.players()) {
            run.racing(player.getUniqueId()).filter(racer -> racer.showsLiveBar(now)).ifPresent(racer -> {
                var progress = racer.progress();
                player.sendActionBar(context.messages().render(lapsText("race.bar"), tenths("time", progress.raceTicks(now)), tenths("lap-time", progress.lapTicks(now)),
                        Formatter.number("lap", progress.lap()), laps(), Formatter.number("checkpoint", progress.checkpointsPassed()),
                        Formatter.number("checkpoints", run.course().checkpoints()), delta(context, racer.gap())));
            });
        }
    }

    /** The racer's time as the HUD shows it, in whole seconds; empty for one who isn't racing. */
    private Component clock(MatchContext context, UUID viewer, ToLongFunction<Racer> ticks) {
        return run.racer(viewer).map(racer -> Component.text(seconds(ticks.applyAsLong(racer)))).orElse(Component.empty());
    }

    /** Offers the finished run as the racer's best on the course, and tells them when it is a personal best; not for a run begun from a regroup. */
    private void finishRun(MatchContext context, Player player, Racer racer, long raceTicks, TagResolver gap) {
        if (!racer.wholeRun()) {
            return;
        }
        context.offerRun(player.getUniqueId(), racer.splits().run());
        if (racer.splits().personalBest()) {
            context.messages().send(player, "race.personal-best", time(raceTicks), gap);
        }
    }

    /** Keeps the time through the section if it is the racer's fastest there and they rode it cleanly. */
    private void rode(MatchContext context, UUID id, Racer racer, Progress.Section section) {
        boolean clean = racer.rodeCleanly(section);
        run.sectionTimes().rode(id, section.number(), section.ticks() * MILLIS_PER_TICK, clean);
        if (clean) {
            context.count(id, Race.SECTIONS.member(section.number()), section.ticks() * MILLIS_PER_TICK);
        }
    }

    /** The sidebar lines of {@code %sections%}: every section of this lap, compared with the racer's best for it. */
    private List<Component> sectionLines(MatchContext context, UUID id) {
        if (context.roster().find(id).filter(Participant::isAlive).isEmpty()) {
            return List.of();
        }
        return run.racer(id).map(racer -> run.sectionTimes().lap(id, racer.progress().nextGate() + 1).stream()
                .map(entry -> sectionLine(context, entry)).toList()).orElse(List.of());
    }

    private static Component sectionLine(MatchContext context, SectionTimes.Entry entry) {
        var section = Formatter.number("section", entry.section());
        return switch (entry) {
            case SectionTimes.Gap gap -> context.messages().render(gap.gapMillis() < 0 ? "race.sections.faster"
                    : gap.gapMillis() > 0 ? "race.sections.slower" : "race.sections.even",
                    section, Placeholder.unparsed("gap", millis(Math.abs(gap.gapMillis()))));
            case SectionTimes.First first -> context.messages().render("race.sections.first", section,
                    Placeholder.unparsed("time", millis(first.millis())));
            case SectionTimes.Unclean unclean -> context.messages().render("race.sections.unclean", section);
            case SectionTimes.Riding riding -> context.messages().render("race.sections.riding", section);
            case SectionTimes.Upcoming upcoming -> context.messages().render("race.sections.upcoming", section);
        };
    }

    /** Tells everyone else of the lap the racer begins, as the announcements of the game say. */
    private void announceLap(MatchContext context, Player player, Progress.Pass.Lap lap) {
        int begun = lap.lap() + 1;
        lapAnnouncement(run.settings(), begun).ifPresent(key -> context.messages().send(
                context.audience().filterAudience(member -> !member.equals(player)), key,
                Placeholder.component("player", context.playerName(player)), Formatter.number("lap", begun),
                laps(), Formatter.number("place", mode.place(player.getUniqueId())), time(lap.lapTicks())));
    }

    /** The message telling of a racer beginning this lap, from 2: the final lap's own if it is the last and that is announced, else any lap's if laps are. */
    static Optional<String> lapAnnouncement(RaceSettings settings, int lap) {
        if (settings.laps().isPresent() && lap == settings.laps().getAsInt() && settings.announces(RaceSettings.Announcement.FINAL_LAP)) {
            return Optional.of("race.final-lap");
        }
        return settings.announces(RaceSettings.Announcement.LAPS) ? Optional.of(lapsText(settings, "race.lap-started")) : Optional.empty();
    }

    private void lapped(MatchContext context, UUID id, long lapTicks) {
        context.count(id, Race.LAPS);
        context.count(id, Race.FASTEST_LAP, lapTicks * MILLIS_PER_TICK);
    }



    /** The text that says how many laps there are, or the one of the same name with {@code -infinite} for a race without a limit. */
    private String lapsText(String key) {
        return lapsText(run.settings(), key);
    }

    /** The text of this key, or its {@code -infinite} variant without the {@code %laps%} total for a race without a lap limit. */
    static String lapsText(RaceSettings settings, String key) {
        return settings.laps().isPresent() ? key : key + "-infinite";
    }

    /** {@code %laps%}: how many laps the race has; none for a race without a limit, whose texts don't show it. */
    private TagResolver laps() {
        return laps(run.settings());
    }

    static TagResolver laps(RaceSettings settings) {
        return settings.laps().isPresent() ? Formatter.number("laps", settings.laps().getAsInt()) : TagResolver.empty();
    }

    private Component hud(MatchContext context, UUID viewer, String key) {
        return run.racer(viewer).map(racer -> context.messages().render(key,
                Formatter.number("lap", racer.progress().lap()), laps(),
                Formatter.number("checkpoint", racer.progress().checkpointsPassed()), Formatter.number("checkpoints", run.course().checkpoints()),
                Formatter.number("place", mode.place(viewer)), Formatter.number("racers", run.racers()))).orElse(Component.empty());
    }

    /** {@code %time%}: this many ticks as a race time. */
    static TagResolver time(long ticks) {
        return Placeholder.unparsed("time", millis(ticks * MILLIS_PER_TICK));
    }

    /** A placeholder of this name for these ticks as {@code m:ss.t}, with tenths for a bar that is shown every other tick. */
    static TagResolver tenths(String name, long ticks) {
        return Placeholder.unparsed(name, tenths(ticks));
    }

    static String tenths(long ticks) {
        long tenths = ticks * MILLIS_PER_TICK / 100;
        return "%d:%02d.%d".formatted(tenths / 600, tenths / 10 % 60, tenths % 10);
    }

    static String seconds(long ticks) {
        long seconds = ticks * MILLIS_PER_TICK / 1000;
        return "%d:%02d".formatted(seconds / 60, seconds % 60);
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
