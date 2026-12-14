# Last standing

Players fight over a floor that disappears under them: dig the snow away in Spleef, or keep running as the sand and TNT drop away in TNT Run. A fall is normally fatal, so the last player, or the last team with anyone still standing, wins. There is no time-up: the match ends when one team is left; if everyone is out, the last one out wins, and teams still in when an admin ends it with a result share first place.

## Arena

A last-standing arena needs:

- A standable floor: a solid block with two passable blocks above it for a player to stand in. Without arena spawns, the highest such floor in the play area is where players start.
- Spleef: a `snow_block` floor to dig through.
- TNT Run: a floor of sand with TNT right under it, in one or more layers.
- A saved map and WorldEdit. Both bundled games change blocks, so the arena needs `/mga arena <arena> map save` and WorldEdit to paste it back; `/mga doctor` reports the missing map without it. The saved map must cover every region the game plays in.
- Optionally, a region around the play floor. Set `region:` in the game file to an arena region; without arena spawns, players then start on the highest floor inside that region only, and only spawns inside it are used. The floor HUD needs the region too. The region must lie inside the saved map (select it with WorldEdit and run `region set`). Without a region, the highest-floor placement (when the arena has no spawns) uses the whole saved map, so a roof or the top of a wall can be picked instead of the play floor.
- No arena spawns are required: without them, players start on random standable places of the highest floor, farthest apart from each other. With arena spawns, players use those instead; `spawns: { mode: random }` forces the floor placement even when the arena has spawns, and `spawns: { mode: arena }` requires them. Without arena spawns, a fall puts a player back on a standable spot of the highest floor still standing; with arena spawns, at their spawn.

With spawns set up, a dead player normally comes back to their spawn. To send them to the floor that is still standing instead, set `spawns: { respawn: highest-floor }` and set `region:` too: the loader rejects `highest-floor` without a region with `spawns.respawn: highest-floor needs the region the game plays in; set region`.

Create the arena, select the floor and the whole area to restore with WorldEdit, and save them:

```
/mga arena create example
# Select the play floor with WorldEdit, then:
/mga arena example region floor set
# Select the whole area to put back after a match, then:
/mga arena example map save
/mga arena example spawn add            # optional; without spawns players are scattered on the highest floor
/mga game create spleef last-standing example
/mga doctor example
```

`/mga arena example waiting set` chooses where players wait while the match gathers; without one, the first standing spot of the play area (or the first spawn) is used.

## Phases

| Phase | Length | Game mode | What happens |
|---|---|---|---|
| `waiting` | until the start countdown ends | players keep their own | Players gather; `waiting: arena` waits at the arena's waiting spot |
| `playing` | no time limit | survival | The floor is dug or crumbles away; a death puts a player out unless the game gives more lives |
| `ending` | 10 seconds, or `ending-seconds` | adventure | The winner is announced, with fireworks; then everyone is sent back |

A player who is out is put in adventure mode and watches from the arena's spectator spot, or from where they are. An out player who drops below the arena is brought back to the arena's spectator spot, or a spawn without one. A void death counts like any other death, so `lives` decides whether the player is out or comes back.

## Settings

Last standing declares no settings of its own; `/mga gametype last-standing info` shows its phases and win condition. The keys a game file can set are the shared game-file keys documented in [Game files](../configuration/game-files.md), including `lives`, `spawns` (and `spawns.respawn`), `region`, `features`, `hud`, `messages` and `variants`; change one with `/mga game <game> set <key> <value>`. How last standing leans on a few of them is described under [Arena](#arena), [Roles, ranks and teams](#roles-ranks-and-teams) and [Tips](#tips).

## Roles, ranks and teams

Last standing uses no roles or ranks. Teams are optional: without them every player is a team of one, and a team is out when its last member falls. With `teams: { size: 2 }` the match is played in pairs, and the last team with anyone still standing wins. See [Game files](../configuration/game-files.md) for the shared `teams` key and [Teams, name tags and colours](../configuration/teams-and-tags.md) for team names and colours.

`lives` defaults to 1 for this type. The bundled `lives` variants use 3, so a fall sends a player back to a spawn until their last life is gone; `lives: 0` means they always come back. Because `playing` has no time limit, a game with `lives: 0` can go on until players leave or an admin ends it (`/mga match <match> end` or `/mga match <match> stop`).

## Example

The bundled files below play in the arena `example`. Players join with `/mg join spleef` or `/mg join tnt-run`, and a variant with `/mg join spleef duos`. The features used under `features:` and their options are described in [Features per phase](../configuration/features.md).

### Spleef (`spleef.yml`)

```yaml
# Spleef: dig the snow from under the others; whoever falls through is out, the last one standing wins.
# The arena needs a snow_block floor to stand on, and a saved map (/mga arena example map save) to put it back after each match.
gametype: last-standing
name: "<aqua>Spleef"
min-players: 2
max-players: 8
# in-place: players stay where they are until the start; lobby: they wait in the lobby (/mga lobby set);
# arena: they wait in the arena. In the lobby and the arena their own state is saved and cleared at once.
waiting: arena
# Free arenas are picked in this order; each needs a saved map or spawns.
arenas: [example]
features:
  playing:
    # Nothing drops on death; without this items and XP drop as in vanilla.
    death-items: { items: vanish, xp: vanish }
    # 'unbreakable' makes an item never wear out.
    kit: { items: [diamond_shovel unbreakable] }
    # Only the shovel breaks snow (instantly); with a bare hand nothing breaks. Leave tools out to allow any hand.
    break-blocks: { whitelist: [snow_block], instant: true, tools: [diamond_shovel] }
    # Players can't throw their items away.
    no-drop-items: {}
    give-drops: { snow_block: [snowball] }
    projectile-breaks: { blocks: [snow_block] }
    # Standing on one block too long breaks it.
    anti-camping: { seconds: 3, blocks: [snow_block] }
    no-damage: { causes: [fall, entity-attack, entity-sweep-attack] }
    # Just below the lowest spawn when y is left out; for a floor of several layers, set it below the bottom one: { y: 40 }
    void-kills: {}
# Variants are laid over the settings above and count as spleef in the stats; each needs a name.
variants:
  duos:
    # In pairs: the last team with anyone still standing wins.
    name: "<aqua>Spleef Duos"
    min-players: 4
    teams: { size: 2 }
    spawns: { teams: spread }   # players spread over all spawns instead of a team sharing one
  lives:
    # A fall sends you back to a spawn until your last life is gone.
    name: "<aqua>Spleef <gray>(3 lives)"
    lives: 3
  decay:
    # The snow also crumbles shortly after you step on it: keep moving.
    name: "<aqua>Decay Spleef"
    features:
      playing:
        # 20 ticks is a second.
        decay-floor: { delay-ticks: 8, blocks: [snow_block] }
        # Pointless with a floor that crumbles anyway.
        anti-camping: false
```

- `duos`: the same settings with teams of two (`min-players: 4`); `spawns: { teams: spread }` gives every player their own spawn instead of a team sharing one.
- `lives`: three lives; a fall returns the player to a spawn until the last one is gone. Add `spawns: { respawn: highest-floor }` and a `region:` if the spawns themselves may have been dug away.
- `decay`: the snow also breaks 8 ticks (0.4 seconds) after a player steps on it. `anti-camping: false` turns off the anti-camping inherited from the game; a feature turned off this way needs none of its options repeated.

### TNT Run (`tnt-run.yml`)

```yaml
# TNT Run: keep running, the floor drops away under your feet; whoever falls through is out, the last one standing wins.
# The arena floor is sand with TNT right under it (build one or more such layers), and a saved map
# (/mga arena example map save) puts it back after each match. Nothing explodes: the TNT only falls away.
gametype: last-standing
name: "<red>TNT Run"
min-players: 2
max-players: 12
waiting: arena
arenas: [example]
features:
  playing:
    death-items: { items: vanish, xp: vanish }
    # Sand drops away a moment after you step on it and the TNT under it falls too. 20 ticks is a second.
    # For a floor of only TNT layers: { delay-ticks: 10, blocks: [tnt], lit: true, respawn-grace-ticks: 20 }; the TNT drops away flashing and never explodes, and a player who respawns gets a second to move.
    decay-floor: { delay-ticks: 10, blocks: [sand], break-below: [tnt], fall: true }
    no-damage: { causes: [fall, entity-attack, entity-sweep-attack] }
    no-hunger: {}
    no-drop-items: {}
    # For a floor of several layers, set y below the bottom one: { y: 40 }
    void-kills: {}
variants:
  lives:
    name: "<red>TNT Run <gray>(3 lives)"
    lives: 3
```

- `lives`: three lives; a fall returns the player to a spawn until the last one is gone.

## Stats and HUD

| Stat | Means |
|---|---|
| `points` | The type's points stat. Last standing decides by survival and its code never adds points, so the amount stays 0 (`%points%` shows 0) and nothing is stored for it. |
| `played` | Matches played, kept by MiniGami for every game. |
| `wins` | Matches won, kept by MiniGami from the result; the place is shown in the `/mg stats` record. |

`stats: [combat]` adds the shared `kills` and `deaths` counts if you want them; see [Game files](../configuration/game-files.md) and [Stats and placeholders](../operations/stats-placeholders.md).

Floor values need a `region:` on the game; without one they have nothing to show and their lines are left out. The region is scanned once a second while a sidebar or boss-bar text names a floor.

| HUD value | Shows |
|---|---|
| `%level%` | The viewer's floor, numbered from 1 for the highest floor there was; a floor keeps its number when the one above it breaks. Empty below all floors or for a non-member. |
| `%levels%` | How many floors are still standing. |
| `%on-level%` | The members alive on the viewer's floor. |
| `%floors%` | On a sidebar line of its own: one line per floor with players on it, the highest first. Uses the messages `hud.floors.own` and `hud.floors.other`, with `%level%` and `%players%` (the players alive on that floor). |

`%floors%` has to be a line of its own; the loader rejects a line that mixes it with other text. A sidebar shows at most 15 lines. To show the floor state, give the game its own `hud`:

```yaml
hud:
  sidebar:
    playing:
      - "<gray>Floor <white>%level%<gray> of <white>%levels%"
      - "<gray>On this floor: <white>%on-level%"
      - "%floors%"
```

## Messages

Last standing has no `last-standing:` section in `messages/en.yml`; its wording is the shared match and HUD text. The relevant keys are `match.eliminated`, `match.respawning`, `match.winner`, `match.winner-team` and `match.no-winner`, and the HUD titles and floor lines under `hud.*`. A game or variant can replace any of them with a `messages:` section:

```yaml
messages:
  match:
    eliminated: "%prefix%%player% <red>fell into the void!"
```

The game's own wording applies to its variants too; a variant may override it. See [Game files](../configuration/game-files.md) for the `messages` key and the full list of keys.

## Tips

- Set `region:` around the play floor. Without it, floor placement and the floors scan use the whole saved map, so a roof or wall top can count as the highest floor; floor HUD values and `spawns.respawn: highest-floor` also need it.
- `void-kills: {}` kills a player just below the lowest spawn: 2 blocks under the lowest player when `playing` starts. On a floor of several layers that threshold can cut through a lower layer, so set `y:` below the bottom layer to make every fall fatal.
- `no-damage: { causes: [fall, ...] }` stops fall damage, and `void-kills` then decides a fall. A void death counts as a normal death, so `lives` decides whether the player is out.
- Decay Spleef's `anti-camping: false` is a feature toggle, not a setting of its own: it removes the anti-camping that the game enables for `playing`, without repeating its `seconds` or `blocks`.
- In Spleef, only the diamond shovel breaks snow instantly; a bare hand breaks nothing because `tools` is set. Snowballs from `give-drops` break snow too through `projectile-breaks`.
- TNT Run never explodes. `fall: true` lets the removed sand and TNT drop away; add `lit: true` to make the TNT fall as flashing primed TNT that is removed when it lands.
- `playing` has no time limit. A match with `lives: 0`, or one where nobody can reach anybody, may have to be ended with `/mga match <match> end` or `/mga match <match> stop`. `end` decides the result as things stand, so teams still in share first place; `stop` ends it without a result.
- `/mga doctor example` lists the arena problems that matter here: the missing saved map, missing WorldEdit, and a region outside the map.
