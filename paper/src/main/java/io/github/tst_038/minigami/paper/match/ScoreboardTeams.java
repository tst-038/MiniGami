package io.github.tst_038.minigami.paper.match;

import io.github.tst_038.minigami.core.nametag.NameTags;
import io.github.tst_038.minigami.core.scope.Scope;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.bukkit.scoreboard.Team.Option;
import org.bukkit.scoreboard.Team.OptionStatus;

/**
 * A match's teams on a scoreboard, which colour their members' names in the teams' legacy colours, show their name tags as the
 * game says and stop them hurting each other. Everything goes away with the match's scope: the teams, and each member gets the
 * scoreboard team they were in before back.
 */
final class ScoreboardTeams {

    private final Scoreboard scoreboard;
    /** Keeps the names apart from other matches' teams on the same scoreboard. */
    private final String namePrefix;
    private final TeamColours colours;
    /** Whether MiniGami shows its own name tags, so the vanilla one is hidden. */
    private final boolean ownNameTags;
    private final Scope scope;
    private final Logger logger;
    /** Per team id, so a player who switches role joins the same team as the role's first members. */
    private final Map<String, Team> teams = new HashMap<>();
    /** Takes a member out of their team again; closing twice is harmless. */
    private final Map<UUID, AutoCloseable> leaves = new HashMap<>();

    /**
     * @param arenaId the arena the match plays in, which only one match uses at a time
     * @param ownNameTags whether MiniGami shows its own name tags; the vanilla one is then never shown, else as the game says
     */
    ScoreboardTeams(Scoreboard scoreboard, String arenaId, TeamColours colours, boolean ownNameTags, Scope scope, Logger logger) {
        this.scoreboard = scoreboard;
        this.namePrefix = "minigami." + arenaId + ".";
        this.colours = colours;
        this.ownNameTags = ownNameTags;
        this.scope = scope;
        this.logger = logger;
    }

    /**
     * Puts the player in the team, out of the one of this match they were in; the team is made the first time.
     *
     * @param nameTags who sees the name tags of the team's members
     */
    void put(Player player, String teamId, Component name, NameTags nameTags) {
        var team = teams.computeIfAbsent(teamId, id -> register(id, name, nameTags));
        remove(player.getUniqueId());
        join(player, team);
    }

    /** Takes the player out of their team and back in the one they were in before, if any. */
    void remove(UUID id) {
        var leave = leaves.remove(id);
        if (leave == null) {
            return;
        }
        try {
            leave.close();
        } catch (Exception e) {
            logger.log(Level.WARNING, "Could not take " + id + " out of their scoreboard team", e);
        }
    }

    /** Puts the teams as they are now on a player's own scoreboard, so names show in their colours there too. */
    void mirror(Scoreboard board) {
        for (var teamId : teams.keySet()) {
            var team = teams.get(teamId);
            var copy = board.getTeam(team.getName());
            if (copy == null) {
                copy = board.registerNewTeam(team.getName());
                copy.displayName(team.displayName());
                copy.color(colours.legacy(teamId));
                copy.setAllowFriendlyFire(false);
                copy.setCanSeeFriendlyInvisibles(true);
                copy.setOption(Option.NAME_TAG_VISIBILITY, team.getOption(Option.NAME_TAG_VISIBILITY));
            }
            var entries = team.getEntries();
            for (var entry : copy.getEntries()) {
                if (!entries.contains(entry)) {
                    copy.removeEntry(entry);
                }
            }
            for (var entry : entries) {
                if (!copy.hasEntry(entry)) {
                    copy.addEntry(entry);
                }
            }
        }
    }

    /**
     * Bukkit's status for who sees the tags. The status names the teams the hiding applies to, so "for other teams" hides
     * the tags from them and shows them to the team itself.
     */
    static OptionStatus status(NameTags nameTags) {
        return switch (nameTags) {
            case EVERYONE -> OptionStatus.ALWAYS;
            case TEAMMATES -> OptionStatus.FOR_OTHER_TEAMS;
            case NOBODY -> OptionStatus.NEVER;
        };
    }

    /** One left behind by a crash is replaced. */
    private Team register(String teamId, Component name, NameTags nameTags) {
        var teamName = namePrefix + teamId;
        var leftover = scoreboard.getTeam(teamName);
        if (leftover != null) {
            leftover.unregister();
        }
        var team = scoreboard.registerNewTeam(teamName);
        team.displayName(name);
        team.color(colours.legacy(teamId));
        team.setAllowFriendlyFire(false);
        team.setCanSeeFriendlyInvisibles(true);
        team.setOption(Option.NAME_TAG_VISIBILITY, ownNameTags ? OptionStatus.NEVER : status(nameTags));
        scope.register(() -> {
            if (scoreboard.getTeam(teamName) == team) {
                team.unregister();
            }
        });
        return team;
    }

    private void join(Player player, Team team) {
        var name = player.getName();
        var previous = Optional.ofNullable(scoreboard.getEntryTeam(name));
        team.addEntry(name);
        AutoCloseable leave = () -> {
            if (team.hasEntry(name)) {
                team.removeEntry(name);
            }
            previous.filter(old -> old.getScoreboard().getTeam(old.getName()) == old).ifPresent(old -> old.addEntry(name));
        };
        scope.register(leave);
        leaves.put(player.getUniqueId(), leave);
    }
}
