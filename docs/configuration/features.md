# Features per phase

Features are the reusable pieces of behaviour a game turns on for a phase. They are set per phase under
`features.<phase>` in a game file:

```yaml
features:
  playing:
    kit: { items: [diamond_shovel] }
    break-blocks: { whitelist: [snow_block], instant: true }
    void-kills: {}
```

The phase ids are the ones of the game type, such as `playing`, `hiding`, `seeking`, `building`, `voting`,
`fighting`, `head-start`, `running`, `racing`, `preparing`, `waiting` and `ending`; `/mga gametype <id> info` lists
the ones a game type has. A feature with no options is written `{}`, a feature with options is a section, and
`<feature>: false` turns it off. Turning a feature off matters in a variant, which otherwise inherits what the game
sets for that phase:

```yaml
variants:
  decay:
    name: "<red>Spleef (Decaying)"
    features:
      playing:
        # The floor crumbles anyway.
        anti-camping: false
        decay-floor: { delay-ticks: 8, blocks: [snow_block] }
```

The same `features` section may sit under a role or a rank, where it only reaches that role's or rank's players:

```yaml
roles:
  seeker:
    features:
      hiding:
        freeze: {}
        effects: { blindness: 1 }
```

Options are read when the file loads. A missing required option, an unknown phase, feature or option, or a value
out of range is reported by `/mga reload`, and the whole game file is left out until it is fixed.
`/mga options [gametype]` lists the options of every game type and feature, marks the required ones, and lets you
change one. The rest of a game file is described in [Game files](game-files.md).

## Features at a glance

| Feature | Options | Does |
|---|---|---|
| `kit` | `items`, `saved`, `respawn` | Gives items, or an inventory saved with `/mga kit save <name>` (see it with `/mga kit preview <name>`) |
| `break-blocks` | `whitelist`, `blacklist`, `tools`, `instant`, `drops`, `place` | Limits what players break, in a phase where the game puts them in survival or creative (adventure can't break blocks) |
| `give-drops` | one entry per block | Replaces what broken blocks drop |
| `projectile-breaks` | `blocks` | Projectiles break the listed blocks |
| `decay-floor` | `delay-ticks`, `blocks`, `break-below`, `fall`, `lit`, `respawn-grace-ticks` | Blocks crumble shortly after being stepped on |
| `anti-camping` | `seconds`, `blocks` | Breaks the block a player stands on for too long |
| `void-kills` | `y` | Kills players below a height |
| `no-damage` | `causes` | Cancels the listed damage causes |
| `no-hunger` | none | Keeps hunger full |
| `no-drop-items` | none | Players can't throw items out of their inventory |
| `no-mobs` | none | Players can't spawn mobs (eggs, mob buckets, breeding, golems) |
| `plot-mobs` | `max`, `break-blocks` | Players' mobs stay inside their team's region (plot) and are limited per plot |
| `one-hit` | none | One hit kills |
| `death-items` | `items`, `xp` | What happens to items and XP on death |
| `countdown` | `seconds` | Counts down the last seconds of a timed phase above the hotbar |
| `freeze` | none | Players can't move |
| `play-area` | `region` | Keeps players inside a region |
| `team-region` | none | The old name for `play-area: { region: team }` |
| `effects` | one entry per effect | Potion effects |
| `loot` | `style` | Fills the arena's loot containers |
| `terrain` | `style`, `regions`, `max-attempts`, `quota` | Makes land in the regions of a region group |

## kit

Gives every player still in the match the same items when the phase starts, and tops the kit up after a respawn, a
rejoin and a role switch. Only what a player lacks is added, so items kept through a death don't pile up. Armor in
the kit goes on in its own slot when that slot is free.

| Option | Type | Default | Does |
|---|---|---|---|
| `items` | list of item entries | none | Items to give. Each entry is an item name, then optionally an amount and the word `unbreakable`, as in `arrow 16` or `diamond_shovel unbreakable`. The amount is 1 up to the item's own stack size; `unbreakable` items never wear out |
| `saved` | text | none | The name of an inventory saved with `/mga kit save <name>`. Every saved item goes back to its own slot and only empty slots are refilled |
| `respawn` | `true` or `false` | `true` | `true` tops the kit up after every respawn; `false` gives it once, when the phase starts. A player who rejoins or switches role still gets a top-up |

Give at least one of `items` and `saved`; both may be set. The load reports when neither is set, when a saved kit
no longer exists, when an item name is unknown or is not an item, and when an amount is outside the stack size.

```yaml
features:
  playing:
    # Items for every player, each with an optional amount ([iron_sword, arrow 16]), or an inventory saved with /mga kit save: { saved: <name> }
    # 'unbreakable' makes an item never wear out.
    kit: { items: [diamond_shovel unbreakable] }
```

```yaml
features:
  seeking:
    kit: { items: [stone_sword] }
    # Or an inventory saved with /mga kit save seeker:
    # kit: { saved: seeker }
```

## break-blocks

Limits what players may break, and optionally lets them place. It needs a game mode that can break blocks, which
the game gives players in that phase; if it lets blocks be broken or placed in an adventure phase, the load reports
that players can't there.

| Option | Type | Default | Does |
|---|---|---|---|
| `whitelist` | list of block names | all blocks | The only blocks that may be broken. Left out or `[all]` means every block, and `[all]` is how a variant lifts a whitelist the game sets; `[]` means no block at all |
| `blacklist` | list of block names | none | Blocks that may not be broken, whatever the whitelist says |
| `tools` | list of item names | none | Only a player holding one of these in the main hand may break blocks, and then instantly. Left out, any item or an empty hand may break |
| `instant` | `true` or `false` | `false` | Blocks break at once when hit |
| `drops` | `true` or `false` | `true` | `false` makes broken blocks drop no items and no experience |
| `place` | `true` or `false` | `false` | Players may place any block. The whitelist and blacklist never restrict placing; without this, placing is cancelled |

A block breaks when it is allowed by the whitelist and not on the blacklist. The load reports whitelist and
blacklist names that are not blocks.

```yaml
features:
  playing:
    # Only the shovel breaks snow (instantly); with a bare hand nothing breaks. Leave tools out to allow any hand.
    break-blocks: { whitelist: [snow_block], instant: true, tools: [diamond_shovel] }
```

## give-drops

Replaces what the listed blocks drop with one of each listed item, straight into the breaker's inventory. It only
acts when the block would drop something at all: snow still needs a shovel, as in vanilla. An empty item list makes
the block drop nothing.

| Option | Type | Default | Does |
|---|---|---|---|
| `<block>` | list of item names | none | One such entry per block: the block that drops differently, and the items its drops are replaced with |

The load reports a key that is not a block and an item name that is unknown or not an item. `give-drops: {}` is
allowed and replaces nothing.

```yaml
features:
  playing:
    give-drops: { snow_block: [snowball] }
```

## projectile-breaks

A projectile that hits one of the listed blocks removes it. The block drops nothing, and the arena's saved map puts
it back after the match.

| Option | Type | Default | Does |
|---|---|---|---|
| `blocks` | list of block names | required | The blocks a projectile breaks on hitting |

```yaml
features:
  playing:
    projectile-breaks: { blocks: [snow_block] }
```

`blocks` is required: `projectile-breaks: {}` is a load problem.

## decay-floor

Breaks each listed block a short while after a player first steps on it, so players have to keep moving. Every
block under their feet counts, so walking along an edge doesn't help. The arena's saved map puts the blocks back
after the match.

| Option | Type | Default | Does |
|---|---|---|---|
| `delay-ticks` | whole number 1-200 | required | Ticks a block lasts once stood on; 20 ticks is a second |
| `blocks` | list of block names | required | The blocks that decay |
| `break-below` | list of block names | none | Blocks directly under a decayed one are removed with it, such as the TNT under TNT Run's sand |
| `fall` | `true` or `false` | `false` | Removed blocks drop away as falling blocks instead of vanishing. They never land: they are gone when they hit something or after about a second |
| `lit` | `true` or `false` | `false` | Removed blocks show as primed TNT, flashing but never exploding. `lit` also turns `fall` on |
| `respawn-grace-ticks` | whole number 0-1200 | `0` | Ticks during which the blocks under a player who just respawned are left alone |

The load reports names that are not blocks.

```yaml
features:
  playing:
    # Sand drops away a moment after you step on it and the TNT under it falls too. 20 ticks is a second.
    decay-floor: { delay-ticks: 10, blocks: [sand], break-below: [tnt], fall: true }
```

For a floor of only TNT layers, use `{ delay-ticks: 10, blocks: [tnt], lit: true, respawn-grace-ticks: 20 }`: the
TNT drops away flashing and never explodes, and a player who respawns gets a second to move.

## anti-camping

Breaks the listed blocks under a player who stays within a block of the same spot for the given time. Jumping on
the spot still counts as camping, and a player in the air keeps the timer running, so the blocks go as soon as they
land. The arena's saved map puts the blocks back after the match.

| Option | Type | Default | Does |
|---|---|---|---|
| `seconds` | whole number 1-3600 | required | Seconds on one spot before the blocks under it go |
| `blocks` | list of block names | required | The blocks that go when camped on |

The load reports names that are not blocks.

```yaml
features:
  playing:
    # Standing on one block too long breaks it.
    anti-camping: { seconds: 3, blocks: [snow_block] }
```

A variant that replaces the floor with one which crumbles anyway can turn it off with `anti-camping: false`.

## void-kills

Kills a player who falls below a Y level. It counts as any other death, so the game's `lives` decide whether the
player is out.

| Option | Type | Default | Does |
|---|---|---|---|
| `y` | decimal | none | The level below which players die. Left out, it is 2 blocks below the lowest player when the phase starts, which is the lowest spawn on a single floor |

The load reports a value that is not a number. Set `y` yourself for a floor of several layers, where the lowest
spawn is not the bottom layer, and for poles:

```yaml
features:
  playing:
    # Set y to just above the ground (the poles region's bottom layer): { y: 64.5 }. The default is below the lowest player,
    # which on a pole is not the ground.
    void-kills: { y: 64.5 }
```

On a floor that is all one layer, `void-kills: {}` is enough.

## no-damage

Cancels the listed damage causes, so players take no damage from them.

| Option | Type | Default | Does |
|---|---|---|---|
| `causes` | list of damage causes | required | The causes that do nothing. `all` means every cause except the void and `/kill` |

A cause is written in lower case, with dashes where Minecraft uses underscores, such as `fall`, `entity-attack`,
`entity-sweep-attack`, `fire`, `fire-tick` or `drowning`. The void and `/kill` always kill, also with
`causes: [all]`, and listing them is a load problem. An unknown cause is reported too.

```yaml
features:
  voting:
    # Builders are still in the air when building ends and flying stops, so nobody takes damage afterwards.
    no-damage: { causes: [all] }
```

```yaml
features:
  playing:
    no-damage: { causes: [fall, entity-attack, entity-sweep-attack] }
```

`causes` has no default: write `causes: [all]` rather than `no-damage: {}`.

## no-hunger

Players start the phase with a full food bar and saturation, and their hunger never goes down. It has no options.

```yaml
features:
  playing:
    no-hunger: {}
```

## no-drop-items

Players can't throw items out of their inventory. It has no options.

```yaml
features:
  playing:
    # Players can't throw their items away.
    no-drop-items: {}
```

## no-mobs

Players can't make mobs appear: no spawn eggs, from the hand or a dispenser, no mob buckets, no thrown eggs, no
breeding, and no iron golems, snowmen or withers. Natural spawns and the rest of the world are left alone, and so
are armor stands, which builders use. It has no options.

```yaml
features:
  building:
    no-mobs: {}
```

## plot-mobs

Lets mobs be part of a build. Each may only appear inside a team's region (a plot), at most `max` per plot, and
stays there: a mob that is pushed, knocked back or teleports out is put back at the plot's edge within a tenth of a
second. A spawn outside every plot or over the limit is cancelled and the nearest player is told. Minecarts and
boats are kept in their plot and counted the same way. The feature needs a game that gives every team its own
region, such as a build battle's plots.

| Option | Type | Default | Does |
|---|---|---|---|
| `max` | whole number 1-1000 | `10` | Most mobs a team region may hold |
| `break-blocks` | `true` or `false` | `true` | Whether mobs may break blocks inside their own plot; `false` keeps a finished build whole, explosions included |

Mobs are found again by a tag they carry, so add the feature to every phase in which they should stay in their
plot. They are removed when the phase that ends the match ends. What a mob does inside its plot, such as an arrow or
an enderman taking a block, is not covered.

```yaml
features:
  building:
    plot-mobs: { max: 10 }
  voting:
    plot-mobs: { max: 10, break-blocks: false }
```

## one-hit

One hit by another player, a shot included, puts a player out on the spot without dying. The game's own out rules
apply: a hider whom a seeker tags joins the role their `on-out` sends them to where they stand, or watches. It has
no options.

```yaml
roles:
  hider:
    # Caught survivors join the infected instead of going out.
    on-out: seeker
    features:
      seeking:
        # One hit from the infected infects.
        one-hit: {}
```

## death-items

Says what a death does to a player's items and experience instead of dropping them as in vanilla.

| Option | Type | Default | Does |
|---|---|---|---|
| `items` | `drop`, `keep` or `vanish` | `drop` | `drop`: on the ground where they died, as in vanilla; `keep`: still theirs when they respawn; `vanish`: gone, and nothing on the ground |
| `xp` | `drop`, `keep` or `vanish` | `drop` | The same three outcomes for experience |

A value outside the three words is reported as a load problem.

```yaml
features:
  fighting:
    # Nothing drops on death; without this items and XP drop as in vanilla.
    death-items: { items: vanish, xp: vanish }
```

## countdown

Counts down the last seconds of a timed phase above everyone's hotbar. It does nothing in an untimed phase, and
when the phase is shorter than `seconds` only the seconds that fit are shown.

| Option | Type | Default | Does |
|---|---|---|---|
| `seconds` | whole number 1-60 | `10` | Seconds counted down before the phase ends |

```yaml
features:
  fighting:
    # The last 10 seconds of the fight count down above the hotbar.
    countdown: { seconds: 10 }
```

## freeze

Players still in stay where they are but can look around, such as seekers while the hiders hide. They can still
fall, so one frozen in the air lands instead of being kicked for floating. It has no options.

```yaml
roles:
  seeker:
    features:
      hiding:
        freeze: {}
```

## play-area

Keeps players inside a region of the arena. Players still in can't place or break a block past its edge, can't walk
out, and can't use an item aimed past it; what they set going, such as flowing water, spreading fire, a growing
tree, a piston or an explosion, stays in the region it started in. Inside the region there are no limits, and a
player who ends up outside their team's region, such as at a spawn, is put back in it.

| Option | Type | Default | Does |
|---|---|---|---|
| `region` | text | required | `team` for the region of each team (the `plot-N` of a build battle, the `quarter-N` of a wall base), `map` for the box of the arena's saved map, or the name of one arena region everybody shares |

`team` cannot be an arena region name, so it always means the region of each team. `map` uses the arena region named
`map` if the arena has one, and otherwise the box of the saved map, which the arena then needs. `team` needs a game
that gives every team a region. `region` is required: `play-area: {}` is a load problem.

```yaml
features:
  building:
    play-area: { region: team }
```

```yaml
features:
  fighting:
    play-area: { region: fighting }
```

Every phase that has no `play-area` of its own keeps players inside the arena's saved map, and does nothing in an
arena without one. Write one only to choose a different region.

## team-region

The old name for `play-area: { region: team }`. It has no options and behaves the same; new files can use
`play-area` instead.

```yaml
features:
  building:
    team-region: {}
```

## effects

Gives players potion effects for the whole phase, without particles. They are given again after a respawn or a
rejoin, and taken away when the phase ends.

| Option | Type | Default | Does |
|---|---|---|---|
| `<effect>` | whole number 1-255 | none | One such entry per effect: the effect's name, then its level |

An effect name is the effect's Minecraft key, in lower case with underscores, such as `speed`, `blindness`,
`glowing`, `jump_boost` or `night_vision`. The load reports an unknown effect and a level outside 1-255. An empty
`effects: {}` is allowed and gives no effects.

```yaml
features:
  fighting:
    effects: { glowing: 1 }
```

```yaml
features:
  hiding:
    effects: { blindness: 1 }
```

## loot

Fills the arena's loot containers when the phase starts. Each container whose chance comes up is emptied and given
a table, and is filled from it the first time it is opened, broken or blown up. Items land in random free slots, and
a double chest is filled once. The rest keep what the map has in them, or nothing.

| Option | Type | Default | Does |
|---|---|---|---|
| `style` | text | none | A folder in `loot/` that is used first for every table name; a table it does not have comes from the plain tables. Left out, only the plain tables are used |

`loot: {}` uses the plain tables. A style that does not exist is a load problem. The arena needs loot points, set
with `/mga arena <arena> loot add <tables>`; see [the arena page](arenas.md) for the arena's loot points and the
table files.

```yaml
features:
  playing:
    # Fills the arena's loot containers when first opened: the starter chests.
    loot: {}
```

```yaml
features:
  fighting:
    # Fills the arena's loot containers, which open up as the walls break: /mga arena example loot add op 100
    # Use style: christmas (a folder in loot/) to swap in a themed set of tables.
    loot: {}
```

To use a style, write the same line as `loot: { style: christmas }`.

## terrain

Makes land in every region of a region group when the phase starts: one fresh area per region, all meeting the same
quota, worked out away from the server thread and placed before the match goes on. The arena's saved map puts the
old content back after the match.

| Option | Type | Default | Does |
|---|---|---|---|
| `style` | text | required | The terrain style, a file in `terrain/` such as `plains` or `desert` |
| `regions` | text | required | The region group to make land in, such as `quarter` for a wall's base |
| `max-attempts` | whole number 1-100 | `8` | Times land is made again when it misses its quota |
| `quota` | one entry per id | none | What each region must hold, per ore, placer, group or block id |

A quota is written `id: number`, `id: 5-7` or `id: 6-`, which means at least 6. Ranges start at 0. The ids are
what the style can count: an ore name (`diamond`, `iron`, `coal`), a placer name (`trees`, `water-pools`,
`flowers`), a group the style defines (`ores`) or a block id (`water`, `minecraft:lava`). The amount is drawn once
per match and shared by every region, so no team starts richer. A quota id the style cannot produce blocks the arena
at `/mga doctor <arena>`, and an invalid number or range is a load problem. Left out, no amount is required and the
style alone decides what the land holds. `style` and `regions` are required, so `terrain: {}` is a load problem. The
style file format is on [the arena page](arenas.md).

```yaml
features:
  building:
    # style: a file in terrain/. Every quarter gets the same quota, so no team starts richer. Ranges are drawn once per match;
    # 60- means at least 60. Other keys that work: iron, coal, gold, redstone, lapis, copper, ores (all of them), trees, water, a block id.
    terrain: { style: plains, regions: quarter, max-attempts: 8, quota: { diamond: 4-6, iron: 30-50, coal: 40-60, gold: 6-10 } }
```

A variant only writes what differs; the rest of the terrain section is inherited:

```yaml
variants:
  desert:
    name: "<dark_red>The Wall <gold>(Desert)"
    # The land is made in a different style, with the same quota.
    features:
      building:
        terrain: { style: desert }
```

## Things to know

- **Features that change blocks need the arena's saved map.** `decay-floor`, `anti-camping`, `projectile-breaks`,
  `loot`, `terrain` and a `break-blocks` that lets players break or place only play in an arena with a saved map,
  which is the only thing that puts the blocks back; WorldEdit must be installed for it. `/mga doctor <arena>` says
  when the map is missing or does not cover a region.
- **A feature is turned on again in every phase.** Anything that should last, such as a kit, effects or mobs kept in
  their plot, has to be in each of those phases.
- **Variants lay settings over the game.** A variant only writes what differs, so `terrain: { style: desert }` keeps
  the game's `regions` and `quota`, and `false` cancels a feature the game sets for that phase.
- **A typo costs the whole file.** An unknown phase, feature or option, and a missing required option, are reported
  by `/mga reload`, and the game file is not loaded until it is fixed.
