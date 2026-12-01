# Game types

MiniGami has twelve game types; each is played by one or more YAML games in `games/`. Pick a type for its own page with
its phases, settings, arena commands and bundled examples. `/mga gametype <id> info` lists a game type's phases,
settings and what its arenas need.

| Game type | How it plays | Arena needs | Bundled examples | Page |
|---|---|---|---|---|
| `last-standing` | Dig or crumble the floor away; the last player or team standing wins, with optional extra lives. | A standable floor, a saved map and WorldEdit; spawns optional | `spleef.yml`, `tnt-run.yml` | [Last standing](last-standing.md) |
| `team-deathmatch` | Timed team fight for kills; the most kills when time is up wins, and `kills-to-win` can end it early. | Spawns, and a waiting spot if the game waits in the arena | `team-deathmatch.yml` | [Team deathmatch](team-deathmatch.md) |
| `domination` | Hold capture points to score a point a second; most points at time-up wins and `points-to-win` can end it early. King of the hill is one point. | A region per capture point, and spawns | `domination.yml`, `king-of-the-hill.yml` | [Domination](domination.md) |
| `hide-and-seek` | Seekers hunt hiders after a head start; a caught hider is out, or in infection joins the seekers. | Spawns | `hide-and-seek.yml`, `infection.yml` | [Hide and seek](hide-and-seek.md) |
| `king` | Two teams with a King each; deaths are free while the King lives and final once it falls, and the last team in wins. | Spawns for both teams | `king.yml` | [King](king.md) |
| `build-battle` | Build to a random theme in your own plot, then score everyone's builds; most votes wins. | One `plot-N` region per possible team, and a saved map; no play spawns | `build-battle.yml` | [Build battle](build-battle.md) |
| `paint` | Walk the canvas to paint blocks in your colour and steal points by painting over others; most blocks wins. | A `canvas` region group and a saved map; spawns optional | `paint.yml` | [Paint](paint.md) |
| `pole-duel` | Bridge between poles with slabs and knock the others off; the last player or team up wins, with no time limit. | A `poles` region and a saved map; no spawns | `pole-duel.yml` | [Pole duel](pole-duel.md) |
| `shifting-maze` | Minotaurs hunt runner teams through a maze whose walls shift; teams find their keys and reach the centre. | A `maze` region, spawns and a saved map; needs WorldEdit | `shifting-maze.yml` | [Shifting maze](shifting-maze.md) |
| `the-wall` | Teams build inside walled quarters, then the walls drop and a border closes in; the last team standing wins. | Team spawns, `quarter-N` and `wall` regions, a `fighting` region, a saved map; `border` when set | `the-wall.yml` | [The wall](the-wall.md) |
| `item-race` | Loot a huge arena and hand in the match's target items at a deposit; the first player or team to do so wins, and time-up means nobody does. | Spawns, loot containers, a `deposit` region group and a saved map; `border` when set | `item-race.yml` | [Item race](item-race.md) |
| `race` | Race a course of checkpoints to the finish on foot, in a boat or by elytra, over one or more laps; the winner depends on `mode` (race, elimination or time-trial). | Spawns behind the finish, a `finish` region and numbered checkpoint regions; optional track points | `boat-race.yml`, `elytra-race.yml` | [Race](race.md) |

Settings shared by every game type are in [Game files](../configuration/game-files.md); arena setup, loot tables and
terrain styles are in [Arenas, loot and terrain](../configuration/arenas.md).
