# Paint

Players paint by walking: every canvas block under their feet turns their colour, and every block they colour
is a point. Painting over a block another team holds takes that point from them, so a score is the blocks held.
Most blocks when `play-seconds` runs out wins, and equal scores share a place. Teams paint in one colour each;
the bundled file sets `teams: { size: 1 }` so everyone paints for themselves in a colour of their own.

## Arena

- A region group `canvas`: one or more regions named `canvas` or `canvas-…` (for example `canvas`, `canvas-1`,
  `canvas-north`). Only blocks inside these regions can be painted; the group can be split over as many regions
  as you like.
- The bundled file sets `region: canvas`, so at least one region must be named exactly `canvas`. That is the
  play area: its bounds limit spawns and random starts, and its own schematic (if one is saved for it) is the
  one pasted before a match. Further `canvas-…` regions are painted too; add them to `region:` if starts and
  schematic paste should cover them as well.
- A surface to paint: blocks listed in `paintable` (white concrete by default). Blocks already painted in a
  colour can always be painted over again.
- A saved map (`/mga arena example map save`): painting changes blocks and the map puts the canvas back after
  each match. Every canvas region has to lie inside the saved map.
- WorldEdit or FastAsyncWorldEdit for the map reset. A per-region schematic is optional: with one saved for the
  region named `canvas`, it is pasted fresh every time a match opens.
- Spawns are optional. Without them, players start on random standable places of the highest floor of the play
  area. With spawns, each must stand inside the region(s) named by `region:`; others are ignored.

Select the canvas with WorldEdit, save it and the map, then let `/mga doctor` check the arena:

```
/mga arena example region canvas set
# optional: more areas to paint on
/mga arena example region canvas-north set
# optional: a canvas schematic, pasted fresh before every match (needs WorldEdit)
/mga arena example region canvas schematic
/mga arena example map save
/mga doctor example
```

`/mga doctor` blocks the arena when the canvas group is missing, the map is missing, a canvas region reaches
outside the saved map, or WorldEdit is not installed.

## Phases

| Phase | Length | Game mode | What happens |
|---|---|---|---|
| `waiting` | until the match starts | players keep their own mode | Players gather in the arena; only now can they join. |
| `playing` | `play-seconds` (180 s) | adventure | Walking over the canvas paints it. Scores are shown in the sidebar, and the team that takes the lead alone is announced. |
| `ending` | 10 s (`ending-seconds` overrides) | adventure | The winner is announced, with fireworks. |

The bundled file adds `no-hunger: {}` and `no-damage: { causes: [entity-attack] }` to the playing phase, so
painters don't starve and can't hurt each other; taking damage from the world, such as a fall, still counts.

## Settings

| Setting | Default | Range / values | Does |
|---|---|---|---|
| `play-seconds` | 180 | whole number 10–3600 | How long the painting lasts; the blocks held when it runs out decide the match. |
| `paintable` | `[white_concrete]` | list of blocks | Blocks that can be painted over. Painted blocks can always be painted over again, and the colours in `colors` are added automatically. |
| `colors` | red, blue, lime, yellow, orange, purple, cyan and pink concrete | list of blocks, at least one | One block per team or player in turn, in the order teams are handed out. The block's family (concrete, wool, …) is kept and recoloured in the team's dye. |

`colors` needs at least one valid block; an empty list, or one whose names are all unknown, is reported as
`needs at least one block` when the file loads, and the game is left out until it is fixed. Unknown block names
in `paintable` or `colors` are reported and left out. `paintable: []` is allowed, but then only blocks whose
material is one of `colors` (or another dye of that block family) can be painted, so a canvas of any other
block cannot be started. A number
outside its range or a key given the wrong type is reported in the same way. Everything every game shares —
`min-players`, `max-players`, `teams`, `waiting`, `region`, `quit`, `hud`, `features` and the rest — is
described in [Game files](../configuration/game-files.md).

`/mga gametype paint info` lists the settings in game; change one with `/mga game <game> set <key> <value>`.

## Teams and colours

- **`teams: { size: 1 }`** (the bundled file): every player is a team of one, paints in a colour of their own
  and keeps their own score. The sidebar's `%scores%` shows a line per painter.
- **`teams: { count: 2 }`** or **`teams: { size: N }`**: the teams paint in one colour each and their members'
  blocks add up to the team's score. Teammates can paint over each other's blocks without the point leaving the
  team.
- **No `teams:`**: players are still scored against each other, but each paints in the plain `colors` entry for
  their turn, without a team dye, and `%scores%` lists the top three players instead of a line per player.
- A team's turn is the `colors` entry at its place in the team order: the first team paints in the first
  entry's block family, the second in the second's, and so on, wrapping when there are more teams than colours.
  The colour itself is the team's dye: the closest of the 16 dye colours to the team's colour in the palette,
  and one no other team has while dyes are free. With the default all-concrete list every team paints concrete
  in its own dye. Mix block families in `colors` (concrete, wool, stained glass, terracotta, …) if teams should
  differ in block type as well.
- A team whose turn lands on a block that can't take a dye paints that block as it is, with no team colour.
  Keep `colors` to dyed blocks such as concrete, wool, terracotta and stained glass.
- Team names, chat and name tags use the team's colour; see
  [Teams, name tags and colours](../configuration/teams-and-tags.md).
- Paint needs no roles or ranks, and the game works with any teams or none.

## Example

The bundled `games/paint.yml`, abridged:

```yaml
# Walk over the canvas to paint the blocks under your feet in your colour. Every block you hold is a point and painting over
# someone else's takes it from them. Most blocks when time is up wins.
gametype: paint
name: "<light_purple>Paint"
min-players: 2
max-players: 16
waiting: arena
play-seconds: 180
# Blocks that can be painted over; painted blocks can always be painted over again.
paintable: [white_concrete]
# One block per team (or player) in turn, in the order of the team colours.
colors: [red_concrete, blue_concrete, lime_concrete, yellow_concrete, light_blue_concrete, pink_concrete, orange_concrete, light_gray_concrete, green_concrete, magenta_concrete, cyan_concrete, purple_concrete, gray_concrete, white_concrete, black_concrete, brown_concrete]
# Everyone paints for themselves, in a colour each. Use teams: { count: 2 } to paint in teams.
teams: { size: 1 }
arenas: [example]
# Play in the region canvas: its schematic (if any) is pasted when the match opens, and spawns, if any, must stand inside it.
region: canvas
# Spawns are optional: without them players start on random places of the canvas. spawns: { mode: arena } asks for spawns again.
# spawns: { mode: random }   # also ignores the spawns the arena has
features:
  playing:
    no-hunger: {}
    no-damage: { causes: [entity-attack] }
quit: { then: stay, rejoin-seconds: 180 }
hud:
  sidebar:
    playing: ["", "<gray>Time: <yellow>%time%", "<gray>Your blocks: <white>%points%", "", "%scores%"]
```

There are no variants in the bundled file. `teams: { size: 1 }` is its everyone-for-themselves mode; put
`teams: { count: 2 }` at the top level of a file (or in a `variants:` section) for a team game. The bundled
file uses all 16 concrete colours; the game type's own default lists only 8.

## Stats and HUD

| Stat | Means |
|---|---|
| `blocks-painted` | Blocks the player coloured, including blocks taken from others. |
| `blocks-stolen` | Blocks the player painted over that another team held, meaning the previous colour was another team's. Painting over a teammate's block moves a point inside the team and is not counted as stolen. |

Paint keeps no lifetime `points`: the match score is the blocks held, and the two stats above are what is
recorded. See [Stats and placeholders](../operations/stats-placeholders.md) for how stats are stored and
shown.

| HUD value | Shows |
|---|---|
| `%time%` | Seconds left in the playing phase. |
| `%points%` | The blocks the viewer holds now — their score. It goes down when another team paints over their blocks. |
| `%scores%` | One line per team's blocks, or with teams of one a line per painter, best first, in the sidebar. |

HUD sections, the other values and their defaults are described in
[Files and HUD](../configuration/files-and-hud.md).

## Messages

Paint has one message of its own, `paint.leader` in `messages/en.yml`. It is sent to everyone when a team or a
player without a team takes the lead alone with blocks to show for it; a tie says nothing, and a team already
announced says nothing until someone else takes the lead.

| Key | When | Placeholders |
|---|---|---|
| `paint.leader` | A team or player takes the lead alone | `%team%` (its name, or the player's), `%blocks%` (the blocks it holds) |

`messages:` in the game file overrides messages for this game only:

```yaml
messages:
  paint:
    leader: "%prefix%<white>%team%</white> <gray>now leads with <white>%blocks%</white> blocks!"
```

An unknown message key under `messages:` is reported when the file loads. The shared match and HUD messages,
and the rest of how overrides work, are in [Game files](../configuration/game-files.md).

## Tips

- There is no brush and no item: walking is the paint. Painting happens every tick, and only blocks directly
  under the feet are painted, up to four when standing on a corner. Jumping over a strip leaves it unpainted,
  so walk or run along the ground.
- Only blocks of a `canvas` region count. Paint outside the group does nothing, however much it looks like
  canvas.
- You don't need to list the team colours in `paintable`: the game adds `colors` and every dye of their block
  families, so a canvas painted in team colours can always be painted over again.
- More teams than `colors` entries repeats the block families; the colour still comes from each team's dye, so
  teams stay distinct while dyes are free. Add entries if every team should differ in block type too.
- Teams whose turn lands on a block that can't be dyed (stone, for example) paint it as given and can look
  alike; stick to dyed blocks.
- A score going down is normal: it is the blocks you hold, so a block painted over by another team is one point
  less for you, not a bug.
- Use a canvas schematic if the canvas starts as a build or a pre-painted picture. It is pasted fresh before
  every match, which needs WorldEdit and a saved map to put the arena back afterwards.
- Spawns must stand inside the region(s) named by `region:`. If you would rather spread players out, leave
  spawns out for random starts on the highest floor, or set `spawns: { mode: random }` to ignore the arena's
  spawns; `spawns: { mode: arena }` asks for them back.
- The bundled `no-damage` turns off player-versus-player damage only. Falls and other world damage still hurt,
  and a death sends a painter back to a start rather than ending their match.
