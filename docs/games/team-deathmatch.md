# Team deathmatch

Team deathmatch is a timed fight: every kill of an enemy is one point for the killer and their team, and the team with
the most kills when the time is up wins. A team that reaches `kills-to-win` (when the game sets it) ends the fight at
once, and teams level on kills share the place. Deaths are free by default and players come straight back, so the match
is decided by kills rather than by survival; without a `teams:` section every player is a team of one and fights for
themselves.

## Arena

The game starts and respawns players on the arena's spawns, so an arena needs spawns: one per player, or fewer and
they are shared in turn. The bundled file uses `spawns: { teams: spread }`, which gives each player the next spawn
instead of a team sharing one, so team-tagged spawns are spread over a team and untagged ones are handed out in turn.
Because it also uses `waiting: arena`, the arena needs a waiting spot where players gather before the start; without
one it is not ready. Place a spawn by standing where it should be and running:

```
/mga arena example spawn add red
/mga arena example spawn add blue
/mga arena example spawn add red
/mga arena example spawn add blue
/mga arena example spawn list
/mga arena example spawn waiting set
/mga doctor example
```

## Phases

| Phase | Length | Game mode | What happens |
|---|---|---|---|
| `waiting` | until the match starts | unchanged | Players join; they wait in the arena here. |
| `fighting` | `fight-seconds` (default 300 s) | survival | Players kill the other team; each kill scores, and the fight ends early when a team reaches `kills-to-win`. |
| `ending` | 10 s | adventure | The result is announced and players are sent back. |

## Settings

| Setting | Default | Range / values | Does |
|---|---|---|---|
| `fight-seconds` | 300 | whole number 10–3600 | How long the fighting phase lasts, in seconds. |
| `kills-to-win` | 0, none | whole number 1–1000 | Kills that end the fight at once, as soon as a team has that many. |

Both keys are optional and go at the top level of the game file. `/mga gametype team-deathmatch info` lists them in
game, and `/mga game <game> set <key> <value>` changes one. Every other key in the file is shared by all games and is
documented in [Game files](../configuration/game-files.md).

`kills-to-win` has no target when it is left out: the value 0 is only the setting's fallback, so leave the key out to
play the full time rather than writing `kills-to-win: 0`, which is outside the accepted range. A value outside a range is
reported when the file loads, for example `fight-seconds` must be between 10 and 3600.

## Example: `team-deathmatch.yml`

This is an abridged copy of the bundled file with its own comments. It has no variants; to make one, add
`variants.<name>:` under the game with only the keys that differ (see [Game files](../configuration/game-files.md)).

```yaml
# Two teams fight for kills; first to 10, or most kills after 3 minutes.
gametype: team-deathmatch
name: "<red>Team Deathmatch"
min-players: 2
max-players: 8
# Players wait in the arena; set a lobby (/mga lobby set) and use "lobby" to keep them out of it until the start.
waiting: arena
fight-seconds: 180
kills-to-win: 10
teams: { count: 2 }
# Players spread over all spawns instead of a team sharing one (the default is together).
spawns: { teams: spread }
arenas: [example]
stats: [combat]
features:
  fighting:
    # Players are in survival here, so nothing breaks unless a variant lists blocks.
    break-blocks: { whitelist: [] }
    # Nothing drops on death; without this items and XP drop as in vanilla.
    death-items: { items: vanish, xp: vanish }
    kit: { items: [iron_sword] }
    no-hunger: {}
    # The last 10 seconds of the fight count down above the hotbar.
    countdown: { seconds: 10 }
```

The file's `teams: { count: 2 }` makes two teams from the `team-palette` (red against blue by default); a
`teams: { size: 2 }` would make duos instead, and leaving `teams:` out makes a free-for-all. The rest of the file is
shared setup: `min-players`, `max-players`, `waiting`, `spawns`, `arenas`, `stats` and the features are described in
[Game files](../configuration/game-files.md) and [Features per phase](../configuration/features.md).

## Stats and HUD

Team deathmatch keeps no stats of its own: its score is kills, which the match sums per team and never records as a
`points` stat. Add `stats: [combat]` to the game file (as the bundled example does) to keep the lifetime `kills` and
`deaths` stats:

| Stat | Means |
|---|---|
| `kills` | Enemies you killed, added by the `combat` stat group. |
| `deaths` | Times you died, added by the `combat` stat group. |

| HUD value | Shows |
|---|---|
| `%points%` | Your own kills in this match. |
| `%kills%` | Your `kills` stat in this match (needs `stats: [combat]`). |
| `%scores%` | A line per team with its total kills, best first; without teams, the top three players. |

The rest of the sidebar, boss bar, titles and sounds come from `config.yml` and are documented in
[Files and HUD](../configuration/files-and-hud.md). The bundled file adds no `hud:` section, so the default sidebar
applies; its `%kills%` line only shows when `stats: [combat]` is kept.

## Messages

The game's messages are the `team-deathmatch.*` keys in `messages/en.yml`:

| Key | When | Placeholders |
|---|---|---|
| `team-deathmatch.kills` | After every scoring kill, to everyone | `%team%`: the killer's team, or their name without teams; `%kills%`: that team's kills so far |

Any of them can be reworded for one game under the game's own `messages:` section, nested by message section:

```yaml
messages:
  team-deathmatch:
    kills: "%prefix%%team% <gray>is on <gold>%kills%</gold> kills!"
```

The bundled text already says this; the bundled file does not override any message. Every text, including `prefix`, can
also be changed in game with `/mga messages set <key> <text>` (see
[Files and HUD](../configuration/files-and-hud.md)).

## Tips

- A kill scores only when the killer is in the match and the victim is not a teammate; a suicide or killing a teammate
  scores nothing. A team's total is the sum of its members' kills, so a team has to kill, not just survive.
- With no `teams:` in the file every player is a team of one, and the kill message names the killer instead of a team.
- The bundled `break-blocks: { whitelist: [] }` means nothing can be broken even in survival. List blocks to let players
  dig, or use `blacklist` for the few that should stay.
- `death-items: { items: vanish, xp: vanish }` keeps a death from handing the killer your gear. Remove it, or set
  `keep`, for the drops you want.
- Players respawn at once by default; `respawn-seconds` in the game file delays the come-back (`0` is immediately). With
  the shared `lives` left out, deaths never take a player out of the match.
- `kills-to-win` can end the fight long before `fight-seconds`; leave it out when the arena should always play to time.
