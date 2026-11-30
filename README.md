# MiniGami

A multi-game minigame engine for [Paper](https://papermc.io). One plugin runs many minigames: spleef, king of the hill,
domination, team deathmatch, hide and seek, infection, build battle, the wall, paint and item race. Each game is a YAML file you can copy,
change and combine. Add game nights with standings, scheduled games with rewards, parties, persistent stats and a HUD,
all without writing code.

> **Status: 1.0.5.** Back up your server before installing, and please report what you run into.

## Contents

- [Features](#features)
- [Requirements](#requirements)
- [Installation](#installation)
- [Quick start](#quick-start)
- [How it fits together](#how-it-fits-together)
- [Game types](#game-types)
- [Features per phase](#features-per-phase)
- [Commands](#commands)
- [Permissions](#permissions)
- [Configuration files](#configuration-files)
- [Game nights](#game-nights)
- [Schedules and rewards](#schedules-and-rewards)
- [Stats and placeholders](#stats-and-placeholders)
- [Bans](#bans)
- [For plugin developers](#for-plugin-developers)
- [Building from source](#building-from-source)

## Features

- **Eight example games out of the box**, written to `games/` on first start. Every setting is commented.
- **Games from YAML.** Pick a game type, then switch features on and off per phase (kits, block breaking, void deaths,
  no hunger, effects and more). Add variants such as "3 lives" or "duos" that count towards the same stats.
- **Teams and roles.** Random teams by count or size, and roles such as seekers and hiders with their own kits and
  features.
- **Arenas.** Spawns (per team if you like), regions, and automatic map resets after each match from a saved
  WorldEdit schematic.
- **Everything editable in game.** Create and change arenas, games, variants, game nights and schedules by command,
  with click-to-fill info screens. `/mg reload` applies file edits without a restart.
- **Game nights.** A host runs a playlist of games, and points per place add up to a winner.
- **Schedules.** Open games at set times (cron), call everyone online to join, and hand out rewards by chance.
- **Parties.** Friends join games together and land in the same team.
- **Stats.** Wins, games played, kills and deaths per game and variant, stored in SQLite, with leaderboards and
  PlaceholderAPI support.
- **Safe for players.** Inventories, health and location are saved when a player joins a match and restored when they
  leave, even after a crash (`/mga player <name> snapshot restore`). Quitters can rejoin within a time limit.
- **HUD.** Sidebar, boss bar, titles, sounds and fireworks, all set in `config.yml` and overridable per game.

## Requirements

| | |
|---|---|
| Server | Paper **26.3** |
| Java | **25** |
| Optional | [WorldEdit](https://enginehub.org/worldedit) or [FastAsyncWorldEdit](https://www.spigotmc.org/resources/fastasyncworldedit.13932/), needed for regions and map resets |
| Optional | [PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/), for stats in other plugins (holograms, scoreboards) |

## Installation

1. Download `MiniGami-<version>.jar` and put it in your server's `plugins/` folder.
2. Start the server. MiniGami creates `plugins/MiniGami/` with the config, an example arena and the example games.
3. Set up the example arena (see below), and you can play.

## Quick start

The example games all play in an arena called `example`. It exists, but has no spawns yet. Stand where players should
spawn and run:

```
/mg arena example spawn add        (repeat for every spawn)
/mg arena example map save         (with a WorldEdit selection around the arena, so it resets after each match)
/mg config info                    (shows what each game still needs)
/mg join spleef
```

Some games need regions in the arena, such as `hill` for king of the hill or `plot-1`, `plot-2` and so on for build
battle. Select the area with WorldEdit, then run:

```
/mg arena example region hill set
```

Each example game says at the top of its file what its arena needs. `/mg game <id> info` shows whether a game is ready
to play and which arenas it can use.

**Make your own game:**

```
/mg game create mygame last-standing example
/mg game mygame set max-players 12
/mg game mygame variant create duos <aqua>My Game Duos
```

You can also copy one of the files in `games/`, edit it, and run `/mg reload`.

Once a match has `min-players`, it waits 20 seconds before play begins, and more players can still join. Change that
for every game under `start:` in `config.yml`, or for one game or variant with `start: { seconds: 40 }` in its file.

## How it fits together

| Term | What it is |
|---|---|
| **Game type** | The code behind a game: its phases and how it is won (for example `last-standing`). |
| **Game** | A YAML file in `games/` that sets up a game type: players, arenas, features, teams. Players join games. |
| **Variant** | A named set of changes on top of a game (`/mg join spleef duos`). Stats count it under the game. |
| **Feature** | A piece of behavior switched on per phase, such as `kit` or `void-kills`. |
| **Arena** | A place in a world with spawns, regions and an optional saved map. A game plays in any free arena it lists. |
| **Match** | One round of a game in an arena. Everything a match sets up is cleaned up when it ends. |

## Game types

| Game type | How it plays | Arena needs |
|---|---|---|
| `last-standing` | Last player or team alive wins. Supports lives. | spawns |
| `team-deathmatch` | Teams fight for kills; first to the target or most kills when time runs out. | spawns |
| `domination` | Capture points score over time; first to the target wins. King of the hill is one point. | a region per capture point |
| `hide-and-seek` | Seekers hunt hiders. Caught hiders are out, or join the seekers (infection). | spawns |
| `build-battle` | Build a random theme in your own plot (kept inside it by `play-area`), then everyone scores the builds. | `plot-1`, `plot-2`, … regions and a saved map |
| `shifting-maze` | Minotaurs hunt teams of runners through a maze whose walls shift; teams find their keys and reach the centre. | a `maze` region and a saved map; needs WorldEdit |
| `pole-duel` | Everyone stands on a pole; bridge with slabs, knock the others off, last one up wins. | a `poles` region and a saved map |
| `paint` | Paint the canvas with a brush: every block you hold is a point, painting over another team's block takes it from them. Most blocks wins. | a `canvas` region and a saved map |
| `king` | Two teams, each with a King. While the King lives, the team respawns; when the King falls, deaths are final. Last team standing wins; at time-up a living King, then more living members, then more kills. | spawns |
| `item-race` | A long scramble in a huge arena: loot the starter chests, then find the match's one random target item and right click a deposit with it. First player or team to hand it in wins; time up means nobody does. Deaths are final, PvP is on. | spawns, loot containers, a `deposit` region (any number, `deposit-…`), a `border` region if the game sets a border, and a saved map |
| `race` | Race round a course of checkpoints to the finish, for one lap or more: on foot, in a boat (`vehicle: boat`) or flying with an elytra from the kit. Skipping checkpoints, using the reset item, landing (`reset-on-landing`) or falling (`reset-drop`) puts a racer back at their last checkpoint, boat and all. Three modes (`mode:`): `race`, where finishers place in the order they finished and the others by how far they got; `elimination`, where the racer in last place is out every time the leader completes a lap (`eliminate-per-lap:` sets how many of the last racers, 1 by default, with at least one always staying in) and which, with `laps: infinite`, goes on until one racer is left, or until `play-seconds` is up, when whoever got furthest wins (only elimination can have infinite laps; a number of laps there needs 2 or more); and `time-trial`, where racers go as often as they like until the time is up, every finish starting them over, and their fastest run counts. Each racer's best run per arena is kept with its split times: at every checkpoint and lap they see how far ahead (green) or behind (red) their personal best they are, and finishing faster tells them it's a new personal best. While racing, an action bar shows each racer their race time, lap time, lap, checkpoint and the split of the last checkpoint, refreshed every other tick (`live-bar: false` turns it off; the text is `race.bar`, or `race.bar-infinite` without a lap limit); a checkpoint, missed or sent-back bar replaces it for two seconds. The HUD texts `%lap%`, `%checkpoint%`, `%place%`, `%race-time%` and `%lap-time%` work in the game's sidebar and boss bar and, with PlaceholderAPI, as `%mg_match_lap%`, `%mg_match_checkpoint%`, `%mg_match_place%`, `%mg_match_race-time%` and `%mg_match_lap-time%` (the times in whole seconds, `m:ss`; the HUD refreshes 4 times a second). Keeps `fastest-lap`, `best-time`, `top-speed` and the fastest time through each section of the course (`section-1`, `section-2`, …) per variant on an arena, and `finishes` and `laps`. A section is the stretch between two gates in a row of a lap: section 1 from the start (or the finish, on later laps) to `checkpoint-1`, section 2 from there to `checkpoint-2`, and the last from the last checkpoint to the finish, so an arena with 3 checkpoints has 4 sections. A section only counts when it was ridden cleanly: being sent back (reset item, missed checkpoint, landing, falling, dying) or teleported during it leaves it out. Optional track points between the checkpoints keep the place live when racers overtake mid-section (see [Race courses](#race-courses)). Everyone hears who takes the lead, begins the final lap and finishes, and `%standings%` shows the race order in the sidebar (see [Race announcements and standings](#race-announcements-and-standings)). See `boat-race.yml` and `elytra-race.yml`. | spawns behind the finish (numbered in grid order: set `spawns: { order: in-order }`, as both example games do, and racers line up from spawn 1), `checkpoint-1`, `checkpoint-2`, … regions in order and a `finish` region; optionally `track-point-<section>-<n>` regions |
| `the-wall` | Teams prepare behind walls; the walls drop and a border closes in. | team spawns, `quarter-1`…`quarter-4`, `fighting` and `border` regions, `wall…` regions and a saved map |

`/mg gametype <id> info` lists a game type's phases, settings and what its arenas need.

### Race courses

A race course is made of regions in the arena: `checkpoint-1`, `checkpoint-2`, … in the order they are ridden, and the
`finish`, which also ends each lap. A lap has a section per gate: section 1 from the start (or the finish) to
`checkpoint-1`, section 2 from there to `checkpoint-2`, and the last from the last checkpoint to the finish.

Racers are ordered (the `%place%` in the HUD, who is out in an elimination race, and how racers who didn't finish place)
by the checkpoints they passed, and of those at the same checkpoint, by who got there first. On a long section that means
the place only changes at the next checkpoint. **Track points** make it change on the way: regions
`track-point-<section>-<n>` along a section, numbered from 1 in the order they are ridden. Of two racers in the same section,
the one who passed more of its track points is ahead, and of those who passed as many, whoever got there first.

Track points are no checkpoints: they give no points, no split times or section times, nothing is said when a racer
passes one, and missing one never sends a racer back. A racer who skips one is counted as having passed it once they pass
the next one, riding back through them gains nothing, and a racer sent back to their last checkpoint has passed none of
its section's track points again. Courses without track points race exactly as before.

Put them where racers can overtake, closer together on bends: the order between two track points is by who passed the
last one first, so they decide how live the place is. For a course with 2 checkpoints (3 sections), select each area
with WorldEdit and run:

```
/mg arena harbor region checkpoint-1 set
/mg arena harbor region checkpoint-2 set
/mg arena harbor region finish set
/mg arena harbor region track-point-1-1 set     (section 1: start to checkpoint-1)
/mg arena harbor region track-point-1-2 set
/mg arena harbor region track-point-2-1 set     (section 2: checkpoint-1 to checkpoint-2)
/mg arena harbor region track-point-3-1 set     (section 3: checkpoint-2 to the finish)
/mg doctor harbor
```

Make track points as wide as the course, like the checkpoints, so nobody rides around them. `/mg doctor` tells you about
a track point without its section and number (`track-point-hairpin`), one in a section the course doesn't have (`track-point-4-1`
with 2 checkpoints) and a number skipped in a section (`track-point-2-1` and `track-point-2-3` without `track-point-2-2`).

### Race announcements and standings

Everyone in a race, racers who are out and spectators too, hears how the others are doing. Which of it is told is the
game setting `announce`, a list of:

| Announcement | Tells everyone | Message |
|---|---|---|
| `lead` | a racer took the lead, once they kept it for 3 seconds; swapping places back and forth within that time says nothing, nor does the first leader right after the start | `race.lead` |
| `final-lap` | a racer began the last lap, with their place and last lap time | `race.final-lap` |
| `laps` | a racer began a lap, with their place and last lap time; also the last one when `final-lap` is left out | `race.lap-started` |
| `finish` | a racer finished, with their place, time and, after the winner, how far behind the winner; without it only the racer is told | `race.finished` |

The default is `announce: [lead, final-lap, finish]`: lap after lap of every racer would fill the chat in a race of many
racers, while the lead and the final lap tell the story. `announce: []` announces nothing; `announce: [lead, laps, final-lap, finish]`
everything. Lap announcements go to everyone but the racer, who gets their own lap message. In a race with `laps: infinite`, which has no
total and so no final lap, `race.lap-started-infinite` and `race.lead-infinite` are used instead. The lead isn't announced in a time
trial, where the fastest run is.

`%standings%` on a sidebar line of its own lists the racers in race order (the order of `%place%`): their place, name in
their colour, then the lap they are on and how far they are from the viewer (green `+` for a racer behind the viewer in the race order, red `-` for one ahead, nothing on the viewer's own line), or their race time
once they finished, or that they are out. Racers who are out come last. It shows at most `standings-lines` racers (default 5),
the viewer's own line always among them, marked: when they are further back, the last line is theirs. A sidebar shows at most 15
lines in all, so keep `standings-lines` and the other lines within that, or the viewer's line may be cut off. Spectators, and racers who are out or finished, see the first racers and their gap to the leader in gray. Gaps are timed like sectors in Formula 1: every checkpoint, finish and track point is a timing point, and the gap is how much later the racer behind reached the furthest timing point both reached, so it changes only as someone passes one. Right after an overtake between two timing points the gap is left out until the racer overtaken reaches the next one, so it never contradicts the order. The lines are the messages `race.standings.racing`, `.finished`, `.out`, `.gap-behind`, `.gap-ahead`, `.gap-leader` and `.own`. `boat-race.yml` and
`elytra-race.yml` show it below the other lines:

```
Time: 2:41
Lap: 3/3
Checkpoint: 1/4
Place: 2/5
Finish closes: 0:48

1. Alex ✔ 2:03.450
» 2. Sam L3 +0:04.200
3. Robin L2 +0:11.950
4. Kim L2 +0:12.300
5. Jo out
```

A time trial has no standings: racers there each ride their own runs, and `%place%` is their fastest.

## Features per phase

Features are set per phase under `features.<phase>` in a game file:

```yaml
features:
  playing:
    kit: { items: [diamond_shovel] }
    break-blocks: { whitelist: [snow_block], instant: true }
    void-kills: {}
```

| Feature | Does |
|---|---|
| `kit` | Gives items, or an inventory saved with `/mg kit save <name>` (see it with `/mg kit preview <name>`) |
| `break-blocks` | Limits what players break, in a phase where the game puts them in survival or creative (adventure can't break blocks): a block breaks if it is on the `whitelist` (when given) and not on the `blacklist` (neither = all, `whitelist: []` = none), optionally `instant`, `drops: false`, and `place: true` to allow placing any block |
| `give-drops` | Replaces what broken blocks drop |
| `projectile-breaks` | Projectiles break the listed blocks |
| `decay-floor` | Blocks crumble shortly after being stepped on |
| `anti-camping` | Breaks the block a player stands on for too long |
| `void-kills` | Kills players below a height |
| `no-damage` | Cancels the listed damage causes |
| `no-hunger` | Keeps hunger full |
| `no-mobs` | Players can't spawn mobs (eggs, mob buckets, breeding, golems) |
| `plot-mobs` | Players' mobs stay inside their team's region (plot) and are limited per plot (`max`, default 10); removed when the match ends |
| `one-hit` | One hit kills |
| `death-items` | What happens to items and XP on death |
| `countdown` | Counts down the last seconds of a timed phase above the hotbar |
| `freeze` | Players can't move |
| `play-area` | Keeps players inside a region: no building, breaking, moving, spreading or explosions across its edge. `region: team` is the region of each team (`plot-N`, `quarter-N`), any other name is one arena region everybody shares (`region: fighting`). `team` can't be a region name. `team-region` is the old name for `region: team` |
| `effects` | Potion effects |

`/mga options [gametype]` shows every option of a game file and of each feature, grouped by section.

## Commands

The main command is `/mg`. Typing any command without its final argument shows what can follow, so you can click your
way through. The tables below give an overview. Where a command takes `<players>`, name one player or use a selector
such as `@a[distance=..10]`; the sender hears one summary for all of them.

**Players**

| Command | |
|---|---|
| `/mg list` | Games you can join |
| `/mg join <game> [variant]` | Join a game |
| `/mg leave` | Leave your match or queue |
| `/mg stats [player] [game] [stat]` | Stats |
| `/mg stats <player> <game> arena <arena>` | Stats on one arena |
| `/mg leaderboard <game> [stat] [variant]` | Leaderboard |
| `/mg leaderboard <game> <stat> arena <arena> [variant]` | Leaderboard of one arena |
| `/mg party invite\|accept\|leave\|kick\|disband\|list` | Parties |
| `/mg night join\|leave\|standings` | Game nights |
| `/mg schedule join` | Join the game a schedule just opened |

**Staff**

| Command | Rank |
|---|---|
| `/mg match list`, `/mg match <match> info\|kick <players>` · `/mga leave <players>` (out of whatever match they are in) | helper |
| `/mg match <match> start\|end\|phase <phase>\|pause\|resume\|stop\|add <players>` | mod |
| `/mg start` (start your match, or the first one waiting, without waiting for more players) | mod |
| `/mga ban <players> [scope] [length] [reason...]` · `/mga unban <players> [scope]` (also an offline name) · `/mga bans [player]`; see [Bans](#bans) | ban (mod) |
| `/mg schedule list` · `/mg schedule now\|next <schedule> [game] [variant]`, `start\|skip\|cancel\|pause\|resume <schedule>` | helper · mod |
| `/mg night start <night>`, `begin`, `next`, `skip`, `pause`, `resume`, `end`, `add <players>` (a selector passes staff over), `team <players> <team>`, `kick <players>` | host |
| `/mg arena list\|create <id>` · `/mg arena <arena> info\|tp\|spawn\|region\|map` | admin |
| `/mg game list\|create <id> <gametype> <arena>` · `/mg game <game> info\|set\|unset\|add\|remove\|variant\|delete` | admin |
| `/mg gametype list\|<id> info` · `/mga options [gametype]` | admin |
| `/mg kit list\|save <name>\|delete <name>` · `/mg kit preview <name>` (look without taking) · `/mg kit get <name>` (into an empty inventory, to change and save again) | admin |
| `/mg night list\|info\|create\|delete\|edit` | admin |
| `/mg schedule info\|create <id> <game> <when>\|delete\|edit` | admin |
| `/mg lobby set\|tp` · `/mg config info\|set\|unset\|add\|remove <key> [value]` | admin |
| `add <key> <value>` and `remove <key> <value>` after any `set`/`unset` (config, arena, game, variant, night and schedule `edit`) change one entry of a list, so a long list never has to fit in one command | admin |
| `/mga messages set <key> <text>\|unset <key>\|info <key>` (any message, `prefix` included; `unset` goes back to the bundled text) | admin |
| `/mga player <player> snapshot [restore]` | admin |
| `/mg join <game> <players> [variant]` · `/mg leave <players>` (helper) · `/mg schedule join <schedule> <players>` · `/mg reload` · `/mg doctor [game\|arena]` · `/mg debug` | admin |

Where a command takes players (`join`, `leave`, `schedule join`, `match <match> add\|kick`, `night add\|kick\|team`), a
name picks one player and a selector such as `@a` or `@a[distance=..30]` picks several. Commands that add players pass
over staff (`minigami.helper` or `minigami.host`) a selector picks, so `@a` doesn't bring in the host or the admins;
add one by name to bring them in.

## Troubleshooting: `/mg doctor`

A game only plays in the arenas listed by it that are set up for it. An arena that isn't is left out (no error, since it
may still be being set up), and `/mg doctor` says why:

- `/mg doctor`: every game, whether it is ready, and what keeps it out of its arenas; also files that didn't load.
- `/mg doctor <game>`: one game and its variants. `/mg doctor <arena>`: one arena, for every game that lists it.

Each line names the arena, the game, the reason and, when a command fixes it, that command (click to fill it in), e.g.
`example can't host the-wall: missing region quarter-3 (/mg arena example region quarter-3 set)`.

| Reason | Fix |
|---|---|
| no spawns | `/mg arena <arena> spawn add` |
| missing region the game needs | `/mg arena <arena> region <region> set` |
| no region of a group (e.g. `wall`, met by `wall-1` or `wall-north`) | `/mg arena <arena> region <group>-1 set` |
| missing region per team (e.g. `quarter-1` up to `quarter-4`) | `/mg arena <arena> region <region> set` |
| changes blocks but no saved map | `/mg arena <arena> map save` |
| changes blocks but WorldEdit isn't installed | install WorldEdit or FastAsyncWorldEdit |
| fewer spawns than teams (a warning: teams share spawns) | `/mg arena <arena> spawn add` |
| spawns tagged for no team or role, such as an old team id (a warning: they are no team's own) | `/mg arena <arena> spawn list`, then `spawn remove <number>` and `spawn add <team>` |
| race: a checkpoint without its number, or a number skipped | `/mg arena <arena> region checkpoint-<n> set` (and `remove` the wrongly named one) |
| race: a track point without its section and number, in a section the course doesn't have, or a number skipped in its section | `/mg arena <arena> region track-point-<section>-<n> set` (and `remove` the wrongly named one); see [Race courses](#race-courses) |

When a join fails, players hear whether the game is busy (all its arenas are in use), not ready (no arena is set up for
it) or can't be played (its file didn't load); staff with `minigami.admin` also get the reasons. Startup and
`/mg reload` log the findings to the console, each only once until it changes.

## Permissions

| Permission | Default | Gives |
|---|---|---|
| `minigami.admin` | op | Set up arenas, games, kits and config, reload, restore players; includes `mod` |
| `minigami.mod` | op | Start, stop and change matches, run game nights; includes `helper`, `host` and `ban` |
| `minigami.helper` | op | List and inspect matches, kick players from matches and game nights |
| `minigami.host` | op | Run game nights |
| `minigami.ban` | op | Ban players with `/mga ban`, `/mga unban` and `/mga bans` |
| `minigami.play.<game>` | everyone (`minigami.play.*`) | Join that game |
| `minigami.night.join.<night>` | everyone (`minigami.night.join`) | Join that game night and hear when it opens |
| `minigami.schedule.join.<schedule>` | everyone (`minigami.schedule.join`) | Hear and join that schedule's games, whatever `minigami.play.<game>` says |

To keep one schedule or night for a rank, set its own permission to false for everyone and true for that rank,
for instance `minigami.schedule.join.hour-game-solo`.

## Configuration files

```
plugins/MiniGami/
├── config.yml              lobby, team palette, name tags, HUD (sidebar, boss bar, titles, sounds), match start timer, parties, leaderboards
├── messages/en.yml         every message players see (MiniMessage)
├── arenas/<id>/arena.yml   world, spawns, regions, waiting spot (+ saved map)
├── games/<id>.yml          one file per game, with its variants
├── gamenights/<id>.yml     game night playlists
├── schedules/<id>.yml      scheduled games and their rewards
├── kits/                   inventories saved with /mg kit save
└── stats.db                stats (SQLite)
```

The file name is the id. Files are checked on load, and problems name the file and key. `/mg config info` lists every
game, arena, night and schedule with its status. `/mg reload` applies changes, and running matches keep their old
settings until they end.

Every message can also be changed in game: `/mga messages set prefix <gold>[Games]</gold>` (MiniMessage or `&` colour codes),
`/mga messages info <key>` shows the text as written and as players see it, and `/mga messages unset <key>` brings back the
bundled text. Keys complete as you type. The file keeps its comments, and the messages reload at once.

When you update MiniGami, texts you never edited follow the new wording: a text in `messages/en.yml` that still is one an earlier
version shipped is replaced by the new default on startup or reload (the log says how many). Texts you changed are kept; if one
uses a `%placeholder%` its default no longer has, the log warns about it. A text you set to exactly an old default counts as
unedited, so change it a little, or set it again after an update, if you want to pin it.

The example files are only written on the first start, when their folder doesn't exist yet. After that they are yours
to change or delete.

### Teams and colours

Games with `teams:` hand out the teams of `team-palette` in `config.yml`, in its order: a match with two teams plays red
against blue. Each entry is a team id and its colour; the id tags spawns (`/mg arena <arena> spawn add <team>`) and names
the team's text in `messages/en.yml` (`team.<id>`). The default is the 16 dye colours:

```yaml
team-palette:
  red: red_dye
  blue: blue_dye
  green: green_dye
  yellow: yellow_dye
  light_blue: light_blue_dye
  magenta: magenta_dye
  # ... white, gray, orange, lime, pink, light_gray, brown, purple, cyan, black
```

A colour, here and for a role's `color:`, is written as `#rrggbb`, as a text colour (`red`, `dark_blue`, the same as
`<red>` in MiniMessage), as a dye (`red_dye`, `light_blue_dye`), or as a dye's name that is no text colour (`light_blue`,
`lime`). Bare `red`, `blue`, `green`, `yellow`, `white`, `gray` and `black` are the text colours, which look different
from the dyes of the same name. Team names, chat and the sidebar show a team in exactly its colour. The glow and the
vanilla name above the head only know the 16 text colours, so they show the nearest one no other team of the match has.

A palette has 2 to 16 teams, each id once, in lower case letters, digits, dashes and underscores. Yours replaces the
default as a whole, so it can also be shorter: no game then makes more teams than it has. A new id needs a name:
`/mga messages set team.navy Navy`. Leave colour tags out of team names; the name takes the team's colour. Startup and
`/mg reload` log a warning for a team without a name, a name that sets its own colour, and two teams with the same
nearest dye.

**Upgrading from 1.7 or earlier.** Teams 1 to 4 keep their ids (`red`, `blue`, `green`, `yellow`); green is now the green dye,
darker than before. Teams 5 to 16 are new ids: `aqua`, `light_purple`, `gold`, `dark_green`, `dark_blue`, `dark_aqua`,
`dark_purple`, `dark_gray` and `dark_red` are gone (`white`, `gray` and `black` stay, in the dye colours). So:

- Spawns tagged for an old id are no team's own any more. `/mg doctor` lists the arenas that have them; tag them again.
  Arenas with untagged spawns, or tagged only for teams 1 to 4 and roles, need nothing.
- If your `messages/en.yml` still has team names with a colour tag (`team.red: "<red>Red"`), the name keeps that
  colour. Remove the tag to get the team's colour; the log warns about each one (with the old file, about red, blue,
  green, yellow, white, gray and black). The old `team.aqua` and the like can go.
- To keep the old teams, set them as your palette (their names are still in a `messages/en.yml` from before). Their text
  colours are no dye's, so Domination's points and Shifting Maze's key wool show no team colour with them:

  ```yaml
  team-palette: { red: red, blue: blue, green: green, yellow: yellow, aqua: aqua, light_purple: light_purple, gold: gold,
    white: white, dark_green: dark_green, dark_blue: dark_blue, dark_aqua: dark_aqua, dark_purple: dark_purple, gray: gray,
    dark_gray: dark_gray, black: black, dark_red: dark_red }
  ```

### Spawns

A game's `spawns:` section says where players start and come back:

```yaml
spawns:
  mode: arena          # arena | random; left out: the arena's spawns, or random places if it has none and the game type allows
  teams: together      # together (default): a team shares one spawn | spread: every player takes the next one
  order: random        # random (default): any spawn | in-order: from spawn 1 on, for a starting grid
  respawn: spawns      # spawns (default) | highest-floor
```

A spawn's number is its place in the arena's list: `/mg arena <arena> spawn list` (also in `info`) shows them as 1, 2, 3, ...
in the order they were added. `spawn add` appends to the end, and `spawn remove <number>` renumbers those after it, so to
reorder a grid, remove and re-add the spawns from the one that moves on. With `order: in-order`, players take the spawns not
tagged for a team from spawn 1 on, so fewer players than spawns fill the front of the grid. Who stands where stays random, so
nobody is always on pole. Teams keep their own tagged spawns, `teams: together` still puts a team on one spawn (the teams take
spawns 1, 2, ... in random order), and `respawn` is unchanged: coming back is not part of the grid.

### Time of day

A game or variant can set the time of day its players see, like `/ptime`. Only their own view changes, never the
world's time, so an arena can share its world with survival:

```yaml
daytime: night                                                  # always night
# daytime: [day, noon, sunset, night, midnight, 6000, 18000]   # or one of these, rolled per match
```

A value is a name or ticks from 0 to 23999. The names are vanilla's `/time set` names (`day` 1000, `noon` 6000,
`night` 13000, `midnight` 18000) and Bedrock's `sunrise` (23000) and `sunset` (12000). With a list, each match rolls one,
and all its players see the same. The time stands still for the whole match. Left out, players see the world's time;
`daytime: []` does the same, so a variant can turn off a time its game sets. Edit it in game with
`/mg game <game> set daytime night`, per variant with `/mg game <game> variant <variant> set daytime midnight`, or `add` and
`remove` single entries of a list. Names complete as you type.

Players see it from the moment the match takes them over: when they join, if they wait in the lobby or the arena, or
when play starts, if they wait in place. They keep it through deaths and while they spectate. Whichever way they leave
(the match ends, they leave, are kicked or quit, a game night moves them on, or the server stops), they get back the
view they had, also a personal time another plugin such as Essentials set for them.

### Name tags

During a match MiniGami shows its own name above each player's head, in exactly the team colour (the vanilla tag only
knows the 16 text colours). It looks like the vanilla one: a dark background, faint through walls, dimmed and only seen
up close while the player sneaks. Who sees it follows the game's `name-tags:` setting (`everyone`, `teammates` or
`nobody`, a role can set its own; as in vanilla, `teammates` hides a tag from the match's other teams, not from players
outside the match), and as in vanilla an invisible player's tag shows only to their team and to players in
spectator mode. Nobody sees their own. The tags are text displays riding the players, never saved with the world, so
a crash or restart leaves none behind. The vanilla tag is hidden while a match runs and comes back after it.

```yaml
# config.yml
player-colours:
  name-tag: true   # false: no tags of our own; the vanilla tag shows in the nearest of the 16 colours, as in 1.7
```

Turn it off when another plugin draws the names above heads. Things to know:

- **TAB.** TAB's name tag feature (`scoreboard-teams` in TAB's `config.yml`) puts every player in TAB's own teams and keeps
  other plugins' teams out, so the vanilla tag shows again next to ours and `teammates` no longer hides tags from the
  match's other teams. Turn it off for players in a match with its `disable-condition`, for example by the arena worlds, or by
  MiniGami's `%mg_match_game%`, which is empty outside a match (TAB conditions take PlaceholderAPI placeholders, and
  `%placeholder%!=` means "not empty"):

  ```yaml
  # plugins/TAB/config.yml
  scoreboard-teams:
    enabled: true
    disable-condition: '%mg_match_game%!='   # or '%world%=arena_world'
  ```

  See TAB's wiki, [Nametags](https://github.com/NEZNAMY/TAB/wiki/Feature-guide:-Nametags) (`disable-condition`) and
  [Conditional placeholders](https://github.com/NEZNAMY/TAB/wiki/Feature-guide:-Conditional-placeholders) (operators,
  `;` for and, `|` for or).
- **Tracking range.** A player is seen as far as `entity-tracking-range.players` in `spigot.yml`, a tag as far as
  `entity-tracking-range.display` (both 128 by default), and a player carrying a tag is sent to others as far as the larger
  of the two. Keep `display` at or below `players` if you lowered `players`.
- **Teleports to another world.** A player with something riding them can't be teleported to another world. MiniGami
  takes the tag off first when it moves a player, but another plugin that sends a match player to another world during the
  match is refused. `MiniGamiPlayers.isInMatch` tells such a plugin who is in a match.

### Tab list and chat names

```yaml
# config.yml
player-colours:
  tab-list: true   # the name in the tab list, in exactly the team colour; false: left alone
  chat: true       # the display name, which chat plugins show, in exactly the team colour; false: left alone
```

During a match, a player in a team gets their tab list name and their display name in the team's exact colour. The text is
their display name as it is when the match first changes it, so a nickname from another plugin carries over; the colours it
had are removed and the rest of its styling (bold, italics) stays. The colour follows the team when it changes (a role
switch, coming back after a quit, a team formed later), and stays while the player is out and watching, as the vanilla team
colour does. When the player leaves, the match ends or the server stops the match, they get back exactly what they had. A
name another plugin sets during the match, such as `/nick`, is left alone when the match ends.

Turn a part off when another plugin owns it. Things to know:

- **TAB.** TAB's `tablist-name-formatting` feature sets the tab list name itself and would replace ours. Turn it off for match
  players with its `disable-condition` in TAB's `config.yml` (the default is `'%world%=disabledworld'`), for example
  `'%mg_match_game%!='`, or set `player-colours.tab-list: false` and let TAB colour the tab list. See TAB's wiki,
  [Tablist name formatting](https://github.com/NEZNAMY/TAB/wiki/Feature-guide:-Tablist-name-formatting).
- **Chat plugins.** MiniGami sets the player's display name; a chat plugin shows it if its format uses it, such as
  `{DISPLAYNAME}` in EssentialsChat's `format` in its `config.yml`. A format that uses the real name (`{USERNAME}`, `%player_name%`)
  ignores it: use the display name there, or `%mg_match_team-colour%` (below) in front of the name, or set `chat: false`.
- **Essentials nicknames.** Essentials sets the display name and tab list name on join and `/nick`. Both are given back to
  what they were when the match ends; a `/nick` during the match is kept.
- Vanilla death messages, the glow outline and the vanilla name above the head (with `name-tag: false`) are built from the
  scoreboard team and keep the nearest of the 16 legacy colours.
- **Other scoreboards.** The vanilla tag is hidden through the match's scoreboard teams, which MiniGami also puts on the
  boards it shows (its own sidebar and boards claimed through its API). A viewer that another plugin gave a scoreboard of
  its own sees the vanilla tag under ours.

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

Run it with `/mg night start <id>`, then `begin` and `next`. Players join with `/mg night join`; `add <player>` signs up
one player whatever their permission; `add @a` (any selector, such as `@a[distance=..30]`) signs up those it picks who
may join, except staff (`minigami.helper` or `minigami.host`), who join themselves or are added by name.

The night does not end by itself. After the last game (played or skipped) the players stay in the night's lobby, protected as
between games, with the standings on their sidebar, and everyone hears the standings and that the host will close the
night; the hosts are told to use `/mg night end`. Until then `next`, `begin`, `skip` and `team` only point the host to `end`,
and nobody can join or be added any more (players already in can still `leave`, be kicked, or look at `standings`).
`/mg night end` then reports the final standings, saves the night, disbands the parties that were its teams and gives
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

Change the games one at a time with `/mg schedule edit <schedule> add games spleef` (or `add games { game: spleef, variant: decay }`)
and `remove games spleef`; tab completion offers the games, and for `remove` the entries the list has. `add` and `remove`
work the same on every list setting.

A reward is an `item` (with an `amount`), a `command` (run from the console, `%player%` is the winner; it needs a `name`)
or a `saved` item: one saved with `/mga loot save <name>`, for what `item` can't describe, such as a crate key or an item
with its own name and enchantments. A saved item takes an `amount` and a `name` too, is given as it is when the reward is
won, and a name with no saved item is a config problem. Items that don't fit in the inventory drop at the winner's feet.

Each place draws at most one reward. Chances are percentages, and whatever is left over to 100% wins nothing. Players
who leave early win nothing. The last place always draws from `taking-part`, even when it has a list of its own, unless
everyone shares one place. With `draw: team` (the default) a team shares one draw, so its members all win the same;
with `draw: player` each member draws their own.

Staff steer schedules by hand (all mod commands, under `/mg schedule`):

| Command | |
|---|---|
| `next <schedule> [game] [variant]` | Open this game at the next time, once, instead of the schedule's own pick; it may be any game. Without a game, go back to the schedule's own turns. |
| `now <schedule> [game] [variant]` | Open its next game (or the one given) right now, however few players are online (`min-online` and the game's minimum players don't apply); only busy arenas stop it. Its times stay as they are. |
| `start <schedule>` | Start the game it opened now, however few players joined. Without this, a call that closes with too few players is called off. |
| `skip <schedule>` | Its next time opens nothing. `resume` takes that back. |
| `cancel <schedule>` | Call off the game it opened that hasn't started yet. |
| `pause` / `resume <schedule>` | Stop and restart opening games, until the server restarts. |

Any waiting match, scheduled or not, also starts with `/mg match <match> start` or `/mg start`.

## Stats and placeholders

MiniGami keeps `wins`, `played`, `kills` and `deaths` per game and per variant, and games keep their own, such as a race's
fastest lap. Check them with `/mg stats` and `/mg leaderboard`. A stat that keeps a best, such as a time or a top speed,
keeps the best ever rather than adding up, and its leaderboard ranks it the right way round (the lowest time first).
Every stat is kept per arena too: add `arena <arena>` to either command.

Some stats only mean something on one course: one arena, played in one variant of the game. A race's `fastest-lap`,
`best-time`, `top-speed` and section times are such stats: a time trial's run of one lap is no race of three laps, and an
elimination race is ridden differently again, so they are kept per variant on each arena and never added up over variants.
`/mg stats` shows them under the game with a line per arena and variant the player raced (their record there and those
stats; click a line for everything on that arena). `/mg stats <player> <game> arena <arena>` shows the record there, then
a group per variant with its times and its sections on one line:

```
 Race 4 played, 1 won
   best race time: 1:35.000
   fastest lap: 0:30.500
   top speed (blocks/s): 21.40
   section 1: 0:12.300 | section 2: 0:09.150 | section 3: 0:08.700
 Time trial 6 played, 2 won
   ...
```

Their leaderboards need an arena, and the game itself counts as a variant of its own there:
`/mg leaderboard boat-race fastest-lap arena harbor` is the race's own board, `/mg leaderboard boat-race section-2 arena
harbor time-trial` the time trial's. They have no boards over the game, an arena's variants added up, a week or a month,
and can't be changed with `/mg stats add|set`. Amounts stored over the whole game before an update that made a stat kept
per course stay in the database, but are no longer shown.

With PlaceholderAPI installed:

| Placeholder | |
|---|---|
| `%mg_stat_<game>[_<variant>]_<stat>%` | The viewer's own amount |
| `%mg_weekly_stat_<game>[_<variant>]_<stat>%` / `%mg_monthly_stat_…%` | The viewer's own amount this week (from Monday) / this month |
| `%mg_top_<game>[_<variant>]_<stat>_<place>_name%` / `…_value%` | A place on the leaderboard |
| `%mg_weekly_top_<game>[_<variant>]_<stat>_<place>_name%` / `…_value%` | A place on the leaderboard of this week (from Monday), in the server's time |
| `%mg_monthly_top_<game>[_<variant>]_<stat>_<place>_name%` / `…_value%` | A place on the leaderboard of this month |
| `%mg_arena_<arena>_stat_…%` / `%mg_arena_<arena>_top_…%` | As above, on that arena only, of all time |
| `%mg_match_<value>%` | A value of the viewer's match, such as `%mg_match_time%` |
| `%mg_match_team-colour%` | The colour of the viewer's team as `#rrggbb`, empty outside a team, for plugins that colour text themselves |
| `%mg_match_<role>%` / `%mg_match_<role>-out%` | Members of a role of the game who are alive / out, such as `%mg_match_hider%` and `%mg_match_hider-out%` |
| `%mg_night_<value>%` | A value of the running game night, such as `%mg_night_place%` |

Without a variant, all of a game's variants are added up. A stat kept per course, such as a race's times, only works in
the `%mg_arena_<arena>_…%` forms (the others stay as typed), and there it is never added up: without a variant it is the
game itself, with one that variant. Section times are the stats `section-<n>`, such as:

| Placeholder | |
|---|---|
| `%mg_arena_harbor_stat_boat-race_section-2%` | The viewer's fastest time through section 2 of `harbor` in the race itself |
| `%mg_arena_harbor_stat_boat-race_time-trial_section-2%` | The same in the `time-trial` variant |
| `%mg_arena_harbor_top_boat-race_section-1_1_name%` / `…_value%` | Who is fastest through section 1, and their time |
| `%mg_arena_harbor_top_boat-race_time-trial_best-time_1_value%` | The best time-trial run on `harbor` |
 `/mga placeholders <game>` lists the ones that exist for a game.

## Bans

`/mga ban <players> [scope] [length] [reason...]` keeps players out of part of the server, for a length like `30m`, `2h`,
`7d` or `1d12h`, or for good without one. The scope is `all` (everything below), `nights` (game nights and the games
schedules open), `game:<game>` (one game), or one another plugin registered, such as `koth`; without a scope the ban is
from `all`. The reason is free text after the scope or length, e.g. `/mga ban Steve game:spleef 7d griefing`. Banning again
in a scope replaces the ban there. `/mga unban <player> [scope]` lifts one scope or all of a player's bans, also of a player
who is offline, and `/mga bans [player]` lists the bans that have not ended.

A banned player can't join by any way in, a party, a game night, a schedule's call or staff adding them, and hears the
time left and the reason; a party leader hears it for their members. A player who is in a match or night the ban covers
is taken out at once, or when they log in if they were offline.

## For plugin developers

MiniGami saves a player's own state (inventory, health, location) when it takes them over and gives it back
afterwards. A player is **in a match** from the moment MiniGami takes them over, until their own state is back: waiting
for a match (also in place), playing, eliminated, spectating, and the whole of a game night including the breaks
between games. Anything you give a player in that span is lost, so check first or wait for the leave event.

Depend on the api (`compileOnly("io.github.tst-038:minigami-api:<version>")`; every release is on
[GitHub Packages](https://github.com/tst-038?tab=packages&repo_name=MiniGami), add
`maven("https://maven.pkg.github.com/tst-038/MiniGami")` with a GitHub token that can read packages) and list
it in your `paper-plugin.yml` under `dependencies: server: MiniGami: { load: BEFORE, required: false, join-classpath: true }`
(`join-classpath` lets your plugin see MiniGami's classes; or `softdepend: [MiniGami]` in `plugin.yml`), and guard your
code for it being absent. The types are in `io.github.tst_038.minigami.api.presence`:

- `MiniGamiPlayers`, a Bukkit service: `isInMatch(UUID)`
- `MiniGamiPlayerJoinEvent`: MiniGami took the player over (once, even when a game night moves them between games)
- `MiniGamiPlayerLeaveEvent`: the player has their own state back, so it is safe to give items here; fired exactly
  once per join, also when a match is stopped, a player is kicked, or the plugin is disabled. Players who quit for good get it
  during their quit. A player who quit with time to rejoin still counts as in the match (rejoining is not a new
  join); the event fires when their time runs out or the match ends, usually while they are offline, so
  `getPlayer()` is empty and you should use `getPlayerId()`.

```java
var players = getServer().getServicesManager().load(MiniGamiPlayers.class); // null without MiniGami

// Don't pick players who are in a match
var candidates = getServer().getOnlinePlayers().stream()
        .filter(p -> players == null || !players.isInMatch(p.getUniqueId())).toList();

// Hold a reward until the player is out
@EventHandler
public void onLeave(MiniGamiPlayerLeaveEvent event) {
    event.getPlayer().ifPresent(player -> giveHeldReward(player));
}
```

Both events run synchronously on the server thread. After a server crash, the saved state is given back at the
player's next login without a leave event, since no join was seen since the restart.

### Rewards

To read the same `saved:` items in your own config, the `io.github.tst_038.minigami.api.loot` package has
`MiniGamiSavedItems`, another Bukkit service: `find(name)` gives a copy of the item saved with `/mga loot save <name>`,
`has(name)` whether there is one. Items can be saved and deleted while the server runs, so look one up when you need it.
`save(name, item)` saves one of an item the way `/mga loot save` does, replacing one of that name (names are lower-case letters,
digits, `_` and `-`, see `isValidName`); it can be found at once, and the returned future completes, off the server thread,
once its file is written. Prefix the names with your plugin's, as they share one folder with every other saved item.
`io.github.tst_038.minigami.api.reward.RewardReader` reads reward entries (`{ saved: crate-key }`, `{ item: diamond }`,
`{ command: ..., name: ... }`) into `Reward`s you can `give(player)`, which throws a `RewardFailedException` when it
couldn't be given (a saved item since deleted, a command that failed); create it with the service:
`new RewardReader(getServer().getServicesManager().load(MiniGamiSavedItems.class))`.
`io.github.tst_038.minigami.api.item.ItemLook` reads how an item looks from the keys next to it, `glow: true` (the
enchantment glint without an enchantment, `false` hides it), `item-model: <key>` (another item's model or one from a
resource pack, such as `myserver:ruby`) and `custom-model-data: <number>`, and `applyTo(item)` puts it on a stack, on
top of a saved item too. Loot table items and saved items take the same keys.

### Keeping stats outside matches

`MiniGamiStats`, a Bukkit service in `io.github.tst_038.minigami.api.stat` (a stat is
`io.github.tst_038.minigami.core.stat.Stat`), lets your plugin keep stats that show up in MiniGami's stats commands,
leaderboards (all time, weekly and monthly) and `%mg_...%` placeholders. Pick a game id no MiniGami game uses (lower
case letters, digits and dashes) and call it from the server thread. Amounts are added as of today, negative ones take
away, and `played` and `wins` are MiniGami's own and refused, as are stats kept per course (`Stat.perCourse()`), since these
amounts have no arena or variant. Storing happens in the background and failures are
logged by MiniGami. Profiles of players who are online and the leaderboards load the change again on the next server tick, in the background.

Give each stat a display name in MiniGami's `messages/en.yml`, as `stats.name.<stat>` (`seconds-on-hill` in the
example below). Games that were removed from the configuration but still have stored stats appear in `/mg stats`.

```java
var stats = getServer().getServicesManager().load(MiniGamiStats.class); // null without MiniGami
if (stats != null) {
    stats.add("koth", Map.of(player.getUniqueId(), Map.of(new Stat("seconds-on-hill"), 1L)));
}
```

### Setting up regions

`MiniGamiSetup`, a Bukkit service in `io.github.tst_038.minigami.api.setup`, gives your plugin the tools MiniGami's
arena commands use, for regions you keep in your own config: `selection(player, id)` is the box around the player's WorldEdit
selection as a `Region` (empty without WorldEdit, `hasWorldEdit()` tells it from nothing being selected), `select(player, region)`
makes a region their selection, and `show(player, region)` outlines it in particles for them alone for a few seconds. Write
what you save with `Region.toConfig()` and `ConfigLocations.write(location)`; they read back with `Region.read` and `ConfigLocations.read`.
`ConfigFiles.update(path, change)`, in `io.github.tst_038.minigami.api.config`, changes a YAML file the way MiniGami's own commands
do: it keeps the comments, writes through a temp file and makes one change at a time. It is blocking IO, so run it off the server thread.
`DyedBlocks.scan(region, DyedBlocks.DYED)` (or `DyedBlocks.GLASS`, or any `Predicate<Material>`), in `io.github.tst_038.minigami.api.region`,
remembers a region's dyeable blocks once; `paint(DyeColor)` colours those, keeping their facing, and `restore()` puts them back as they were. Use it on the server thread.

```java
var setup = getServer().getServicesManager().load(MiniGamiSetup.class); // null without MiniGami
setup.selection(player, "hill").ifPresentOrElse(hill -> {
    getConfig().set("hill", hill.toConfig());
    getConfig().set("spawn", ConfigLocations.write(player.getLocation()));
    saveConfig();
    setup.show(player, hill);
}, () -> player.sendMessage(setup.hasWorldEdit() ? "Select the hill first." : "Install WorldEdit."));
```

### Commands that edit your files

`io.github.tst_038.minigami.api.config` and `api.command` give your plugin the `set`/`unset`/`add`/`remove`/`info` commands MiniGami has,
for its own config and messages, so admins set everything up in game the same way everywhere:

- `FileEditor(folder, messages, fileIo, serverThread, reload, logger)` is the one write path: `edit(sender, file, change, check)`
  changes the file off the server thread, runs your loader's `check` on the server thread, and writes it (comments kept) only
  when it has no problems; `editAndReload(...)` then tells the sender and calls your reload. A change throws
  `FileEditor.Refusal(messageKey, tags...)` to refuse with a message of yours, or `IllegalArgumentException` to show a problem.
  `set(sender, file, key, text, check)` reads the text as YAML (`5`, `[a, b]`, `{ y: 0 }`, quotes for text, `here` for the
  player's location), makes a single value a list of one where your loader wants a list, and `unset` takes a key out.
  `add(sender, file, key, text, check)` puts one value at the end of a key's list (starting it if missing) and `remove` takes the
  first entry matching the text off it, so lists longer than a chat line can be edited.
- `EditableFile(fileEditor, "config.yml", check)` is one file to edit by command; hand it each load with
  `loaded(config, YamlFiles.keys(config, reader), problems)` so keys and values complete from what your `ConfigReader` asked for.
- `MessageEditor(fileEditor, messages, "messages/en.yml", bundled)` sets, unsets and shows texts of your messages file; only keys
  it has can be set.
- `EditCommands.config("config", file, "/myplugin config set ")` and `EditCommands.messages("messages", messageEditor,
  "/myplugin messages set ")` are the Brigadier nodes; add your permission with `.requires(...)`. `EditCommands.set`/`unset`/`add`/`remove`
  build the bare nodes for files of your own kind.

The texts these send (`edit.set`, `edit.invalid`, `info.value`, `edit.message-set`, ...) come with the api, in
`api-messages.yml` next to `Messages`, so your messages file needs none of them; put a key in it only to word that text
differently, with the same placeholders. `%prefix%` is your own prefix.

```java
var files = new FileEditor(getDataPath(), messages, task -> getServer().getAsyncScheduler().runNow(this, t -> task.run()),
        task -> getServer().getGlobalRegionScheduler().execute(this, task), this::reload, getLogger());
var config = new EditableFile(files, "config.yml", yaml -> MyConfigLoader.load(yaml).problems());
commands.then(EditCommands.config("config", config, "/myplugin config set ").requires(admin))
        .then(EditCommands.messages("messages", new MessageEditor(files, messages, "messages/en.yml", bundled),
                "/myplugin messages set ").requires(admin));
```

### Commands that act on several players

`PlayerTargets` in `io.github.tst_038.minigami.api.command` gives your commands MiniGami's way with players: take the
argument from `PlayerTargets.argument()` (a name or a selector), read it with `PlayerTargets.resolve(context, name)`, and
act with `PlayerTargets.each(messages, sender, players, action, noneKey, summaryKey, tags...)`. The action does it for one
player and tells the audience it is given how it went; with one player that is the sender, with several it is silent and the
sender hears `summaryKey` once, with `%count%` and `%total%`. With none, the sender hears `noneKey`.

### Bans

`MiniGamiBans`, a Bukkit service in `io.github.tst_038.minigami.api.ban`, shares the bans of [`/mga ban`](#bans) with your
plugin. `register(plugin, scope)` adds a scope players can be banned from (lower-case letters, digits, `_` and `-`; not
`all` or `nights`); register it when your plugin enables, and it goes when your plugin is disabled. `ban(player, scope)`
is the ban that keeps the player out of that scope, a ban from `all` too, or empty; it reads memory, so check it on
every way into your activity. `bans()` lists those that have not ended. `ban(...)` and `unban(player, scope)` change bans
and return futures that complete on the server thread once storage has them. `MiniGamiPlayerBannedEvent` fires on the
server thread when a ban is made; `getBan().covers(scope)` says whether it is one for you, so take the player out then.

```java
var bans = getServer().getServicesManager().load(MiniGamiBans.class); // null without MiniGami
bans.register(this, "koth");

// On each way in
var ban = bans.ban(player.getUniqueId(), "koth");
if (ban.isPresent()) {
    player.sendMessage("Banned from KOTH: " + ban.get().reason().orElse("no reason"));
    return;
}

@EventHandler
public void onBanned(MiniGamiPlayerBannedEvent event) {
    if (event.getBan().covers("koth")) {
        event.getPlayer().ifPresent(this::sendOut);
    }
}
```

### Showing a sidebar

MiniGami's matches and game nights set players' scoreboards too, so don't call `player.setScoreboard` for a sidebar of your own:
the boards would overwrite each other and give back stale ones. `MiniGamiBoards`, a Bukkit service in
`io.github.tst_038.minigami.api.board`, owns it. `claim(plugin, player, board, priority)` shows your board and returns a
`BoardClaim`; `release()` gives it up. A player sees the claim with the highest `BoardPriority` (`MATCH`, `NIGHT`, then
`PLUGIN`, the one to use), of equal ones the latest. When a claim is released the next one shows, and when none is left the
player gets the board they had before the first claim. A player's claims are dropped when they quit and a plugin's when it is
disabled. Call it on the server thread.

```java
var boards = getServer().getServicesManager().load(MiniGamiBoards.class); // null without MiniGami
var claim = boards.claim(this, player, myBoard, BoardPriority.PLUGIN);
// ... later, when the player leaves your area:
claim.release();
```

### Menus

`io.github.tst_038.minigami.api.menu` makes paged chest menus, such as a shop. A `Menu` is always a double chest: the top
five rows hold your items (45 a page), the bottom row is the bar, with a previous-page arrow in its first slot and a
next-page arrow in its last, each only where there is a page to go to, and an item of yours in the middle. Implement
`MenuContent`: the `title()`, the `items()`, the `centre()` item, the two arrows for a page (counted from 0) and the
page count, and optionally a `filler()` for the rest of the bar and `clickEmpty` for clicks on empty slots. You word
everything, page numbers included. A `MenuItem` has an icon, a click handler that gets a `MenuClick` (player, click
type, menu and `Place`), and optionally a `Place` (page and slot 0-44); items without one fill the next free slot.
`Menu.open(player, content)` opens it, `refresh()` asks the content again and redraws it in place (after a purchase,
say), `page(n)` turns the page, and `Menu.of(player)` finds the menu a player has open. MiniGami cancels every click
and drag in a menu, shift-clicks from the player's own inventory too, and hands the clicks on, so menus need MiniGami
enabled. Use them on the server thread.

```java
Menu.open(player, new MenuContent() {
    public Component title() { return Component.text("Shop"); }
    public List<MenuItem> items() { return List.of(MenuItem.of(ItemStack.of(Material.DIAMOND), click -> buy(click.player()))); }
    public Optional<MenuItem> centre() { return Optional.empty(); }
    public ItemStack previous(int page, int pages) { return arrow("Page " + page + "/" + pages); }
    public ItemStack next(int page, int pages) { return arrow("Page " + (page + 2) + "/" + pages); }
});
```

## Building from source

Requires Java 25. The Gradle wrapper downloads everything else.

```bash
./gradlew build
```

The plugin jar ends up in `paper/build/libs/`. `./gradlew runServer` starts a local Paper test server with the plugin.
`./gradlew publishToMavenLocal` publishes `minigami-api` and `minigami-core` for other plugins to compile against, and
`minigami-plugin`, the plugin jar, for their test servers. Publishing a GitHub release puts the same on GitHub Packages.

Changing a text in `paper/src/main/resources/messages/en.yml` means appending the text it had in the last release to its key in
`messages/en-former-defaults.yml` (the header there says why); servers keep the file they were installed with, and the old text
is how an unedited one is told apart from an admin's. `BundledFormerDefaultsTest` fails until you do (it compares with the last
`v*` tag, so it is skipped in a checkout without tags).

The project is split into modules: `core` (game logic, no server code), `api` (what games and features build on),
`features`, `stats`, `gamenight`, the `games/*`, and `paper` (the plugin itself).
