# Stats and placeholders

MiniGami keeps `wins` and `played` per game and per variant, plus each game type's own stats, such as a race's
fastest lap or a domination's captured points. A game with `stats: [combat]` also keeps `kills` and `deaths`, and some
types keep kills of their own. Check them with `/mg stats` and `/mg leaderboard`. A stat that keeps a best, such as a
time or a top speed, keeps the best ever rather than adding up, and its leaderboard ranks it the right way round (the
lowest time first). Every stat is kept per arena too: add `arena <arena>` to either command.

Some stats only mean something on one course: one arena, played in one variant of the game. A race's `fastest-lap`,
`best-time`, `top-speed` and section times are such stats: a time trial's run of one lap is no race of three laps, and an
elimination race is ridden differently again, so they are kept per variant on each arena and never added up over variants.
`/mg stats` shows them under the game with a line per arena and variant the player raced (their record there and those
stats; click a line for everything on that arena). `/mg stats <player> <game> arena <arena>` shows the record there, then
a group per variant with its times and its sections on one line:

```
 Race 4 played, 1 won
   best race time: 1:35.000
   fastest lap: 0:30.500
   top speed (blocks/s): 21.40
   section 1: 0:12.300 | section 2: 0:09.150 | section 3: 0:08.700
 Time trial 6 played, 2 won
   ...
```

Their leaderboards need an arena, and the game itself counts as a variant of its own there:
`/mg leaderboard boat-race fastest-lap arena harbor` is the race's own board, `/mg leaderboard boat-race section-2 arena
harbor time-trial` the time trial's. They have no boards over the game, an arena's variants added up, a week or a month,
and can't be changed with `/mga stats add|set`. Amounts stored over the whole game before an update that made a stat kept
per course stay in the database, but are no longer shown.

With PlaceholderAPI installed:

| Placeholder | |
|---|---|
| `%mg_stat_<game>[_<variant>]_<stat>%` | The viewer's own amount |
| `%mg_weekly_stat_<game>[_<variant>]_<stat>%` / `%mg_monthly_stat_…%` | The viewer's own amount this week (from Monday) / this month |
| `%mg_top_<game>[_<variant>]_<stat>_<place>_name%` / `…_value%` | A place on the leaderboard |
| `%mg_weekly_top_<game>[_<variant>]_<stat>_<place>_name%` / `…_value%` | A place on the leaderboard of this week (from Monday), in the server's time |
| `%mg_monthly_top_<game>[_<variant>]_<stat>_<place>_name%` / `…_value%` | A place on the leaderboard of this month |
| `%mg_arena_<arena>_stat_…%` / `%mg_arena_<arena>_top_…%` | As above, on that arena only, of all time |
| `%mg_match_<value>%` | A value of the viewer's match, such as `%mg_match_time%` |
| `%mg_match_team-colour%` | The colour of the viewer's team as `#rrggbb`, empty outside a team, for plugins that colour text themselves |
| `%mg_match_<role>%` / `%mg_match_<role>-out%` | Members of a role of the game who are alive / out, such as `%mg_match_hider%` and `%mg_match_hider-out%` |
| `%mg_night_<value>%` | A value of the running game night, such as `%mg_night_place%` |

Without a variant, all of a game's variants are added up. A stat kept per course, such as a race's times, only works in
the `%mg_arena_<arena>_…%` forms (the others stay as typed), and there it is never added up: without a variant it is the
game itself, with one that variant. Section times are the stats `section-<n>`, such as:

| Placeholder | |
|---|---|
| `%mg_arena_harbor_stat_boat-race_section-2%` | The viewer's fastest time through section 2 of `harbor` in the race itself |
| `%mg_arena_harbor_stat_boat-race_time-trial_section-2%` | The same in the `time-trial` variant |
| `%mg_arena_harbor_top_boat-race_section-1_1_name%` / `…_value%` | Who is fastest through section 1, and their time |
| `%mg_arena_harbor_top_boat-race_time-trial_best-time_1_value%` | The best time-trial run on `harbor` |

The `section-<n>` numbers are the saved stats: they change when a match ends with a result, when everything counted in it
is written, not as a racer crosses a checkpoint. A race's live sidebar `%sections%` compares the lap being ridden with
them (see [Race](../games/race.md#race-announcements-and-standings)).

 `/mga placeholders <game>` lists the ones that exist for a game.

## Stats per game type

Besides `wins` and `played`, each type keeps the stats below. `stats: [combat]` in a game file adds `kills` and `deaths`
on top, and the game's page has its HUD values.

| Game type | Stats of its own | What they mean |
|---|---|---|
| [Last standing](../games/last-standing.md) | `points` | The type never awards points, so the amount stays 0. |
| [Team deathmatch](../games/team-deathmatch.md) | none | The score is kills; `stats: [combat]` keeps `kills` and `deaths`. |
| [Domination](../games/domination.md) | `capture-points`, `point-seconds` | Points captured (the match score), and seconds stood on a point the side holds. |
| [Hide and seek](../games/hide-and-seek.md) | `points` | The type never awards points, so the amount stays 0. |
| [King](../games/king.md) | `king-kills` | Kills of the opposing King. |
| [Build battle](../games/build-battle.md) | `votes` | Votes the player's plot got (the match score). |
| [Paint](../games/paint.md) | `blocks-painted`, `blocks-stolen` | Blocks painted, and blocks repainted from another side in a different colour. |
| [Pole duel](../games/pole-duel.md) | `points` | The type never awards points, so the amount stays 0. |
| [Shifting maze](../games/shifting-maze.md) | `keys`, `escapes`, `catches` | Keys found, escapes as a runner, and catches as the minotaur. |
| [The wall](../games/the-wall.md) | `points` | The type never awards points, so the amount stays 0. |
| [Item race](../games/item-race.md) | `items-handed-in` | Targets handed in. |
| [Race](../games/race.md) | `fastest-lap`, `best-time`, `top-speed`, `finishes`, `laps`, `section-<n>` | Times and speed are best-ever, and the race stats are kept per course. |

In a time trial, `finishes` counts the attempts a racer rode: every finished run is one attempt, so `attempts: 3` adds
at most three to it.
