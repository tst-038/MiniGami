package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.feature.Feature;
import io.github.tst_038.minigami.api.feature.MatchContext;
import io.github.tst_038.minigami.core.roster.Participant;
import io.github.tst_038.minigami.core.win.WinCondition;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.entity.Player;

/**
 * How the racers stand, in the race order the race places them by in the end: as {@code %standings%} in the sidebar, a line per
 * racer with their place, their lap and how far behind the leader they are, or their time once they finished, or that they are
 * out; at most {@code standings-lines} of them, the viewer's own always among them. With {@code lead} among the announcements,
 * everyone hears who takes the lead ({@link LeadWatch}).
 */
final class RaceStandings implements Feature {

    static final String NAME = "standings";

    /** As often as the HUD shows the standings again. */
    private static final long LEAD_TICKS = 5;

    private final RaceRun run;
    private final WinCondition order;
    private final LeadWatch lead = new LeadWatch();

    /** @param order how the race places the racers in the end, which is how they stand right now as well */
    RaceStandings(RaceRun run, WinCondition order) {
        this.run = run;
        this.order = order;
    }

    /** A racer and the place they stand in, from 1; racers who stand as well share a place. */
    record Standing(UUID racer, int place) {
    }

    @Override
    public void enable(MatchContext context) {
        context.showLines(NAME, viewer -> lines(context, viewer));
        if (run.settings().announces(RaceSettings.Announcement.LEAD)) {
            context.scope().register(context.clock().repeat(LEAD_TICKS, () -> watchLead(context)));
        }
    }

    /** Every racer by the place they stand in, best first, and racers in a shared place ahead first. */
    List<Standing> standings(MatchContext context) {
        var standings = new ArrayList<Standing>();
        for (var placement : order.finalResult(context.roster(), context.scores()).placements()) {
            placement.participants().stream().sorted(Comparator.comparing(run::position, TrackPosition.AHEAD_FIRST))
                    .forEach(racer -> standings.add(new Standing(racer, placement.place())));
        }
        return standings;
    }

    /** The sidebar lines for this viewer: the racers online, as many as {@code standings-lines} lets show, with the viewer's own. */
    List<Component> lines(MatchContext context, UUID viewer) {
        var standings = standings(context);
        var leader = standings.isEmpty() ? Optional.<UUID>empty() : Optional.of(standings.getFirst().racer());
        var online = standings.stream().filter(standing -> context.player(standing.racer()).isPresent() && run.racer(standing.racer()).isPresent()).toList();
        int own = IntStream.range(0, online.size()).filter(i -> online.get(i).racer().equals(viewer)).findFirst().orElse(-1);
        return window(online, own, run.settings().standingsLines()).stream().map(standing -> {
            var line = line(context, standing, leader);
            return standing.racer().equals(viewer) ? context.messages().render("race.standings.own", Placeholder.component("line", line)) : line;
        }).toList();
    }

    /**
     * The first {@code limit} of these, or when the one at index {@code own} isn't among them, the first {@code limit - 1} and that
     * one last.
     *
     * @param own the viewer's index, -1 for a viewer who isn't among them
     */
    static <T> List<T> window(List<T> ordered, int own, int limit) {
        if (ordered.size() <= limit || own < limit) {
            return ordered.subList(0, Math.min(limit, ordered.size()));
        }
        var shown = new ArrayList<>(ordered.subList(0, limit - 1));
        shown.add(ordered.get(own));
        return shown;
    }

    private Component line(MatchContext context, Standing standing, Optional<UUID> leader) {
        var id = standing.racer();
        var racer = run.racer(id).orElseThrow();
        var name = Placeholder.component("player", context.playerName(context.player(id).orElseThrow()));
        var place = Formatter.number("place", standing.place());
        if (!context.roster().find(id).map(Participant::isAlive).orElse(false)) {
            return context.messages().render("race.standings.out", place, name);
        }
        if (racer.progress().finished()) {
            return context.messages().render("race.standings.finished", place, name, Laps.time(racer.progress().reachedTicks()));
        }
        return context.messages().render("race.standings.racing", place, name, Formatter.number("lap", racer.progress().lap()),
                Formatter.number("laps", run.settings().laps()), gap(context, id, racer, leader));
    }

    /**
     * {@code %gap%}: how long after the leader the racer passed the last gate they passed, empty for the leader and for a racer who
     * passed none yet.
     */
    private TagResolver gap(MatchContext context, UUID id, Racer racer, Optional<UUID> leader) {
        int split = run.position(id).gates() - 1;
        var behind = leader.filter(first -> !first.equals(id) && split >= 0).flatMap(run::racer).map(first -> first.splits().at(split))
                .filter(at -> at.isPresent() && racer.splits().at(split).isPresent())
                .map(at -> racer.splits().at(split).getAsLong() - at.getAsLong());
        return Placeholder.component("gap", behind.map(millis -> context.messages().render("race.standings.gap",
                Placeholder.unparsed("gap", Laps.millis(millis)))).orElse(Component.empty()));
    }

    /** Tells everyone of a new leader: the one racer in first place, once they kept it long enough. */
    private void watchLead(MatchContext context) {
        var standings = standings(context);
        var first = standings.stream().filter(standing -> standing.place() == 1).toList();
        var leader = first.size() == 1 ? Optional.of(first.getFirst().racer()) : Optional.<UUID>empty();
        lead.update(leader, context.clock().elapsedTicks()).flatMap(context::player).ifPresent(player -> announce(context, player));
    }

    private void announce(MatchContext context, Player player) {
        var lap = run.racer(player.getUniqueId()).map(racer -> racer.progress().lap()).orElse(1);
        context.messages().send(context.audience(), "race.lead", Placeholder.component("player", context.playerName(player)),
                Formatter.number("lap", lap), Formatter.number("laps", run.settings().laps()));
    }
}
