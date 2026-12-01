# Getting started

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
/mga arena example spawn add        (repeat for every spawn)
/mga arena example map save         (with a WorldEdit selection around the arena, so it resets after each match)
/mga config info                    (shows what each game still needs)
/mg join spleef
```

Some games need regions in the arena, such as `hill` for king of the hill or `plot-1`, `plot-2` and so on for build
battle. Select the area with WorldEdit, then run:

```
/mga arena example region hill set
```

Each example game says at the top of its file what its arena needs. `/mga game <id> info` shows whether a game is ready
to play and which arenas it can use.

**Make your own game:**

```
/mga game create mygame last-standing example
/mga game mygame set max-players 12
/mga game mygame variant create duos <aqua>My Game Duos
```

You can also copy one of the files in `games/`, edit it, and run `/mga reload`.

Once a match has `min-players`, it waits 20 seconds before play begins, and more players can still join. Change that
for every game under `start:` in `config.yml`, or for one game or variant with `start: { seconds: 40 }` in its file.
