# MiniGami — Engineering & Architecture Guardrails

MiniGami is a multi-game minigame engine for PaperMC. Read `ARCHITECTURE.md` before any structural, cross-module, or public API change.

## Stack & Toolchain

- **Platform:** Minecraft **26.x** (year-based versioning, **not** 1.21.x) on **Paper (`paper-api`)** with `paper-plugin.yml` and **Java 25** (foojay toolchain). Never fall back on 1.21-era APIs.
- **Build & Dependencies:** Gradle Kotlin DSL; `gradle/libs.versions.toml` is the single source of truth for all versions. Verify Paper 26.x / Java 25 compatibility before adding or bumping any dependency.
- **Base Package:** `io.github.tst_038.minigami` (`.api`, `.core`, `.features`, `.gamenight`, `.games`, `.koth`, `.stats`, `.paper`). Game modules use `io.github.tst_038.minigami.<game>` (not `...games.<game>`).
- **Package by Concept:** Organize by domain concept (`core.scope`, `core.clock`, `core.roster`, `core.result`, `core.win`, `core.phase`, `core.match`). **Never** create `utils`, `helpers`, `common`, or `impl` packages. Test packages mirror main packages.

## Module Boundaries (Enforced by Gradle)

Dependencies point inward toward `api`. Never introduce circular dependencies.

- **`core`:** Pure Java engine logic (match lifecycle, phases, clock, roster, lives, teams/roles/ranks, win conditions, stats tally, rewards, cron, diagnostics, loot rolling). **Zero Bukkit/Paper imports.** Fully unit-tested.
- **`api`:** Public contracts (`Feature`, `GameType`, `MatchContext`, `Setting`, `StatTracker`, `StatGroup`, `api.presence`), events, and shared test fakes (`FakeMatch` in test fixtures). Depends on `core` + `paper-api`.
- **`features`, `stats`, `games/*`, `gamenight`:** Self-contained modules depending **only on `api`**. Feature/game modules must never couple directly to each other.
- **`paper`:** Runtime adapters (event routing, commands, YAML loaders, WorldEdit maps, SQLite storage, HUD, schedules, PlaceholderAPI). Wires everything via constructor injection in `MiniGamiPlugin#onEnable` (no DI framework, no mutable static singletons). Output: `paper/build/libs/MiniGami-<version>.jar`.
- **`buildSrc`:** Shared Gradle convention plugins and compiler settings.

## Non-Negotiable Architecture & Runtime Invariants

- **Match-Owned Scope:** Everything a match registers (listeners, clock tasks, scoreboard teams, HUD, temporary entities) belongs to the match `Scope` or active phase child `Scope` and releases automatically on close. Never register globally on a match's behalf.
- **Match Clock Only:** All in-match delays and repeating timers run on `MatchClock` (except the pause-resume countdown while the clock is stopped), never raw Bukkit schedulers.
- **Decoupled Outcomes:** Matches emit `MatchResult` → `MatchRecord` via `MatchEndEvent`. Games never write stats, rewards, or points directly.
- **Declared Config Keys (`Setting<T>`):** Every config key read by a `GameType` or `FeatureFactory` must be declared via `settings()` using `api.config.setting.Setting`. Never probe undeclared keys.
- **Behavior in Code, Content in YAML:** Never put conditional logic/scripting in YAML or default gameplay content in Java.
- **Pragmatic Abstractions:** Add new interfaces only at documented swap points (`ARCHITECTURE.md` §3) or when a real second implementation exists.
- **Thread Safety:** Never access or mutate Bukkit/Paper world, entity, inventory, or player state off the main server thread. Never block the main thread with disk or SQL I/O.
- **Player-Facing Text:** All player-facing messages live in `messages/*.yml` (or game `messages:`) using Adventure MiniMessage and `%placeholder%` syntax—never hardcode strings or legacy `§` codes.
- **Naming & Comments:** Follow `ARCHITECTURE.md` §1 Glossary. Never name custom types `Event`, `Player`, `Team`, or `GameMode` (Bukkit collisions). Never write comments narrating _what_ code does or referencing internal docs.

## Commands & Worktree Isolation

- `./gradlew build` — compile all modules, run tests, build plugin jar
- `./gradlew :<module>:test` — fast unit tests for one module (`:core:test`, `:api:test`, `:paper:test`, etc.)
- `./gradlew runServer` — local Paper 26.x test server in `paper/run/` (git-ignored; type `stop` to exit)
- Subagents run in isolated `git worktree` sandboxes where `paper/run/` does not exist; tests must never rely on `paper/run/`.

## Git & Pull Requests

- **`main` is protected:** All changes land via small, single-purpose Pull Requests with resolved review threads.
- **`staging` is the integration branch:** Branch from `origin/staging` and open feature, fix and refactor PRs against `staging`, never against `main`. `staging` reaches `main` through its own PR.
- **Branches:** `<type>/<short-kebab-description>` (`feat/race-modes`, `fix/wall-spawns`, `refactor/match-rules`, `release/x.y.z`). Never push tool-generated branch names (`claude/...`, `agent-...`).
- **Commits ([Conventional Commits 1.0.0](https://www.conventionalcommits.org/en/v1.0.0/)):** `<type>(<scope>): <imperative lowercase description without period>`. Never include `Co-Authored-By` trailers or AI attribution footers.
- **Releases (only on user request):** Branch `release/x.y.z`, bump `version` in `gradle.properties`, commit `chore(release): x.y.z`, merge PR, tag `vx.y.z` on `main`, and generate release notes via `git cliff --unreleased --strip all` (`cliff.toml`).

## Documentation Map

| Change | Page(s) to update |
|---|---|
| `games/<type>/` (module `games/<type>/src/main`; new `GameType` in `api/src/main/java/io/github/tst_038/minigami/api/game/GameType.java`, settings, arena needs, bundled `paper/src/main/resources/games/*.yml`) | `docs/games/<type>.md`, `docs/games/overview.md` |
| `games/race/` (race rules, checkpoints, laps, race stats) | `docs/games/race.md`, `docs/operations/stats-placeholders.md` |
| `paper/src/main/java/io/github/tst_038/minigami/paper/game/GameSettings.java`, `RoleSettings.java`, `Start.java`, `GameLoader.java` (game file keys) | `docs/configuration/game-files.md` |
| `paper/src/main/java/io/github/tst_038/minigami/paper/arena/` (`ArenaLoader.java`, `LootSetup.java`), `paper/src/main/java/io/github/tst_038/minigami/paper/command/ArenaCommands.java`, `api/src/main/java/io/github/tst_038/minigami/api/loot/`, `api/src/main/java/io/github/tst_038/minigami/api/terrain/`, `paper/src/main/resources/loot/`, `paper/src/main/resources/terrain/` | `docs/configuration/arenas.md` |
| `features/` (`*Factory` feature classes under `features/src/main/java/`, registered in `paper/src/main/java/io/github/tst_038/minigami/paper/BuiltIns.java`; `FeatureFactory` in `api/src/main/java/io/github/tst_038/minigami/api/feature/FeatureFactory.java`; feature `options`) | `docs/configuration/features.md` |
| `paper/src/main/resources/config.yml` (`hud:`, `start:`, `parties:`, `leaderboards:`), file layout, `messages/en.yml` handling (`api/src/main/java/io/github/tst_038/minigami/api/message/`), spawns/daytime/weather settings (`paper/src/main/java/io/github/tst_038/minigami/paper/game/`, `paper/src/main/java/io/github/tst_038/minigami/paper/sky/TimeOfDay.java`, `paper/src/main/java/io/github/tst_038/minigami/paper/sky/Weather.java`), `paper/src/main/java/io/github/tst_038/minigami/paper/config/SettingsLoader.java`, `paper/src/main/java/io/github/tst_038/minigami/paper/hud/HudSettings.java` | `docs/configuration/files-and-hud.md` |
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
