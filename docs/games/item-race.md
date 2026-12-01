# Item Race

A long survival scramble in a very large arena. When play starts the match picks one to five different target items from the game's item lists and announces them; players loot the starter chests, race to find the targets and hand them in at a deposit, fight, mine and build freely, with deaths final. The first player or team to hand in what the goal asks for wins, and if time runs out before that, nobody wins. If only one team is left, it wins even without a hand-in; other teams still in share the next place and the teams that went out follow in reverse order of going out.

## Arena

- Spawns to start the players, spread around the arena.
- At least one region in the `deposit` group: `deposit`, or a name starting with `deposit-` such as `deposit-2`. An arena can have as many as it needs, and any block inside one is a deposit. Draw them as the bottom of a hole, a bin or whatever the map builds.
- A `border` region when the game file sets `border:`; the border closes in on that region's centre.
- A saved map, and WorldEdit: the example's `break-blocks` and `loot` change the arena, and only the saved map puts it back.
- Loot containers when the game file uses `loot`. Point at a chest, barrel or shulker box and run `/mga arena example loot add <table>` to make it a starter container. A `style` such as `loot: { style: christmas }` picks a folder in `loot/` for themed tables (see [Arenas, loot and terrain](../configuration/arenas.md)).
- A big arena: the map is saved and reset, so build it as large as you like.
- Teams are optional. Without a `teams:` section everyone races for themselves; with teams, the team shares its targets, its hand-in wait and its HUD.

Select each region with WorldEdit, then run, for example:

```
/mga arena example spawn add             # as many as the arena needs, spread around it
/mga arena example loot add chest        # a container the game fills
/mga arena example region deposit set    # at least one; deposit-2, deposit-north, ...
/mga arena example region deposit-2 set
/mga arena example region border set     # only when border: is set
/mga arena example map save
/mga doctor example
```

`/mga doctor example` also reports no spawns, no region in the `deposit` group, a missing `border` region while `border:` is set, no loot containers while `loot` is used or containers that are gone or name a table that does not exist, a region outside the saved map, and a missing map or WorldEdit.

## Phases

| Phase | Length | Game mode | What happens |
|---|---|---|---|
| `waiting` | until enough players have joined | adventure | Players wait in the arena or in the lobby, as `waiting:` says. |
| `playing` | `play-seconds` at most, 1 hour by default | survival | The targets are picked and announced, loot containers fill, and players race to find the targets and hand them in. The match ends at once when a team has handed in what the goal asks for, or when only one team is left; an optional border closes in. |
| `ending` | 10 s, or `ending-seconds` | adventure | The winner is announced. |

Deaths are final: the game gives every player one life, so a death puts that player out. `lives` is a key every game shares and can be changed in the game file; see [Game files](../configuration/game-files.md).

## Settings

These are the settings the game type adds. `/mga gametype item-race info` lists them in game, and `/mga game <game> set <key> <value>` changes one.

| Setting | Default | Range / values | Does |
|---|---|---|---|
| `items` | required | one list per dimension | The items a match may ask for, grouped by the dimension they come from. Each entry is an item name or `{ item: <name>, weight: <1–1000> }`. |
| `dimensions` | `[overworld, nether]` | any of `overworld`, `nether`, `end` | Which dimension lists are used. Lists under other dimensions are ignored. |
| `exclude` | none | item names | Items that are never picked, whatever the dimensions. |
| `targets` | `1` | 1–5, and at most the number of different items left | How many different items the match asks for. |
| `goal` | `all` | `all` or `any` | Hand in every target, or just any one of them, to win. |
| `hand-in` | `drop` | `drop` or `click` | How a target is handed in: dropped onto a deposit, or right-clicked onto one. |
| `hand-in-delay-seconds` | `0` | 0–3600 | How long a team must wait after a hand-in before its next one counts. |
| `play-seconds` | `3600` (1 hour) | 60–86400 | How long the race lasts at most. |
| `border.end-size` | `20` | 1–10000 | Blocks across the border's widest side once it has closed. |
| `border.shrink-seconds` | `300` (5 minutes) | 1–7200 | How long the border takes to close in. |
| `border.damage` | `1` (half a heart) | 0–40 | Damage each second outside the border, in half hearts; `0` hurts nobody. |

`items` is required and the game file does not load without at least one usable item. In each list, a plain name such as `- dirt` has weight 1; `- { item: diamond, weight: 3 }` is three times as likely as weight 1. An entry written as a section needs `item`; `weight` is optional. Targets are drawn at play start, without repeats, from the combined lists of the dimensions in `dimensions`, minus `exclude`. The loader reports these problems and refuses the file:

- an unknown dimension under `items` or in `dimensions` (`unknown dimension, must be one of: overworld, nether, end`, or with the name quoted for `dimensions`);
- an unknown item name (`unknown item '<name>'`), an item players cannot obtain (`'<name>' is not an item a player can obtain`), or an unknown name in `exclude` (`unknown item or block '<name>'`);
- no item left after `dimensions` and `exclude` have been applied (`no item is left to choose from after the dimensions and exclude are applied`);
- `targets` larger than the number of different items left (`more targets than there are different items to choose from (<n>)`);
- a `weight` outside 1–1000 (`must be between 1 and 1000`).

`border` is optional as a whole: leave it out and there is no border. When the section is there, its three keys take their defaults if left out, so `border: {}` is a border that closes to 20 blocks in 5 minutes and hurts for half a heart a second. A value outside its range is reported against the key as `must be between <min> and <max>`, and the file does not load until it is fixed. The border needs the arena's `border` region; without one, `/mga doctor` blocks the arena.

Handing in:

- With `hand-in: drop`, throw the target (Q) so that it ends up inside a deposit region. It counts for whoever threw it. A stack hands in one item at a time, and thrown target items never merge, so one team cannot be credited for another team's throw.
- With `hand-in: click`, right-click any block inside a deposit while holding the target in the main hand; one item is taken. A wrong item shows the team's remaining targets on the action bar.
- A team can hand in each target only once, and a handed-in target is ticked off for the whole team. Even with `goal: all`, a team that has found every target hands them in one by one.
- The wait is per team, and a solo player is their own team. A target dropped during the wait stays in the deposit and counts when the wait ends.

The settings every game shares are described in [Game files](../configuration/game-files.md).

## Example

The bundled `games/item-race.yml`, trimmed to the parts that set this game up:

```yaml
# A long scramble in a very large arena. Everyone starts spread around its middle and loots the starter chests; the match
# picks random items for the whole game, and the first player (or team) to hand them in at a deposit wins.
# If time runs out first, nobody wins. Deaths are final and players fight, mine and build freely.
# The arena needs: spawns spread around the middle (/mga arena example spawn add), loot containers for the starter chests
# (/mga arena example loot add chest), one or more regions called deposit or deposit-<anything> (any block inside one takes the
# item; /mga arena example region deposit set), a region called border if border: is used below, and a saved map so the
# arena is put back after each match (/mga arena example map save).
gametype: item-race
name: "<green>Item Race"
min-players: 2
max-players: 24
waiting: arena
arenas: [example]
# One hour. Time up without a deposit means no winner.
play-seconds: 3600
# Play in teams to race as teams; without this everyone races for themselves.
# teams: { count: 4 }
# The targets are picked at random from these, by weight (default 1), when play starts. Only the dimensions below are used.
# Portals don't work in matches, so keep this to the overworld unless the arena itself can reach the other dimensions.
# How many different items are asked for (1 to 5, default 1), and whether a player (or team) must hand in all of them
# (goal: all, default; the sidebar ticks them off) or whether any one of them is enough (goal: any).
# targets: 3
# goal: all
# How an item is handed in: drop it (Q) so that it ends up inside a deposit region, such as the bottom of a hole (hand-in: drop, default), or right click a deposit
# block with it (hand-in: click). A team must then wait this many seconds between hand-ins; dropped items just wait in the region. A team that
# found all its items still has to hand them in one by one (0 = no wait).
# hand-in: drop
# hand-in-delay-seconds: 30
items:
  overworld:
    - { item: diamond, weight: 3 }
    - { item: emerald, weight: 2 }
    - { item: gold_block, weight: 2 }
    - { item: cake, weight: 2 }
    - { item: golden_apple, weight: 2 }
    - { item: enchanting_table, weight: 1 }
    - { item: bookshelf, weight: 2 }
    - { item: bread, weight: 1 }
    - { item: bucket, weight: 1 }
    - { item: compass, weight: 1 }
  nether:
    - blaze_rod
    - quartz_block
  end:
    - ender_pearl
dimensions: [overworld]
# Items that may never be picked, whatever the dimensions.
exclude: []
# Closes the border region in from its widest side to 200 blocks over 55 minutes; half a heart a second outside it.
# Leave this out for no border (players are then free to wander the whole world).
border: { end-size: 200, shrink-seconds: 3300, damage: 1 }
features:
  playing:
    break-blocks: { blacklist: [bedrock, barrier], place: true }
    # Fills the arena's loot containers when first opened: the starter chests.
    loot: {}
stats: [combat]
quit: { then: die, rejoin-seconds: 120 }
hud:
  sidebar:
    # %item% is the one target; with several targets the lines %item1% to %item5% list them (lines of unused ones are left out).
    playing:
      - ""
      - "<gray>Time: <yellow>%time%"
      - "<gray>Find: <white>%item%"
      - "<gray>Find: %item1%"
      - "<gray>      %item2%"
      - "<gray>      %item3%"
      - "<gray>      %item4%"
      - "<gray>      %item5%"
      - "<gray>Players: <white>%alive%"
```

The bundled file has no variants. The commented lines above are the other ways to play it:

- `targets: 3` with `goal: all`: three different items, all three to hand in.
- `goal: any`: the first hand-in of any one target wins, even when several are asked for.
- `hand-in: click`: right-click a deposit block with the target instead of dropping it.
- `hand-in-delay-seconds: 30`: one hand-in per team every 30 seconds; further targets wait in the deposit.
- `teams: { count: 4 }`: race as four teams instead of individually.

## Stats and HUD

| Stat | Means |
|---|---|
| `items-handed-in` | Target items that player handed in; each hand-in counts one. |

The example's `stats: [combat]` adds the shared combat group.

| HUD value | Shows |
|---|---|
| `%item%` | The target, when the match asks for a single item. |
| `%item1%` to `%item5%` | Each target when there is more than one: `%item1%` is the first, `%item2%` the second, and so on. A handed-in target is ticked off and struck through; lines for targets the match does not use are left out. |

The target names are also announced in chat when play starts and repeated on the action bar every second. The bundled sidebar uses the `%item%` line and the `%item1%` to `%item5%` lines together, so the unused ones disappear by themselves.

## Messages

| Key | When | Placeholders |
|---|---|---|
| `item-race.target` | Play starts, to everyone. | `%item%`: the targets. |
| `item-race.target-bar` | Action bar every second. | `%item%`: the targets. |
| `item-race.wrong` | Action bar when a deposit is clicked with something that is not wanted. | `%item%`: the targets the team still wants. |
| `item-race.deposited` | To everyone on each hand-in. | `%player%`, `%item%`, `%done%` and `%total%`: the team's progress. |
| `item-race.cooldown` | Action bar to a player whose team handed in too recently. | `%seconds%`: until the next hand-in counts. |
| `item-race.entry-done` | HUD line of a target the team has handed in. | `%item%`: the target, struck through. |
| `item-race.entry-open` | HUD line of a target the team still wants. | `%item%`: the target. |

The keys are in `messages/en.yml`. A game file's `messages:` section replaces any message for that game only, for example `messages: { item-race.cooldown: "<red>Wait <white>%seconds%s</white>." }`; the section itself is described in [Game files](../configuration/game-files.md).

## Tips

- `items` is required and the file will not load with an empty result. Check that `dimensions` includes the lists you filled and that `exclude` does not remove everything.
- `targets` cannot exceed the number of different items left after `dimensions` and `exclude`. That number is not the number of list entries: the same item listed twice counts once.
- The default dimensions are `overworld` and `nether`; `end` is allowed too. Portals do not work in matches, so only pick dimensions the arena can actually reach. The bundled file lists nether and end items but uses `dimensions: [overworld]` for that reason.
- With `goal: any` the first hand-in wins, however many targets are displayed; use `goal: all` for a longer race.
- Deposits can be any number of regions and any shape. Put them where players must travel, and use `deposit-*` names to spread several around the arena.
- Dropped targets during a hand-in wait stay in the deposit and count later; the wait is per team, not per player, so teams should not send two players at once.
- A team never scores the same item twice, and each target counts once for the whole team.
- The border is optional and needs its region. `border: { damage: 0 }` gathers players toward the middle without hurting them; leaving `border` out lets them roam the whole world.
- Time up before a team meets the goal means no winner and no places, so a long race with a big prize is better rewarded through a schedule than through the game file; see [Game nights and schedules](../operations/nights-and-schedules.md).
- Deaths are final, so one unlucky fight can end a player's race; `lives` is shared by every game and can be raised in the game file (see [Game files](../configuration/game-files.md)).
- Deposits are regions, not blocks: make each region tall enough that a dropped item comes to rest inside it, such as a hole one block deep, and test each one by throwing a target into it.
