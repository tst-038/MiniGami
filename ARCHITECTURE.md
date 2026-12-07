# MiniGami — Architecture

MiniGami is a multi-game minigame engine for PaperMC (first deployed on Stronghold MC, `stronghold-mc.com`), supporting public matchmaking, scheduled events, and hosted game nights.

**Guiding design rule:** Adding new content (maps, variants, timings, loot, rewards) requires only YAML; adding a new game requires a focused `GameType` module reusing existing features.

---

## 1. Domain Model & Glossary

Never name custom types `Event`, `Player`, `Team`, or `GameMode` (avoids Bukkit collisions).

| Term                          | Lives in                              | Definition                                                                                                                                                                                 |
| ----------------------------- | ------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| **GameType**                  | Code (`:games:*`)                     | Defines round mechanics: ordered `Phase`s, game-owned features, required roles/ranks/regions/teams, win condition, and typed settings (`gametype:`).                                       |
| **Game**                      | `games/<id>.yml`                      | What players join and track stats for: a `GameType` + settings + phase features + teams/roles/ranks + arena pool. Games never `extends:` each other.                                       |
| **Variant**                   | `games/<id>.yml` (`variants:`)        | Named key-by-key overlay on a `Game` (e.g., `spleef` → `duos`); joined via `/mg join <game> <variant>`, stats roll up under the parent `Game`.                                             |
| **Arena**                     | `arenas/<id>/arena.yml` + `map.schem` | A map world with spawns (global, team, waiting, spectator, respawning), named box regions, loot points, and an optional WorldEdit schematic.                                               |
| **Match**                     | Runtime (`core` + `paper`)            | One active round of a `Game` or `Variant` on a single `Arena` (at most one running match per arena).                                                                                       |
| **Phase**                     | Code + YAML                           | Stage of a match (`waiting` → `playing` → `ending`, or custom phases). Entering a phase activates its bound `Feature`s; leaving closes its `Scope`.                                        |
| **Feature**                   | Code (`:features`)                    | Reusable gameplay building block (`void-kills`, `kit`, `break-blocks`, `decay-floor`, `play-area`, `death-items`, `one-hit`, `freeze`, `effects`, `loot`, …) configured per phase in YAML. |
| **MatchContext**              | `:api`                                | Scoped facade passed to a `Feature`: match-filtered event subscriptions, `MatchClock`, `Roster`, arena regions, and player helpers.                                                        |
| **Scope**                     | `:core`                               | Hierarchical `AutoCloseable` resource owner (`matchScope` → `phaseScope`). Closing a scope deterministically releases all listeners, timers, scoreboard teams, and UI in reverse order.    |
| **MatchClock**                | `:core`                               | Pausable per-match tick clock driving all timers and countdowns deterministically.                                                                                                         |
| **Roster / Participant**      | `:core`                               | Tracks match players by `UUID`, states (`ALIVE`, `ELIMINATED`, `SPECTATING`, `DISCONNECTED`), team assignment, and optional `rank`.                                                        |
| **MatchTeam**                 | `:core`                               | Group of participants winning/losing together. Teamless players act as teams of one so win conditions rank teams uniformly.                                                                |
| **Role**                      | YAML (`roles:`)                       | Named team configured on a `Game` (share of players, color, lives, spawns, per-role phase features, optional `on-out` role switch).                                                        |
| **Rank**                      | YAML (`ranks:`)                       | Sub-assignment dealt inside a team (`king` / `guard`), carrying optional rank-scoped features.                                                                                             |
| **MatchResult / MatchRecord** | `:core`                               | `MatchResult` holds ranked `Placement`s; `MatchRecord` adds game/variant/arena IDs, timestamps, leaver flags, and per-participant `Stat` tallies.                                          |
| **Stat / StatGroup**          | `:core` / `:stats`                    | Named numeric counter (`kills`, `deaths`, `point-seconds`) tracked passively via `StatTracker`s without altering gameplay.                                                                 |
| **Finding**                   | `:core`                               | Diagnostic issue (`BLOCKING` or `WARNING`) explaining why an arena cannot host a game, complete with a fix command (`/mg doctor`).                                                         |
| **MatchSource**               | `:paper`                              | Entry point opening private or public matches via `RunningMatches.open(variant, Opening)` (`PublicMatches`, `Nights`, `Schedules`).                                                        |
| **GameNight**                 | `gamenights/<id>.yml`                 | Hosted multi-round session playing through a game playlist with cumulative standings (`:gamenight`).                                                                                       |

---

## 2. Match Lifecycle & Data Flow

```
Entry Point (/mg join, /mg schedule join, or /mg night begin)
  │
  ▼
RunningMatches.open(variant, Opening)
  ├─ Picks first free ready Arena (filtered by Doctor checks)
  ├─ Registers map/region schematic setup first in matchScope (runs last on dispose)
  ├─ Creates Match (Scope, MatchClock, Roster, PhaseMachine, WinCondition)
  │
  ▼
Phase 1: Waiting (lobby / arena / in-place)
  ├─ PlayerSessions captures PlayerSnapshot on takeover (persisted to snapshots/<uuid>.yml)
  ├─ At minPlayers: 5s delay → 3s frozen countdown at spawns → teams/roles/ranks formed (GroupedTeams)
  │
  ▼
Active Phases (e.g. preparing → fighting, or building → voting)
  ├─ PhaseMachine opens child Scope per phase → PhaseFeatures enables game, variant, role & rank features
  ├─ EventOwnership routes Bukkit events (by player or arena region) only to matching contexts
  ├─ Eliminations / score updates query WinCondition.check(...)
  │
  ▼
Decision & Ending Phase
  ├─ WinCondition produces MatchResult → MatchRecord built → synchronous MatchEndEvent fired
  │    └─ Consumers: StatsRecorder (SQLite), Leaderboards refresh, ScheduleRewards, Night standings
  ├─ Ending phase runs (podium/victory titles, celebration fireworks)
  │
  ▼
Match.dispose()
  └─ Closes matchScope: removes HUD/scoreboard teams, restores PlayerSnapshots, pastes map.schem back
```

---

## 3. Module Architecture & Swap Points

```
        ┌──────────┐
        │   core   │  Pure Java: Scope, MatchClock, Roster, PhaseMachine,
        └────▲─────┘  Match, WinCondition, GroupedTeams, Cron, LootTable
             │
        ┌────┴─────┐
        │   api    │  Contracts: Feature, GameType, MatchContext, Setting<T>,
        └─▲──────▲─┘  StatTracker, ItemCatalog, api.presence (Bukkit Service)
          │      │
    ┌─────┴──┐ ┌─┴─────────────────────────────────────────┐
    │ paper  │ │ features │ stats │ games/* │ gamenight    │
    └────────┘ └───────────────────────────────────────────┘
```

### Swap Points (Interfaces Chosen by Configuration or Environment)

Introduce new interfaces only at these axes or when a genuine second implementation is required:

- **`Feature` / `FeatureFactory`:** Modular phase-bound gameplay rules (`void-kills`, `kit`, `break-blocks`, `decay-floor`, `play-area`, `death-items`, `one-hit`, `freeze`, `effects`, `loot`, …).
- **`WinCondition`:** `LastManStanding`, `MostPoints`, `Survival` (role survival), `FirstDeposit`, `KingRanking`.
- **`TeamFormation`:** `GroupedTeams` (keeps parties or night teams together, balances remaining players randomly).
- **`RewardType`:** `item`, `command` (extensible reward entries in `schedules/*.yml`).
- **`Storage`:** `SqliteStorage` (single background writer thread with ordered transactions; designed for future MySQL adapter).

---

## 4. Core Subsystems

### 4.1 Event Routing & Arena Reset (`paper.match`, `paper.arena`)

- **Event Ownership:** `EventOwnership` maps `PlayerEvent`s and player-caused `EntityEvent`s by participant `UUID`, and world-mutating events (`BlockFromToEvent`, `BlockSpreadEvent`, `StructureGrowEvent`, pistons, explosions) by arena region coordinates.
- **Map & Region Reset:** Arenas play in-place (one match per arena). Arenas with block-modifying features (`Feature.changesBlocks()`) require a saved WorldEdit Sponge v3 schematic (`arenas/<id>/map.schem`). `WorldEditMaps` isolates all WorldEdit imports, reads schematics off-thread, clears non-player entities in the bounding box, and pastes back at startup and match disposal. Sub-regions (`<group>-*`) may define per-region schematics (`arenas/<id>/regions/<name>.schem`).

### 4.2 Declarative Configuration & Hot Reload (`api.config`, `paper.game`, `paper.edit`)

- **Typed Schema (`Setting<T>`):** Every `GameType` and `FeatureFactory` declares its accepted keys, types (`Kind<T>`), defaults, and descriptions via `settings()`. `ConfigReader.strict` fails tests if any code reads an undeclared key or if bundled configs contain unknown keys; a former key is declared on its `Setting` rather than in the strict patterns.
- **In-Game Config Editor (`/mg game|arena|night|schedule ... set`):** Uses the declared `Setting<T>` metadata for tab-completion and validates edits against a dry-run loader before atomically replacing the YAML file.
- **Atomic Reload (`/mg reload`):** Reads all YAML/message files off-thread, validates everything on the server thread, and swaps active definitions atomically only if zero errors occur. Running matches retain the `Variant` and `Arena` snapshots they started with.

### 4.3 Player State & Public Presence API (`paper.session`, `api.presence`)

- **Crash-Safe Snapshots:** `PlayerSessions` serializes inventory, armor, location, gamemode, health, food, XP, potion effects, and base attributes to `snapshots/<uuid>.yml` asynchronously before altering player state. Leftover snapshots restore automatically on `PlayerJoinEvent`.
- **External Plugin API:** `MiniGamiPlayers` is registered with Bukkit's `ServicesManager` (`isInMatch(UUID)` plus `MiniGamiPlayerJoinEvent` / `MiniGamiPlayerLeaveEvent`), backed by a reference-counted `Presence` tracker so multi-match GameNights and pending rejoins never emit duplicate join/leave transitions.

### 4.4 Persistence, Stats & Placeholders (`paper.storage`, `paper.stats`, `paper.hud`)

- **SQLite Storage:** `SqliteStorage` executes sequential `schema_version` SQL migrations (`1.sql`–`5.sql`) and transactional writes on a dedicated `MiniGami storage` thread.
- **Stats & Leaderboards:** `StatsRecorder` persists `MatchRecord`s on `MatchEndEvent` and refreshes cached `PlayerProfiles`. `Leaderboards` recomputes top-10 boards off-thread every 5 minutes and on match end.
- **HUD & PlaceholderAPI:** `MatchHud` renders per-player sidebars and a shared boss bar using MiniMessage and `%placeholder%` tokens. When PlaceholderAPI is installed, `StatsExpansion` exposes `%mg_stat_...%`, `%mg_top_...%`, `%mg_match_...%`, and `%mg_night_...%` from volatile/concurrent caches without touching SQLite on the main thread.

### 4.5 Diagnostics (`/mg doctor`)

- `Hosting` runs ordered `Check<Hosting>` rules (`core.diagnosis`) against every `(Variant, Arena)` pair at load time (spawns, team spawns, regions, region groups, team regions, loot containers, WorldEdit schematic availability).
- Arenas with `BLOCKING` findings are excluded from matchmaking without failing the entire game load, and `/mg doctor` surfaces exact remediation commands.

---

## 5. Key Architectural Decisions (Active)

| ID      | Decision                                                             | Rationale                                                                                                             |
| ------- | -------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------- |
| **D1**  | Paper 26.x + Java 25 (`paper-plugin.yml`), no Folia                  | Modern Brigadier commands and library loader; single global-region tick loop avoids Folia state duplication.          |
| **D9**  | Pure constructor injection in `onEnable`                             | Zero reflection/DI startup overhead; dependency graph is explicit in one place.                                       |
| **D11** | Pure Java `core`; features use Bukkit types via scoped subscriptions | Wrapping all of Bukkit creates a leaky abstraction; keeping lifecycle/state machines in `core` gives fast unit tests. |
| **D16** | `WinCondition` is the sole arbiter of `MatchResult`                  | Features emit inputs (`eliminate`, `addPoints`, `endPhase`); only `WinCondition` decides placements.                  |
| **D21** | In-place arena play + WorldEdit schematic paste on reset             | Captures liquids, fire, entities, and crash recovery cleanly without per-block change tracking.                       |
| **D25** | `Storage` exposes transactional JDBC `Work<T>`                       | Avoids duplicating domain repositories per SQL dialect while keeping all I/O off the server thread.                   |
| **D27** | `Game` (`games/<id>.yml`) + nested `variants:` (no `extends:`)       | Keeps stats grouped by player-facing game and prevents cross-file inheritance ambiguity.                              |
| **D30** | `GroupedTeams` as the unified `TeamFormation`                        | Handles solo play, persistent `/mg party` groups, and fixed GameNight teams through one algorithm.                    |
| **D39** | Reference-counted `Presence` service                                 | Prevents external plugins from interrupting active players or overwriting un-restored inventories.                    |
| **D48** | Sub-region play (`region: <name>` on a `Game`/`Variant`)             | Allows multiple games (e.g., Spleef, TNT Run) to share floors of one multi-layer arena via `Arena.within(region)`.    |
| **D50** | Tree-structured `loot/` tables with `style:` overlays                | Enables themed chest pools (e.g., seasonal/event styles) without duplicating arena loot points.                       |
| **D58** | Mandatory `Setting<T>` declarations (`ConfigReader.strict`)          | Guarantees tab-completion, `/mg game info`, and config validation never drift from actual runtime reads.              |
