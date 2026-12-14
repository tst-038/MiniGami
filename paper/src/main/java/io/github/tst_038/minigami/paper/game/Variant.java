package io.github.tst_038.minigami.paper.game;

import io.github.tst_038.minigami.core.nametag.NameTags;
import io.github.tst_038.minigami.api.feature.Feature;
import io.github.tst_038.minigami.api.game.GameType;
import io.github.tst_038.minigami.api.stat.StatGroup;
import io.github.tst_038.minigami.core.diagnosis.Finding;
import io.github.tst_038.minigami.core.phase.Phase;
import io.github.tst_038.minigami.core.stat.Stat;
import io.github.tst_038.minigami.core.stat.StatFamily;
import io.github.tst_038.minigami.paper.arena.Arena;
import io.github.tst_038.minigami.paper.hud.Hud;
import io.github.tst_038.minigami.paper.sky.SkyChoices;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * What is played: a game as set up in {@code games/<game>.yml}, or one of its variants laid over
 * it. Its player limits, where players wait, the arenas it can be played in, and the configured
 * features per phase.
 *
 * @param game the id of the game it belongs to
 * @param id the variant's id; empty for the game itself
 * @param name display name, in MiniMessage
 * @param lives how many deaths put a player out; 0 means they always respawn
 * @param messages its own wording by full message key, over the shared messages
 * @param teams empty when everyone plays on their own or it has roles
 * @param palette the teams it hands out, in order; kept with it, so a match plays with the palette its game was checked against
 * @param teamSpawns whether a team starts and respawns at one spawn or spread over all; spawns tagged for a team always go to it
 * @param spawnOrder whether the spawns not tagged for a team are used from the first of the arena's list on, rather than at random; at the start only
 * @param roles in the order they are handed out; empty when it has none
 * @param ranks in the order they are handed out within each team; empty when it has none
 * @param respawn where a player who comes back is put down
 * @param respawnSeconds how long a player who died but is still in waits before they are put at a spawn; 0 means at once
 * @param start how a match starts once it has enough players
 * @param endingSeconds how long the ending phase lasts; 0 means the game type's own
 * @param quit what quitting a running match does to a player still in it
 * @param arenas the arenas it lists that can host it
 * @param arenaPick which of its arenas a new match opens in
 * @param findings what is wrong with the arenas it lists, also those left out of {@code arenas} for it
 * @param features feature instances are shared by every match of it, so they keep no match state themselves
 * @param randomSpawns whether an arena without spawns will do, players starting and coming back on random places of its area
 * @param statGroups the stat groups it keeps, next to the stats of the game type itself
 * @param hud what players see of a match next to chat
 * @param advancements whether players can earn advancements in its matches
 * @param sky the skies its matches roll from
 */
public record Variant(String game, Optional<String> id, GameType gametype, String name, int minPlayers, int maxPlayers, Waiting waiting, int lives,
        NameTags nameTags, Map<String, String> messages, Optional<TeamSetup> teams, TeamPalette palette, TeamSpawns teamSpawns, SpawnOrder spawnOrder, boolean randomSpawns, Respawn respawn, int respawnSeconds, Start start, int endingSeconds, List<Role> roles, List<Rank> ranks, Quit quit, List<Arena> arenas, ArenaPick arenaPick, List<Finding> findings,
        Map<String, List<Feature>> features, List<StatGroup> statGroups, Hud hud, boolean advancements, SkyChoices sky) {

    /** The reserved variant word that plays the game itself. */
    public static final String DEFAULT_ID = "default";

    public Variant {
        id.ifPresent(variant -> {
            if (variant.isEmpty()) {
                throw new IllegalArgumentException("A variant's id can't be empty");
            }
        });
        messages = Map.copyOf(messages);
        roles = List.copyOf(roles);
        ranks = List.copyOf(ranks);
        arenas = List.copyOf(arenas);
        findings = List.copyOf(findings);
        features = Map.copyOf(features);
        statGroups = List.copyOf(statGroups);
    }

    static Stream<Feature> allFeatures(GameType gametype, Map<String, List<Feature>> features, List<Role> roles, List<Rank> ranks) {
        return Stream.of(Stream.of(features, gametype == null ? Map.<String, List<Feature>>of() : gametype.features()), roles.stream().map(Role::features),
                        ranks.stream().map(Rank::features)).flatMap(stream -> stream)
                .flatMap(byPhase -> byPhase.values().stream()).flatMap(List::stream);
    }

    /** The game type's phases, with the ending as long as {@code ending-seconds} says. */
    public List<Phase> phases() {
        return gametype.phases().stream()
                .map(phase -> endingSeconds > 0 && phase.id().equals("ending") ? Phase.timed("ending", endingSeconds * 20L) : phase).toList();
    }

    /** For logs and admins: the game's id, then the variant's if it is one, such as {@code spleef duos}. */
    public String key() {
        return key(game, id);
    }

    /** @param variant empty for the game itself */
    static String key(String game, Optional<String> variant) {
        return variant.map(id -> game + " " + id).orElse(game);
    }

    /** The stats a match of it keeps: the game type's own and those of its stat groups. */
    public Set<Stat> stats() {
        return Stream.concat(gametype.stats().stream(), statGroups.stream().flatMap(group -> group.stats().stream()))
                .collect(Collectors.toUnmodifiableSet());
    }

    /** The families of stats a match of it keeps every member of: the game type's. */
    public Set<StatFamily> statFamilies() {
        return gametype.statFamilies();
    }

    /** The stat by its id as a match of it keeps it: one of {@link #stats()} or a member of one of its families. */
    public Optional<Stat> stat(String id) {
        return stats().stream().filter(stat -> stat.id().equals(id)).findFirst()
                .or(() -> statFamilies().stream().flatMap(family -> family.member(id).stream()).findFirst());
    }

    public Optional<Rank> rank(String id) {
        return ranks.stream().filter(rank -> rank.id().equals(id)).findFirst();
    }

    public Optional<Role> role(String id) {
        return roles.stream().filter(role -> role.id().equals(id)).findFirst();
    }

    public Optional<Arena> arena(String id) {
        return arenas.stream().filter(arena -> arena.id().equals(id)).findFirst();
    }
}
