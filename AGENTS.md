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
- **Branches:** `<type>/<short-kebab-description>` (`feat/race-modes`, `fix/wall-spawns`, `refactor/match-rules`, `release/x.y.z`). Never push tool-generated branch names (`claude/...`, `agent-...`).
- **Commits ([Conventional Commits 1.0.0](https://www.conventionalcommits.org/en/v1.0.0/)):** `<type>(<scope>): <imperative lowercase description without period>`. Never include `Co-Authored-By` trailers or AI attribution footers.
- **Releases (only on user request):** Branch `release/x.y.z`, bump `version` in `gradle.properties`, commit `chore(release): x.y.z`, merge PR, tag `vx.y.z` on `main`, and generate release notes via `git cliff --unreleased --strip all` (`cliff.toml`).
