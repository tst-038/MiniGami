# Shifting Maze

Teams of runners are put in the corners of a maze that is built fresh for every match, each team with its own keys to find. Minotaurs hunt them while walls keep shifting, and any runner a minotaur touches is out; a runner's team must have all its keys before the centre opens and its members can get out. A team escapes once none of its members is left in the maze: all of them got out, or the last one still inside was caught after the rest had got out. Escaped teams rank in the order they got out, and the chase lasts `run-seconds`, or ends early when no runner team is left in the maze or no minotaur is left.

## Arena

An arena for Shifting Maze needs:

- WorldEdit or FastAsyncWorldEdit. The maze is built and its walls are moved through WorldEdit edits; FastAsyncWorldEdit is recommended for the larger builds.
- A region called `maze`. Its bottom layer is the floor; above it the walls are built, so the region must be at least `wall-height + 1` blocks tall (one more layer if `blocks.ceiling` is set). It must fit at least 2×2 maze cells: with default cells and walls that is at least 9 blocks across each way. The floor may be empty, because the saved map is reset after every match, and there must be enough free cells for every team's `keys`.
- Spawns. Every game of this type needs at least one arena spawn, so the arena must have them; once the maze stands, the game puts each team at its own corner and each minotaur in a lair instead.
- A saved map covering the whole maze, so the walls, keys and wool are cleared after every match. The game puts every player at their start when the maze stands, and a respawn or a rejoin puts them back there.

Select each area with WorldEdit and run:

```
/mga arena example spawn add
/mga arena example region maze set
/mga arena example map save
/mga doctor example
```

`/mga doctor example` reports a missing `maze` region or spawns, and any other reason the arena is not ready. The maze's own size check runs when a match starts: a region too small for 2×2 cells, or for the walls and ceiling, sends `shifting-maze.too-small` and puts everyone out a tick later.

## Phases

| Phase | Length | Game mode | What happens |
|---|---|---|---|
| `waiting` | no limit | the players' own | Players gather and wait for the start. |
| `building` | 60 s at most, during the start countdown | adventure | The floor, walls and optional ceiling are placed from the `blocks` mixes, then each team's corner, the exit and the key spots are fixed. Ends as soon as the maze stands; too small a region ends the match at once. |
| `head-start` | `head-start-seconds`, but at least 1 tick | adventure | Everyone is put at their team's corner, or at a lair for the minotaurs; no walls move yet. The example role options freeze the minotaurs and blind them here. |
| `running` | `run-seconds` | adventure | The minotaurs are let go: keys can be taken, the exit opens for a team with all its keys, walls shift every `shift-seconds`, and the sight glow comes and goes. Ends when time is up, when every runner team has escaped or been caught, or when no minotaur is left. |
| `ending` | 10 s, or `ending-seconds` | adventure | The result is announced: escaped teams first, then the minotaurs, then whoever is left in the maze. |

## Settings

| Setting | Default | Range / values | Does |
|---|---|---|---|
| `cell-width` | `3` | whole number 2–8 | Blocks across a maze cell. Cells and walls alternate along each axis. |
| `wall-thickness` | `1` | whole number 1–3 | Blocks thick a wall is. Changes how many cells fit in the region. |
| `wall-height` | `3` | whole number 2–8 | Blocks high the walls are. The region must be at least this plus one blocks tall, and one more with a ceiling. |
| `loops` | `15` | whole number 0–100 | Extra openings knocked through the generated walls, so the maze has more than one route. |
| `head-start-seconds` | `10` | whole number 0–120 | How long the runners are ahead before the minotaurs are let loose. `0` still gives a one-tick phase. |
| `run-seconds` | `300` | whole number 30–3600 | How long the chase lasts before the result is decided. |
| `shift-seconds` | `20` | whole number 5–600 | Seconds between rounds of wall shifts. |
| `shifts` | `3` | whole number 1–50 | Walls moved each round. A round stops early when no further shift keeps the maze connected, or when a wall it would close has a player in the doorway; a wall is never closed on someone. |
| `keys` | `3` | whole number 0–20 | Keys each runner team must find before its exit opens. `0` opens the exit from the start. |
| `warning` | on | a section, or `false` to turn the cues off | How a coming wall shift is announced. `false` removes the countdown, the flicker, the particles and the sound; the walls then move as soon as a round is planned. |
| `warning.seconds` | `3` | whole number 1–30, and below `shift-seconds` | How long before the shift the announcement starts. A value at or above `shift-seconds` is a file error. |
| `warning.flicker` | `true` | `true` or `false` | Whether walls about to open flicker to `blocks.warning` on the players' screens. Closing walls are not flickered. |
| `warning.particles` | `true` | `true` or `false` | Whether the walls about to move get a dust outline: green for opening, red for closing. |
| `warning.sound` | `block.grindstone.use` | a sound id | Played once a second from a moving wall, rising in pitch, to players within 16 blocks. A blank value leaves the sound out. |
| `safe-zone` | on | a section, or `false` to turn the zone off | Cells around the exit where a runner whose team has all its keys cannot be caught. |
| `safe-zone.radius` | `0` | whole number 0–3 | Cells around the exit cell in every direction that are safe. `0` makes only the exit cell itself safe. |
| `sight` | on | a section, or `false` to turn it off | What the minotaurs are shown now and then. |
| `sight.every-seconds` | `30` | whole number 5–600 | Seconds between glows. |
| `sight.seconds` | `3` | whole number 1–30 | How long each glow lasts. Every runner still in the maze gets the real glowing effect, so everyone sees it. |
| `blocks` | the mixes below | a section | The blocks and item the maze is made of. |
| `blocks.floor` | `cobblestone` 35, `mossy_cobblestone` 20, `stone` 25, `gravel` 8, `andesite` 8, `water` 3, `shroomlight` 2 | a block name, or block names with weights 1–1000 | The floor's blocks. Each floor block picks one at random, by weight; a plain name means weight 1. |
| `blocks.wall` | `stone_bricks` 40, `mossy_stone_bricks` 20, `cracked_stone_bricks` 15, `cobblestone` 15, `mossy_cobblestone` 10 | a block name, or block names with weights 1–1000 | The walls' blocks, read as the floor's. Also used when a wall closes during a shift. |
| `blocks.ceiling` | none (open top) | a block name, or left out | Roofs the maze one layer above the walls. Left out, the maze has no roof. |
| `blocks.warning` | `cracked_stone_bricks` | a block name | What an opening wall flickers to during its warning. |
| `blocks.exit` | `gold_block` | a block name | Marks the exit by replacing the blocks under the centre cell with it. |
| `blocks.key` | `tripwire_hook` | a material name | The item a key is shown as. It floats over a block of the team's wool; walking over that cell takes it. |

Every setting is optional. `/mga gametype shifting-maze info` lists them in game, and `/mga game <game> set <key> <value>` changes one. The keys every game shares, such as `max-players` and `teams`, are in [Game files](../configuration/game-files.md). A file with a problem, such as `warning.seconds` not below `shift-seconds`, is reported by the loader and left out of the games until it is fixed.

## Roles, ranks and teams

Shifting Maze's code needs exactly one role, `minotaur`; the game file must define exactly that role and no other. The role is a team of its own, and the players left over form the runner teams from the shared `teams` setting:

- With `teams: { size: 2 }` (the bundled example) runners pair up; `size: 1` makes everyone run alone, up to the 16 teams of the team palette.
- The example gives the minotaur `per: 5`, so one player in five becomes a minotaur. The role's `per` or `players` is described with the other role keys in [Game files](../configuration/game-files.md).
- A runner team gets one corner of the maze, its own keys and its own escape; without `teams` the players left after the minotaur role have no team, no corner and no way out, so set `teams` for this game.
- There are four corners and four lairs. A fifth runner team shares the first corner, and more than four minotaurs share the lairs.
- The example's minotaur has `lives: 0`, can see every name tag, and its role features freeze it and give blindness during `head-start`, then speed during `running`. Those are role feature options, not built into the game.

## Example

An abridged copy of the bundled `shifting-maze.yml`, comments kept:

```yaml
# Minotaurs hunt teams of runners through a maze built when the match starts. Find your team's keys, then reach the centre.
# The arena needs: a region called maze (floor layer at its bottom, at least wall-height + 1 high, empty when the map is saved),
# spawns, a saved map that covers the maze (/mga arena <id> map save) and WorldEdit (FastAsyncWorldEdit recommended).
gametype: shifting-maze
name: "<gold>Shifting Maze"
min-players: 2
max-players: 20
waiting: arena
name-tags: teammates
cell-width: 3
wall-thickness: 1
wall-height: 3
shift-seconds: 20
shifts: 8
warning: { seconds: 6, flicker: true, particles: true, sound: "block.grindstone.use" }
keys: 3
head-start-seconds: 20
run-seconds: 300
sight: { every-seconds: 30, seconds: 3 }
safe-zone: { radius: 0 }
blocks:
  # A block, or blocks with weights: each block of the floor/wall picks one at random. Add lava or water pools here if you like.
  floor: { cobblestone: 35, mossy_cobblestone: 20, stone: 25, gravel: 8, andesite: 8, water: 3, shroomlight: 2 }
  wall: { stone_bricks: 40, mossy_stone_bricks: 20, cracked_stone_bricks: 15, cobblestone: 15, mossy_cobblestone: 10 }
  warning: cracked_stone_bricks
  exit: gold_block
  key: tripwire_hook
  # ceiling: stone_bricks   # dark inside: turn off mob spawning or light the maze
roles:
  minotaur:
    name: Minotaur
    color: dark_red
    per: 5
    lives: 0
    name-tags: everyone
    features:
      head-start: { freeze: {}, effects: { blindness: 1 } }
      running: { effects: { speed: 1 } }
# Teams of 2 among the runners; size: 1 makes everyone run alone (at most 16 runners then).
teams: { size: 2 }
lives: 0
arenas: [example]
features:
  running:
    no-hunger: {}
    no-damage: { causes: [fall] }
quit: { then: out }
hud:
  sidebar:
    default: ["", "<gray>Time: <yellow>%time%", "<gray>Next shift: <white>%next-shift%", "<gray>Next glow: <white>%next-glow%", "<gray>Team: %team%", "<dark_red>Minotaurs: <white>%minotaur%"]
    building: ["", "<gray>Building the maze...", "<gray>Team: %team%", "<dark_red>Minotaurs: <white>%minotaur%"]
  boss-bar:
    text:
      head-start: "<green>Head start <white>%time% <gray>until the Minotaurs wake"
      running: "<gold>Shifting Maze <white>%time%"
```

The bundled `shifting-maze.yml` has no variants. The `roles`, `teams`, `lives`, `features`, `quit` and `hud` sections are shared keys (see [Game files](../configuration/game-files.md) and [Features per phase](../configuration/features.md)); the values above are examples, not the defaults.

## Stats and HUD

| Stat | Means |
|---|---|
| `keys` | Keys taken, counted for the runner who takes each one. A team's keys are shared: the count in the action bar is the team's. |
| `escapes` | Runners who got out of the maze, counted once their team has nobody left inside; a team whose last runner is caught also escapes when everyone else got out. |
| `catches` | Runners a minotaur put out with a hit, counted for that minotaur. |

The game keeps no separate points stat: the point a runner earns for getting out of the maze is recorded as `escapes`. Add `stats: [combat]` if you also want kills and deaths.

| HUD value | Shows |
|---|---|
| `%next-shift%` | The time until the next walls move, as `m:ss`, rounding up. It counts to the move, not to the start of its warning; empty before the maze stands. |
| `%next-glow%` | The time until the minotaurs' next sight glow; empty while `sight` is off. |
| `%minotaur%` | How many minotaurs are still in the game. The related role value `%minotaur-out%` counts those who left. |

Shared values such as `%time%`, `%team%` and `%players%` are documented in [Files and HUD](../configuration/files-and-hud.md).

## Messages

The messages are under `shifting-maze.` in `messages/en.yml`:

- `shifting-maze.head-start` and `shifting-maze.head-start-minotaur` — when the runners are let into the maze, one wording for runners and one for minotaurs.
- `shifting-maze.running` and `shifting-maze.running-minotaur` — when the minotaurs are let go.
- `shifting-maze.too-small` — the region cannot hold the maze or give every team its keys; everyone is put out a tick later.
- `shifting-maze.shift-countdown` — the action bar countdown while walls are about to move.
- `shifting-maze.key-found` — to a team when one of its runners takes a key.
- `shifting-maze.keys-bar` — the action bar with the team's keys and how many are out.
- `shifting-maze.exit-locked` — the action bar at the centre when the team still needs keys.
- `shifting-maze.member-out` — to a team when one of its runners gets out.
- `shifting-maze.escaped` — to everyone when a team has escaped.

A game file can replace any of them under `messages:`, nested by message section:

```yaml
messages:
  shifting-maze:
    escaped: "%prefix%%team% <green>got out of the maze!"
```

The same text can be changed in game with `/mga messages set <key> <text>`; see [Files and HUD](../configuration/files-and-hud.md).

## Tips

- **Keep `warning.seconds` below `shift-seconds`.** The range of `warning.seconds` is 1–30 and `shift-seconds` starts at 5, so a short shift needs a shorter warning. A value that is not below it is reported as `warning.seconds: must be less than shift-seconds (N)`, and the game file is left out of `/mga game list` until it is fixed.
- **`false` is a switch, not a section.** Write `warning: false`, `safe-zone: false` or `sight: false` to turn that part off; leaving the key out keeps it on with its defaults. Inside a section, `flicker: false` or `particles: false` turns one cue off, and a blank `sound` leaves the sound out.
- **A `false` warning changes the rhythm.** With the warning off, a planned round of shifts is applied at once, so the walls move every `shift-seconds` with nothing to see or hear beforehand.
- **Size the region for cells, walls and keys.** At least 2×2 cells must fit, the region must be `wall-height + 1` blocks tall (`+2` with a ceiling), and there must be enough free cells for `keys` per team. Otherwise `shifting-maze.too-small` ends the match at the start; `/mga doctor` cannot check this for you.
- **Weighted block maps have limits.** Weights are 1–1000 each, and a plain block name means weight 1. An unknown block name is reported as a problem, and a `floor` or `wall` section with no valid block is reported as needing at least one block, then falls back to the default mix.
- **A ceiling makes the maze dark.** The bundled file notes it: turn off mob spawning or light the maze if you set `blocks.ceiling`.
- **A shift swaps openings rather than adding them.** Each move opens one wall and closes another on the path between its two cells, so the number of openings stays the same and the maze stays connected. `loops` only adds openings to the maze as first generated.
- **Walls never close on a player.** A closing wall checks the players' bounding boxes first, so a doorway with someone in it is left for another round. That, and a move that would cut the maze in two, can make a round move fewer walls than `shifts`.
- **The safe zone needs the keys.** A runner is protected near the exit only once the team has every key; without them, a minotaur can still catch them there. `safe-zone.radius: 0` protects only the exit cell.
- **Sight is a real glowing effect.** Every runner still in the maze glows, and everyone can see it. It stops when the time is up or the runner gets out.
- **No fall damage, no hunger.** The bundled file uses `no-damage: { causes: [fall] }` and `no-hunger` so the chase is decided by the minotaurs, not by the terrain.
- **`keys: 0` opens the exit at once.** A team can walk straight to the centre; every member must still get there (or be caught) before the team counts as escaped.
- **Getting out is not the end of the match.** Escaped teams rank first, in the order they got out (teams that got out together share a place). When time runs out, the minotaurs come next, then the teams still inside the maze, and last the teams that were all caught. The chase goes on until every runner team has escaped or been caught, or `run-seconds` runs out.
