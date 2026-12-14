package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.feature.MatchContext;
import io.github.tst_038.minigami.core.roster.Participant;
import io.github.tst_038.minigami.core.roster.Roster;
import io.github.tst_038.minigami.core.stat.Stat;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.Vector;

/**
 * One race, shared by the features of its phases: the course, each racer with their best run on it, and their vehicles. Made
 * fresh for every match.
 */
final class RaceRun {

    /** How long to keep trying to make a racer glide again after being sent back: a second, for the client to catch up. */
    private static final int GLIDE_TRIES = 20;

    /** How long a one-off action bar, such as a checkpoint or being sent back, stays before the live bar resumes: two seconds. */
    static final long FLASH_TICKS = 40;

    private final RaceSettings settings;
    private final Map<UUID, Racer> racers = new HashMap<>();
    private final Optional<RacerVehicles> vehicles;
    private Roster roster;
    private Course course;
    private SectionTimes sectionTimes;
    /** Goes up every time a racer reaches a gate or track point, so it tells which of two racers got where they are first. */
    private long positionsReached;

    RaceRun(RaceSettings settings) {
        this.settings = settings;
        this.vehicles = settings.vehicles().isEmpty() ? Optional.empty() : Optional.of(new RacerVehicles(settings.vehicles()));
    }

    /**
     * Lays out the course and lines up everyone in the match where they stand, as the race starts, and looks up their best runs
     * and section times on it to compare with once they are read.
     */
    void begin(MatchContext context) {
        roster = context.roster();
        course = Course.of(context.regions(Course.CHECKPOINT), context.region(Course.FINISH).orElseThrow(), context.regions(Course.TRACK_POINT));
        sectionTimes = new SectionTimes(course.gates().size());
        long now = context.clock().elapsedTicks();
        for (var player : context.players()) {
            racers.put(player.getUniqueId(), new Racer(progress(now), spotOf(player)));
        }
        var ids = List.copyOf(racers.keySet());
        context.bestRuns(ids)
                .thenAccept(bests -> bests.forEach((id, best) -> racer(id).ifPresent(racer -> racer.splits().compareWith(best))));
        context.courseStats(ids, sectionStats()).thenAccept(amounts -> amounts.forEach((id, byStat) -> {
            var bests = new HashMap<Integer, Long>();
            byStat.forEach((stat, millis) -> Race.SECTIONS.number(stat.id()).ifPresent(section -> bests.put(section, millis)));
            sectionTimes.stored(id, bests);
        }));
    }

    RaceSettings settings() {
        return settings;
    }

    Course course() {
        return course;
    }

    SectionTimes sectionTimes() {
        return sectionTimes;
    }

    Optional<RacerVehicles> vehicles() {
        return vehicles;
    }

    Optional<Racer> racer(UUID id) {
        return Optional.ofNullable(racers.get(id));
    }

    /** A racer still in the match and on the course, who hasn't finished. */
    Optional<Racer> racing(UUID id) {
        return racer(id).filter(racer -> !racer.progress().finished())
                .filter(racer -> roster.find(id).filter(Participant::isAlive).isPresent());
    }

    /** Everyone who lined up at the start. */
    Set<UUID> ids() {
        return Set.copyOf(racers.keySet());
    }

    /**
     * Starts the racer over from where they started on tick {@code now}, with a run of their own again, compared with the
     * fastest they had; for a race of more runs than one.
     */
    void startOver(Player player, long now) {
        racer(player.getUniqueId()).ifPresent(racer -> {
            var next = racer.startOver(progress(now));
            racers.put(player.getUniqueId(), next);
            sectionTimes.lapBegun(player.getUniqueId());
            put(player, next.checkpoint());
        });
    }

    /**
     * Puts everyone still racing back at their start for another lap, as the leader completing {@code lapsDone} laps does: on
     * their own start spot with their lap time begun again, their race time still going, as far along the race order as the
     * leader and without a whole run of the course to offer as their best. Racers who are offline are regrouped too, and put
     * at their start when they come back.
     */
    void regroup(MatchContext context, int lapsDone) {
        long now = context.clock().elapsedTicks();
        // One point for all of them at the start of the lap: they share a place, and their gaps read 0, until the next gate.
        long order = reached();
        for (var id : ids()) {
            racing(id).ifPresent(racer -> {
                var next = racer.regroup(racer.progress().regrouped(lapsDone, now),
                        new TrackPoints(lapsDone * course.gates().size(), order, now));
                racers.put(id, next);
                sectionTimes.lapBegun(id);
                context.player(id).ifPresent(player -> put(player, next.checkpoint()));
            });
        }
        context.messages().send(context.audience(), "race.regrouped", Formatter.number("lap", lapsDone + 1));
    }

    /** Shows a one-off action bar to the racer, and keeps the live bar from replacing it for {@link #FLASH_TICKS}. */
    void flash(MatchContext context, Player player, Component bar) {
        player.sendActionBar(bar);
        racer(player.getUniqueId()).ifPresent(racer -> racer.flash(context.clock().elapsedTicks(), FLASH_TICKS));
    }

    /** Whether everyone still in the match has finished. */
    boolean allFinished(MatchContext context) {
        return context.roster().alive().stream().map(Participant::id).allMatch(id -> racing(id).isEmpty());
    }

    /** How the racer stands among all racers by their {@link TrackPosition}, from 1; racers as far along share a place. */
    int place(UUID id) {
        var position = position(id);
        return 1 + (int) racers.values().stream().filter(other -> TrackPosition.AHEAD_FIRST.compare(other.position(), position) < 0).count();
    }

    /** Where the racer is on the course, as the race order sees it; nowhere for someone who didn't line up. */
    TrackPosition position(UUID id) {
        return racer(id).map(Racer::position).orElse(TrackPosition.NOWHERE);
    }

    /** A racer reached a gate or track point: when, as {@link TrackPosition#reached} counts it. */
    long reached() {
        return ++positionsReached;
    }

    int racers() {
        return racers.size();
    }

    /**
     * Puts a racer back on tick {@code now} where they last passed a gate that counted, in their vehicle if they race in one, and still,
     * and as far along the course as they were there. One who was flying glides again once the client has them there: until then
     * the server still has them where they were, which may be on the ground, and stops a glide begun now on the next tick.
     */
    void sendBack(Player player, long now) {
        racer(player.getUniqueId()).ifPresent(racer -> {
            boolean wasFlying = racer.hasFlown() && wearsElytra(player);
            put(player, racer.checkpoint());
            racer.interrupt(now);
            sectionTimes.unclean(player.getUniqueId(), racer.progress().nextGate() + 1);
            racer.trackPoints().back();
            if (wasFlying) {
                racer.glideAgain(GLIDE_TRIES);
            }
        });
    }

    /** Puts a finished racer back at the finish where they finished, without making the section they rode unclean. */
    void park(Player player) {
        racer(player.getUniqueId()).filter(racer -> racer.progress().finished())
                .ifPresent(racer -> put(player, racer.checkpoint()));
    }

    /** Puts the racer at this spot, in their vehicle if they race in one, and still. */
    private void put(Player player, Location to) {
        vehicles.ifPresentOrElse(all -> all.seat(player, to), () -> player.teleport(to));
        player.setVelocity(new Vector());
        player.setFallDistance(0);
    }

    private Progress progress(long start) {
        return new Progress(course.gates().size(), settings.laps(), settings.missable(), start);
    }

    private List<Stat> sectionStats() {
        return IntStream.rangeClosed(1, course.gates().size()).mapToObj(Race.SECTIONS::member).toList();
    }

    /** Starts the glide of a racer who should glide again; called every tick. */
    void resumeGliding(Player player, Racer racer) {
        if (player.isGliding()) {
            racer.glides();
        } else if (racer.wantsToGlide() && wearsElytra(player)) {
            player.setGliding(true);
        }
    }

    /** Where a racer is, as the spot to send them back to: their vehicle's place if they sit in one, facing where they look. */
    static Location spotOf(Player player) {
        var at = player.getVehicle() == null ? player.getLocation() : player.getVehicle().getLocation();
        at.setYaw(player.getLocation().getYaw());
        at.setPitch(0);
        return at;
    }

    private static boolean wearsElytra(Player player) {
        return player.getInventory().getItem(EquipmentSlot.CHEST).getType() == Material.ELYTRA;
    }
}
