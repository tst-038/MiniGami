# Game files

A game is one file, `plugins/MiniGami/games/<id>.yml`. The file name is the game's id: lower case letters, digits and
dashes, such as `spleef` or `king-of-the-hill`. Players join it with `/mg join <id>`, its stats are stored under that id,
and game nights and schedules name it by id. The `name:` inside the file is only what players see.

`gametype:` picks the code that runs the game. Every other key configures that code: how many players it takes, where
they wait, whether they play in teams or roles, what they see and where they play. A `variants:` section holds sets of
differences, each played as its own choice under the same game id.

```text
/mga gametype <id> info        the type, its phases, its own settings and what its arenas need
/mga options [gametype]        every key a game file and each feature can have
/mga game <id> info
/mga game <id> set <key> <value>
/mga game <id> unset <key>
/mga game <id> add <key> <value>       one entry to a list
/mga game <id> remove <key> <value>
/mga game <id> enable                  writes enabled: true
/mga game <id> disable                 writes enabled: false
/mga game <id> rename <new-id>         renames the file, moves its stats and updates nights and schedules
/mga game <id> variant <variant> set <key> <value>
/mga reload
```

The commands change the file for you; editing it by hand and running `/mga reload` does the same. A running match keeps
the settings it started with until it ends. Keys are written with dots in this reference, as the commands name them;
in YAML the parts are nested sections, so `start.seconds` is `start: { seconds: 40 }`.

Every key of a file is checked when it loads. A file with **any** problem is left out of the games entirely: `/mg list`
does not show it, `/mg join` says it is unavailable, and `/mga reload` reports every problem with the file and key.
`/mga config info` shows what loaded. `enabled: false` skips a file before its keys are checked, so a work-in-progress file
can stay in the folder without breaking anything.

## Top-level keys

Every key a game file can have at its top level; the sections below explain each in detail.

| Key | Type | Default | Values | Does |
|---|---|---|---|---|
| `gametype` | text | required | a game type id | the code the game runs |
| `name` | text | the file id | MiniMessage or legacy `&` codes | the name players see |
| `enabled` | true / false | `true` | `true`, `false` | keeps the file in or out of the games |
| `min-players` | whole number | required | 1 or more | the fewest players a match starts with |
| `max-players` | whole number | required | 1 or more | the most players a match takes |
| `waiting` | choice | required | `in-place`, `lobby`, `arena` | where players wait for the start |
| `lives` | whole number | the game type's | 0 or more; 0 unlimited | deaths before a player is out |
| `name-tags` | choice | `everyone` | `everyone`, `teammates`, `nobody` | who sees name tags |
| `messages` | section | none | message keys and their texts | the game's own wording |
| `teams` | section | none | `count` or `size` | splits players into teams |
| `spawns` | section | none | `mode`, `teams`, `order`, `respawn` | where players start and come back |
| `start` | section | `config.yml`'s `start:` | `seconds`, `countdown-seconds` | how a full match starts |
| `respawn-seconds` | whole number | `0` | 0–3600 | the wait before coming back |
| `ending-seconds` | whole number | `0` (the type's own) | 0–3600 | how long the ending lasts |
| `region` | one name or list | none (the whole arena) | arena region names | plays only inside these regions |
| `arenas` | list | none | arena ids | the arenas it may use |
| `arena-pick` | choice | `first` | `first`, `random` | which free arena a new match opens in |
| `stats` | list | none | stat group ids | extra stats to keep |
| `advancements` | true / false | `false` | `true`, `false` | whether players earn advancements |
| `daytime` | one value or list | the world's time | time names or ticks | the time of day players see |
| `weather` | one value or list | the world's weather | `sun` or `storm` | the weather players see |
| `quit` | section | `then: out` | `then`, `rejoin-seconds` | what quitting does |
| `hud` | section or `false` | `config.yml`'s `hud:` | `sidebar`, `boss-bar`, `titles`, `fireworks`, `sounds` | the match HUD |
| `roles` | section | none | one role per key | roles handed out in order |
| `ranks` | section | none | one rank per key | ranks within each team |
| `features` | section | none | one feature set per phase | what happens in each phase |
| `variants` | section | none | one variant per key | other ways to play the game |

## Identity

| Key | Type | Default | Values | Does |
|---|---|---|---|---|
| `gametype` | text | required | a game type id, such as `last-standing`, `king` or `item-race` | the code the game runs; `/mga gametype list` shows the ids and `/mga gametype <id> info` explains one |
| `name` | text | the file id | MiniMessage, or legacy `&` colour codes | the name players see in messages, menus and the HUD; the id still names commands, files and stats |
| `enabled` | true / false | `true` | `true`, `false` | `false` keeps the file out of the games without deleting it; validation is skipped until it is enabled again |

`name` is display text only. Changing it does not change the game id. To change the id itself, use
`/mga game <id> rename <new-id>`; a match playing the old id blocks the rename. `enabled: false` is also available as
`/mga game <id> disable` and `/mga game <id> enable`.

Games do **not** extend each other. A top-level `extends:` is refused with a message saying to put what differs under
`variants:` instead, or copy the other game's file. Any other key that is not in this reference is reported as
`unknown key`, so a typo cannot silently be ignored.

## Renamed keys

A renamed key still loads under its old name for one minor release. It is warned about in the log, after `/mga reload`,
in `/mga game <id> info` and in `/mga doctor`; set the current name when you next edit the file. Setting both the old and
new names is a problem, so the file is left out until the old one is removed. This reference lists only the current
names, and a later release refuses the old one.

## Players and lives

| Key | Type | Default | Values | Does |
|---|---|---|---|---|
| `min-players` | whole number | required | 1 or more | the fewest players a match starts with; the start timer begins when this many have joined |
| `max-players` | whole number | required | 1 or more | the most players one match takes; players who join later are turned away |
| `lives` | whole number | the game type's | 0 or more; 0 means unlimited | how many deaths put a player out; each death costs one life and a player with lives left respawns |
| `respawn-seconds` | whole number | `0` | 0–3600 | how long a dead player who still has lives waits before coming back at the arena's respawning spot; `0` respawns at once |
| `name-tags` | choice | `everyone` | `everyone`, `teammates`, `nobody` | who sees a player's name tag during the match; `teammates` hides it from the other teams, not from players outside the match |

`max-players` must be at least `min-players`. In `pole-duel` the same key also sizes the pole region check: the arena
must have room for that many poles. There is no separate pole limit.

The game type's own `lives` default is `1` for `last-standing`, `hide-and-seek`, `item-race`, `pole-duel` and `the-wall`,
and `0` (always respawn) for the other types. A type can add its own rule: `the-wall` only starts counting lives in its
fighting phase, and in `king` deaths become final once the team's King has fallen (`lives` gives each member that many
last lives first). A role can set its own `lives`, which wins over the game's.

Coming back from a death is described in [Spawns](files-and-hud.md#spawns); who sees a name tag, and how the colours
work, is described in [Teams, name tags and colours](teams-and-tags.md#name-tags).

## Waiting

| Key | Type | Default | Values | Does |
|---|---|---|---|---|
| `waiting` | choice | required | `in-place`, `lobby`, `arena` | where players are between joining and the start |

- `in-place`: players stay exactly where they are and keep their own inventory, health and game mode until the match
  starts.
- `lobby`: they wait in the server lobby. Their own state is saved and cleared when they join, and given back when they
  leave. A lobby must be set (`/mga lobby set` or `lobby:` in `config.yml`), otherwise the file has a problem.
- `arena`: they wait in the arena itself. Their state is saved and cleared like the lobby, and they are moved to the
  arena's waiting spot when it has one.

## Teams

Teams split the players into sides that share a colour and usually a name. Without teams, everyone plays alone (or the
game's roles decide the sides).

| Key | Type | Default | Values | Does |
|---|---|---|---|---|
| `teams.count` | whole number | none | 1–16, but at least 2 unless roles supply the other side | a fixed number of teams |
| `teams.size` | whole number | none | 1 or more | teams of this many players; the number of teams follows the players |

Exactly one of `count` and `size` must be given; neither, or both, is an error. `teams.count` may not be more than the
team palette in `config.yml` has (16 by default). Teams take the palette's ids and colours in order, so a two-team match
is red against blue.

With `size`, the number of teams is the number of players divided by the size, rounded up. If that would be more teams
than the palette has, the file has a problem. With roles, the roles take their players first and only the rest form
teams.

The palette, team names, colours and spawn tags are described in
[Teams, name tags and colours](teams-and-tags.md#teams-and-colours).

## Spawns

The `spawns:` section says where players start and where they come back. It is optional; without it the arena's spawns
are used when it has any, and otherwise the game type may allow random places. The full behaviour and the commands for
arena spawns are in [Spawns](files-and-hud.md#spawns); this table is the key reference.

| Key | Type | Default | Values | Does |
|---|---|---|---|---|
| `spawns.mode` | choice | the arena's spawns, or random if it has none and the type allows | `arena`, `random` | `arena` requires the arena to have spawns; `random` uses random places on the highest floor of the region or map and ignores the arena's spawns |
| `spawns.teams` | choice | `together` | `together`, `spread` | `together` gives a team one spawn; `spread` gives every player the next spawn; spawns tagged for a team always go to that team |
| `spawns.order` | choice | `random` | `random`, `in-order` | `in-order` fills the arena's untagged spawns from spawn 1 on, for a starting grid; which player gets which stays random; only the start is ordered, not respawns |
| `spawns.respawn` | choice | `spawns` | `spawns`, `highest-floor` | where a player with lives left comes back: an arena spawn, or the highest floor still standing in the game's region |

`spawns.mode: arena` with an arena that has no spawns does not fail the file: that arena is left out as not ready, and
`/mga doctor <arena>` says why. `spawns.respawn: highest-floor` needs `region:` set; without a region the file has the
problem `highest-floor needs the region the game plays in; set region`. A `spawns:` section with no keys is the same as
leaving it out.

## Start and ending

| Key | Type | Default | Values | Does |
|---|---|---|---|---|
| `start.seconds` | whole number | `config.yml`'s `start.seconds` (20 in the bundled file) | 2–3600 | how long a full match waits before play begins; more players can join meanwhile |
| `start.countdown-seconds` | whole number | `config.yml`'s `start.countdown-seconds` (3 in the bundled file) | 1–60, and less than `start.seconds` | the last part of that wait, with everyone frozen at their spawns for the 3-2-1 |
| `ending-seconds` | whole number | `0` | 0–3600 | how long the ending lasts after a winner is announced; `0` uses the game type's own ending (10 seconds for every bundled type) |

`start:` is optional and is read key by key over `config.yml`'s `start:`, so a file may set only `seconds` and inherit
the countdown. A variant inherits the game's `start:` in the same way. If `countdown-seconds` is not less than
`seconds`, the problem names whichever of the two keys the file itself sets.

## Quitting a running match

| Key | Type | Default | Values | Does |
|---|---|---|---|---|
| `quit.then` | choice | `out` | `stay`, `die`, `out` | what quitting does to a player still in a running match |
| `quit.rejoin-seconds` | whole number | `0` | 0–3600 | how long they may come back; `0` means not at all |

- `stay`: nothing is lost; the player keeps their place until they come back or the time runs out. `stay` needs
  `rejoin-seconds` above 0, otherwise the file has a problem because there is no way back.
- `die`: a death where they stood, with everything a death does in the game mode (lives, drops, the win check).
- `out`: they are out of the match at once; coming back is as a spectator.

After `rejoin-seconds` a player who has not come back is out. `quit: { then: out }` and
`quit: { then: die, rejoin-seconds: 60 }` are both common; the second lets someone survive a disconnect.

## Arenas, regions and time of day

| Key | Type | Default | Values | Does |
|---|---|---|---|---|
| `arenas` | list of ids | none | arena ids, at least one when the key is present | the arenas the game may use; an unknown id is a problem, and an arena that is not ready is left out with a finding instead of failing the file |
| `arena-pick` | choice | `first` | `first`, `random` | with several arenas: `first` takes the first free one in the order of `arenas`; `random` takes any free one, rolled for each new match |
| `region` | one name or a list | none (the whole arena) | one or more arena region names | plays only inside these regions of each arena; only spawns inside them are used, so one map can host several games; also required by `spawns.respawn: highest-floor` |
| `daytime` | one value or a list | the world's time | a time name, ticks 0–23999, or a list of them | the time of day players see; with a list one is rolled per match and everyone sees the same; only their view changes |
| `weather` | one value or a list | the world's weather | `sun` or `storm`, or a list of them | the weather players see; with a list one is rolled per match and everyone sees the same; only their view changes; no thunder |

A game with no playable arenas still loads, but `/mg join` says it is not ready. `/mga doctor <arena>` explains what an
arena is missing. Region names and how they are set on an arena are described in [Arenas](arenas.md); the time-of-day
values are in [Time of day](files-and-hud.md#time-of-day) and the weather values in
[Weather](files-and-hud.md#weather).

`region: point-a` and `region: [point-a, point-b]` are the same kind of list. A missing region is reported by the arena
check for that game, not as a bad key in the file, because arenas are set up separately from games.

## Stats and advancements

| Key | Type | Default | Values | Does |
|---|---|---|---|---|
| `stats` | list of ids | none | stat group ids; `combat` is the bundled one | extra stats kept next to the game type's own; `combat` adds kills and deaths |
| `advancements` | true / false | `false` | `true`, `false` | whether players earn Minecraft advancements during its matches |

The game type's own stats are always kept, whatever `stats` says. A group adds its stats to the game's totals and to
its leaderboards; `/mg stats <game>` shows them. An unknown group id is a problem, and the list of registered ids is what
the command completes.

## Roles

Roles divide the players by purpose, such as a seeker and hiders. They are handed out in the order written. Beside
teams, the roles go first and the teams split the rest; without teams, exactly one role takes whoever is left.

| Key | Type | Default | Values | Does |
|---|---|---|---|---|
| `roles.<role>` | section | none | at least two roles without teams; a role id in lower case letters, digits and dashes | one role; the id is its internal name |
| `roles.<role>.name` | text | the role id | MiniMessage or legacy `&` codes | the name players see |
| `roles.<role>.color` | colour | the next team colour | `#rrggbb`, a text colour or a dye, as in the palette | the role's colour |
| `roles.<role>.players` | whole number | none | 1 or more | how many players it gets; leave out both `players` and `per` to take everyone left over |
| `roles.<role>.per` | whole number | none | 2 or more | one player per this many; instead of `players` |
| `roles.<role>.lives` | whole number | the game's `lives` | 0 or more; 0 is unlimited | this role's own lives |
| `roles.<role>.on-out` | role id | none | one of the other roles | players of this role join that role instead of going out when they are caught or die |
| `roles.<role>.name-tags` | choice | the game's `name-tags` | `everyone`, `teammates`, `nobody` | this role's own name-tag visibility |
| `roles.<role>.features` | section | none | `features.<phase>.<feature>` as at the top level | features only this role's players get; `false` turns off one inherited from the game |

Rules the loader enforces:

- `players` and `per` cannot both be set; the problem is `set either players or per` on the role's `per` key.
- Without teams there must be at least two roles, and exactly one of them must leave out both `players` and `per` to take
  everyone left over. None, or several, is a problem.
- With teams, every role must give `players` or `per`; the players left after the roles form the teams, so a role cannot
  be the rest role.
- `min-players` must be more than the number of players the fixed roles ask for, so the rest role gets at least one.
  With teams there is no rest role: `min-players` must cover the players the roles ask for plus one more for a team of a
  fixed size, or as many more as there are teams for a fixed count.
- A game type may require an exact role set. `hide-and-seek` requires exactly `seeker` and `hider`; `shifting-maze`
  requires exactly `minotaur` (its runners are the teams).
- `on-out` must name another role defined in the same game.
- A role's `features` are only for its players; a role can also give its people a different name tag and different lives.

```yaml
roles:
  seeker:
    name: Seeker
    color: red
    per: 4
    lives: 0
    name-tags: everyone
  hider:
    name: Hider
    color: green
    lives: 1
```

## Ranks

Ranks split **each team** at random, in the order written, such as a king and guards. They are only about players and
features: a rank has no name, colour, lives or `on-out`.

| Key | Type | Default | Values | Does |
|---|---|---|---|---|
| `ranks.<rank>` | section | none | a rank id in lower case letters, digits and dashes; exactly one rank takes the rest | one rank |
| `ranks.<rank>.players` | whole number | none | 1 or more | how many of each team get this rank; leave out both `players` and `per` for the rest rank |
| `ranks.<rank>.per` | whole number | none | 2 or more | one player per this many; instead of `players` |
| `ranks.<rank>.features` | section | none | `features.<phase>.<feature>` as at the top level | features only players of this rank get; `false` turns off one inherited from the game |

Rules the loader enforces:

- Ranks need teams or roles to split; `ranks` without either is a problem.
- Exactly one rank must leave out `players` and `per` to take everyone left over; the others must set one of them.
- `players` and `per` together is the same `set either players or per` problem as for roles.
- A game type may require exact ranks. `king` requires `king` and `guard`, with `king` taking one player per team.

```yaml
teams: { count: 2 }
ranks:
  king:
    players: 1
    features:
      fighting:
        effects: { glowing: 1 }
  guard: {}
```

## Features per phase

Features are what happens during each phase of the game type: kits, block breaking, damage rules, mob limits and so on.
The game type brings its own features; a file adds to them per phase.

| Key | Type | Default | Values | Does |
|---|---|---|---|---|
| `features.<phase>` | section | none | one of the game type's phase ids, such as `waiting`, `playing`, `fighting` or `ending` | one phase's features |
| `features.<phase>.<feature>` | section or `false` | none | a feature id, its options as a section, or `false` | adds the feature with those options; `{}` takes every default; `false` turns off a feature the game or a lower variant enables |

Feature ids and all their options are in [Features per phase](features.md). The phases a type has are in
`/mga gametype <id> info`. An unknown phase or feature is a problem. A feature that changes blocks is refused in a phase
where the game type keeps players in adventure mode, because they cannot break blocks there.

Inside a variant, `false` is the way to remove something inherited: a feature turned on by the game, or by an earlier
layer, can be switched off by name.

## Messages

| Key | Type | Default | Values | Does |
|---|---|---|---|---|
| `messages` | section of texts | none | any message key from `messages/en.yml`, nested as deeply as the key | this game's own wording for those messages, over the bundled text |

Message keys are the full dotted keys used by `messages/en.yml`; the game type's own messages live under its prefix,
such as `hide-and-seek.hiding` or `domination.taken`, but common keys such as `hud.*` may be overridden too. An unknown
key is a problem, so a typo does not silently do nothing. Texts are MiniMessage and `%prefix%` works in every message;
the placeholders each message accepts are in the comments beside it in `messages/en.yml`.

```yaml
messages:
  hide-and-seek:
    hiding: "%prefix%<green>Scatter! <gray>The infection spreads in <white>%seconds%</white> seconds."
    seeking: "%prefix%<red>The infection is spreading! <gray>Survive <white>%seconds%</white> more seconds."
```

A game without `messages` uses `messages/en.yml` as it is. Messages changed with `/mga messages` are global; the game's
`messages:` section only affects matches of that game and its variants. The reload rules for `messages/en.yml`, and the
ways to change a message in game, are in [Configuration files and HUD](files-and-hud.md).

A game or variant can put a `<join>` tag in `match.onlookers.joined`, the message sent to players outside a match while
it gathers. Only that game's or variant's matches show the button, because the text is theirs:

```yaml
variants:
  quick:
    name: Quick
    messages:
      match:
        onlookers:
          joined: "%prefix%<white>%player%</white> <gray>joined %game%<gray>. <join><hover:show_text:'Click to join'><green>[Join]</green></hover></join>"
```

A click joins that very match, with the clicker's party. Players need the play permission, `minigami.play.<game>` or
`minigami.play.<game>.<variant>`, or `minigami.schedule.join.<schedule>` for a match a schedule opened; a party joins
only when every member has it. A match that is already full, has started or is over answers `%game% is full or has
already started`. A night's match never sends the message, so it has no button to click.

## HUD

The game's `hud:` section is laid over the `hud:` section of `config.yml`: only the keys written here replace the shared
ones, section by section, and a list replaces the whole list. `hud: false` turns the whole HUD off for this game.

| Key | Type | Default | Values | Does |
|---|---|---|---|---|
| `hud` | section or `false` | `config.yml`'s `hud:` | the keys below, or `false` | the game's own sidebar, boss bar, titles, fireworks and sounds |
| `hud.sidebar.title` | text | `config.yml`'s | MiniMessage | the sidebar heading |
| `hud.sidebar.<phase>` | list of texts | `config.yml`'s | the type's phases, `starting` (the countdown) or `default`; `[]` hides the sidebar in that phase | the sidebar lines for that phase |
| `hud.boss-bar` | section or `false` | `config.yml`'s | `color`, `text`; `false` hides the bar | a boss bar with the time left |
| `hud.boss-bar.color` | choice | inherited from `config.yml`; required once the bar is set | `pink`, `blue`, `red`, `green`, `yellow`, `purple`, `white` | the bar's colour |
| `hud.boss-bar.text.<phase>` | text | `config.yml`'s | the type's phases, `starting` or `default` | the bar's text in that phase; a phase without its own falls back to `default`, and with neither it shows no bar |
| `hud.titles` | true / false or section | `config.yml`'s | `true`, `false`, or `{ fade-in: ticks, stay: ticks, fade-out: ticks }` | titles for the moments of a match; a timing left out keeps the inherited one |
| `hud.titles.fade-in` | whole number | inherited | ticks, 0 or more | how long titles fade in |
| `hud.titles.stay` | whole number | inherited | ticks, 0 or more | how long titles stay |
| `hud.titles.fade-out` | whole number | inherited | ticks, 0 or more | how long titles fade out |
| `hud.fireworks` | true / false | `config.yml`'s | `true`, `false` | fireworks over the winners |
| `hud.sounds.<moment>` | sound or `false` | `config.yml`'s | a Minecraft sound name such as `entity.player.levelup`, or `false` for none | the sound at that moment |

The moments for `hud.sounds` are `countdown`, `start`, `kill`, `out`, `win`, `podium` and `lose`. A phase name that the
game does not have is a problem; `starting` and `default` are always allowed. A sidebar phase without its own lines
falls back to `default`, and an empty `default` hides those phases' sidebar. A sidebar line that is just a stat id or an
old line name such as `time` is an error because lines are texts now; write `"<gray>Time: <white>%time%"` instead.
`%scores%` and `%floors%` must be on a line of their own. The values available in the texts, the default HUD and every
`config.yml` key are in [HUD](files-and-hud.md#hud).

## Variants

A variant is another way to play the same game, with only the settings that differ. Each variant is played as its own
choice: players join it with `/mg join <game> <variant|default> <arena>`, with the arena optional, and its name is what
they see. `default` plays the game itself; only variant ids reserve `default`, so a variant can't be called that.

| Key | Type | Default | Values | Does |
|---|---|---|---|---|
| `variants.<variant>` | section | none | a variant id in lower case letters, digits and dashes; not `default` | one variant; it must contain at least `name` |
| `variants.<variant>.name` | text | required | MiniMessage or legacy `&` codes | the variant's own name, so players can tell it from the game |

A variant is laid over the game's file key by key:

- Sections are merged, so a variant may change only the hider's `lives` under `roles:` and keep the rest of that role.
- `messages:` is merged key by key, so a variant's text replaces the game's for that key only.
- A scalar replaces the game's value, and a list replaces the whole list. `daytime: []` and `weather: []` clear a list the game sets.
- `false` on a feature turns that feature off; other values under `features` add or override the options.
- `gametype` is refused: a variant plays its game's type. `enabled` belongs to the game, not to a variant.
- The variant gets the HUD from `config.yml` and the game, then its own `hud:` on top.

Every variant is checked separately, like a file of its own, with the game's keys as its starting point. A problem in a
variant is reported under `variants.<variant>...`. A variant's stats count under the game's id together with the game
and its other variants; deleting a variant keeps the stats already counted. Variants can be created in game with
`/mga game <game> variant create <variant> <name>`, changed with `... variant <variant> set <key> <value>` and removed
with `... variant <variant> delete`.

Players need the variant's own permission `minigami.play.<game>.<variant>`, which the game's node gives them too;
`/mg list` and `/mg join` leave out the variants a player lacks. A variant's node follows its key in the file: change
the key and a reload moves the node, but grants or denials on the old node stay on that name. Renaming a game with
`/mga game <game> rename <new>` renames its variant nodes too, and leaves grants on the old nodes behind. See
[Commands and permissions](../operations/commands-permissions.md#permissions).

## Problems the loader reports

Every problem below leaves the whole file out. The message names the file and the key; the wording is what the log and
`/mga config info` show.

| Key | Problem |
|---|---|
| any | `unknown key`, or `extends` with a message that games do not extend each other |
| `gametype` | `unknown game type 'x'; known: ...`, or `is missing` |
| `name` | `must not be empty`; text is otherwise free |
| `min-players`, `max-players` | `is missing`; a value that is not a whole number or is below 1 |
| `max-players` | `must be at least min-players (n)` |
| `waiting` | `is missing`; `no lobby is set; set one with /mga lobby set or in config.yml` for `lobby` |
| `teams` | `set either count or size` when neither or both are given |
| `teams.count` | `is more than the n teams of the team-palette in config.yml`; below 2 without roles |
| `teams.size` | `max-players leaves n players for teams, which makes m teams; the team-palette in config.yml has p` |
| `min-players` | `must be at least the number of teams (n)`; `must be more than the team size (n), so there are at least two teams` when there are no roles; `must be at least n: the roles ask for r players and the teams need t more`; `must be more than the n players the other roles ask for, so <role> gets at least one` |
| `roles` | `needs the roles ...`, `needs exactly the roles ...; missing: ...; unknown: ...`, `needs at least two roles`, `exactly one role must leave out players and per, to get everyone left over; ...`, `with teams, the players left after the roles form the teams; give players or per to ...` |
| `roles.<role>.per` (or `players`) | `set either players or per` |
| `roles.<role>.on-out` | `must be one of the other roles: ...` |
| `roles.<role>` | a role id that is not lower case letters, digits and dashes |
| `ranks` | `ranks split a team; set teams or roles`; `needs the ranks ...`; `needs the ranks ...; missing: ...`; `exactly one rank must leave out players and per, to get everyone left over; ...` |
| `ranks.<rank>.per` (or `players`) | `set either players or per` |
| `teams` | `king needs exactly 2 teams; set teams: { count: 2 }, it has ...` (the message names the game and the required count) |
| `spawns.respawn` | `highest-floor needs the region the game plays in; set region` |
| `arenas` | `needs at least one arena`; `no valid arena 'x'; arenas: ...` |
| `stats` | `unknown stat group 'x'; known: ...` |
| `daytime` | `unknown time of day 'x'; use ticks from 0 to 23999 or one of: ...` |
| `weather` | `unknown weather 'x'; use one of: sun, storm` |
| `quit.then` | `stay needs rejoin-seconds above 0; without a way back quitting puts them out` |
| `start.countdown-seconds` | `must be less than seconds (n)`; or, when the file sets only `seconds`, `start.seconds` must be more than the countdown |
| `messages.<key>` | `unknown message` |
| `features.<phase>` | `unknown phase; <type> has: ...` |
| `features.<phase>.<feature>` | `unknown feature; known: ...`; `changes blocks, but <type> keeps players in adventure mode in <phase>, where they can't` |
| `hud.sidebar` or `hud.boss-bar.text` | `unknown phase; the game has: ...`; a line that is a bare stat id or old line name, or `%scores%` or `%floors%` not on a line of its own |
| `hud.boss-bar.color` | `is missing` when the bar is set, or not one of its colours |
| `hud.sounds.<moment>` | `unknown moment; moments: ...`; `not a sound name, such as entity.player.levelup` |
| `variants.<variant>` | a variant id that is not lower case letters, digits and dashes; `must be the settings that differ from the game, such as { name: ..., lives: 3 }`; `needs a name, so players can tell it from the game itself`; `a variant plays its game's game type; make another game for another type` |

Values also have ordinary type checks: a whole number where text is given is `must be a whole number`, an
out-of-range number is `must be between min and max` or `must be at least min`, a choice outside its list is
`must be one of: ...`, a section where a list is expected is `must be a list of text`, and a non-boolean is
`must be true or false`.

## Example

This is the bundled `king.yml` with its comments. It shows the keys a real game file uses: a game type, identity, limits,
waiting, arenas, teams, spawns, ranks, stats, features, quitting and a HUD override.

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

`fight-seconds` is king's own setting, not a shared key; every type's own settings are listed in
`/mga gametype <id> info` and on its game page. The shared keys do not have to be written in this order: YAML sections
can appear anywhere in the file.

The bundled `infection.yml` adds a message override and a role that joins another role instead of going out, for
example:

```yaml
messages:
  hide-and-seek:
    hiding: "%prefix%<green>Scatter! <gray>The infection spreads in <white>%seconds%</white> seconds."
roles:
  hider:
    on-out: seeker
```

## Variant example

This is the `variants` section of the bundled `spleef.yml`, with its comments. Each variant changes only what differs;
the game above it is the base.

```yaml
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

`duos` adds teams and a larger `min-players`; `lives` raises `lives`; `decay` adds one feature and turns an inherited
one off with `false`. Players join them with `/mg join spleef duos`, `/mg join spleef lives` and `/mg join spleef decay`.
All their matches still count under `spleef` in the stats.
