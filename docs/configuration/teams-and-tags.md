# Teams, name tags and colours

## Teams and colours

Games with `teams:` hand out the teams of `team-palette` in `config.yml`, in its order: a match with two teams plays red
against blue. Each entry is a team id and its colour; the id tags spawns (`/mga arena <arena> spawn add <team>`) and names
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
`/mga reload` log a warning for a team without a name, a name that sets its own colour, and two teams with the same
nearest dye.

**Upgrading from the old team palette.** Teams 1 to 4 keep their ids (`red`, `blue`, `green`, `yellow`); green is now the green dye,
darker than before. Teams 5 to 16 are new ids: `aqua`, `light_purple`, `gold`, `dark_green`, `dark_blue`, `dark_aqua`,
`dark_purple`, `dark_gray` and `dark_red` are gone (`white`, `gray` and `black` stay, in the dye colours). So:

- Spawns tagged for an old id are no team's own any more. `/mga doctor` lists the arenas that have them; tag them again.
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

## Name tags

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
  name-tag: true   # false: no tags of our own; the vanilla tag shows in the nearest of the 16 colours, as with the old palette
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
  match is refused. A plugin can ask who is in a match through the [developer API](../developer-api.md).

## Tab list and chat names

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
