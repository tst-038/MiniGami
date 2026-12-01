# Hide and seek

One or more seekers hunt the hiders. Hiders get a head start, then the seekers are let go for a set time. A hider
who loses their last life is caught and is out; once no hider is left the seekers win and the hiders who were caught
place last caught first, while hiders still in when the hunt time runs out win. Infection is the same game with one
change: a caught hider joins the seekers and the last survivors win.

## Arena

The arena needs spawns. Spawns tagged with a role's id, such as `hider` or `seeker`, are that role's own; each role
uses its tagged spawns if the arena has any, else the untagged ones, and if there are none of those, any spawn. The
bundled games change no blocks, so they need no saved map. `/mga doctor example` says what keeps the game out of an
arena, such as `no spawns`.

```
/mga arena example spawn add
/mga arena example spawn add hider
/mga arena example spawn add seeker
/mga arena example spawn list
/mga doctor example
```

Adding spawns without a tag gives everyone shared spawns. See [Arenas, loot and terrain](../configuration/arenas.md)
for regions and spawns, and [Files and HUD](../configuration/files-and-hud.md) for the spawn list and its numbering.

## Phases

| Phase | Length | Game mode | What happens |
|---|---|---|---|
| `waiting` | until `min-players` | kept as players had it | Players gather, in the arena or in the lobby set with `waiting`; roles are dealt when the match starts |
| `hiding` | `hide-seconds` (30 s) | survival | Hiders hide; seekers wait with whatever their role gives them while hiding, such as `freeze` and `blindness`; `hide-and-seek.hiding` announces it |
| `seeking` | `seek-seconds` (300 s) | survival | Seekers hunt with their kit; a hider who loses their last life is caught; `hide-and-seek.seeking` announces it |
| `ending` | 10 s (`ending-seconds` changes it) | adventure | The result is announced, then everyone returns |

## Settings

| Setting | Default | Range / values | Does |
|---|---|---|---|
| `hide-seconds` | `30` | 5–600 | The head start the hiders get to hide before the seekers are let go |
| `seek-seconds` | `300` | 10–3600 | How long the seekers hunt before time is up |

`/mga gametype hide-and-seek info` lists these in game, and `/mga game <game> set <key> <value>` changes one of them
without editing the file. Everything else a game file can hold, such as `roles`, `name-tags`, `waiting`, `lives`,
`features` and `stats`, is shared by every game and described in [Game files](../configuration/game-files.md).

## Roles, ranks and teams

The game type is written for exactly two roles, `seeker` and `hider`, and a game file must define both under
`roles:`. Otherwise it does not load: without them the message is
`hide-and-seek needs the roles seeker, hider`, and with other ids
`hide-and-seek needs exactly the roles seeker, hider; missing: …; unknown: …`. Roles are the game's sides, so it
needs no `teams:` and defines no ranks of its own.

Each role is built from the shared role keys (`name`, `color`, `players` or `per`, `lives`, `on-out`, `name-tags`
and per-phase `features`), documented in [Game files](../configuration/game-files.md); the parts that matter for
this game are:

- Hiders are the role that gets everyone left over: `hider` must leave out both `players` and `per`. Exactly one role
  may do that (the loader reports `exactly one role must leave out players and per, to get everyone left over`), and
  hiders are dealt the rest, at random, with parties kept together.
- Seekers take `per: 4` (one seeker per four players, at least one) or a fixed `players:` count. `min-players` must
  leave at least one hider: it has to be more than the players the other roles ask for, and the loader says so
  (`must be more than the N players the other roles ask for, so hider gets at least one`).
- `lives` is per role. Seekers use `lives: 0` so they always respawn and are never out; a hider uses `lives: 1`, so
  one death catches them. Without a role's own `lives`, the game's `lives` applies, else the game type's default
  of 1.
- `on-out` names another role a member joins instead of going out, and must be one of the other roles. It is how
  infection works: a caught survivor joins the seekers with their role's kit, and with full lives, so an endless
  hunt follows.
- `name-tags` per role hides or shows tags: hiders are `teammates` in the bundled games, so seekers cannot read their
  tags through a wall, while seekers are `everyone`.
- Role `features` run only for that role and only in the phase named: `freeze` and `effects` (such as `blindness`)
  for seekers while hiding, `kit` for them when seeking, and `one-hit` for survivors in infection.

Role keys and per-phase features are documented in full in [Game files](../configuration/game-files.md) and
[Features per phase](../configuration/features.md).

## Example

The bundled `hide-and-seek.yml` (its shared `arenas`, `features` and `stats` lines are left out here):

```yaml
# One seeker per four players hunts the rest; a caught hider is out.
gametype: hide-and-seek
name: "<green>Hide and Seek"
min-players: 2
max-players: 12
# Players wait in the arena; set a lobby (/mga lobby set) and use "lobby" to keep them out of it until the start.
waiting: arena
# Only teammates see a hider's name tag, so nobody is found by their tag through a wall; seekers set their own below.
name-tags: teammates
hide-seconds: 20
seek-seconds: 120
roles:
  seeker:
    name: Seeker
    color: red
    per: 4
    # Seekers always respawn.
    lives: 0
    # Everyone sees the seekers coming.
    name-tags: everyone
    features:
      hiding:
        freeze: {}
        effects: { blindness: 1 }
      seeking:
        # Or an inventory saved with /mga kit save seeker: { saved: seeker }
        kit: { items: [stone_sword] }
  hider:
    name: Hider
    color: green
    lives: 1
```

Its HUD shows the role counts (only the lines that differ from `config.yml`):

```yaml
hud:
  sidebar:
    default:
      - ""
      - "<gray>Game: <white>%game%"
      - "<gray>Time: <yellow>%time%"
      - ""
      - "<gray>Role: %team%"
      - "<green>Hiders left: <white>%hider%"
      - "<gray>Caught: <white>%hider-out%"
      - "<red>Seekers: <white>%seeker%"
  boss-bar:
    text:
      hiding: "<green>Hide! <white>%time% <gray>until the hunt starts"
      seeking: "<red>The hunt is on! <white>%time% <gray>left"
```

`infection.yml` is a second file of the same type, not a variant of the first (abridged here): its hider has
`on-out: seeker`, its survivor has `one-hit`, and it words the two announcements itself.

```yaml
# Hide and seek where a caught hider becomes a seeker: the last survivors win.
gametype: hide-and-seek
name: "<dark_green>Infection"
hide-seconds: 20
seek-seconds: 120
roles:
  seeker:
    name: Infected
    color: dark_green
    per: 4
    lives: 0
    name-tags: everyone
    features:
      hiding:
        freeze: {}
        effects: { blindness: 1 }
      seeking:
        kit: { items: [iron_sword] }
  hider:
    name: Survivor
    color: green
    lives: 1
    # Caught survivors join the infected instead of going out.
    on-out: seeker
    features:
      seeking:
        # One hit from the infected infects.
        one-hit: {}
# This game's own wording; any key from messages/en.yml can go here.
messages:
  hide-and-seek:
    hiding: "%prefix%<green>Scatter! <gray>The infection spreads in <white>%seconds%</white> seconds."
    seeking: "%prefix%<red>The infection is spreading! <gray>Survive <white>%seconds%</white> more seconds."
```

## Stats and HUD

The game type keeps no stats of its own. The bundled files set `stats: [combat]`, which keeps kills and deaths;
their comment puts it as "Kills are the hiders found, deaths the times found". `wins` and `played` are kept per game
and variant whatever the file says; see [Stats and placeholders](../operations/stats-placeholders.md).

| HUD value | Shows |
|---|---|
| `%hider%` | Hiders still in |
| `%hider-out%` | Hiders who are out: caught, or gone from the match |
| `%seeker%` | Seekers still in |
| `%seeker-out%` | Seekers who are out; with unlimited lives there are normally none |
| `%team%` | Your role's name, such as Hider or Infected |
| `%time%` | Time left in the current phase, or the countdown before the start |

`%lives%` is empty for a role with unlimited lives, so seekers see nothing there. In infection a caught survivor
changes role instead of going out, so they count in `%seeker%` and not in `%hider-out%`.

## Messages

The game's wording lives under `hide-and-seek.` in `messages/en.yml`:

| Key | When |
|---|---|
| `hide-and-seek.hiding` | The hiding phase starts; `%seconds%` is how long it lasts |
| `hide-and-seek.seeking` | The seeking phase starts; `%seconds%` is how long the hiders must last |

Two match-wide messages also matter here: `match.switched-role` (a player joined the role named by `on-out`, such
as an infected survivor) and `match.eliminated` (a player ran out of lives), plus `match.your-role` when roles are
handed out. A game can override any of them with its own `messages:` section, nested like the file:

```yaml
messages:
  hide-and-seek:
    hiding: "%prefix%<green>Scatter! <gray>The infection spreads in <white>%seconds%</white> seconds."
```

## Tips

- The bundled games freeze seekers and give them `blindness` while the hiders hide; without that, seekers can follow
  the hiders at the start. Hiders keep their own effects.
- `lives: 0` on the seeker is what keeps them coming back: the game type's default is one life (or the game's own
  `lives`), so a seeker without it would be out after one death.
- `on-out` must name the other role; anything else is reported as `must be one of the other roles: …`.
- `min-players` must be more than the seekers asked for, so at least one player is left to hide: with `per: 4` and
  `min-players: 2` you get one seeker and one hider. A fixed `players:` count follows the same rule, and `per` must
  be at least 2.
- `spawns: { teams: spread }` starts each role's members on different spawns; by default a role shares one.
- In a normal game a caught hider is out for good, so `death-items: { items: vanish, xp: vanish }` (as the bundled
  files set) keeps their loot off the floor. In infection, survivors are caught rather than killed off, so
  `one-hit` makes a single hit enough.
