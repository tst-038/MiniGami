package io.github.tst_038.minigami.paper.config;

import io.github.tst_038.minigami.paper.game.Start;
import io.github.tst_038.minigami.paper.game.TeamPalette;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;

/**
 * The server-wide settings from {@code config.yml}.
 *
 * @param blocksPerTick how many blocks a tick may place when a game builds without FastAsyncWorldEdit
 * @param hud the HUD every game has unless it sets its own; read by the game loader, so only its shape is known here
 * @param start how matches start, for every game that doesn't set its own
 * @param partyInviteSeconds how long a party invite can be accepted
 * @param teamPalette the teams games hand out, in order
 * @param playerColours where a match shows its players' team colours
 */
public record Settings(Optional<Location> lobby, int blocksPerTick, ConfigurationSection hud, Start start, int partyInviteSeconds,
        LeaderboardSettings leaderboards, TeamPalette teamPalette, PlayerColours playerColours) {

    public static final Settings DEFAULTS = new Settings(Optional.empty(), SettingsLoader.DEFAULT_BLOCKS_PER_TICK, SettingsLoader.bundledHud(),
            Start.DEFAULT, SettingsLoader.DEFAULT_PARTY_INVITE_SECONDS, LeaderboardSettings.DEFAULT, SettingsLoader.bundledPalette(), PlayerColours.DEFAULT);

    /**
     * Where a match shows a player's team colour; each part can be left to another plugin that owns it.
     *
     * @param nameTag MiniGami's own name tag above the head, in exactly the team colour; off, the vanilla one in the nearest legacy colour
     * @param tabList the player's tab list name in exactly the team colour, given back after the match; off, left to the server
     * @param chat the player's display name, which chat plugins show, in exactly the team colour, given back after the match; off, left to the server
     */
    public record PlayerColours(boolean nameTag, boolean tabList, boolean chat) {

        public static final PlayerColours DEFAULT = new PlayerColours(true, true, true);
    }

    /**
     * @param size how many players a board shows
     * @param refreshSeconds how often boards are read again from storage; they lag this much behind, but are never read per view
     */
    public record LeaderboardSettings(int size, int refreshSeconds) {

        public static final LeaderboardSettings DEFAULT = new LeaderboardSettings(10, 5 * 60);

        public long refreshTicks() {
            return refreshSeconds * 20L;
        }
    }

    public Settings {
        lobby = lobby.map(Location::clone);
    }

    @Override
    public Optional<Location> lobby() {
        return lobby.map(Location::clone);
    }

    public long partyInviteTicks() {
        return partyInviteSeconds * 20L;
    }
}
