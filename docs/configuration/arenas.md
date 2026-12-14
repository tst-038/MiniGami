# Arenas, loot and terrain

Three kinds of file describe what a match is played on:

- an **arena** says where in a world players start, what named boxes the game uses, and which containers hold loot;
- **loot tables** say what those containers and kits can give;
- **terrain styles** say what land a game can generate inside an arena.

They live in `plugins/MiniGami/`:

```
plugins/MiniGami/
├── arenas/<id>/arena.yml            world, spawns, spots, regions, map box, loot points
├── arenas/<id>/map.schem            the saved map, pasted back after a match
├── arenas/<id>/regions/<name>.schem what a region turns into during a match
├── loot/<table>.yml                 loot tables, in style folders too
├── terrain/<style>.yml              terrain styles
├── terrain/ores/<set>.yml           ore sets that styles include
└── items/<name>.yml                 items saved with /mga loot save
```

Everything on this page is staff work: the arena, loot and terrain commands all need the staff rank **admin**
(`minigami.admin`). The bundled examples are written on the first start only, when their folder does not exist yet;
after that they are yours to change. Every file is checked when it loads: an arena with any problem is left out of the
game, a loot table or terrain style with any problem is left out of the lists, and the problem names the file and key.
An unknown key is a problem too, so a typo is not ignored. Commands check a change before saving it and refuse one
that would break the file. After hand edits, run `/mga reload`; running matches keep the arena, tables and styles they
started with.

## The arena file

An arena is a folder in `arenas/`. The folder name is its id, in lower case letters, digits and dashes. Its file is
`arena.yml`; the arena's id is what commands use, and its `name` is what players see. `/mga arena create <id>` creates a
new folder in the world you stand in, already holding `world` and an empty `spawns` list. An arena needs a spawn for a
game that starts players at one; a game that places players itself, such as inside a team's plot, can use an arena with
none. The rest of the file can be added in any order. Players with `minigami.join.arena` (everyone by default) can
pick an arena with `/mg join <game> <variant|default> <arena>`.

The bundled `arenas/example/arena.yml` is the shortest an arena gets:

```yaml
# An arena: a place in an existing world where matches of a game are played.
# It can only host matches once it has at least one spawn.
world: world
# Where players start, handed out at random. yaw and pitch are optional.
spawns: []
#  - { x: 0.5, y: 100, z: 0.5, yaw: 0, pitch: 0 }
# Where players wait before the start in games with "waiting: arena"; the first spawn if left out.
# waiting-spot: { x: 0.5, y: 100, z: 0.5 }
```

### Arena keys

| Key | Type | Default | Does |
|---|---|---|---|
| `world` | text | required | Name of a loaded world. Every point and box in the file is in this world; a world that is not loaded is a problem. |
| `name` | MiniMessage text | the arena id | What players see instead of the id. Legacy colour codes such as `&6` are read too. |
| `spawns` | list of spawns | `[]` | Where players start. Games that need a spawn cannot use the arena without one. A spawn is a point plus the fields below. |
| `waiting-spot` | point | first spawn | Where players wait before the start in games with `waiting: arena`. |
| `spectator-spot` | point | not set: where they fell | Where players who are out watch from; out players who drop below the arena are brought back to the spectator spot, or to a spawn when none is set. Players waiting to respawn are brought back to the respawning spot. Only arenas with a saved map or a region have a floor. |
| `respawning-spot` | point | not set: the spawn they will get | Where players wait for a delayed respawn. |
| `regions` | section of name → box | none | Named boxes games use, in the order of the file; see [Regions, region groups and team regions](#regions-region-groups-and-team-regions). |
| `map` | box | none; `map save` sets it | The box the saved map is pasted back into. |
| `loot` | list of loot points | `[]` | Containers a game's loot feature fills; see [Loot containers](#loot-containers). |

A **spawn** has the fields of a point, plus:

| Field | Type | Default | Does |
|---|---|---|---|
| `team` | team or role id | not set: any player | Tags the spawn for one team (an id of `team-palette` in `config.yml`) or one role (such as `seeker`). Lower case letters, digits, dashes and underscores. |

A team starts at its own tagged spawns; without its own it uses the untagged spawns, and if there are none it uses any
spawn. A player without a team, and a role-tagged spawn, work the same way. A spawn tagged for a team that is no longer
in the palette still loads; the game playing there reports it rather than the arena being left out. How a game hands
the spawns out (its `mode`, `teams` and `order`) is set in the game file; see [Spawns](files-and-hud.md#spawns).

A **point** is a section of five values:

| Field | Type | Default | Does |
|---|---|---|---|
| `x`, `y`, `z` | number | required | Position. `y` is the height; decimals are allowed, so `64.5` puts a player between blocks. |
| `yaw` | number | `0` | Facing around the vertical axis, where a facing matters. |
| `pitch` | number | `0` | Facing up or down, where a facing matters. |

A **box** is a section with two opposite corners:

| Field | Type | Default | Does |
|---|---|---|---|
| `from`, `to` | section with whole-number `x`, `y`, `z` | required | The two corners, in either order. Both corners are inside the box. `x` and `z` are from -30000000 to 30000000; `y` is from -2048 to 2047. |

A filled-in file shows every key together:

```yaml
world: world
name: "<gold>Sky Castle"
spawns:
  - { x: 0.5, y: 64, z: 0.5, yaw: 90, pitch: 0 }
  - { x: 9.5, y: 64, z: 0.5, team: red }
waiting-spot: { x: 0.5, y: 70, z: 0.5 }
spectator-spot: { x: 0.5, y: 90, z: 0.5 }
respawning-spot: { x: 0.5, y: 90, z: 0.5 }
regions:
  hill: { from: { x: -3, y: 64, z: -3 }, to: { x: 3, y: 67, z: 3 } }
map: { from: { x: -20, y: 60, z: -20 }, to: { x: 20, y: 80, z: 20 } }
loot:
  - { x: 12, y: 61, z: 11, table: rare }
  - { x: 3, y: 64, z: 9, table: { rare: 70, op: 30 }, chance: 50 }
```

The values above are examples, not defaults. A map box is normally written by `/mga arena <arena> map save`, not by
hand, because the box has to match the file that was saved.

Problems that keep an arena out of the game include a world that is not loaded, a missing `x`, `y` or `z`, a region
name that is not a valid id, a spawn `team` that is not a team or role id, a loot `chance` outside 0 to 100, and a loot
`table` that is not a table id. The message names the path, for example
`arenas/hills/arena.yml: regions.base.to.y: must be between -2048 and 2047`.

## Regions, region groups and team regions

A region is a named box saved from a WorldEdit selection with `/mga arena <arena> region <name> set`. Region names are
lower case letters, digits and dashes, and the name `team` is reserved. Corners may be selected in either order and are
both included. A game asks for regions in three ways:

- **A single region** by name, such as `hill` or `finish`.
- **A region group**: every region whose name is the group or starts with the group and a dash. The group `wall`
  contains `wall`, `wall-north`, `wall-2` and so on; the arena decides how many there are, as long as there is at least
  one. A game type that needs a group declares it, and every arena of that game must have at least one matching region.
- **A region per team**: the game hands out `<prefix>-1`, `<prefix>-2` and so on to the teams in their order. A player
  without a team counts as a team of one and gets their own. The arena must have one for every team a match of that
  game can form: a game that builds in `plot-1`, `plot-2` needs those regions, and a game that walls teams in needs
  `quarter-1` and so on.

A region group is how one arena can serve several games with different numbers of teams or walls. The feature
`play-area` accepts `region: team` to mean each team's own region (`plot-1`, `quarter-1`); any other name is one region
everyone shares. See [Features per phase](features.md) for that feature.

Saving a region replaces one of the same name. `/mga arena <arena> region list` shows them with their corners, and
`/mga arena <arena> region <name> select` puts a region's box back into your WorldEdit selection. `/mga arena <arena>
region <name> remove` removes it from the file; its schematic file, if any, stays on disk.

## Saved maps and schematics

An arena's **map** is a WorldEdit schematic in `arenas/<id>/map.schem`, pasted back into the arena's `map` box to undo
what a match changed. This is what lets one arena host match after match. Saving and pasting need WorldEdit or
FastAsyncWorldEdit; without either, nothing is pasted and the commands say so.

- `/mga arena <arena> map save` copies your WorldEdit selection, entities included, to `map.schem`, and writes the
  selection's box to the arena's `map` key. You must be in the arena's world and have a complete selection.
- `/mga arena <arena> map select` loads the `map` box into your WorldEdit selection, to see or change it.
- `/mga arena <arena> map reset` pastes the saved map into the box now. It removes the entities inside the box, players
  aside, and is refused while a match runs in the arena or while another reset is under way.

The map is also pasted after every match, and every saved map is reset once at startup, which undoes a match the server
stopped in the middle of. An arena does not start a new match while its map is being pasted.

A **region schematic** is what one region becomes during a match, such as a wall that crumbles or a floor a game
replaces. Each lives in `arenas/<id>/regions/<name>.schem`. Saving one stores the selection as the region's
replacement; it should be the region's size, because it is pasted with its lowest corner on the region's lowest corner.
A game that replaces a region during a match pastes it, and the map reset afterwards puts the arena back; a region
without a schematic is filled with air when a game replaces it. When a game plays in some of the arena's regions, their
schematics are pasted at the start of the match, so one arena can show different land for different games.

- `/mga arena <arena> region <name> schematic` saves your selection as that region's schematic.
- `/mga arena <arena> region <name> schematic load` puts it on your WorldEdit clipboard, ready for `//paste`.
- `/mga arena <arena> region <name> schematic paste` pastes it into the world so you can look at it. The arena's map
  reset puts the old blocks back.

Renaming an arena moves its folder, `map.schem` and region schematics included. Deleting an arena removes only
`arena.yml`, kept as `arena.yml.deleted` until the next delete of the same arena; the folder and its schematics stay, so
creating an arena with that id again reuses them.

## Arena commands

All of these need the admin rank. "Needs a player" means the command uses where you stand, what you look at, or your
WorldEdit selection, so it cannot be run from the console. Changes to an arena's file are refused while a match runs in
it; looking at an arena is always allowed.

| Command | Needs a player | Does |
|---|---|---|
| `/mga arena list` | no | Lists the arenas and whether they are ready, have problems, have no spawns, or are in use. |
| `/mga arena create <id>` | yes | Creates `arenas/<id>/arena.yml` in your world, with an empty `spawns` list. The id may not be `create` or `list`. |
| `/mga arena <arena> info` | no | Shows the world, the numbered spawns, the three spots, the saved map if there is one, and the regions; click a point to go there. |
| `/mga arena <arena> tp` | yes | Teleports to the waiting spot, else spawn 1, else the world's spawn. |
| `/mga arena <arena> set <key> <value>` | no | Sets any key in the file to a YAML value, such as `name "<gold>Sky"` or `world world`. For a point, `here` means where you stand (a player only). The result is checked like a hand edit. |
| `/mga arena <arena> unset <key>` | no | Removes a key. |
| `/mga arena <arena> add <key> <value>` | no | Adds one entry to a list-valued key. |
| `/mga arena <arena> remove <key> <value>` | no | Removes one entry from a list-valued key. |
| `/mga arena <arena> delete` | no | Deletes `arena.yml`, keeping a `.deleted` copy; the folder and schematics stay. |
| `/mga arena <arena> rename <new>` | no | Moves the arena's folder and changes the arena's id in the games that list it. Refused while a match runs there, or if the new id is taken. |
| `/mga arena <arena> spawn list` | no | Lists the spawns by number, with a team tag where one is set. |
| `/mga arena <arena> spawn add [team]` | yes | Adds a spawn where you stand, optionally tagged for a team or role. You must be in the arena's world. |
| `/mga arena <arena> spawn remove <number>` | no | Removes a spawn by its number, starting at 1; later spawns move up a number. |
| `/mga arena <arena> spawn waiting set` / `remove` | set: yes | Sets the waiting spot to where you stand, or removes it. |
| `/mga arena <arena> spawn spectator set` / `remove` | set: yes | Sets or removes the spectator spot. |
| `/mga arena <arena> spawn respawning set` / `remove` | set: yes | Sets or removes the respawning spot. |
| `/mga arena <arena> waiting set` / `remove` | set: yes | Short form of `spawn waiting`. |
| `/mga arena <arena> spectate set` / `remove` | set: yes | Short form of `spawn spectator`. |
| `/mga arena <arena> region list` | no | Lists the regions with their corners, and how many loot containers the arena has. |
| `/mga arena <arena> region <name> set` | yes | Saves your WorldEdit selection as the region, replacing one of that name. |
| `/mga arena <arena> region <name> remove` | no | Removes the region from the file. |
| `/mga arena <arena> region <name> select` | yes | Loads the region's box into your WorldEdit selection. |
| `/mga arena <arena> region <name> show` | yes | Outlines the region for you with particles for 10 seconds. |
| `/mga arena <arena> region <name> schematic` | yes | Saves your selection as what the region turns into. |
| `/mga arena <arena> region <name> schematic load` | yes | Puts the region's schematic on your WorldEdit clipboard. |
| `/mga arena <arena> region <name> schematic paste` | no | Pastes the region's schematic into the world; `map reset` undoes it. |
| `/mga arena <arena> loot list` | no | Lists the containers, their tables and chance, and flags a table that is missing. Click one to go there. |
| `/mga arena <arena> loot show` | yes | Marks the containers with particles for you for 10 seconds. |
| `/mga arena <arena> loot add <tables>` | yes | Fills the container you look at (within 6 blocks) from the tables, replacing what it had. See [Loot containers](#loot-containers) for the text. |
| `/mga arena <arena> loot remove` | yes | Stops the container you look at from filling. |
| `/mga arena <arena> loot mark <tables>` | yes | Right-click containers to fill them from the tables; sneak and right-click removes one; `mark off` ends marking. |
| `/mga arena <arena> loot mark off` | yes | Stops marking containers. |
| `/mga arena <arena> loot selection add <tables>` | yes | Fills every container in your WorldEdit selection; a selection over 250000 blocks is refused. |
| `/mga arena <arena> loot selection remove` | yes | Stops every container in your WorldEdit selection that fills. |
| `/mga arena <arena> terrain preview <group> <style> [seed]` | no | Makes land of the terrain style in every region of the group, to look at the style without playing. Needs WorldEdit, and is refused while a match runs in the arena; `map reset` puts the old blocks back. |
| `/mga arena <arena> map save` | yes | Saves your WorldEdit selection as the arena's map and writes the `map` box. |
| `/mga arena <arena> map select` | yes | Loads the saved map box into your WorldEdit selection. |
| `/mga arena <arena> map reset` | no | Pastes the saved map now; refused while a match runs in the arena. |

A typical set-up, once the world exists:

```text
/mga arena create sky-castle
/mga arena sky-castle spawn add
/mga arena sky-castle spawn add red
/mga arena sky-castle waiting set
/mga arena sky-castle spawn spectator set
/mga arena sky-castle map save
/mga arena sky-castle region hill set
/mga arena sky-castle loot mark rare
/mga arena sky-castle tp
```

`spawn add` uses where you stand, so stand on each starting point before adding it. Region and map commands use your
WorldEdit selection, so select the box first. `terrain preview` needs the group to have at least one region, and the
style to be a file in `terrain/`; its optional `seed` makes the same land again, which is useful when comparing two
styles. Only `terrain preview` exists under `terrain`: there is no command that stores a terrain style in an arena,
because a game's `terrain` feature chooses the style, the region group and the quota. The preview's `<style>` is one
word, so a style in a subfolder (an id with `/`) is for game files rather than the preview command.

## Loot containers

`loot` is a list of containers in an arena. A game fills them when the phase with its `loot` feature starts: each
container whose `chance` comes up is emptied, given one of its tables, and filled from that table the first time a
player opens it, breaks it or blows it up. Items land in random free slots, and the two halves of a double chest count
as one container. A container whose chance does not come up keeps whatever the map has in it. A game's loot feature can
also use a style folder, which changes the tables it rolls; see [Loot tables](#loot-tables).

| Field | Type | Default | Does |
|---|---|---|---|
| `x`, `y`, `z` | whole number | required | The container's block. `x` and `z` are from -30000000 to 30000000; `y` is from -2048 to 2047. |
| `table` | table id, or a section of table id → weight | required | One table, or a weighted mix. A weight is a whole number from 1 to 1000000; a plain table id counts as weight 1. One table is picked when the container is set up for a match, then rolled when it is opened. |
| `chance` | number | `100` | Percentage of matches in which the container holds loot at all; above 0 and at most 100. |

A table id is a path in `loot/` without `.yml`, such as `rare` or `christmas/rare`, in lower case letters, digits, `_`
and `-`, with `/` between folders. The container's block must be a chest, trapped chest, barrel or shulker box; the
loot commands only accept those. A table that does not exist does not stop the arena loading: the container stays
empty, `/mga arena <arena> loot list` marks an id it cannot find, and `/mga doctor <game>` treats an id that exists
neither plainly nor in a style as a blocking problem.

The text after `loot add`, `loot mark` and `loot selection add` is the same choice in one line:

- `rare` — one table;
- `rare:70 op:30` — a weighted mix; every weight at least 1;
- `rare:70 op:30 50%` — the same, and a chance (always last, above 0 and at most 100).

```text
/mga arena sky-castle loot add rare
/mga arena sky-castle loot add rare:70 op:30 50%
/mga arena sky-castle loot selection add christmas/rare
```

## Loot tables

Every `.yml` file in `loot/`, at any depth, is a table. Its id is the path without `.yml`: `loot/chest.yml` is `chest`
and `loot/christmas/rare.yml` is `christmas/rare`. A table is a list of **pools**; each time the table is rolled, every
pool runs in order. A table with a single pool may write that pool's keys at the top of the file instead, which is what
most bundled tables do.

| Key | Type | Default | Does |
|---|---|---|---|
| `pools` | list of pools | none: the file itself is one pool | The pools of the table. If it is present, `rolls`, `chance` and `entries` belong inside each pool. |
| `rolls` | whole number or range, 0 to 100 | `1` | How many times the pool draws an entry. `0` draws nothing. |
| `chance` | number | `100` | Percentage of the time the pool runs at all; above 0 and at most 100. |
| `entries` | list | required, at least one | What a draw can give. A plain text entry is shorthand for `{ item: <text> }`. |

| Entry key | Type | Default | Does |
|---|---|---|---|
| `weight` | whole number, 1 to 1000000 | `1` | The entry's share of each draw; weight 2 is drawn twice as often as weight 1. |
| `item` | item name | one of `item`, `saved`, `table`, `empty` is required | A vanilla item, such as `bread`. A block that cannot be held is refused. |
| `saved` | saved item name | | An item stored with `/mga loot save`, written into `items/<name>.yml`; `amount` and the three look keys apply. |
| `table` | table id | | Another table; a draw gives everything all of that table's pools give. |
| `empty` | `true` | | Gives nothing, so a container can be sparse. Any other value is a problem. |
| `amount` | whole number or range | `1` | How many: up to the item's stack size for `item`, up to 99 for `saved`. |
| `name` | MiniMessage text | the item's own name | The item's display name; items only. |
| `enchants` | section of enchantment → level or level range, 1 to 255 | none | Enchantments, such as `{ sharpness: 2-4 }`; items only. |
| `potion` | potion type | none | A potion type, such as `strong_healing`; items only. |
| `glow` | `true` / `false` | the item's own | Adds the enchantment glint without an enchantment, or hides it. |
| `item-model` | a model key, such as `minecraft:diamond` | none | Shows another item model. |
| `custom-model-data` | number | none | A number a resource pack picks a model by. |

An entry has exactly one of `item`, `saved`, `table` or `empty`, and `weight` applies to all four. `amount` applies to
`item` and `saved`; `name`, `enchants` and `potion` only to `item`; `glow`, `item-model` and `custom-model-data` to both.
A table id that does not exist, a saved item that does not exist, an unknown item, enchantment or potion, a block that
is not an item, and a table that names itself through other tables are all problems. A table with any problem is left
out; a table that names a table which is missing is left out too, and the log says which id was not found.

**Styles.** A folder of tables doubles as a style: `loot/christmas/` makes `christmas` a style. A game's `loot` feature
can set `style: christmas`, and then every table id resolves to the style's table first and the plain one second: with
the style, `rare` is `christmas/rare` if that exists and `rare` if not, and this applies to the ids nested tables name
as well. A table can also be rolled by its full id, `christmas/rare`; `/mga loot roll christmas/rare` uses the
`christmas` style for the tables it nests. The folder is the first part of the path only, so `a/b/c` is in style `a`.

The bundled tables, with their comments:

```yaml
# loot/chest.yml
# A general purpose container: mostly small finds, now and then something good.
pools:
  - rolls: 4-6
    entries:
      - { table: junk, weight: 50 }
      - { table: common, weight: 50 }
  - chance: 30
    entries:
      - { table: rare }
```

`chest` draws 4 to 6 times from `junk` and `common` at equal odds, and in 30% of rollings also nests `rare` once.

```yaml
# loot/junk.yml
# Worthless finds, so a container is rarely only good things.
entries:
  - { item: stick, amount: 1-4, weight: 4 }
  - { item: rotten_flesh, amount: 1-3, weight: 3 }
  - { item: bone, amount: 1-2, weight: 3 }
  - { item: cobblestone, amount: 4-12, weight: 4 }
  - { item: dirt, amount: 2-8, weight: 3 }
  - { item: wheat_seeds, amount: 1-5, weight: 2 }
  - { item: flint, weight: 2 }
  - { item: bowl, weight: 1 }
  - { empty: true, weight: 3 }
```

`junk` writes its single pool at the top. The `empty` entry is drawn like any other; its weight of 3 against 25 in total
means about one draw in eight gives nothing.

```yaml
# loot/rare.yml
# Gear worth fighting over.
entries:
  - { item: iron_sword, enchants: { sharpness: 1-2 }, weight: 3 }
  - { item: iron_chestplate, weight: 3 }
  - { item: iron_helmet, weight: 3 }
  - { item: bow, weight: 3 }
  - { item: golden_apple, amount: 1-2, weight: 3 }
  - { item: diamond, amount: 1-2, weight: 2 }
  - { item: tnt, amount: 2-4, weight: 1 }
```

`rare`, `common` and `op` are the plain gear tables; `amount` ranges and enchantment ranges keep every roll different.

```yaml
# loot/christmas/rare.yml
# Gifts. Names are MiniMessage text.
entries:
  - { item: iron_sword, name: "<red>Candy Cane Blade", enchants: { sharpness: 1-2 }, weight: 3 }
  - { item: golden_apple, name: "<gold>Gingerbread", amount: 1-2, weight: 3 }
  - { item: bow, name: "<green>Elf Bow", weight: 3 }
  - { item: iron_chestplate, name: "<red>Santa's Coat", weight: 2 }
  - { item: cake, weight: 1 }
```

This is the style `christmas`; `loot/old-rares/op.yml` shows the same idea as the style `old-rares`. With a game's
`loot: { style: christmas }`, its `rare` tables become these presents while the game still asks for `rare`.

## `/mga loot`

These commands look at and try the loaded tables. All need the admin rank.

| Command | Needs a player | Does |
|---|---|---|
| `/mga loot list` | no | Lists every table, the style folders and the saved items. |
| `/mga loot info <table>` | no | Shows the table's pools: how many draws each runs, how often it runs, and each entry's share of a draw. |
| `/mga loot roll <table>` | no | Rolls the table once and lists what came out. A table in a style uses that style for the tables it nests. |
| `/mga loot save <name>` | yes | Saves the item you hold, one of it, as `items/<name>.yml`. A saved item needs no other fields and is used as `{ saved: <name> }`. |
| `/mga loot delete <name>` | no | Deletes a saved item. A table that uses it keeps working until the next reload, which reports it. |

A saved item's name uses lower case letters, digits, dashes and underscores. Saving replaces an item of the same name.

## Terrain styles

A terrain style is a `.yml` file in `terrain/`, at any depth; its id is the path without `.yml`, such as `plains`, or
`my/style` for a file in a subfolder. Files in `terrain/ores/` are **ore sets**, not styles: they are lists of ores that
styles include. A style is data, so the same style and seed make the same land. Heights are blocks above the bottom of
the generated area, so a style does not depend on where the arena is. The game's `terrain` feature makes land in every
region of a region group (see [Features per phase](features.md)); the arena's spawns act as anchors, so the land meets
them and is flat around them.

### `shape`

| Key | Type | Default | Does |
|---|---|---|---|
| `base` | whole number, 1 to 4096 | required | The surface height above the bottom of the area. |
| `hills` | section | required | The broad rolling of the land; its keys are below. |
| `detail` | section | required | Finer bumps, with the same keys as `hills`. |
| `sea-level` | whole number, 0 to 4096 | required | Lakes fill every low spot up to this height. |
| `deep-below` | whole number, 0 to 4096 | required | Rock below this height becomes `deep-rock`, blending over four blocks. |
| `pad-radius` | whole number, 0 to 32 | required | Flat ground around each spawn, blending into the hills over as far again. |
| `rock` | block id | required | The main rock of the land. |
| `deep-rock` | block id | required | The rock below `deep-below`. |
| `floor` | block id | required | The bottom layer, usually bedrock. |

`hills` and `detail` each have the same three keys:

| Key | Type | Default | Does |
|---|---|---|---|
| `amplitude` | number, at least 0 | required | How many blocks up and down the layer rolls. |
| `scale` | number, above 0 | required | A feature every this many blocks; larger is wider. |
| `octaves` | whole number, 1 to 8 | required | Finer layers added on top for roughness. |

### `surface`

| Key | Type | Default | Does |
|---|---|---|---|
| `top` | block id | required | The block on the surface. |
| `under` | block id | required | The block under the top. |
| `depth` | whole number or range, 1 to 16 | required | How many layers the top and under cover, chosen per column. |
| `shore` | block id | required | The block on and near the waterline. |
| `shore-under` | block id | required | What holds the shore up, two layers deep. |
| `lakebed` | section of block id → weight, 1 to 1000000 | required | Blocks on the floor of deeper water, with their weights. |

### `caves`

Optional; left out, the land is solid. When present, all four keys are required.

| Key | Type | Default | Does |
|---|---|---|---|
| `width` | number, above 0 and below 0.5 | required | How thick the tunnels are; 0.05 is narrow, 0.12 roomy. |
| `scale` | number, above 0 | required | Blocks between bends; larger is straighter. |
| `min-depth` | whole number, 1 to 4096 | required | Tunnels stay this many blocks under the surface. |
| `lava-level` | whole number, 0 to 4096 | required | Carved space at or below this height fills with lava instead of air. |

### `ores`

Optional; left out, there is no ore. Each entry is either a plain text ore set (an include) or a section:

| Key | Type | Default | Does |
|---|---|---|---|
| `include` | ore set id | one of `include` or the keys below | Includes every ore of an ore set file, such as `ores/vanilla` for `terrain/ores/vanilla.yml`. A plain text entry means this. |
| `name` | text | required | What a quota calls this ore, such as `diamond`. |
| `ore` | block id | required | The block that replaces `rock`. |
| `deep-ore` | block id | required | The block that replaces `deep-rock`. |
| `size` | whole number, 1 to 64 | required | The most blocks in one vein. |
| `veins` | whole number, 0 to 10000 | required | Veins attempted per area; a quota on the ore scales it up or down. |
| `height` | section | required | Where veins are centred; its keys are below. |
| `air-discard` | number, 0 to 1 | required | Chance that an ore block touching air is skipped, so ore is rarely visible from a cave. |

`height` has:

| Key | Type | Default | Does |
|---|---|---|---|
| `shape` | `uniform`, `triangle` or `trapezoid` | required | How likely each height between `min` and `max` is. |
| `min`, `max` | whole number, 0 to 4096 | required | The ends of the height range, `min` not above `max`. Heights are blocks above the bottom of the area. |
| `plateau` | whole number, 0 to 4096 | required for `trapezoid` | The middle blocks that are equally likely; the ends thin out. |

`uniform` heights are equally likely, `triangle` most likely in the middle and thinning to the ends, and `trapezoid`
equally likely across the middle `plateau` blocks and thinning towards the ends. An ore set file has the same `ores` list
and no includes; its id is its path, such as `ores/vanilla`.

### `pools`, `trees` and `decor`

All three are optional lists; left out, there are none. Names are what a quota calls the placer, and must be unique
across a style's ores and placers.

| Key | Type | Default | Does |
|---|---|---|---|
| `name` | text | required | What a quota calls this placer, such as `water-pools` or `trees`. |
| `fluid` | block id | required for a pool | The block that fills a pool, such as `water`. |
| `count` | whole number or range, 0 to 1000 | required for a pool | Pools per area, unless a quota asks for a number. |
| `radius` | whole number or range, 1 to 64 | required for a pool | How wide each pool is, in blocks from the middle. |
| `depth` | whole number, 1 to 64 | required for a pool | How deep the middle of a pool goes. |
| `log` | block id | required for a tree | The trunk block. |
| `leaves` | block id | not set: a bare column | The crown block; leave it out for cacti and other columns. |
| `height` | whole number or range, 1 to 64 | required for a tree | Trunk height. |
| `count` | whole number or range, 0 to 10000 | required for a tree | Trees per area, unless a quota asks for a number. |
| `grows-on` | list of block ids | required for a tree | The surface blocks it may grow on; at least one. |
| `blocks` | section of block id → weight, 1 to 1000000 | required for decor | What may be placed, with weights. |
| `density` | number, 0 to 1 | required for decor | Share of eligible surface columns that get one. |
| `stands-on` | list of block ids | required for decor | The surface blocks they may stand on; at least one. |

### `groups`

Optional. A section of group name → list of block ids:

```yaml
groups:
  ores: [coal_ore, iron_ore, copper_ore, diamond_ore]
```

A quota may name a group to count all of its blocks together, as the bundled comment
`quota: {ores: 60-}` does; the quota itself is a game file option, described with the other feature options.

### Example style

`terrain/plains.yml` is the style to copy:

```yaml
# Rolling grassland with oak trees, flowers, ponds and caves. Copy it to make your own style.
shape:
  base: 40
  hills: {amplitude: 14, scale: 48, octaves: 4}
  detail: {amplitude: 2, scale: 12, octaves: 2}
  sea-level: 30
  deep-below: 12
  pad-radius: 5
  rock: stone
  deep-rock: deepslate
  floor: bedrock
surface:
  top: grass_block
  under: dirt
  depth: 3-5
  shore: sand
  shore-under: sandstone
  lakebed: {gravel: 3, sand: 2, clay: 1}
caves: {width: 0.08, scale: 24, min-depth: 5, lava-level: 8}
ores:
  - ores/vanilla
# Quotas can count these together: `quota: {ores: 60-}`.
groups:
  ores: [coal_ore, iron_ore, copper_ore, gold_ore, redstone_ore, lapis_ore, diamond_ore,
         deepslate_coal_ore, deepslate_iron_ore, deepslate_copper_ore, deepslate_gold_ore,
         deepslate_redstone_ore, deepslate_lapis_ore, deepslate_diamond_ore]
pools: [{name: water-pools, fluid: water, count: 1-3, radius: 3-5, depth: 3}]
trees: [{name: trees, log: oak_log, leaves: oak_leaves, height: 4-6, count: 15-30, grows-on: [grass_block]}]
decor: [{name: flowers, blocks: {short_grass: 8, dandelion: 1, poppy: 1}, density: 0.15, stands-on: [grass_block]}]
```

The bundled `desert`, `snowy`, `forest` and `badlands` styles change only these values: dunes with cacti and dead bushes,
snowfields with spruce and ponds, dense oak and birch woodland, and red sand and terracotta mesas. They all include the
same `ores/vanilla` set, so their land has the same ores.

An ore set from `terrain/ores/vanilla.yml`:

```yaml
# An ore set: styles include it with `ores: [ores/vanilla]`. Heights are blocks above the bottom of the area.
# `veins` is the starting amount per area; a quota on an ore scales it up or down per match.
ores:
  - {name: coal, ore: coal_ore, deep-ore: deepslate_coal_ore, size: 17, veins: 20, air-discard: 0.5,
     height: {shape: uniform, min: 20, max: 60}}
  - {name: iron, ore: iron_ore, deep-ore: deepslate_iron_ore, size: 9, veins: 20, air-discard: 0.5,
     height: {shape: trapezoid, min: 5, max: 55, plateau: 20}}
  - {name: diamond, ore: diamond_ore, deep-ore: deepslate_diamond_ore, size: 8, veins: 4, air-discard: 0.5,
     height: {shape: triangle, min: 4, max: 20}}
```

A style with any problem is left out, and a style that includes an ore set that does not exist is left out too. Block
ids may leave out `minecraft:`, and may name a block state such as `oak_log[axis=y]`; an unknown block is a problem.

## Checking the files

`/mga arena list` shows each arena with its world, spawn count and status, and `/mga doctor` names what keeps an arena
or game out of play; `/mga doctor <arena>` or `/mga doctor <game>` looks at one of them and, where it can, suggests the
command that fixes each problem. `/mga reload` reports every file that was left out, a loot table or terrain style with
its own problem included; a running match keeps the arena, loot tables and terrain styles it started with, so changing a
file never changes a match in progress. Arena edits through `/mga arena` already run the same checks, so a command
cannot save a file that would not load.
