# Build Battle

Every team builds on a theme in a plot of its own, in creative mode, and then everyone is taken round the
plots to score the other builds from 1 to 5. Each vote is a point, so the build with the most votes when the
last plot has been scored wins, and equal totals share a place. Without a `teams:` section every player builds
alone; `teams: { size: 2 }` makes it duos. Building stops when `build-seconds` runs out, and voting always runs
through every plot with someone still in the match, `vote-seconds` per plot.

## Arena

- No spawns are used for play: each team is put in the middle of its own plot when building starts and comes
  back to it if it returns.
- Somewhere to wait while the match gathers: the bundled file uses `waiting: arena`, so give the arena a waiting
  spot with `/mga arena example spawn waiting set` (or a spawn); with neither, `/mga doctor` reports that the
  arena has no spawns. The lobby is the other option (`waiting: lobby`), set with `/mga lobby set`.
- One region per team a match can have: `plot-1`, `plot-2`, and so on. The count is the most teams the game can
  form: `max-players` with no teams (each player is a team of one), `max-players` divided by the team size and
  rounded up with `teams: { size }`, or the count with `teams: { count }`. With the bundled `max-players: 6`
  that is `plot-1` up to `plot-6`; the duos variant needs `plot-1` up to `plot-3`.
- A saved map (`/mga arena example map save`): builds change blocks and the map is put back after each match.
- WorldEdit or FastAsyncWorldEdit, which performs the map reset.
- The bundled file also keeps builders inside their plot with the `play-area` feature and lets mobs be part of
  a build with `plot-mobs`; both are explained in [Features per phase](../configuration/features.md).

Select each plot with WorldEdit and save the map, then let `/mga doctor` check the arena:

```
/mga arena example region plot-1 set
/mga arena example region plot-2 set
/mga arena example region plot-3 set
# ... one per team a match can have, up to plot-N
/mga arena example map save
/mga doctor example
```

`/mga doctor` blocks the arena until every `plot-N` is there, the plots are inside the saved map and WorldEdit
is installed.

## Phases

| Phase | Length | Game mode | What happens |
|---|---|---|---|
| `waiting` | until the match starts | players keep their own mode | Players gather in the arena; only now can they join. |
| `building` | `build-seconds` (300 s) | creative | The theme is announced, each team is teleported to its plot and builds. `play-area` keeps everyone (and water, fire, pistons and explosions) inside their plot. |
| `voting` | until every plot has been shown, `vote-seconds` per plot | adventure | Everyone is taken to each plot in turn (flight is allowed) and scores it 1–5 with the items in their hotbar; a team can't score its own plot. The totals are announced after the last plot. |
| `ending` | 10 s (`ending-seconds` overrides) | adventure | The winner is announced, with fireworks. |

## Settings

| Setting | Default | Range / values | Does |
|---|---|---|---|
| `build-seconds` | 300 | whole number 10–3600 | How long the teams have to build; building ends when it runs out. |
| `vote-seconds` | 15 | whole number 3–120 | How long each plot is shown to be scored. The voting phase lasts this times the number of plots shown, so `%time%` restarts with every build. |
| `themes` | empty: a free build | list of texts | Themes to build on. One is picked at random each match and announced; with no themes, players build whatever they like. A theme is shown as plain text, so put the styling in the message. |

`/mga gametype build-battle info` lists these in game; change one with `/mga game <game> set <key> <value>`. A
number outside its range or a key given the wrong type is reported when the file loads, and the game is left
out until it is fixed. Everything every game shares — `min-players`, `max-players`, `teams`, `waiting`,
`quit`, `hud`, `features`, `variants` and the rest — is described in [Game files](../configuration/game-files.md).

## Roles, ranks and teams

Build battle works with any roles and teams, or none.

- **No `teams:`**: every player is a team of one, builds alone on their own plot and gets the votes for it.
  The plots needed are `max-players`.
- **`teams: { size: N }`**: teams of `N` share a plot and one build; the bundled `duos` variant uses `size: 2`.
  The plots needed are `ceil(max-players / N)`.
- **`teams: { count: C }`**: exactly `C` teams, so `C` plots, whatever the number of players.
- Roles, if you add any, count as teams of their own; each needs its own plot, and players left without a role
  or a team are teams of one needing one too. Ranks are not used by the game.
- Team names, colours and name tags come from the team palette; see
  [Teams, name tags and colours](../configuration/teams-and-tags.md).

## Example

The bundled `games/build-battle.yml`, abridged:

```yaml
# Build on a theme in your own plot, then score each other's builds; the highest total wins.
# The arena needs a region per player, plot-1 up to plot-6, and a saved map to clear the plots after each match.
gametype: build-battle
name: "<light_purple>Build Battle"
min-players: 2
max-players: 6
waiting: arena
arenas: [example]
build-seconds: 300
vote-seconds: 20
# One is picked at random each match.
themes: [Rocket, Tree, Car, House, Castle, Dragon, Ship, Robot]
# Builders who quit keep their plot for 5 minutes.
quit: { then: stay, rejoin-seconds: 300 }
# Teams build only inside their own plot (play-area), and nothing they set going (water, fire, pistons, explosions)
# reaches past it. Mobs are part of a build too: at most 10 per plot (max, the default), and they stay in their plot.
features:
  building:
    play-area: { region: team }
    plot-mobs: { max: 10 }
  # Builders are still in the air when building ends and flying stops, so nobody takes damage afterwards.
  voting:
    plot-mobs: { max: 10, break-blocks: false }
    no-damage: { causes: [all] }
  ending:
    plot-mobs: { max: 10, break-blocks: false }
    no-damage: { causes: [all] }
hud:
  boss-bar:
    text:
      building: "<aqua>Build! <white>%time% <gray>left"
      voting: "<light_purple>Vote! <white>%time% <gray>left"
variants:
  duos:
    # Teammates share a plot; 6 players need plot-1 up to plot-3.
    name: "<light_purple>Build Battle Duos"
    min-players: 4
    teams: { size: 2 }
```

The file's only variant, `duos`, overlays its name, `min-players: 4` and `teams: { size: 2 }` on the game and
inherits the rest; its matches count under build battle's stats. The bundled `vote-seconds: 20` differs from
the game type's default of 15.

## Stats and HUD

| Stat | Means |
|---|---|
| `votes` | Votes the player's build received, which is also the match's points. A team's votes are kept on the plot's first member, so in teams only that member's lifetime `votes` grows; the team's score is still the total. |

The game's score is the votes, so no `stats: [combat]` group is needed. How stats are shown and where they are
kept is described in [Stats and placeholders](../operations/stats-placeholders.md).

| HUD value | Shows |
|---|---|
| `%time%` | Seconds left in building, or in the current plot's turn in voting. |
| `%points%` | The viewer's votes so far. |
| `%scores%` | One line per plot's votes, best first, in the sidebar. |

The bundled file puts `%time%` in a boss bar that changes text between building and voting. HUD sections and
the other values are described in [Files and HUD](../configuration/files-and-hud.md).

## Messages

Build battle's messages are the `build-battle.*` keys in `messages/en.yml`:

| Key | When | Placeholders |
|---|---|---|
| `build-battle.theme` | Building starts with a theme | `%theme%`, `%seconds%` |
| `build-battle.free-build` | Building starts with no themes set | `%seconds%` |
| `build-battle.showing` | Each plot is shown for voting | `%player%` (team name, or the builder's name) |
| `build-battle.vote-item` | Names the hotbar items 1–5 | `%score%` |
| `build-battle.voted` | A player votes | `%score%` |
| `build-battle.own-build` | A player tries to vote for their own plot | – |
| `build-battle.score` | One line per plot in the final totals, best first | `%player%`, `%points%` |

`messages:` in the game file overrides any message for this game only, nested by key:

```yaml
messages:
  build-battle:
    theme: "<gray>Theme: <gold>%theme%</gold> <dark_gray>(<white>%seconds%</white>s)"
```

An unknown message key under `messages:` is reported when the file loads. See
[Game files](../configuration/game-files.md) for the shared messages and how overrides work.

## Tips

- Set every `plot-N` the game can need, not just enough for tonight's players: the count comes from the most
  teams a match can have. `/mga doctor` names each missing plot.
- Players are teleported to the highest standable spot in the middle column of their plot. Keep the middle of
  each plot clear, or they drop in at the top of the region.
- Keep `play-area: { region: team }` in the building phase. It stops builders and anything they set going —
  water, fire, pistons, explosions — at the plot's edge. `plot-mobs` limits mobs per plot and keeps them there;
  enable it in every phase mobs should live, and use `break-blocks: false` once building is over so a mob can't
  wreck a finished build. What a mob does inside its plot (arrows, an enderman taking a block) is not covered.
- Voting is per build: the phase has no overall timer and ends after the last plot. `%time%` counts down the
  current plot's `vote-seconds`.
- A second vote on the same build replaces the voter's earlier score instead of adding to it, so a plot's total
  can go down during voting.
- A team can't score its own plot. A plot with no member left in the match is skipped, and if no plot is left,
  voting ends at once.
- Equal totals share first place; the places after a tie skip ahead (1, 1, 3).
- Quitting is handled by `quit: { then: stay, rejoin-seconds: 300 }` in the bundled file: the builder's plot
  stays in the match for 5 minutes and they return to it if they come back in time. `stay` needs a
  `rejoin-seconds` above 0. See [Game files](../configuration/game-files.md).
- Keep the `no-damage` features in voting and ending: players are still in the air when building ends and
  creative flight stops, and again when voting clears flight, so falling would hurt them.
