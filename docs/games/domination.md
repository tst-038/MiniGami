# Domination

Two sides fight over capture points. Every point is an arena region, and a side takes it by standing on it
alone for a few seconds; every second a side owns a point it scores one point. When the match time runs out the
side with the most points wins, and equal points share a place. `points-to-win` can end the match sooner, and with
no teams every player is a side of their own. King of the hill is the same game with a single point.

## Arena

The arena needs one region for each key under `capture-points` (the key is the region's name), and spawns. A
missing region keeps the game out of the arena: `/mga doctor example` says `missing region point-a` and offers the
command that fixes it. No saved map is needed for the glass: the match recolours it and puts it back.

```
/mga arena example region point-a set
/mga arena example region point-b set
/mga arena example region point-c set
/mga arena example spawn add
/mga doctor example
```

Select each area with WorldEdit and run the matching command; see [Arenas, loot and terrain](../configuration/arenas.md)
for setting regions. Because the regions are exactly the keys of `capture-points`, adding or renaming a point
changes what the arena must have.

## Phases

| Phase | Length | Game mode | What happens |
|---|---|---|---|
| `waiting` | until `min-players` | kept as players had it | Players gather, in the arena or in the lobby set with `waiting` |
| `playing` | `play-seconds` (300 s) | survival | Every second each point is checked: it is taken, held or contested, and its owner scores |
| `ending` | 10 s (`ending-seconds` changes it) | adventure | The winner is announced and the glass is restored |

## Settings

| Setting | Default | Range / values | Does |
|---|---|---|---|
| `capture-points` | required | one entry per point: `<region>: "<name>"` | The arena regions to capture, each with the MiniMessage name players see; the keys are the regions the arena must have |
| `capture-seconds` | `5` | 1–600 | Seconds a side must stand on a point alone to take it from another side; `1` takes it on the first second |
| `keep-captured` | `true` | `true` / `false` | `true`: a point stays its owner's after they step off, until another side takes it. `false`: it is owned only while its owner stands on it alone |
| `play-seconds` | `300` | 10–3600 | How long the match lasts |
| `points-to-win` | `0` (no target) | 1–10000 | Ends the match at once when a side reaches this many points; leave it out to play the full time |

`/mga gametype domination info` lists these in game, and `/mga game <game> set <key> <value>` changes one of them
without editing the file. The keys every game shares, such as `teams`, `spawns`, `lives`, `waiting` and `stats`,
are described in [Game files](../configuration/game-files.md).

`capture-points` is required: a file without it does not load, and an empty map is reported as
`needs at least one region, with its name`. Each region needs a name; an empty one is reported as `must not be empty`.

## Example

The bundled `domination.yml`:

```yaml
# Three capture points; a team keeps a point until another takes it, and scores a point a second for each it owns.
# The arena needs regions point-a, point-b and point-c (/mga arena example region point-a set).
# Glass inside a region (such as the glass over a beacon, which gives its beam its colour) takes the colour of the team that owns the point.
gametype: domination
name: "<aqua>Domination"
capture-points:
  point-a: "<white>point A"
  point-b: "<white>point B"
  point-c: "<white>point C"
min-players: 4
max-players: 8
# Players wait in the arena; set a lobby (/mga lobby set) and use "lobby" to keep them out of it until the start.
waiting: arena
teams: { count: 2 }
# Players spread over all spawns instead of a team sharing one (the default is together).
spawns: { teams: spread }
play-seconds: 300
points-to-win: 600
arenas: [example]
stats: [combat]
features:
  playing:
    # Players are in survival here, so nothing breaks unless a variant lists blocks.
    break-blocks: { whitelist: [] }
    kit: { items: [wooden_sword] }
    no-hunger: {}
quit: { then: die, rejoin-seconds: 60 }
```

`king-of-the-hill.yml` plays the same type with one point, held only while stood on (shared settings left out):

```yaml
# Everyone for themselves: hold the hill alone to score a point a second.
# The arena needs a region called hill (/mga arena example region hill set).
gametype: domination
name: "<gold>King of the Hill"
capture-points: { hill: "<gold>the hill" }
# Seconds to stand on it alone to take it.
capture-seconds: 3
# Only owned while stood on.
keep-captured: false
```

It also has a `teams` variant that makes the hill a 2v2 (its own `name`, `min-players`, `teams: { size: 2 }` and
`spawns: { teams: spread }`).

```yaml
variants:
  teams:
    name: "<gold>King of the Hill <gray>(2v2)"
    min-players: 4
    teams: { size: 2 }
    spawns: { teams: spread }   # players spread over all spawns instead of a team sharing one
```

## Stats and HUD

| Stat | Means |
|---|---|
| `capture-points` | The points you scored for your side by holding capture points; these are the match's points, so they are what `%points%` shows and what the game is won on |
| `point-seconds` | Seconds you stood on a point your own side owned |

The bundled games also keep `stats: [combat]`, which adds kills and deaths; `wins` and `played` are kept per game
and variant whatever the file says. See [Stats and placeholders](../operations/stats-placeholders.md).

| HUD value | Shows |
|---|---|
| `%points%` | Your points this match |
| `%team%` | Your team's name; empty when the game has no teams |
| `%time%` | Time left in `playing` |

The action bar carries one entry per capture point, refreshed every second and joined by
`domination.separator`: the owner `holding`, a side `capturing` it with `%seconds%` of `%needed%`, a point with
more than one side on it `contested`, or `free`. These are the message keys described below.

## Messages

The game's wording lives under `domination.` in `messages/en.yml`:

| Key | When |
|---|---|
| `domination.taken` | A point changed hands; `%team%`, `%point%` |
| `domination.holding` / `domination.capturing` / `domination.contested` / `domination.free` | The action bar entry for a point in that state |
| `domination.separator` | Between two action bar entries |

`capturing` also has `%seconds%` (progress so far) and `%needed%` (`capture-seconds`). A game can override any of
them with its own `messages:` section, nested like the file:

```yaml
messages:
  domination:
    taken: "%prefix%%team% <gray>took %point%<gray>!"
```

## Tips

- A capture starts over when the point is left empty, pauses while more than one side stands on it, and is cleared
  by its owner standing on it alone. Only a side other than the owner can take it, and "alone" means no other side is
  there: teammates may stand on it together.
- With `keep-captured: true`, a point keeps scoring while its owner is elsewhere; with `false` (king of the hill) a
  side scores only while it stands on the point alone.
- An explicit `points-to-win: 0` fails validation (`must be between 1 and 10000`); leave the setting out to play the
  full time instead.
- Glass and stained glass blocks inside a point take the owning side's colour, so the stained glass over a beacon
  changes its beam; panes, wool and other dyeable blocks are left alone. The match restores them when a point is
  freed and at the end.
- Points are summed per side, so holding a point scores for the team even though the `capture-points` stat is
  credited to a member standing on it.
