# Game nights and schedules

## Game nights

A game night is a playlist the host runs for everyone who joins. Each game gives points per place, and the totals pick
a winner. Players can play solo or in night teams.

```yaml
name: "<gold>Friday Night"
teams: solo                       # or { size: 2 }
points: { places: { 1: 10, 2: 7, 3: 5 }, taking-part: 1 }
playlist:
  - spleef
  - king-of-the-hill
  - { game: spleef, variant: lives, points: { places: { 1: 20, 2: 14, 3: 10 } } }
```

| Key | Default | Values | Does |
|---|---|---|---|
| `name` | empty | MiniMessage text | The night's name in messages and on its sidebar. Left out it is blank, so set it. |
| `teams` | `solo` | `solo`, or `{ size: 2 }` with a size of 2 or more | `solo`: every player scores for themselves. A section: night teams of that size that score together; a section without `size` is size 2. A party stays in one team, so one bigger than the team size can't join a night in teams. Anything else is reported as "must be solo or a section with a size". |
| `points.places.<place>` | place 1: 10, 2: 7, 3: 5 | a place of 1 or more, with points of 0 or more | Points for that place. A place that isn't a whole number of at least 1 is reported. |
| `points.taking-part` | `1` | 0 or more | Points for playing without reaching a listed place. |
| `playlist.<n>` | none | a game id, or `{ game: <id>, variant: <id>, points: { … } }` | One game of the night, in order; a night needs at least one. An unknown game or variant is reported, and an empty `playlist` key is reported as needing at least one game. |
| `playlist.<n>.points` | the night's `points` | the same keys as `points` | Replaces the night's points for this game, key by key. |

Run it with `/mga night start <id>`, then `begin` and `next`. Players join with `/mg night join`; `add <player>` signs up
one player whatever their permission; `add @a` (any selector, such as `@a[distance=..30]`) signs up those it picks who
may join, except staff (`minigami.helper` or `minigami.host`), who join themselves or are added by name.

The night does not end by itself. After the last game (played or skipped) the players stay in the night's lobby, protected as
between games, with the standings on their sidebar, and everyone hears the standings and that the host will close the
night; the hosts are told to use `/mga night end`. Until then `next`, `begin`, `skip` and `team` only point the host to `end`,
and nobody can join or be added any more (players already in can still `leave`, be kicked, or look at `standings`).
`/mga night end` then reports the final standings, saves the night, disbands the parties that were its teams and gives
everyone their own state back. Schedules stay paused until it is ended, and `%mg_night_game%` stays at the last game's
number while `%mg_night_current%` is empty. A night left open when the plugin is disabled or reloaded is cleaned up as before,
without being saved.

## Schedules and rewards

A schedule opens a game at set times and sends everyone online a clickable call to join.

```yaml
name: "<gold>Friday games"
when: "0 20 * * 5"                # cron: Fridays at 20:00
pick: rotate                      # or random
games: [spleef, king-of-the-hill, { game: spleef, variant: decay }]
min-online: 0                     # skip a time while fewer players are online (0: no limit)
join-seconds: 120
rewards:
  places:
    1:
      - { chance: 50, item: diamond, amount: 3 }
      - { chance: 50, command: "eco give %player% 100", name: "<gold>100 coins" }
      - { chance: 10, saved: crate-key, amount: 2, name: "<aqua>2 crate keys" }
  taking-part:
    - { chance: 25, item: cookie, amount: 4 }
  draw: team                      # or player
```

A time is skipped during a game night, and while the schedule's last game is still open to join. `pick` rotates through
`games` in order or picks one at random; either way only a game that enough players could join, with a free arena picked as
the game's `arena-pick` says, is picked, and if there is none the time is skipped and only hosts (`minigami.host`) hear
about it. `min-online` skips a time while fewer players than that are online and could join: 0 or left out means no limit,
and each game's own `min-players` still applies on top. `/mga schedule now` ignores both `min-online` and the game's
minimum, and only busy arenas stop it. `join-seconds` is how long players have to join; a game that hasn't started by then
is called off.

A party leader answering a call, with `/mg schedule join` or by clicking [Join], brings their party too, but only when
every online member of it may answer that schedule (`minigami.schedule.join.<schedule>`). If one of them lacks it,
nobody joins and the leader is told which member may not play.

| Key | Default | Values | Does |
|---|---|---|---|
| `name` | the file's id | MiniMessage text | The schedule's name in messages and its list. |
| `when` | every minute | a five-field cron line: minute, hour, day of month, month, day of week (0 or 7 is Sunday) | When, in server time, the schedule opens its next game. Fields take `*`, a number, a range `1-5`, a step `*/30` or `10-20/5`, and lists `1,15`. A line that doesn't parse is reported with the parser's message and the file is left out. Always set it: a file without `when` would open every minute. |
| `pick` | `rotate` | `rotate` or `random` | The games take turns in the order of `games`, or one is picked at random. |
| `games` | none | a game id, or `{ game: <id>, variant: <id> }` | The games the schedule may open; it needs at least one. An unknown game or variant is reported, and a `games` key with no games in it is reported as needing at least one; without any games, a time opens nothing. |
| `min-online` | `0` | 0 to 1000 | A time is skipped while fewer players than this are online and could join. `0` is no limit. The game's own `min-players` still applies, and `/mga schedule now` ignores it. |
| `join-seconds` | `120` | 10 to 3600 | How long players have to join before the call closes. |
| `rewards.places.<place>` | none | a place of 1 or more, with a list of rewards | What the players in that place may win. |
| `rewards.taking-part` | none | a list of rewards | What everyone else who played to the end may win. |
| `rewards.draw` | `team` | `team` or `player` | `team`: a team shares one draw, so its members all win the same. `player`: each member draws their own. |
| a reward entry | | `chance`, plus exactly one of `item`, `command` or `saved`; `amount` and `name` | See below. |

A reward is an `item` (with an `amount`), a `command` (run from the console, `%player%` is the winner; it needs a `name`)
or a `saved` item: one saved with `/mga loot save <name>`, for what `item` can't describe, such as a crate key or an item
with its own name and enchantments. A saved item takes an `amount` and a `name` too, is given as it is when the reward is
won, and a name with no saved item is a config problem. Items that don't fit in the inventory drop at the winner's feet.
An entry needs exactly one of the three kinds; one with two, or with none, is reported.

`chance` is a percentage above 0 and at most 100, and the chances of one list must add up to at most 100; whatever is left
over to 100% wins nothing. Each place draws at most one reward. Players who leave early win nothing. The last place always
draws from `taking-part`, even when it has a list of its own, unless everyone shares one place. With `draw: team` (the
default) a team shares one draw, so its members all win the same; with `draw: player` each member draws their own.

Change the games one at a time with `/mga schedule edit <schedule> add games spleef` (or `add games { game: spleef, variant: decay }`)
and `remove games spleef`; tab completion offers the games, and for `remove` the entries the list has. `add` and `remove`
work the same on every list setting.

Staff steer schedules by hand (all mod commands, under `/mga schedule`):

| Command | |
|---|---|
| `next <schedule> [game] [variant]` | Open this game at the next time, once, instead of the schedule's own pick; it may be any game. Without a game, go back to the schedule's own turns. |
| `now <schedule> [game] [variant]` | Open its next game (or the one given) right now, however few players are online (`min-online` and the game's minimum players don't apply); only busy arenas stop it. Its times stay as they are. |
| `start <schedule>` | Start the game it opened now, however few players joined. Without this, a call that closes with too few players is called off. |
| `skip <schedule>` | Its next time opens nothing. `resume` takes that back. |
| `cancel <schedule>` | Call off the game it opened that hasn't started yet. |
| `pause` / `resume <schedule>` | Stop and restart opening games, until the server restarts. |

`/mga schedule list` (helper) lists the schedules. `info`, `create <id> <game> <when>`, `delete` and `edit` change the
files (admin), and `/mga schedule join <schedule> <players>` (admin) puts players into the call. That is a staff
override: it does not ask whether the added players may join the schedule, and if one can't be added (the match is full
or has started, or they are banned) the staff member hears why, not the party leader. Any waiting match, scheduled or
not, also starts with `/mga match <match> start` or `/mga start`.
