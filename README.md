# MiniGami

[![Documentation](https://img.shields.io/badge/docs-tst--038.github.io%2FMiniGami-blue)](https://tst-038.github.io/MiniGami/)

A multi-game minigame engine for [Paper](https://papermc.io). One plugin runs many minigames: spleef, TNT run, king of
the hill, domination, team deathmatch, hide and seek, infection, king, build battle, paint, pole duel, shifting maze,
the wall, item race, boat race and elytra race. Each game is a YAML file you can copy,
change and combine. Add game nights with standings, scheduled games with rewards, parties, persistent stats and a HUD,
all without writing code.

> **Back up your server before installing**, and please report what you run into.

Everything else lives in the documentation at **<https://tst-038.github.io/MiniGami/>**.

## Requirements

| | |
|---|---|
| Server | Paper **26.3** |
| Java | **25** |
| Optional | [WorldEdit](https://enginehub.org/worldedit) or [FastAsyncWorldEdit](https://www.spigotmc.org/resources/fastasyncworldedit.13932/), needed for regions and map resets |
| Optional | [PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/), for stats in other plugins (holograms, scoreboards) |

## Quick start (60 seconds)

1. Download `MiniGami-<version>.jar` and put it in your server's `plugins/` folder.
2. Start the server. MiniGami creates `plugins/MiniGami/` with the config, an example arena and the example games.
3. Stand where players should spawn in the `example` arena and run:

```
/mga arena example spawn add        (repeat for every spawn)
/mga arena example map save         (with a WorldEdit selection around the arena, so it resets after each match)
/mga config info                    (shows what each game still needs)
/mg join spleef
```

Some games need regions in the arena, such as `hill` for king of the hill. Select the area with WorldEdit, then run
`/mga arena example region hill set`.

Continue with [Getting started](https://tst-038.github.io/MiniGami/latest/getting-started/).

## Building from source

Requires Java 25. The Gradle wrapper downloads everything else.

```bash
./gradlew build
```

The plugin jar ends up in `paper/build/libs/`. `./gradlew runServer` starts a local Paper test server with the plugin.

See [Building from source](https://tst-038.github.io/MiniGami/latest/developer-api/#building-from-source) for the module
layout and publishing to Maven.

## Documentation

- [Home](https://tst-038.github.io/MiniGami/)
- [Getting started](https://tst-038.github.io/MiniGami/latest/getting-started/)
- [Game types](https://tst-038.github.io/MiniGami/latest/games/overview/)
- [Last standing](https://tst-038.github.io/MiniGami/latest/games/last-standing/)
- [Team deathmatch](https://tst-038.github.io/MiniGami/latest/games/team-deathmatch/)
- [Domination](https://tst-038.github.io/MiniGami/latest/games/domination/)
- [Hide and seek](https://tst-038.github.io/MiniGami/latest/games/hide-and-seek/)
- [King](https://tst-038.github.io/MiniGami/latest/games/king/)
- [Build battle](https://tst-038.github.io/MiniGami/latest/games/build-battle/)
- [Paint](https://tst-038.github.io/MiniGami/latest/games/paint/)
- [Pole duel](https://tst-038.github.io/MiniGami/latest/games/pole-duel/)
- [Shifting maze](https://tst-038.github.io/MiniGami/latest/games/shifting-maze/)
- [The wall](https://tst-038.github.io/MiniGami/latest/games/the-wall/)
- [Item race](https://tst-038.github.io/MiniGami/latest/games/item-race/)
- [Race](https://tst-038.github.io/MiniGami/latest/games/race/)
- [Files and HUD](https://tst-038.github.io/MiniGami/latest/configuration/files-and-hud/)
- [Game files](https://tst-038.github.io/MiniGami/latest/configuration/game-files/)
- [Arenas, loot and terrain](https://tst-038.github.io/MiniGami/latest/configuration/arenas/)
- [Teams, name tags and colours](https://tst-038.github.io/MiniGami/latest/configuration/teams-and-tags/)
- [Features per phase](https://tst-038.github.io/MiniGami/latest/configuration/features/)
- [Commands and permissions](https://tst-038.github.io/MiniGami/latest/operations/commands-permissions/)
- [Game nights and schedules](https://tst-038.github.io/MiniGami/latest/operations/nights-and-schedules/)
- [Stats and placeholders](https://tst-038.github.io/MiniGami/latest/operations/stats-placeholders/)
- [Troubleshooting](https://tst-038.github.io/MiniGami/latest/operations/troubleshooting/)
- [Developer API](https://tst-038.github.io/MiniGami/latest/developer-api/)
