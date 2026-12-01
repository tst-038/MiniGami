# King

King is a fight between exactly two teams, each led by a King with guards for the rest. While a team's King lives its
dead members come back after `respawn-seconds`; once the King falls every death of that team is final, so the last team
with someone in wins. When time runs out instead, the teams still in are ranked by whether their King lives, then by
how many members are still in, then by kills. The winner is announced at the end; a team's King is chosen at random
each match.

## Arena

The game starts and respawns players on the arena's spawns, so an arena needs spawns for both teams. The bundled file
uses `spawns: { teams: spread }`, which gives each player the next spawn instead of a team sharing one. Because it also
uses `waiting: arena`, the arena needs a waiting spot where players gather before the start; without one it is not
ready. A respawning spot is optional: while a fallen member waits out `respawn-seconds`, they wait there, or at their
own spawn when the arena has none.

```
/mga arena example spawn add red
/mga arena example spawn add blue
/mga arena example spawn add red
/mga arena example spawn add blue
/mga arena example spawn list
/mga arena example spawn waiting set
/mga arena example spawn respawning set
/mga doctor example
```

## Phases

| Phase | Length | Game mode | What happens |
|---|---|---|---|
| `waiting` | until the match starts | unchanged | Players join; they wait in the arena here. |
| `fighting` | `fight-seconds` (default 300 s) | survival | The two teams fight; a King's death ends its team's respawns, and the match ends when only one team has someone in. |
| `ending` | 10 s | adventure | The result is announced and players are sent back. |

## Settings

| Setting | Default | Range / values | Does |
|---|---|---|---|
| `fight-seconds` | 300 | whole number 10–3600 | How long the fighting phase lasts, in seconds. |

The key is optional and goes at the top level of the game file. `/mga gametype king info` lists it in game, and
`/mga game <game> set <key> <value>` changes it. Every other key in the file is shared by all games and is documented
in [Game files](../configuration/game-files.md).

## Roles, ranks and teams

King is written for exactly two teams. Set `teams: { count: 2 }` (the bundled file does); two roles would also count as
two teams, but a team of a fixed `size` has no team count and is rejected. A file without them is reported as
`king needs exactly 2 teams; set teams: { count: 2 }`.

The game type owns two ranks, and both must be defined under `ranks:` or the file is reported as
`king needs the ranks king, guard`:

| Rank | Gets | In the bundled file |
|---|---|---|
| `king` | The team's King, whose fall ends the team's respawns | `players: 1` (one per team), a netherite kit and a wooden sword, plus `effects: { glowing: 1 }` so the King is visible |
| `guard` | Everyone left over | An iron sword, a leather chestplate and a bow with arrows |

Ranks split each team on its own, at random, so with `players: 1` every team gets one King and guards for the rest.
The game treats every holder of `king` as a King, so keep `players: 1`: with more than one, the first King to fall
still ends the team's respawns. Other ranks may be defined, but only `king` has a meaning to the game. Exactly one rank
must leave out both `players` and `per` to take everyone left over; the bundled file gives that role to `guard`.
Setting both `players` and `per` on one rank is an error (`set either players or per`), and so is defining no rank
without them (`exactly one rank must leave out players and per, to get everyone left over; none does`). A rank's
`features:` apply to its holders only, on top of the game's features, so each rank can carry its own kit and effects;
armor in a kit is worn.

**Respawns and lives.** A King's own death is final from the first second, whatever the game says about lives. For the
rest of the team, the shared `respawn-seconds` sets how long a dead member waits before coming back while the King
lives (the bundled file sets 5; `0`, the default, comes back at once). Once the King is dead:

- with no `lives:` set, the team's respawns end — a guard already waiting to come back is out at once, the others at
  their next death;
- with `lives: 3` (the comment at the top of the bundled file suggests it), deaths cost lives only from then, and each
  member starts with all of them.

`lives` is shared by all games; see [Game files](../configuration/game-files.md) for its exact wording.

**When time runs out**, the game is decided in this order:

1. whether the team's King is still alive;
2. if not, how many members are still in the match (those waiting to respawn count as in);
3. if still equal, the team's total kills.

Teams equal on all three share the place, and the team that lasted longest among those already out places highest;
with two teams, a tie on everything is a shared first place. The match also ends at once as soon as at most one team
has someone still in, so a team whose last member dies loses without waiting for the clock.

## Example: `king.yml`

This is an abridged copy of the bundled file with its own comments. It has no variants; to make one, add
`variants.<name>:` under the game with only the keys that differ (see [Game files](../configuration/game-files.md)).

```yaml
# Two teams, each with a King chosen at random. While the King lives, the team comes back after dying; once the King falls,
# every death of that team is final. Last team standing wins; when time runs out, the team whose King lives, then the one
# with more living members, then the one with more kills.
# Optional `lives: 3`: deaths of a team only cost a life once its King has fallen, then each member has 3.
gametype: king
name: "<gold>King"
min-players: 4
max-players: 16
# Players wait in the arena; set a lobby (/mga lobby set) and use "lobby" to keep them out of it until the start.
waiting: arena
fight-seconds: 300
# A fallen member of a team that still has its King comes back after this many seconds.
respawn-seconds: 5
teams: { count: 2 }
spawns: { teams: spread }
# One King per team, the rest are guards. Each rank gets its own kit; armor in a kit is worn.
ranks:
  king:
    players: 1
    features:
      fighting:
        # A heavy armored target with a weak weapon, visible to everyone.
        kit: { items: [netherite_helmet, netherite_chestplate, netherite_leggings, netherite_boots, wooden_sword] }
        effects: { glowing: 1 }
  guard:
    features:
      fighting:
        kit: { items: [iron_sword, leather_chestplate, bow, arrow 16] }
arenas: [example]
stats: [combat]
features:
  fighting:
    break-blocks: { whitelist: [] }
    death-items: { items: vanish, xp: vanish }
    no-hunger: {}
# A King who quits dies, which ends the respawns of their team like any other death.
quit: { then: die, rejoin-seconds: 60 }
hud:
  sidebar:
    fighting: ["", "<gray>Time: <yellow>%time%", "<gray>You are: <white>%rank%", "<gray>Your King: <gold>%king%", "<gray>Kills: <white>%points%"]
```

`quit: { then: die }` is the important one for this game: with the default `then: out` a quitting King would leave
without a death, and their team would keep respawning as if the King were still there. The rest of the file is shared
setup, described in [Game files](../configuration/game-files.md) and
[Features per phase](../configuration/features.md).

## Stats and HUD

King keeps one stat of its own, in addition to any stat groups the file asks for. Its match score is kills per team,
which is never recorded as a `points` stat; add `stats: [combat]` (as the bundled file does) to keep lifetime `kills`
and `deaths` too.

| Stat | Means |
|---|---|
| `king-kills` | Times you killed the other team's King. Kept for every King game without any extra setting; shown as "kings killed" in stats. |
| `kills` | Enemies you killed, added by the `combat` stat group. |
| `deaths` | Times you died, added by the `combat` stat group. |

| HUD value | Shows |
|---|---|
| `%rank%` | Your own rank, `king` or `guard`. |
| `%king%` | Your team's King by name, struck through once they are out. |
| `%guard%` | Your team's guards by name, comma-separated, struck through once out. |
| `%points%` | Your own kills, the score that breaks a tie at time up. |
| `%scores%` | A line per team with its total kills, best first. |

The rank values only ever show your own team's holders; a player outside the match, or in a team with no holder of that
rank, sees nothing. The rest of the sidebar, boss bar, titles and sounds come from `config.yml` and are documented in
[Files and HUD](../configuration/files-and-hud.md); the bundled file overrides the fighting sidebar to put the time,
your rank, your King and your kills on it.

## Messages

The game's messages are the `king.*` keys in `messages/en.yml`:

| Key | When | Placeholders |
|---|---|---|
| `king.chosen` | At the start, to the King's team | `%king%`: the King |
| `king.died` | When a King dies, to everyone | `%team%`: the King's team; `%king%`: the King |
| `king.last-life` | At the same moment, to the rest of that team | none |
| `king.time-up` | When time runs out with both teams still in | none |

Any of them can be reworded for one game under the game's own `messages:` section, nested by message section:

```yaml
messages:
  king:
    died: "%prefix%%team%<red>'s King %king% <red>has fallen!"
```

The bundled file does not override any message. Every text, including `prefix`, can also be changed in game with
`/mga messages set <key> <text>` (see [Files and HUD](../configuration/files-and-hud.md)).

## Tips

- A King dying is final even when the game has `lives`: the King's own deaths are held and ended at the start, so the
  King never respawns, and their fall is what ends the team's respawns.
- The bundled `quit: { then: die }` is not cosmetic. With the default `then: out`, a King who disconnects is out without
  a death, so `king.died` never fires and the team keeps respawning. Use `then: die` for any file where quitting should
  count as a King's death.
- `lives` only matters after a team's King falls; before that every death is free. The King should usually be the one
  player whose death has to be final, which `players: 1` gives you.
- `effects: { glowing: 1 }` with a heavy kit makes the King easy to find on purpose; drop the effect if you want the
  King to hide among the guards.
- `%king%` and `%guard%` show your own team's holders; players outside the match see blank values, while a teammate
  who is already out still sees the names, struck through.
- On a sidebar with `%lives%`, a King shows 0 from the start because their death is final. A guard's value is blank until
  the King falls, then shows 0 when the game has no `lives` (no respawn left) or the lives left when it sets them.
- Both teams tied on the King, the members and the kills share first place, so nobody is announced as the winner. A
  time-up with both Kings alive goes to the team with more members still in; kills only decide if that is also equal.
- `death-items: { items: vanish, xp: vanish }` in the bundled file stops a death from dropping the rank's kit to the
  enemy; without it, a killed King's netherite armour can be picked up.
