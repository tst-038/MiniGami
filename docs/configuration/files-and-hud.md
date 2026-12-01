# Configuration files and HUD

```
plugins/MiniGami/
├── config.yml              lobby, build speed, match start, team palette, player colours, parties, leaderboards, HUD
├── messages/en.yml         every message players see (MiniMessage)
├── arenas/<id>/arena.yml   world, spawns, regions, loot points, waiting spot (+ saved map)
├── games/<id>.yml          one file per game, with its variants
├── loot/                   loot tables; a subfolder is a style, such as loot/christmas/rare.yml
├── terrain/                terrain styles by file name; terrain/ores/ holds the ore sets they include
├── gamenights/<id>.yml     game night playlists
├── schedules/<id>.yml      scheduled games and their rewards
├── kits/                   inventories saved with /mga kit save
└── stats.db                stats (SQLite)
```

The file name is the id. Files are checked on load, and problems name the file and key. `/mga config info` lists every
game, arena, night and schedule with its status. `/mga reload` applies changes, and running matches keep their old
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

## config.yml

`config.yml` holds what every game shares: the lobby, how fast a match may build, the start timer, the team palette,
where team colours show, parties, leaderboards and the HUD. Every key is optional; the defaults below are what a file
that leaves it out gets.

| Setting | Default | Values | Does |
|---|---|---|---|
| `lobby` | none | `world`, `x`, `y`, `z`, optional `yaw` and `pitch` | Where players wait for games with `waiting: lobby`. `yaw` and `pitch` left out are 0. A world that isn't loaded, or a missing or non-numeric `x`, `y` or `z`, is a problem; games that wait in the lobby then report that no lobby is set. |
| `blocks-per-tick` | `8192` | 256 to 1000000 | How many blocks a match may place in a tick while it builds its map, terrain or walls. Used without FastAsyncWorldEdit only: with it, every build is one edit off the main thread. Lower it if the server lags while a match starts, raise it to start sooner. |
| `start.seconds` | `20` | 2 to 3600 | How long a match waits once it has `min-players`, so more players can join up to `max-players`. |
| `start.countdown-seconds` | `3` | 1 to 60, and less than `start.seconds` | The last part of that wait, with everyone frozen at their spawns for the 3-2-1. |
| `team-palette` | the 16 dye colours, red first | 2 to 16 `id: colour` pairs | The teams games hand out, in this order: the first team of a match is the first one here. A colour is a dye (`red_dye`), a text colour (`dark_blue`) or `#rrggbb`; an id is lower case letters, digits, dashes and underscores. The palette replaces the bundled one as a whole, also when it has fewer teams. A new id needs a name: `/mga messages set team.<id> <name>`. Duplicate ids, ids with other characters, unknown colours and a count outside 2 to 16 are problems. |
| `player-colours.name-tag` | `true` | `true` or `false` | MiniGami's own name above players' heads in exactly the team colour. Off: the vanilla name tag, in the nearest of the 16 text colours. A name-tag plugin such as TAB must leave match players alone for this to show. |
| `player-colours.tab-list` | `true` | `true` or `false` | The player's tab list name in exactly the team colour, given back when they leave or the match ends. Set TAB's tab list formatting to leave match players alone for this to show. |
| `player-colours.chat` | `true` | `true` or `false` | The player's display name, which chat plugins show as `{DISPLAYNAME}`, in exactly the team colour, given back as above. |
| `parties.invite-seconds` | `60` | 5 to 3600 | How long a party invite can be accepted. |
| `leaderboards.size` | `10` | 1 to 100 | How many players each leaderboard shows, in the stats menus and in placeholders. |
| `leaderboards.refresh-seconds` | `300` | 10 to 86400 | How often leaderboards are read again from storage. They lag this much behind, but a view never waits on storage. |
| `hud` | the bundled layout | a section | What players see of a match next to chat; see [HUD](#hud). A game's own `hud:` replaces parts of it, and `hud: false` in a game file turns it all off. |
| `hud.sidebar` | the bundled layout | a section | The sidebar's heading and its lines per phase; see [Sidebar](#sidebar). |
| `hud.boss-bar` | the bundled bar | a section, or `false` | The time-left bar; `false` hides it. See [Boss bar](#boss-bar). |
| `hud.sounds` | the bundled sounds | a section | One sound per moment; see [Sounds and fireworks](#sounds-and-fireworks). |
| `hud.sidebar.title` | the bundled `MiniGami` heading | MiniMessage text | The sidebar's heading. |
| `hud.sidebar.waiting` | the bundled lines | list of texts | The sidebar's lines while players join. |
| `hud.sidebar.starting` | the bundled lines | list of texts | The sidebar's lines during the countdown before play. |
| `hud.sidebar.default` | the bundled lines | list of texts | The sidebar's lines in a phase that has no list of its own. |
| `hud.sidebar.<phase>` | none | list of texts | The sidebar's lines for one phase of the game, such as `playing` or `fighting`. `[]` hides the sidebar in that phase. |
| `hud.boss-bar.color` | `yellow` | `pink`, `blue`, `red`, `green`, `yellow`, `purple` or `white` | The boss bar's colour. |
| `hud.boss-bar.text.starting` | `"<green>Starting in <white>%time%"` | MiniMessage text | The bar's text during the countdown before play. |
| `hud.boss-bar.text.ending` | `"<gray>Back in <white>%time%"` | MiniMessage text | The bar's text while the match ends and players are sent back. |
| `hud.boss-bar.text.default` | `"<yellow>Time left: <white>%time%"` | MiniMessage text | The bar's text in a phase that has no text of its own. |
| `hud.boss-bar.text.<phase>` | none | MiniMessage text | The bar's text for one phase. A phase with no text and no default shows no bar. |
| `hud.titles` | `true` | `true`, `false`, or a section with `fade-in`, `stay` and `fade-out` in ticks | Titles for the moments of a match, or their timing. The 3-2-1 keeps its own timing. A game file's `true` or `false` replaces this setting; a section there sets the keys it names, and the rest come from a section here, or are 10, 70 and 20 ticks. |
| `hud.fireworks` | `true` | `true` or `false` | Fireworks over the winners. |
| `hud.sounds.countdown` | `block.note_block.hat` | a sound name, or `false` | Played each countdown second. |
| `hud.sounds.start` | `entity.ender_dragon.growl` | a sound name, or `false` | Played when play begins. |
| `hud.sounds.kill` | `entity.experience_orb.pickup` | a sound name, or `false` | Played to a player who gets a kill. |
| `hud.sounds.out` | `entity.blaze.death` | a sound name, or `false` | Played to a player who is out. |
| `hud.sounds.win` | `ui.toast.challenge_complete` | a sound name, or `false` | Played to the winners. |
| `hud.sounds.podium` | `entity.player.levelup` | a sound name, or `false` | Played to the players on the podium. |
| `hud.sounds.lose` | `entity.villager.no` | a sound name, or `false` | Played to the players who lost. |

A value outside its range, a world that isn't loaded or a HUD key that doesn't fit is a problem, not a setting that is
half used: the log names the file and the key, and MiniGami runs on the defaults. When you add a team to
`team-palette`, add its name under `team.<id>` in `messages/en.yml` (or with `/mga messages set`), or chat shows the id.

## HUD

What players see of a match next to chat is set under `hud:` in `config.yml`. Every game gets it; a game file can override any part of it under its own `hud:` key, or turn it all off with `hud: false`. Sidebar, boss bar, titles, sounds and fireworks are all part of it.

Texts are MiniMessage with the match's values: `%game%`, `%arena%`, `%players%`, `%max%`, `%alive%`, `%time%` (m:ss), and the viewer's `%team%`, `%lives%`, `%points%`. For games that play in a region the floors left in it are available too: `%levels%`, the viewer's `%level%` (1 is the highest) and the members alive on it, `%on-level%`, or a line of its own `%floors%` for a line per floor with players on it, and any stat such as `%kills%`. A game with roles also has `%<role>%` (members alive) and `%<role>-out%` (members out), such as `%hider%` and `%hider-out%`. A line naming a value with nothing to show is left out, such as `%lives%` when lives are unlimited, `%time%` while waiting for players, or a stat the game doesn't keep. PlaceholderAPI's placeholders work too when it is installed.

### Sidebar

`hud.sidebar.title` is the heading; each other key is a phase of the game, `starting` for the countdown before play, or
`default` for a phase without its own lines. `[]` hides the sidebar in that phase, `""` is a blank line, and a phase
that has neither its own list nor a `default` shows no sidebar. Because this section is laid over every game, keep
`waiting`, `starting` and `default` here and put lines for a phase only some games have (`playing`, `fighting`, ...) in
that game's own file: a phase a game doesn't have is a problem in that game.

Lines are MiniMessage texts, and `%scores%` and `%floors%` must be a line of their own. A bare old line name such as
`team` or `scores` is reported with what to write instead.

```yaml
hud:
  sidebar:
    title: "<gray>「<gradient:#FFB7C5:#FF5F9E:#FFB7C5><bold>MiniGami</bold></gradient><gray>」"
    waiting:
      - ""
      - "<gray>Game: <white>%game%"
      - "<gray>Waiting for players..."
    starting:
      - "<gray>Starting in <green>%time%"
    default:
      - "<gray>Team: %team%"
      - "<gray>Lives: <red>%lives% ❤"
      - ""
      - "%scores%"
```

That is a shortened layout; the bundled `config.yml` spells out every line of the default one.

### Boss bar

`hud.boss-bar.color` sets the colour and `hud.boss-bar.text.<phase>` the text, with the same phase ids as the sidebar
plus `default`. A phase without a text falls back to `default`, and a phase with neither shows no bar; `boss-bar: false`
in a game file hides the bar for that game. Everyone sees the same bar, so only the match's own values work in it, not
the viewer's.

```yaml
hud:
  boss-bar:
    color: yellow
    text:
      starting: "<green>Starting in <white>%time%"
      ending: "<gray>Back in <white>%time%"
      default: "<yellow>Time left: <white>%time%"
```

The bar shows the time left in a timed phase, and the time until play during the start countdown.

### Titles

`hud.titles` is `true` for the standard titles, `false` for none, or a section with any of `fade-in`, `stay` and
`fade-out` in ticks; a key left out is 10, 70 or 20 ticks. The times apply to the titles for start, being out, winning,
the podium and losing; the 3-2-1 countdown and the paused title keep their own timing. In a game file, `true` or `false`
replaces the whole setting from `config.yml`, while a section sets the keys it names and takes the rest from a section
here, or the defaults above (10, 70 and 20 ticks) when this is not a section.

```yaml
hud:
  titles: { fade-in: 10, stay: 70, fade-out: 20 }
```

### Sounds and fireworks

`hud.sounds` has one entry per moment: `countdown`, `start`, `kill`, `out`, `win`, `podium` and `lose`. A value is any
Minecraft sound id, or `false` for silence; a name that is not a valid sound id is a problem, a sound the server does not
know is simply not heard, and a key that is not one of the moments is reported too. `hud.fireworks: true` lets fireworks
go over the winners when the match is decided.

### Values

| Value | Shows |
|---|---|
| `%game%` | The game's name; a variant shows its own name |
| `%arena%` | The arena's name |
| `%players%`, `%max%` | Players in the match, and its maximum |
| `%alive%` | Players still in |
| `%time%` | Time left in the current timed phase, as m:ss; empty in an untimed phase or while waiting for players |
| `%team%` | The viewer's team, in its colour |
| `%lives%` | The viewer's lives left; empty when they are unlimited |
| `%points%` | The viewer's score |
| `%level%`, `%levels%` | For a game that plays in a region: the floor the viewer is on (1 is the highest), and the floors left |
| `%on-level%` | The members alive on the viewer's floor |
| `%floors%` | A line per floor with players on it, the highest first; must be a line of its own |
| `%scores%` | A line per named team by points, or the top three players when the match has no named teams; must be a line of its own |
| `%rank%` | The viewer's own rank; empty without one |
| `%<rank>%` | Who holds that rank in the viewer's team, struck through when out; for example `%king%` |
| `%<role>%`, `%<role>-out%` | Members of a role who are alive, and who are out; for example `%hider%` and `%hider-out%` |
| `%<stat>%` | Any stat the match keeps, such as `%kills%` |
| any PlaceholderAPI placeholder | Its value, when PlaceholderAPI is installed |

## Spawns

A game's `spawns:` section says where players start and come back:

```yaml
spawns:
  mode: arena          # arena | random; left out: the arena's spawns, or random places if it has none and the game type allows
  teams: together      # together (default): a team shares one spawn | spread: every player takes the next one
  order: random        # random (default): any spawn | in-order: from spawn 1 on, for a starting grid
  respawn: spawns      # spawns (default) | highest-floor
```

A spawn's number is its place in the arena's list: `/mga arena <arena> spawn list` (also in `info`) shows them as 1, 2, 3, ...
in the order they were added. `spawn add` appends to the end, and `spawn remove <number>` renumbers those after it, so to
reorder a grid, remove and re-add the spawns from the one that moves on. With `order: in-order`, players take the spawns not
tagged for a team from spawn 1 on, so fewer players than spawns fill the front of the grid. Who stands where stays random, so
nobody is always on pole. Teams keep their own tagged spawns, `teams: together` still puts a team on one spawn (the teams take
spawns 1, 2, ... in random order), and `respawn` is unchanged: coming back is not part of the grid.

## Time of day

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
`/mga game <game> set daytime night`, per variant with `/mga game <game> variant <variant> set daytime midnight`, or `add` and
`remove` single entries of a list. Names complete as you type.

Players see it from the moment the match takes them over: when they join, if they wait in the lobby or the arena, or
when play starts, if they wait in place. They keep it through deaths and while they spectate. Whichever way they leave
(the match ends, they leave, are kicked or quit, a game night moves them on, or the server stops), they get back the
view they had, also a personal time another plugin such as Essentials set for them.

## Weather

A game or variant can set the weather its players see, like `/pweather`. Only their own view changes, never the
world's weather, so an arena can share its world with survival:

```yaml
weather: storm                                                   # always rain, or snow in a cold biome
# weather: [sun, storm]                                          # or one of these, rolled per match
```

`sun` is clear weather and `storm` is rain, which falls as snow in a cold biome and shows nothing in a dry one such as a
desert. Thunder is not part of it: a storm is rain, never lightning. With a list, each match rolls one, independently of
`daytime`, and all its players see the same. Left out, players see the world's weather; `weather: []` does the same, so
a variant can turn off a weather its game sets. Edit it in game with `/mga game <game> set weather storm`, per variant
with `/mga game <game> variant <variant> set weather sun`, or `add` and `remove` single entries of a list. Values
complete as you type.

Players see it from the moment the match takes them over: when they join, if they wait in the lobby or the arena, or
when play starts, if they wait in place. They keep it through deaths and while they spectate. Whichever way they leave
(the match ends, they leave, are kicked or quit, a game night moves them on, or the server stops), they get back the
view they had, also a personal weather another plugin such as Essentials set for them.
