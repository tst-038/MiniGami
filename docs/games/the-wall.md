# The Wall

Each team starts walled off in its own quarter of the arena. During the preparation time it mines and builds inside that quarter, and dying costs nothing; then the walls drop and the teams fight, with the last team standing winning. The fight has no time limit, and an optional closing border can force it to an end. If every team goes out at once, the team that went out last is placed first.

## Arena

A team's quarter is a region named `quarter-N`, handed out in team order: the first team gets `quarter-1`, the second `quarter-2`, and so on. The region number is the team's place in the match, not a compass direction.

- One spawn per team, tagged with the team (`spawn add red`) or standing inside its quarter. An untagged spawn counts for the team whose quarter it is in.
- One quarter region per team a match can have: `quarter-1` up to `quarter-N`. A match with more teams than quarters cannot start, and `/mga doctor` names the missing region.
- At least one region in the `wall` group: `wall`, or a name starting with `wall-` such as `wall-north`, `wall-south` or `wall-tower`. Every one of them drops at the start of the fight.
- A `border` region when the game file sets `border:`. Its widest side is the border's starting size, and the border closes in evenly on the region's centre.
- A saved map, and WorldEdit: the walls dropping and the quarters being made change blocks, and only the saved map puts the arena back after the match.
- Room for the land the building phase makes. Each quarter is filled with generated land, so it needs height; the bundled file says 80 or more blocks is plenty. Because the quarters are made anew and the map is restored, the arena can stand anywhere, even in an ocean.
- Loot containers when the game file uses `loot`; set them with `/mga arena example loot add <table>` (see [Arenas, loot and terrain](../configuration/arenas.md)).
- The example's fighting-phase `play-area` uses a `fighting` region covering the whole playable map, with the map's outer walls left outside it.

Select each area with WorldEdit, then run, for example:

```
/mga arena example spawn add red         # one per team, tagged with the team or standing in its quarter
/mga arena example spawn add blue
/mga arena example region quarter-1 set  # one per team a match can have, in team order
/mga arena example region quarter-2 set
/mga arena example region quarter-3 set
/mga arena example region quarter-4 set
/mga arena example region wall-north set # at least one; wall, wall-2, wall-tower, ...
/mga arena example region wall-south set
/mga arena example region fighting set   # the whole playable map, outer walls outside it
/mga arena example region border set     # only when border: is set
/mga arena example map save
/mga doctor example
```

`/mga doctor example` also reports a missing quarter, a missing wall group, a `border` region missing while `border:` is set, a region that lies outside the saved map, a missing map or WorldEdit, no loot containers while `loot` is used, and a terrain quota that cannot fit.

A wall drops to air by default. To have it drop as a crumbled version instead, save that version as the wall region's schematic with `/mga arena example region wall-north schematic` (WorldEdit is needed). Each wall region then turns into its saved schematic when it drops.

## Phases

| Phase | Length | Game mode | What happens |
|---|---|---|---|
| `waiting` | until enough players have joined | adventure | Players wait in the arena or in the lobby, as `waiting:` says. |
| `building` | until the land is placed, at most 120 s; starts with the start countdown | adventure | Everyone is frozen while the phase's features make the land, such as the terrain in every quarter; the phase ends as soon as those edits are done. |
| `preparing` | `prepare-seconds`, 15 minutes by default | survival | The walls are up. With the example's `play-area`, each team stays in its quarter to mine, build and loot; dying costs no life. |
| `fighting` | until one team is left, no time limit | survival | The walls drop, the optional border starts closing, and the last team standing wins. |
| `ending` | 10 s, or `ending-seconds` | adventure | The winner is announced. |

The 120 s building cap only guards against a build that never finishes; normally the phase ends as soon as its edits are done. The game gives every player one life, and counts deaths only from `fighting`: a death while preparing costs nothing, while a death in the fight puts a player out. `lives` is a key every game shares, described in [Game files](../configuration/game-files.md).

## Settings

These are the settings the game type adds. `/mga gametype the-wall info` lists them in game, and `/mga game <game> set <key> <value>` changes one.

| Setting | Default | Range / values | Does |
|---|---|---|---|
| `prepare-seconds` | `900` (15 minutes) | 10–7200 | How long teams prepare behind their walls before the walls drop. |
| `border.end-size` | `20` | 1–10000 | Blocks across the border's widest side once it has closed. |
| `border.shrink-seconds` | `300` (5 minutes) | 1–7200 | How long the border takes to close in. |
| `border.damage` | `1` (half a heart) | 0–40 | Damage each second outside the border, in half hearts; `0` hurts nobody. |

`border` is optional as a whole: leave it out and the fight has no border. When the section is there, its three keys take their defaults if left out, so `border: {}` is a border that closes to 20 blocks in 5 minutes and hurts for half a heart a second. A value outside its range is reported against the key as `must be between <min> and <max>`, and the game file does not load until it is fixed. The border needs the arena's `border` region; without one, `/mga doctor` blocks the arena.

The settings every game shares are described in [Game files](../configuration/game-files.md).

## Example

The bundled `games/the-wall.yml`, trimmed to the parts that set this game up:

```yaml
# Up to 4 teams prepare walled off in their own quarter, then the walls drop and a border closes in; the last team standing wins.
# The arena needs: a saved map (/mga arena example map save), a spawn per team (team: red, blue, green, yellow),
# a region per team to prepare in, quarter-1 up to quarter-4 (/mga arena example region quarter-1 set),
# a region called fighting (the whole map, outer walls excluded), a region called border, and its walls: regions named wall or wall-<anything> (wall-north, ...).
gametype: the-wall
name: "<dark_red>The Wall"
min-players: 4
max-players: 16
waiting: arena
teams: { count: 4 }
# Teammates start and respawn together in their quarter (together is the default; spread: every player takes the next spawn).
spawns: { teams: together }
prepare-seconds: 900
# Closes the border region in to 20 blocks over 5 minutes; half a heart a second outside it.
border: { end-size: 20, shrink-seconds: 300, damage: 1 }
arenas: [example]
# While preparing, a team keeps to its own quarter and may build and break there; once the walls drop, everywhere inside the
# fighting region is open, and the outer walls of the map stay shut.
features:
  # The land is made in building, while the start countdown holds everyone still, and building ends when it is placed.
  building:
    # style: a file in terrain/. Every quarter gets the same quota, so no team starts richer. Ranges are drawn once per match;
    # 60- means at least 60. Other keys that work: iron, coal, gold, redstone, lapis, copper, ores (all of them), trees, water, a block id.
    terrain: { style: plains, regions: quarter, max-attempts: 8, quota: { diamond: 4-6, iron: 30-50, coal: 40-60, gold: 6-10 } }
  preparing:
    play-area: { region: team }
    break-blocks: { blacklist: [bedrock, barrier], place: true }
  fighting:
    play-area: { region: fighting }
    break-blocks: { blacklist: [bedrock, barrier], place: true }
    # Fills the arena's loot containers, which open up as the walls break: /mga arena example loot add op 100
    loot: {}
stats: [combat]
quit: { then: die, rejoin-seconds: 120 }
hud:
  boss-bar:
    text:
      building: "<yellow>Making the land..."
      preparing: "<green>Prepare! <white>%time% <gray>until the walls drop"
      fighting: "<red>Fight! <gray>Last team standing wins"
variants:
  desert:
    name: "<dark_red>The Wall <gold>(Desert)"
    features:
      building:
        terrain: { style: desert }
  snowy:
    name: "<dark_red>The Wall <white>(Snowy)"
    features:
      building:
        terrain: { style: snowy }
```

### Variants

- `desert` changes only the building phase's terrain style to `desert`, the bundled dune style. The base game's quota and every other setting still apply, so all quarters still hold the same amounts of ore.
- `snowy` does the same with the `snowy` style: snowfields, spruce trees and frozen-looking ponds.

Players join a variant with `/mg join the-wall desert` or `/mg join the-wall snowy`.

### Terrain quotas

The `terrain` feature is what makes the land in each quarter; its options are described with the other features in [Features per phase](../configuration/features.md), and the style file format in [Arenas, loot and terrain](../configuration/arenas.md). For this game:

- `style` and `regions` are required. `style` names a file in `terrain/`, such as the bundled `plains`, `desert`, `snowy`, `badlands` or `forest`; `regions: quarter` fills every region of the `quarter` group, so every team's quarter gets the same treatment.
- `quota` says what each quarter must hold, per ore name, placer name such as `trees`, group such as `ores`, or block id such as `water`. A value is a number (`4`), a range (`4-6`) or a lower bound (`60-`, at least 60).
- Ranges are drawn once per match and shared by every quarter, so no team starts richer than another; only the places the ores end up differ.
- `max-attempts` is how many times a quarter's land is made again when it misses the quota (1–100, 8 by default). Staff are told when a match still misses it.
- `/mga arena example terrain preview quarter plains` fills the quarters with a style to look at it before playing; add a seed to reproduce a result. `/mga arena example map reset` undoes the preview.
- A quota that cannot fit is a doctor finding: a key the style has no ore, placer or block for, an amount larger than the region has room for, an ore the region cannot reach, or a spawn too close to the quarter's edge or below the terrain's sea level.

The example's `loot` fills the arena's loot containers when they are first opened. Its `style` option picks a folder in `loot/` whose tables replace the plain ones of the same name, such as `loot: { style: christmas }`; without it the plain tables are used. Set containers with `/mga arena example loot add <table>` and see [Arenas, loot and terrain](../configuration/arenas.md) for the table format.

## Stats and HUD

| Stat | Means |
|---|---|
| none | The Wall counts no stat of its own. The example's `stats: [combat]` adds the shared combat group. |

| HUD value | Shows |
|---|---|
| none | The Wall adds no HUD value of its own; shared values such as `%time%`, `%alive%` and `%team%` are described in [Files and HUD](../configuration/files-and-hud.md). |

The example's boss bar shows `%time%` while preparing, so players can see the time until the walls drop.

## Messages

| Key | When | Placeholders |
|---|---|---|
| `the-wall.preparing` | Preparing starts, to everyone. | `%minutes%`: how long until the walls drop. |
| `the-wall.dropped` | The walls drop. | none. |

The keys are in `messages/en.yml`. A game file's `messages:` section replaces any message for that game only, for example `messages: { the-wall.dropped: "<red>The walls are gone!" }`; the section itself is described in [Game files](../configuration/game-files.md).

## Tips

- Only regions in the `wall` group drop. A region called `walls` or `wall_north` is not in the group; use `wall`, `wall-north` and the like.
- Give walls a saved schematic if they should leave rubble; without one they drop to air.
- Every quarter gets the same quota, drawn once per match, so teams start equally rich. Vary the style in a variant, not the quota.
- The quarters are freshly made each match and the map reset puts the old blocks back, so an arena can sit even in an ocean; give it about 80 blocks of height.
- Keep the outer walls of the map outside the `fighting` region used by `play-area`, so nobody can walk off the arena once the walls drop.
- A team is confined to its quarter only while preparing, and only because the example's `play-area` is set for that phase. Without it, the physical walls are the only barrier.
- The border is optional and needs its region. `border: { damage: 0 }` makes it herd players together without hurting them.
- Test the land with `/mga arena example terrain preview quarter <style>` before a match, and undo it with `/mga arena example map reset`.
- If the arena has fewer spawns than teams, some teams share a spawn; `/mga doctor` warns about it. Tag each spawn with its team to keep the pairing clear.
- `waiting: arena` keeps players in the arena while they wait; use `waiting: lobby` and `/mga lobby set` to keep them out of it until the start.
