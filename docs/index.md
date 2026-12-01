# MiniGami

A multi-game minigame engine for [Paper](https://papermc.io). One plugin runs many minigames: spleef, TNT run, king of
the hill, domination, team deathmatch, hide and seek, infection, king, build battle, paint, pole duel, shifting maze,
the wall, item race, boat race and elytra race. Each game is a YAML file you can copy,
change and combine. Add game nights with standings, scheduled games with rewards, parties, persistent stats and a HUD,
all without writing code.

!!! warning
    Back up your server before installing, and please report what you run into.

## Features

- **Sixteen example games out of the box**, written to `games/` on first start. Every setting is commented.
- **Games from YAML.** Pick a game type, then switch features on and off per phase (kits, block breaking, void deaths,
  no hunger, effects and more). Add variants such as "3 lives" or "duos" that count towards the same stats.
- **Teams and roles.** Random teams by count or size, and roles such as seekers and hiders with their own kits and
  features.
- **Arenas.** Spawns (per team if you like), regions, and automatic map resets after each match from a saved
  WorldEdit schematic.
- **Everything editable in game.** Create and change arenas, games, variants, game nights and schedules by command,
  with click-to-fill info screens. `/mga reload` applies file edits without a restart.
- **Game nights.** A host runs a playlist of games, and points per place add up to a winner.
- **Schedules.** Open games at set times (cron), call everyone online to join, and hand out rewards by chance.
- **Parties.** Friends join games together and land in the same team.
- **Stats.** Wins, games played, kills and deaths per game and variant, stored in SQLite, with leaderboards and
  PlaceholderAPI support.
- **Safe for players.** Inventories, health and location are saved when a player joins a match and restored when they
  leave, even after a crash (`/mga player <name> snapshot restore`). Quitters can rejoin within a time limit.
- **HUD.** Sidebar, boss bar, titles, sounds and fireworks, all set in `config.yml` and overridable per game.

## How it fits together

| Term | What it is |
|---|---|
| **Game type** | The code behind a game: its phases and how it is won (for example `last-standing`). |
| **Game** | A YAML file in `games/` that sets up a game type: players, arenas, features, teams. Players join games. |
| **Variant** | A named set of changes on top of a game (`/mg join spleef duos`). Stats count it under the game. |
| **Feature** | A piece of behavior switched on per phase, such as `kit` or `void-kills`. |
| **Arena** | A place in a world with spawns, regions and an optional saved map. A game plays in any free arena it lists. |
| **Match** | One round of a game in an arena. Everything a match sets up is cleaned up when it ends. |

## Where to go next

- [Getting started](getting-started.md): requirements, installation and your first match.
- [Games](games/overview.md): a page per game type: [last standing](games/last-standing.md), [team deathmatch](games/team-deathmatch.md), [domination](games/domination.md), [hide and seek](games/hide-and-seek.md), [king](games/king.md), [build battle](games/build-battle.md), [paint](games/paint.md), [pole duel](games/pole-duel.md), [shifting maze](games/shifting-maze.md), [the wall](games/the-wall.md), [item race](games/item-race.md) and [race](games/race.md).
- [Configuration](configuration/files-and-hud.md): [files and HUD](configuration/files-and-hud.md), [game files](configuration/game-files.md), [arenas, loot and terrain](configuration/arenas.md), [teams and tags](configuration/teams-and-tags.md) and [features](configuration/features.md).
- [Operations](operations/commands-permissions.md): commands, permissions, [game nights and schedules](operations/nights-and-schedules.md), [stats and placeholders](operations/stats-placeholders.md) and [troubleshooting](operations/troubleshooting.md).
- [Developer API](developer-api.md): build plugins on MiniGami.
