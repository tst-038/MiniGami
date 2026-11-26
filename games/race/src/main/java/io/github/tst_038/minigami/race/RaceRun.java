package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.feature.MatchContext;
import io.github.tst_038.minigami.core.roster.Participant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.Vector;

/**
 * One race, shared by the features of its phases: the course, each racer and their boats. Made fresh for every match.
 */
final class RaceRun {

    private final RaceSettings settings;
    private final Map<UUID, Racer> racers = new HashMap<>();
    private final Optional<Boats> boats;
    private Course course;
    private int finished;

    RaceRun(RaceSettings settings) {
        this.settings = settings;
        this.boats = settings.vehicle() == RaceSettings.Vehicle.BOAT ? Optional.of(new Boats()) : Optional.empty();
    }

    /** Lays out the course and lines up everyone in the match where they stand, as the race starts. */
    void begin(MatchContext context) {
        course = Course.of(context.regions(Course.CHECKPOINT), context.region(Course.FINISH).orElseThrow());
        long now = context.clock().elapsedTicks();
        for (var player : context.players()) {
            racers.put(player.getUniqueId(), new Racer(new Progress(course.gates().size(), settings.laps(), settings.missable(), now), spotOf(player)));
        }
    }

    RaceSettings settings() {
        return settings;
    }

    Course course() {
        return course;
    }

    Optional<Boats> boats() {
        return boats;
    }

    Optional<Racer> racer(UUID id) {
        return Optional.ofNullable(racers.get(id));
    }

    /** A racer still on the course, who hasn't finished. */
    Optional<Racer> racing(UUID id) {
        return racer(id).filter(racer -> !racer.progress().finished());
    }

    /** Counts the racer as finished; returns their finishing place. */
    int finish() {
        return ++finished;
    }

    /** Whether everyone still in the match has finished. */
    boolean allFinished(MatchContext context) {
        return context.roster().alive().stream().map(Participant::id).allMatch(id -> racing(id).isEmpty());
    }

    /** How the racer stands among all racers, from 1: of those as far along, whoever got there first is ahead. */
    int place(UUID id) {
        var progress = racers.get(id).progress();
        return 1 + (int) racers.values().stream().filter(other -> Progress.AHEAD_FIRST.compare(other.progress(), progress) < 0).count();
    }

    int racers() {
        return racers.size();
    }

    /**
     * Puts a racer back where they last passed a gate that counted, in their boat if they race in one, gliding again if
     * they were flying, and still.
     */
    void sendBack(Player player) {
        racer(player.getUniqueId()).ifPresent(racer -> {
            var to = racer.checkpoint();
            boats.ifPresentOrElse(all -> all.seat(player, to), () -> player.teleport(to));
            player.setVelocity(new Vector());
            player.setFallDistance(0);
            if (racer.hasFlown() && wearsElytra(player)) {
                player.setGliding(true);
            }
            racer.interrupt();
        });
    }

    /** Where a racer is, as the spot to send them back to: their boat's place if they sit in one, facing where they look. */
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
