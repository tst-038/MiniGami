# Pole Duel

Every player gets a pole of their own, set out at random in the arena. You are handed slabs to bridge across with, and whoever touches the ground is out; the last player, or the last team with someone still on a pole, wins. There is no time limit, so the match ends only when one side is left up. If everyone falls at once, the one who fell last wins.

## Arena

An arena for Pole Duel needs:

- A region called `poles`. Its bottom layer is the ground: a pole goes only on a column whose block there is solid. The region must be tall enough for a pole and a player above the ground, `pole-height + 3` blocks in all (the ground layer, `pole-height` blocks of pole and one block for the player standing on it).
- Room across the bottom layer for `max-players` poles, each at least `min-distance` blocks from every other pole. The check counts every column of the region as usable, whether or not the ground there is solid.
- A saved map covering the whole arena, so the ground is put back and the poles are cleared after every match. The poles are made new each time.
- No spawns. The game puts the players on their poles, so a Pole Duel arena needs no spawns.

Select each area with WorldEdit and run:

```
/mga arena example region poles set
/mga arena example map save
/mga doctor example
```

`/mga doctor example` reports the `poles` region when it is missing, and a blocking error when the region is too low for the poles or cannot fit `max-players` poles `min-distance` apart. The room check does not look at the ground blocks, so check that the region's floor is solid where you want poles.

## Phases

| Phase | Length | Game mode | What happens |
|---|---|---|---|
| `waiting` | no limit | the players' own | Players gather and wait for the start. |
| `building` | 60 s at most, during the start countdown | adventure | A pole for every player goes up a tick into the phase; everyone is put on top and frozen until the countdown ends. The phase ends as soon as the poles stand. |
| `playing` | no limit | survival | Slabs are handed out, players bridge and knock each other off; a fall to the ground puts a player out. |
| `ending` | 10 s, or `ending-seconds` | adventure | The winner is announced and fireworks go off. |

If the arena cannot fit all the poles, the match is called off at once: everyone is told and put out, and the match ends.

## Settings

| Setting | Default | Range / values | Does |
|---|---|---|---|
| `pole-height` | `6` | whole number 3–60 | Blocks of pole above the arena's floor. Also decides how tall the `poles` region must be (`pole-height + 3` blocks). |
| `min-distance` | `4` | whole number 2–30 | Least distance between two poles, in blocks. Poles are drawn at random and the far one of each draw wins; if that runs out of room, they are put on a grid with this as the step. |
| `pole-material` | `oak_log` | a material name | The block the poles are built of. Only the name is checked when the file loads; a material that is not a block fails when the poles are built. |
| `slab-material` | `oak_slab` | a material name | The item handed out for bridging. It is the item players stack and place. |
| `slabs` | `64` | whole number 1–64 | The most slabs a player holds; hand-outs stop when their inventory holds this many. |
| `resupply-seconds` | `5` | whole number 1–600 | Seconds between slab hand-outs during `playing`. The first hand-out tops each player up to `slabs`; each later one adds a single slab, until they are back at `slabs`. |

Every setting is optional. `/mga gametype pole-duel info` lists them in game, and `/mga game <game> set <key> <value>` changes one. The keys every game shares, such as `max-players`, are in [Game files](../configuration/game-files.md).

## Example

An abridged copy of the bundled `pole-duel.yml`, comments kept:

```yaml
# Pole Duel: every player gets a pole of their own, set out at random. Bridge across with slabs, knock the others off,
# and whoever touches the ground is out; the last one standing wins.
# The arena needs a saved map (/mga arena example map save), which puts the ground back after each match, and a region called
# poles (/mga arena example region poles set): its bottom layer is the ground (solid blocks), and it needs room above for the
# poles (pole-height + 3 blocks high) and room across for a pole each, min-distance blocks apart. No spawns are used.
gametype: pole-duel
name: "<aqua>Pole Duel"
min-players: 2
max-players: 12
waiting: arena
arenas: [example]
# Poles are pole-height blocks tall and at least min-distance blocks apart. Players hold at most slabs slabs, and get one more
# every resupply-seconds seconds.
pole-height: 6
min-distance: 4
pole-material: oak_log
slab-material: oak_slab
slabs: 64
resupply-seconds: 5
features:
  playing:
    # Set y to just above the ground (the poles region's bottom layer): { y: 64.5 }. The default is below the lowest player,
    # which on a pole is not the ground.
    void-kills: { y: 64.5 }
    break-blocks: { place: true }
    no-hunger: {}
    no-drop-items: {}
    # A knockback stick: make one with /mga kit save, then give it here. The kit file cannot enchant by itself.
    # kit: { saved: pole-stick }
stats: [combat]
quit: { then: die, rejoin-seconds: 60 }
hud:
  sidebar:
    playing: ["", "<gray>Time: <yellow>%time%", "<gray>Players left: <white>%alive%", "<gray>Next slab: <yellow>%next-slab%"]
  boss-bar:
    text:
      building: "<yellow>Setting up the poles..."
      playing: "<aqua>Pole Duel <gray>Knock the others off; stay up"
```

The bundled `pole-duel.yml` has no variants. Its `void-kills`, `break-blocks`, `no-hunger`, `no-drop-items` and `kit` entries are feature options (see [Features per phase](../configuration/features.md)); `quit`, `stats`, `hud` and `min-players` are shared keys (see [Game files](../configuration/game-files.md)). The values above are examples, not the defaults.

## Stats and HUD

| Stat | Means |
|---|---|
| none of its own | Pole Duel keeps no stat itself. The bundled file adds `stats: [combat]`, which counts kills and deaths; that group is described in [Game files](../configuration/game-files.md). |

| HUD value | Shows |
|---|---|
| `%next-slab%` | The time until the next slab hand-out, as `m:ss`, rounding up; empty while no timer runs (before `playing`). |

Shared values such as `%time%`, `%alive%` and `%players%` are documented in [Files and HUD](../configuration/files-and-hud.md).

## Messages

The messages are under `pole-duel.` in `messages/en.yml`:

- `pole-duel.built` — when every player stands on a pole.
- `pole-duel.no-room` — when the arena has no room for a pole each; the match is called off.

A game file can replace any of them under `messages:`, nested by message section:

```yaml
messages:
  pole-duel:
    no-room: "%prefix%<red>This arena is too small for Pole Duel."
```

The same text can be changed in game with `/mga messages set <key> <text>`; see [Files and HUD](../configuration/files-and-hud.md).

## Tips

- **Touching the ground is only "out" if you make it so.** Nothing in the game watches for the ground itself: the bundled file puts `void-kills: { y: ... }` in `features.playing`. Its default level is 2 blocks below the lowest player when the phase starts, and on a pole that is far above the ground, so a player who lands can walk around. Set `y` just above the `poles` region's bottom layer, as the bundled `64.5` does.
- **`max-players` does double duty.** It is the same game-level setting: it limits the match *and* decides how many poles the arena must fit. The built-in default of 16 for Pole Duel's check never applies, because every game file must set the game-level `max-players`.
- **No room calls the match off.** Too many poles for `min-distance`, or a region lower than `pole-height + 3` blocks, ends the match at once with `pole-duel.no-room`, and everyone is put out. `/mga doctor example` warns you before a match.
- **Give players a way to bridge and a reason not to die.** `break-blocks: { place: true }` lets them place the slabs. `no-hunger` and `no-drop-items` keep the match from turning into a survival scavenger hunt.
- **The knockback stick is a saved kit.** Make one with `/mga kit save` and give it with `kit: { saved: pole-stick }`; a kit file cannot enchant by itself, so enchant the stick in game first.
- **Solid ground only.** A pole is placed only on a column of the region whose block at the bottom layer is solid. Gravel, leaves or air there mean that column is skipped, so the arena may end up with less room than its size suggests.
- **The region is reset by the saved map.** Save the map with a WorldEdit selection around the arena, or the poles and placed slabs stay behind for the next match.
