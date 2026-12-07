# Troubleshooting with /mga doctor

A game only plays in the arenas listed by it that are set up for it. An arena that isn't is left out (no error, since it
may still be being set up), and `/mga doctor` says why:

- `/mga doctor`: every game, whether it is ready, and what keeps it out of its arenas; also files that didn't load, and
  files that still use an old key name.
- `/mga doctor <game>`: one game and its variants. `/mga doctor <arena>`: one arena, for every game that lists it.

Each line names the arena, the game, the reason and, when a command fixes it, that command (click to fill it in), e.g.
`example can't host the-wall: missing region quarter-3 (/mga arena example region quarter-3 set)`.

| Reason | Fix |
|---|---|
| no spawns | `/mga arena <arena> spawn add` |
| missing region the game needs | `/mga arena <arena> region <region> set` |
| no region of a group (e.g. `wall`, met by `wall-1` or `wall-north`) | `/mga arena <arena> region <group>-1 set` |
| missing region per team (e.g. `quarter-1` up to `quarter-4`) | `/mga arena <arena> region <region> set` |
| changes blocks but no saved map | `/mga arena <arena> map save` |
| changes blocks but WorldEdit isn't installed | install WorldEdit or FastAsyncWorldEdit |
| fewer spawns than teams (a warning: teams share spawns) | `/mga arena <arena> spawn add` |
| spawns tagged for no team or role, such as an old team id (a warning: they are no team's own) | `/mga arena <arena> spawn list`, then `spawn remove <number>` and `spawn add <team>` |
| race: a checkpoint without its number, or a number skipped | `/mga arena <arena> region checkpoint-<n> set` (and `remove` the wrongly named one) |
| race: a track point without its section and number, in a section the course doesn't have, or a number skipped in its section | `/mga arena <arena> region track-point-<section>-<n> set` (and `remove` the wrongly named one); see [Race courses](../games/race.md#race-courses) |

When a join fails, players hear whether the game is busy (all its arenas are in use), not ready (no arena is set up for
it) or can't be played (its file didn't load); staff with `minigami.admin` also get the reasons. Startup and
`/mga reload` log the findings to the console, each only once until it changes.

A key that still uses an old name is listed by `/mga doctor` and logged as
`Deprecated: games/x.yml: vehicle: renamed to 'vehicles'; boat is [oak-boat], none is []; the old name still works for now, a later version refuses it`.
The file still loads, since a deprecation isn't a problem. Set the new name; setting both names is a problem, so the file is
left out.
