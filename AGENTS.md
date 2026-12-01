# MiniGami

## Documentation Map

| Change | Page(s) to update |
|---|---|
| `games/<type>/` (module `games/<type>/src/main`; new `GameType` in `api/src/main/java/io/github/tst_038/minigami/api/game/GameType.java`, settings, arena needs, bundled `paper/src/main/resources/games/*.yml`) | `docs/games/<type>.md`, `docs/games/overview.md` |
| `games/race/` (race rules, checkpoints, laps, race stats) | `docs/games/race.md`, `docs/operations/stats-placeholders.md` |
| `paper/src/main/java/io/github/tst_038/minigami/paper/game/GameSettings.java`, `RoleSettings.java`, `Start.java`, `GameLoader.java` (game file keys) | `docs/configuration/game-files.md` |
| `paper/src/main/java/io/github/tst_038/minigami/paper/arena/` (`ArenaLoader.java`, `LootSetup.java`), `paper/src/main/java/io/github/tst_038/minigami/paper/command/ArenaCommands.java`, `api/src/main/java/io/github/tst_038/minigami/api/loot/`, `api/src/main/java/io/github/tst_038/minigami/api/terrain/`, `paper/src/main/resources/loot/`, `paper/src/main/resources/terrain/` | `docs/configuration/arenas.md` |
| `features/` (`*Factory` feature classes under `features/src/main/java/`, registered in `paper/src/main/java/io/github/tst_038/minigami/paper/BuiltIns.java`; `FeatureFactory` in `api/src/main/java/io/github/tst_038/minigami/api/feature/FeatureFactory.java`; feature `options`) | `docs/configuration/features.md` |
| `paper/src/main/resources/config.yml` (`hud:`, `start:`, `parties:`, `leaderboards:`), file layout, `messages/en.yml` handling (`api/src/main/java/io/github/tst_038/minigami/api/message/`), spawns/daytime settings (`paper/src/main/java/io/github/tst_038/minigami/paper/game/`, `paper/src/main/java/io/github/tst_038/minigami/paper/sky/TimeOfDay.java`), `paper/src/main/java/io/github/tst_038/minigami/paper/config/SettingsLoader.java`, `paper/src/main/java/io/github/tst_038/minigami/paper/hud/HudSettings.java` | `docs/configuration/files-and-hud.md` |
| `paper/src/main/java/io/github/tst_038/minigami/paper/game/TeamPalette.java`, player colours (`paper/src/main/java/io/github/tst_038/minigami/paper/namecolour/`), role `color:` (`paper/src/main/java/io/github/tst_038/minigami/paper/game/Role.java`), name tags, tab and chat names (`paper/src/main/java/io/github/tst_038/minigami/paper/nametag/`) | `docs/configuration/teams-and-tags.md` |
| `paper/src/main/java/io/github/tst_038/minigami/paper/command/` (`GamesCommand.java`, `Nodes.java`), `paper/src/main/resources/paper-plugin.yml` permissions, `/mga ban` (`paper/src/main/java/io/github/tst_038/minigami/paper/ban/`) | `docs/operations/commands-permissions.md` |
| `gamenight/`, `paper/src/main/java/io/github/tst_038/minigami/paper/night/`, `paper/src/main/java/io/github/tst_038/minigami/paper/schedule/` (`Schedules.java`), rewards (`api/src/main/java/io/github/tst_038/minigami/api/reward/`) | `docs/operations/nights-and-schedules.md` |
| `stats/`, `paper/src/main/java/io/github/tst_038/minigami/paper/stats/StatsExpansion.java` placeholders | `docs/operations/stats-placeholders.md` |
| `paper/src/main/java/io/github/tst_038/minigami/paper/diagnosis/Doctor.java` findings | `docs/operations/troubleshooting.md` |
| `api/src/main/java/io/github/tst_038/minigami/api/` public types, services and events | `docs/developer-api.md` |
| Gradle modules/tasks (`settings.gradle.kts`, module `build.gradle.kts`), `paper/src/main/resources/messages/en-former-defaults.yml` | `docs/developer-api.md#building-from-source`, `README.md` |
| Paper/Java version (`gradle/libs.versions.toml`) | `README.md`, `docs/getting-started.md` |
| Any new docs page | `mkdocs.yml` `nav:`, `README.md` Documentation list |

A game type's `*Settings.java` change means updating that game's page settings table.

Run `mkdocs build --strict` before every docs PR (deps: `requirements-docs.txt`).
