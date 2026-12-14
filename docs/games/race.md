# Race

Race is a course of numbered checkpoints ending at a finish, ridden on foot, in a boat (`vehicles`) or flying with an
elytra the kit gives. Racers pass the checkpoints in order and the finish ends each lap; `laps` says how many times round.
Skipping checkpoints, using the reset item, landing (`reset-on-landing`) or falling (`reset-drop`) puts a racer back at the
last checkpoint they passed, boat and all. The winner depends on `mode`: in `race` the first over the finish wins and the
others are placed by how far they got; in `elimination` the last racers are out every time the leader completes a lap; in
`time-trial` the fastest run before the time is up wins. When `play-seconds` runs out, whoever got furthest wins a race or
an elimination, and the fastest run wins a time trial; racers as far along share a place, and an equally fast time-trial
run set earlier ranks ahead.

Every racer's best run on a course is kept with its split times: at each checkpoint and lap they are told how far ahead
(green) or behind (red) their personal best they are, and finishing faster tells them it is a new personal best. While
racing, the action bar shows their race time, lap time, lap and checkpoint.

## Arena

The arena needs:

- spawns for the starting grid, behind the finish line, so nobody crosses the line before the first checkpoint. Set
  `spawns: { order: in-order }` in the game file so racers take the spawn list from number 1 on; which racer gets which
  place is still random. See [Spawns](../configuration/files-and-hud.md#spawns).
- a `finish` region, a gate across the whole course. It ends each lap and the race.
- at least one checkpoint, as regions `checkpoint-1`, `checkpoint-2`, … in the order they are ridden. Number them from 1
  without gaps, and make each a gate across the whole course so nobody can ride round it.
- optionally `track-point-<section>-<n>` regions along the sections between gates, to keep the place live between
  checkpoints (see [Race courses](#race-courses)).

Select each region with WorldEdit and run, for a course with 2 checkpoints:

```
/mga arena harbor spawn add                  # once per grid place; spawn list numbers them
/mga arena harbor spawn list
/mga arena harbor region checkpoint-1 set
/mga arena harbor region checkpoint-2 set
/mga arena harbor region finish set
/mga arena harbor region track-point-1-1 set     # optional: track points of section 1
/mga arena harbor region track-point-2-1 set     # optional: track points of section 2
/mga arena harbor region track-point-3-1 set     # optional: track points of section 3
/mga doctor harbor
```

`/mga doctor <arena>` reports, as blocking problems, an arena without spawns, without `finish`, or without any
`checkpoint-…` region; a checkpoint whose name has no number or whose numbers skip one; a track point whose name has no
section and number, that names a section the course does not have (a course with 2 checkpoints has 3 sections), or that
skips a number within its section. A course needs at least two gates, so an arena always needs a checkpoint and the
finish.

## Phases

| Phase | Length | Game mode | What happens |
|---|---|---|---|
| waiting | until the start countdown ends | unchanged | Players wait where the game puts them; `waiting: arena` or `lobby` decides where. |
| racing | `play-seconds`, default 600 s | adventure | The course is laid out, racers line up at the spawns, each racer is handed a vehicle from `vehicles`, and the race runs. In `race` and `elimination` it also ends when everyone still in finished, or `finish-seconds` after the first finish; an infinite elimination ends when one racer is left, and a time trial with `attempts` set when every racer still in has used them. |
| ending | 10 s (`ending-seconds` changes it) | adventure | The winner is announced and the match closes. |

## Settings

Every key is optional. A value outside its range, a mode that does not fit `laps`, or an unknown key is reported by the
loader, and the game does not load until it is fixed.

| Setting | Default | Range / values | Does |
|---|---|---|---|
| `mode` | `race` | `race`, `elimination`, `time-trial` | The kind of race and how it is won. See [Modes](#modes). |
| `laps` | `1` | whole number 1–100, or `infinite` | How many times round the course. `infinite` works only in `elimination`; an elimination race with a number needs 2 or more. |
| `attempts` | `infinite` | whole number 1–100, or `infinite` | Time trial only: how many finished runs each racer gets to set their fastest. After their last one they stay where they are and keep their fastest; `infinite` lets them go as often as fit in `play-seconds`. |
| `eliminate-per-lap` | `1` | whole number 1–100 | Elimination only: how many of the last racers are out each time the leader completes a lap. At least one racer always stays in. |
| `regroup` | `false` | `true`, `false` | Elimination only: after racers are put out, everyone still racing goes back to their own start spot and begins the next lap together. Their race order and lap go back to the leader's, their lap time starts over and their race time keeps going, and the run no longer counts as a whole one for a personal best; fastest laps and section times still count. There is no freeze or countdown. |
| `play-seconds` | `600` | whole number 30–86400 | The most the race lasts, in seconds. Time up places the racers by how far they got, or by fastest run in a time trial. |
| `finish-seconds` | `60` | whole number 0–3600 | Once the first racer finishes, how long the others have left. `0` waits for everyone, or for `play-seconds`. A race and an elimination have a finish line; a time trial runs until `play-seconds` and ignores this. |
| `vehicles` | `[]` | any of `oak-boat`, `spruce-boat`, `birch-boat`, `jungle-boat`, `acacia-boat`, `dark-oak-boat`, `mangrove-boat`, `cherry-boat`, `pale-oak-boat`, `poplar-boat`, `bamboo-raft`; `[]` for none | What racers ride. Each racer is given one of these picked at random, which they cannot leave until the race is over; a racer who comes back after quitting may get another. List a single one for every racer to have the same. `[]` runs, or flies with what the kit gives. `vehicle` is the old name for this key: `vehicle: boat` still reads as `[oak-boat]` and `vehicle: none` as `[]`, with a warning until the next minor release, after which it is refused. |
| `missed-checkpoints` | `1` | whole number 1–100 | How many checkpoints in a row a racer may skip before being sent back to the last one they passed. `1` lets them skip none; with `2` one skipped checkpoint is let go until they turn back for it. |
| `reset-drop` | no limit | whole number 1–4096 | Blocks below the last checkpoint they passed before a racer still racing is sent back, such as after falling off the course. A finished racer who drops below the finish is put back there. Left out, any drop is allowed. |
| `reset-on-landing` | `false` | `true`, `false` | Send a racer still racing back when they land on a block after flying with an elytra. They are set gliding again if they still wear one. |
| `reset-item` | none | any material | An item, named `race.reset-item`, put in their last hotbar slot; right clicking it sends a racer still racing back to the last checkpoint they passed, such as when a boat is stuck. It cannot be dropped, and it is taken away when they are out or finished. Left out, there is no reset item. |
| `live-bar` | `true` | `true`, `false` | Show racers their race time, lap time, lap, checkpoint and last split in the action bar all the time, refreshed every other tick. A checkpoint, missed or sent-back bar replaces it for two seconds. |
| `announce` | `[lead, final-lap, finish]` | any of `lead`, `final-lap`, `laps`, `finish`; `[]` for none | What everyone in the match is told about the racers. See [Race announcements and standings](#race-announcements-and-standings). |
| `standings-lines` | `5` | whole number 1–15 | The most racers `%standings%` lists. The viewer's own line is always among them; a sidebar shows at most 15 lines in all. |

The four combinations the loader rejects are `laps: infinite` outside an elimination race ("only an elimination race
can have infinite laps"), an elimination race with fewer than 2 laps ("it needs 2 laps or more, or infinite"), a
number of `attempts` outside a time trial ("only a time trial has attempts"), and `regroup: true` outside an elimination
race ("only an elimination race regroups").

`/mga gametype race info` lists these in game; change one of a game with `/mga game <game> set <key> <value>`, or one of
its variants with `/mga game <game> variant <variant> set <key> <value>`. Keys every game type shares, such as
`min-players`, `max-players`, `waiting`, `spawns`, `features`, `hud`, `messages` and `variants`, are described in
[Game files](../configuration/game-files.md).

## Modes

**`race`** is the plain race: everyone goes round the course `laps` times, the first to complete them wins, and finishers
are placed in the order they finished. Racers who did not finish are placed by how far round they got: the gates they
passed, and of those at the same gate, who got there first (see [Race courses](#race-courses)). The phase ends when
everyone still in has finished, or `finish-seconds` after the first finish, or when `play-seconds` is up. Racers who got
equally far share a place, as do teams whose best racer got equally far.

**`elimination`** puts racers out as laps are completed: the first racer to complete a lap puts the last
`eliminate-per-lap` racers who are still racing out, and at least one racer always stays in. The last racer left wins, or
whoever finished first. With `laps: infinite` it goes on until one racer is left; with a number of laps, that number must
be 2 or more, because the race also ends when its laps are done. Everyone hears `race.eliminated` for each racer put out,
and racers who are out come last in `%standings%` and the placings. If `play-seconds` runs out first, whoever got furthest
wins. Eliminated racers keep watching.

With `regroup: true`, everyone still racing after an elimination goes back to their own start spot for the next lap
(`race.regrouped`), as if they had all just completed the lap the leader did: their laps and race order go back to the
leader's, so they share a place until the next gate, their lap time starts over while their race time keeps going, and
there is no freeze or countdown. The run from a regroup is no whole run of the course, so it never becomes a personal
best or a `best-time`, though its fastest lap and clean section times still count. A racer who is offline is regrouped
too and put at their start when they come back.

**`time-trial`** lets racers go as often as they like until `play-seconds` is up, or until they have finished the
`attempts` they get. Every finish tells the racer their run time, their fastest run and the place that puts them in and
starts them over from where they started; with `attempts` set it also says how many they have left
(`race.attempts-left`). On their last attempt they get `race.run-done-last` instead, then `race.attempts-used`, and they
stay where they are with their vehicle taken away. Everyone is told when a run is the fastest of all so far
(`race.fastest-run`). The phase ends when every racer still in the match is done, or `play-seconds` runs out. There are no
standings and no lead announcement in a time trial, where each racer rides their own runs; `%place%` is the place by
fastest run. An equally fast run set earlier ranks ahead, and racers who set the same time on the same tick share a
place; racers without a finished run place after everyone with one.

`laps` applies to all three modes: `1` is a course from the start to the finish, and each later lap ends by crossing
`finish` again. A racer starting behind the line crosses `finish` before the first checkpoint, which is ignored rather
than counted as a lap. In a race with `laps: infinite` no racer ever finishes, so it goes on until one racer is left or the
time is up.

Sending a racer back covers missed checkpoints, the reset item, `reset-drop`, `reset-on-landing`, dying and rejoining: all
of them put the racer at the last checkpoint they passed, or at their start before they passed one. Only racers still
racing are sent back and can use the reset item; the item is taken away when a racer is out or finished, racers who are
out stay where they are, and a finished racer who drops or dies goes back to the finish. A racer still racing in a boat is
seated in it again at that spot, and a flyer is set gliding again if they still wear an elytra. A death needs no `respawn-seconds` wait
in a race. Being put somewhere, by a send-back or by any other teleport, means the way there passes no gates and the
section being ridden does not count towards that racer's section times.

## Race courses

A race course is made of regions in the arena: `checkpoint-1`, `checkpoint-2`, … in the order they are ridden, and the
`finish`, which also ends each lap. A lap has a section per gate: section 1 from the start (or the finish) to
`checkpoint-1`, section 2 from there to `checkpoint-2`, and the last from the last checkpoint to the finish.

Racers are ordered (the `%place%` in the HUD, who is out in an elimination race, and how racers who didn't finish place)
by the checkpoints they passed, and of those at the same checkpoint, by who got there first. On a long section that means
the place only changes at the next checkpoint. **Track points** make it change on the way: regions
`track-point-<section>-<n>` along a section, numbered from 1 in the order they are ridden. Of two racers in the same section,
the one who passed more of its track points is ahead, and of those who passed as many, whoever got there first.

Track points are no checkpoints: they give no points, no split times or section times, nothing is said when a racer
passes one, and missing one never sends a racer back. A racer who skips one is counted as having passed it once they pass
the next one, riding back through them gains nothing, and a racer sent back to their last checkpoint has passed none of
its section's track points again. Courses without track points race exactly as before.

Put them where racers can overtake, closer together on bends: the order between two track points is by who passed the
last one first, so they decide how live the place is. For a course with 2 checkpoints (3 sections), select each area
with WorldEdit and run:

```
/mga arena harbor region checkpoint-1 set
/mga arena harbor region checkpoint-2 set
/mga arena harbor region finish set
/mga arena harbor region track-point-1-1 set     (section 1: start to checkpoint-1)
/mga arena harbor region track-point-1-2 set
/mga arena harbor region track-point-2-1 set     (section 2: checkpoint-1 to checkpoint-2)
/mga arena harbor region track-point-3-1 set     (section 3: checkpoint-2 to the finish)
/mga doctor harbor
```

Make track points as wide as the course, like the checkpoints, so nobody rides around them. `/mga doctor` tells you about
a track point without its section and number (`track-point-hairpin`), one in a section the course doesn't have (`track-point-4-1`
with 2 checkpoints) and a number skipped in a section (`track-point-2-1` and `track-point-2-3` without `track-point-2-2`).

## Race announcements and standings

Everyone in a race, racers who are out and spectators too, hears how the others are doing. Which of it is told is the
game setting `announce`, a list of:

| Announcement | Tells everyone | Message |
|---|---|---|
| `lead` | a racer took the lead, once they kept it for 3 seconds; swapping places back and forth within that time says nothing, nor does the first leader right after the start | `race.lead` |
| `final-lap` | a racer began the last lap, with their place and last lap time | `race.final-lap` |
| `laps` | a racer began a lap, with their place and last lap time; also the last one when `final-lap` is left out | `race.lap-started` |
| `finish` | a racer finished, with their place, time and, after the winner, how far behind the winner; without it only the racer is told | `race.finished` |

The default is `announce: [lead, final-lap, finish]`: lap after lap of every racer would fill the chat in a race of many
racers, while the lead and the final lap tell the story. `announce: []` announces nothing; `announce: [lead, laps, final-lap, finish]`
everything. Lap announcements go to everyone but the racer, who gets their own lap message. In a race with `laps: infinite`, which has no
total and so no final lap, `race.lap-started-infinite` and `race.lead-infinite` are used instead. The lead isn't announced in a time
trial, where the fastest run is.

`%standings%` on a sidebar line of its own lists the racers in race order (the order of `%place%`): their place, name in
their colour, then the lap they are on and how far they are from the viewer (green `+` for a racer behind the viewer in the race order, red `-` for one ahead, nothing on the viewer's own line), or their race time
once they finished, or that they are out. Racers who are out come last. It shows at most `standings-lines` racers (default 5),
the viewer's own line always among them, marked: when they are further back, the last line is theirs. A sidebar shows at most 15
lines in all, so keep `standings-lines` and the other lines within that, or the viewer's line may be cut off. Spectators, and racers who are out or finished, see the first racers and their gap to the leader in gray. Gaps are timed like sectors in Formula 1: every checkpoint, finish and track point is a timing point, and the gap is how much later the racer behind reached the furthest timing point both reached, so it changes only as someone passes one. Right after an overtake between two timing points the gap is left out until the racer overtaken reaches the next one, so it never contradicts the order. The lines are the messages `race.standings.racing`, `.finished`, `.out`, `.gap-behind`, `.gap-ahead`, `.gap-leader` and `.own`. `boat-race.yml` and
`elytra-race.yml` show it below the other lines:

```
Time: 2:41
Lap: 3/3
Checkpoint: 1/4
Place: 2/5
Finish closes: 0:48

1. Alex ✔ 2:03.450
» 2. Sam L3 +0:04.200
3. Robin L2 +0:11.950
4. Kim L2 +0:12.300
5. Jo out
```

`%sections%` on a sidebar line of its own lists every section of the lap the viewer is riding, one line each, against
their all-time best for that section on this course: the saved `section-<n>` stats. Green `-` is faster than that best,
red `+` slower and yellow `±` exactly as fast; a section without a best yet shows its time once ridden, `—` means it was
not ridden cleanly (sent back, teleported, died or rejoined during it, so it is not compared and does not change the
best), `…` is the one being ridden and a plain `S<n>` is not reached yet. A clean section ridden earlier in the match
becomes the best for the sections after it, so a later lap or run compares with it too. In a multi-lap race the first lap
starts from the grid, so its section 1 is a standing start and usually reads red against flying laps; the saved stat
already mixes the two and keeps the lowest. In a time trial every run starts from the same line, so its sections compare
like with like. The lines of the lap just ended, including its last section's gap, stay visible between the laps of a
race and the runs of a time trial, until the first section of the next lap is ridden; a racer who finished keeps their
last lap's lines, and spectators or racers who are out get none. The sidebar
limit of 15 lines applies to the sections as well as to `%standings%`, so leave room for a course with many of them.
`boat-race.yml` and `elytra-race.yml` show it in their time-trial variants.

A time trial has no standings: racers there each ride their own runs, and `%place%` is their fastest.

## Examples

An excerpt of the bundled `boat-race.yml`, its comments kept (the variants' sidebar lines are left out):

```yaml
# Everyone races their own boat round a course of checkpoints, three laps, and the first over the finish wins. Those who
# don't finish rank by how far they got. Leaving the boat isn't possible, nobody takes damage, and who skips a checkpoint
# goes back to the last one they passed, boat and all.
# The arena needs: spawns on the water behind the finish line (/mga arena example spawn add), the checkpoints in order as
# regions checkpoint-1, checkpoint-2 and so on (/mga arena example region checkpoint-1 set), each a gate across the whole
# course so no one gets round it, and a region called finish (/mga arena example region finish set), which also ends each lap.
# Racers start behind the finish: crossing it before the first checkpoint doesn't count.
gametype: race
name: "<aqua>Boat Race"
# race: the first over the finish wins. See the variants below for elimination and time-trial.
mode: race
min-players: 2
max-players: 12
# Players wait in the arena; set a lobby (/mga lobby set) and use "lobby" to keep them out of it until the start.
waiting: arena
arenas: [example]
# With several arenas, open each new match in any free one rather than the first.
# arena-pick: random
# The grid: players take the arena's spawns from number 1 on (/mga arena example spawn list); who gets which is random.
spawns: { order: in-order }
laps: 3
# The most the race lasts; who hasn't finished by then ranks by how far they got.
play-seconds: 600
# Once someone finishes, the others have this long to finish too (0 = until play-seconds is up).
finish-seconds: 60
# What the racers ride, each given one of these at random. List a single one to give everyone the same.
vehicles: [oak-boat, spruce-boat, birch-boat, jungle-boat, acacia-boat, dark-oak-boat, mangrove-boat, cherry-boat, pale-oak-boat, poplar-boat, bamboo-raft]
# How many checkpoints a racer may skip in one go before being sent back to the last one they passed (1 = none).
missed-checkpoints: 1
# Right click this item to go back to the last checkpoint, such as when stuck.
reset-item: red_dye
# Show racers their times, lap and checkpoint in the action bar all the time (the text is race.bar in messages).
live-bar: true
# Send back a racer who drops this many blocks below their last checkpoint, such as off the course.
# reset-drop: 10
features:
  racing:
    no-damage: { causes: [all] }
    no-hunger: {}
hud:
  sidebar:
    racing:
      - ""
      - "<gray>Time: <yellow>%time%"
      - "<gray>Lap: %lap%"
      - "<gray>Checkpoint: %checkpoint%"
      - "<gray>Place: %place%"
      - "<gray>Finish closes: <yellow>%finish%"
      - ""
      - "%standings%"
variants:
  elimination:
    # Every time the leader completes a lap, the racer in last place is out; the last one left wins. The laps go on until then,
    # or until play-seconds is up: whoever got furthest wins.
    name: "<aqua>Boat Race <gray>(Elimination)"
    mode: elimination
    min-players: 3
    # A number of laps, or infinite to go on until one racer is left. A number needs 2 laps or more.
    laps: infinite
    # How many of the last racers are out every time the leader completes a lap. At least one always stays in.
    eliminate-per-lap: 1
    # Put everyone still in back on the grid for the next lap after every elimination.
    # regroup: true
  time-trial:
    # Ten minutes to set the fastest time: every finish starts you over from the start, and your fastest run counts.
    name: "<aqua>Boat Race <gray>(Time Trial)"
    mode: time-trial
    min-players: 1
    laps: 1
    # How many finished runs each racer gets to set their fastest; infinite, as many as fit in play-seconds.
    # attempts: 3
```

The `elimination` variant turns the boat race into last-one-standing on infinite laps, and the `time-trial` variant lets
one racer at a time try for the fastest time; both also change the sidebar lines, which this excerpt trims.

An excerpt of the bundled `elytra-race.yml`, its comments kept (the variants' sidebar lines are left out):

```yaml
# Everyone flies a course of checkpoints with an elytra and rockets, and the first through the finish wins. Those who
# don't finish rank by how far they got. Who lands, or skips a checkpoint, goes back to the last one they passed and flies on.
# The arena needs: spawns on a platform from which to jump (/mga arena example spawn add), the checkpoints in order as
# regions checkpoint-1, checkpoint-2 and so on (/mga arena example region checkpoint-1 set), such as rings in the air, and a
# region called finish (/mga arena example region finish set).
gametype: race
name: "<light_purple>Elytra Race"
# race: the first through the finish wins. See the elimination and time-trial variants below.
mode: race
min-players: 2
max-players: 12
# Players wait in the arena; set a lobby (/mga lobby set) and use "lobby" to keep them out of it until the start.
waiting: arena
arenas: [example]
# The grid: players take the arena's spawns from number 1 on (/mga arena example spawn list); who gets which is random.
spawns: { order: in-order }
laps: 1
# The most the race lasts; who hasn't finished by then ranks by how far they got.
play-seconds: 300
# Once someone finishes, the others have this long to finish too (0 = until play-seconds is up).
finish-seconds: 30
# How many checkpoints a racer may skip in one go before being sent back to the last one they passed (1 = none).
# A ring is easy to fly past: here a racer who skips one isn't sent back yet and can turn round for it.
missed-checkpoints: 2
# Touching the ground after flying puts a racer back at their last checkpoint, gliding again.
reset-on-landing: true
# Right click this item to go back to the last checkpoint.
reset-item: red_dye
# Show racers their times, lap and checkpoint in the action bar all the time (the text is race.bar in messages).
live-bar: true
features:
  racing:
    kit: { items: [elytra unbreakable, firework_rocket 64] }
    no-damage: { causes: [all] }
    no-hunger: {}
hud:
  sidebar:
    racing:
      - ""
      - "<gray>Time: <yellow>%time%"
      - "<gray>Checkpoint: %checkpoint%"
      - "<gray>Place: %place%"
      - "<gray>Finish closes: <yellow>%finish%"
      - ""
      - "%standings%"
variants:
  elimination:
    # Every time the leader completes a lap, the racer in last place is out; the last one left wins. The laps go on until then,
    # or until play-seconds is up: whoever got furthest wins.
    name: "<light_purple>Elytra Race <gray>(Elimination)"
    mode: elimination
    min-players: 3
    # A number of laps, or infinite to go on until one racer is left. A number needs 2 laps or more.
    laps: infinite
    # How many of the last racers are out every time the leader completes a lap. At least one always stays in.
    eliminate-per-lap: 1
    # Put everyone still in back on the grid for the next lap after every elimination.
    # regroup: true
  time-trial:
    # Five minutes to set the fastest flight: every finish starts you over from the start, and your fastest run counts.
    name: "<light_purple>Elytra Race <gray>(Time Trial)"
    mode: time-trial
    min-players: 1
    # How many finished runs each racer gets to set their fastest; infinite, as many as fit in play-seconds.
    # attempts: 3
```

The `elimination` and `time-trial` variants repeat the boat race's, with this course's name and sidebar; the base game
stays a one-lap race that sends a racer who lands back to their last checkpoint. The kit gives an unbreakable elytra and
64 firework rockets, and `no-damage` keeps the flight safe.

## Stats and HUD

The game keeps these stats for every racer:

| Stat | Means |
|---|---|
| `fastest-lap` | The racer's fastest single lap, the last one included. |
| `best-time` | The racer's fastest complete race, over all its laps; in a time trial, their fastest run. |
| `top-speed` | Their highest speed over the last second, in blocks per second, so a single tick's bump does not count. |
| `section-1`, `section-2`, … | Their fastest time through each section of a lap, one for every section the arena's course has. A section only counts when it was ridden cleanly: being sent back or teleported during it leaves it out. |
| `finishes` | The complete races they finished; in a time trial, every finished run adds one. |
| `laps` | How many laps they completed, the last one included. |

`fastest-lap`, `best-time`, `top-speed` and the section times are kept per course: per arena and variant, with the game
itself counting as a variant of its own. A time trial's one-lap run is never compared with a race of three laps on the same
arena. The race also counts the gates a racer passed as points, but returns no points stat: gates passed across matches
say nothing. See [Stats and placeholders](../operations/stats-placeholders.md) for reading and comparing them.

These values work in the game's sidebar and boss bar:

| HUD value | Shows |
|---|---|
| `%lap%` | The lap the racer is on, such as `2/3` (`race.hud-lap`), or just `2` with infinite laps (`race.hud-lap-infinite`). |
| `%checkpoint%` | The checkpoints they passed this lap out of a lap's, such as `1/4` (`race.hud-checkpoint`). |
| `%place%` | Their place among the racers, such as `2/5` (`race.hud-place`); in a time trial, their place by fastest run. |
| `%attempt%` | Time trial: the run being ridden out of the attempts they get, such as `2/3` (`race.hud-attempt`), or just `2` with infinite attempts (`race.hud-attempt-infinite`). |
| `%best-time%` | Time trial: their fastest finished run, `m:ss.mmm` (`race.hud-best-time`); blank before they finish one. |
| `%race-time%` | Their race time in whole seconds, `m:ss`; it stands still once they finish. |
| `%lap-time%` | Their time in the current lap in whole seconds, `m:ss`; after finishing, their last lap. |
| `%finish%` | A countdown for the others once the first racer finished, `m:ss`; blank before that, and with `finish-seconds: 0`. |
| `%standings%` | The race order, a line per racer, on a sidebar line of its own (see [Race announcements and standings](#race-announcements-and-standings)). |
| `%sections%` | Every section of the lap being ridden, one line each, against the racer's best for it, on a sidebar line of its own (see [Race announcements and standings](#race-announcements-and-standings)). |

The bundled sidebars read `%time%`, the shared clock of the phase (the time left in the racing phase), for the first
line; `%race-time%` and `%lap-time%` are each racer's own. The sidebar and boss bar refresh four times a second. With
PlaceholderAPI they are `%mg_match_lap%`, `%mg_match_checkpoint%`, `%mg_match_place%`, `%mg_match_attempt%`,
`%mg_match_best-time%`, `%mg_match_race-time%` and `%mg_match_lap-time%`.

## Messages

The race's texts are the `race:` section of `messages/en.yml`; the course problems `/mga doctor` reports are under the
`diagnosis` section. A game file can give its own wording with `messages:`, which is the section and key as written in the
file, for that game only:

```yaml
messages:
  race:
    finished: "%prefix%%player% <gold>crossed the line #%place%"
```

Every key is changed in game with `/mga messages set <key> <text>`, such as `race.finished`, and brought back with
`/mga messages unset <key>`.

| Keys | When |
|---|---|
| `go`, `go-infinite` | At the start, with the laps and checkpoints. |
| `checkpoint` | Action bar on passing a checkpoint. |
| `bar`, `bar-infinite` | The live action bar while racing (`live-bar`). |
| `lap`, `lap-infinite` | To the racer completing a lap that is not the last. |
| `delta-ahead`, `delta-behind` | The `%delta%` in a checkpoint or lap bar, against their personal best. |
| `personal-best` | To a racer finishing faster than ever on this course. |
| `finished`, `finished-gap` | A racer's finish, and how far behind the winner. |
| `closing` | Everyone after the first finish, with `finish-seconds` set. |
| `lap-started`, `lap-started-infinite` | Everyone else when a racer begins a lap (`laps` announcement). |
| `final-lap` | Everyone else when a racer begins the last lap (`final-lap` announcement). |
| `lead`, `lead-infinite` | Everyone when a racer keeps the lead (`lead` announcement). |
| `eliminated` | Everyone for each racer put out in an elimination race. |
| `regrouped` | Everyone after an elimination puts everyone still in back on the grid (`regroup`), with the lap they all begin. |
| `run-done`, `run-done-last`, `attempts-left`, `attempts-used`, `fastest-run` | A time-trial run and its result, the same on the last attempt, how many attempts are left, that they are used up, and everyone when a run is the fastest so far. |
| `missed`, `sent-back` | Action bars when a racer skipped too many checkpoints, or was put back. |
| `reset-item` | The name of the item `reset-item` hands out. |
| `standings.racing`, `.finished`, `.out`, `.gap-behind`, `.gap-ahead`, `.gap-leader`, `.own` | The lines of `%standings%`. |
| `sections.faster`, `.slower`, `.even`, `.first`, `.unclean`, `.riding`, `.upcoming` | The lines of `%sections%`. |
| `hud-lap`, `hud-lap-infinite`, `hud-checkpoint`, `hud-place`, `hud-attempt`, `hud-attempt-infinite`, `hud-best-time` | The texts of `%lap%`, `%checkpoint%`, `%place%`, `%attempt%` and `%best-time%`. |
| `race-checkpoint-unnumbered`, `race-checkpoint-missing`, `race-track-point-unnumbered`, `race-track-point-off-course`, `race-track-point-missing` | Course problems in the `diagnosis` section, found by `/mga doctor` and named `race-…`. |

## Tips

- Line the spawns up behind the finish, and make every gate as wide as the course. A checkpoint that leaves a gap lets
  racers skip it; the race only sends them back when `missed-checkpoints` is reached.
- A boat race needs no damage and no hunger (as the examples above set them); without `no-damage`, racers in boats can be
  hurt and their boats broken.
- An elytra race usually sets `reset-on-landing: true` and allows one missed checkpoint (`missed-checkpoints: 2`), since
  rings in the air are easy to fly past. The kit must give the elytra and rockets.
- `finish-seconds: 0` does not end the race when the first racer finishes; it waits for everyone or for `play-seconds`.
  The default gives the others one minute.
- A send-back or any other teleport makes the section being ridden unclean, so it earns no section time. The same goes
  for a racer who dies during it.
- Only an elimination race can have `laps: infinite`; a race or time trial needs a number, and an elimination race with a
  number needs 2 or more. `attempts` is a time trial's alone: left out, racers go as often as they like.
- Keep `standings-lines` and the sidebar's other lines within its 15-line limit, or the viewer's own line can be cut off.
- Times and speeds only compare per course, so keep variants with different lap counts apart when reading leaderboards.
