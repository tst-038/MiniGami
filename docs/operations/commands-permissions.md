# Commands and permissions

## Commands

Players use `/mg`; staff use `/mga`. Typing any command without its final argument shows what can follow, so you can click your
way through. The tables below give an overview. Where a command takes `<players>`, name one player or use a selector
such as `@a[distance=..10]`; the sender hears one summary for all of them. `/mga` itself needs `minigami.helper` or
`minigami.ban`, and each part is hidden from anyone without the rank it needs.

**Players**

| Command | |
|---|---|
| `/mg list` | Games you can join |
| `/mg join <game> [variant|default] [arena]` | Join a game; `default` or no variant plays the game itself, and naming an arena picks it (`minigami.join.arena`) |
| `/mg leave` | Leave your match or queue |
| `/mg stats [player] [game] [stat]` | Stats |
| `/mg stats <player> <game> arena <arena>` | Stats on one arena |
| `/mg leaderboard <game> [stat] [variant]` | Leaderboard |
| `/mg leaderboard <game> <stat> arena <arena> [variant]` | Leaderboard of one arena |
| `/mg party invite <player>` · `accept <leader>` · `leave` · `kick <player>` · `disband` · `list` | Parties; `kick` and `disband` are for the leader |
| `/mg night join` · `leave` · `standings` | Game nights |
| `/mg schedule join [schedule]` | Join the game a schedule just opened; without a schedule, the one that called you. A leader brings the party only when every online member may answer it |

**Staff**

| Command | Rank |
|---|---|
| `/mga match list` · `/mga match <match> info` · `/mga match <match> kick <players>` · `/mga leave <players>` (out of whatever match they are in) | helper |
| `/mga match <match> start` · `end` · `phase <phase>` · `pause` · `resume` · `stop` · `add <players>` | mod |
| `/mga start` (start your match, or the first one waiting, without waiting for more players) | mod |
| `/mga ban <players> [scope] [length] [reason...]` · `/mga unban <players> [scope]` (also an offline name) · `/mga bans [player]`; see [Bans](#bans) | ban (mod) |
| `/mga night start <night>` · `begin` · `next` · `skip` · `pause` · `resume` · `end` · `add <players>` (a selector passes staff over) · `team <players> <team>` | host |
| `/mga night kick <players>` | host or helper |
| `/mga night list` · `info <night>` · `create <id> <game> [name]` · `delete <night>` · `edit <night> set, unset, add, remove <key> [value]` | admin |
| `/mga night edit <night> playlist list` · `playlist add <game> [variant]` · `playlist remove <n>` · `playlist move <n> <to>` · `playlist points <n> <place> <points>` · `playlist taking-part <n> <points>` | admin |
| `/mga schedule list` | helper |
| `/mga schedule now <schedule> [game] [variant]` · `next <schedule> [game] [variant]` · `start <schedule>` · `skip <schedule>` · `cancel <schedule>` · `pause <schedule>` · `resume <schedule>` | mod |
| `/mga schedule join <schedule> <players>` · `info [<schedule>]` · `create <id> <game> <when>` · `delete <schedule>` · `edit <schedule> set, unset, add, remove <key> [value]` | admin |
| `/mga arena list` · `/mga arena create <id>` (in your world) · `/mga arena <arena> info` · `tp` | admin |
| `/mga arena <arena> spawn list` · `spawn add [team]` (where you stand) · `spawn remove <number>` | admin |
| `/mga arena <arena> spawn waiting set` · `spawn waiting remove` · `spawn spectator set` · `spawn spectator remove` · `spawn respawning set` · `spawn respawning remove` (`waiting` and `spectate` also work directly on the arena, without `spawn`) | admin |
| `/mga arena <arena> region list` · `region <region> set` (from your WorldEdit selection) · `remove` · `select` · `show` · `schematic` (save it) · `schematic load` (onto your WorldEdit clipboard) · `schematic paste` | admin |
| `/mga arena <arena> loot list` · `show` · `add <tables>` · `remove` · `mark <tables>` · `mark off` · `selection add <tables>` · `selection remove` | admin |
| `/mga arena <arena> terrain preview <group> <style> [seed]` | admin |
| `/mga arena <arena> map save` (your WorldEdit selection) · `map select` (put the saved map in your WorldEdit selection) · `map reset` (paste the saved map again now) | admin |
| `/mga arena <arena> set, unset, add, remove <key> [value]` · `delete` · `rename <new>` | admin |
| `/mga game list` · `/mga game create <id> <gametype> <arena>` · `/mga game <game> info` · `<game> enable` · `<game> disable` · `<game> set, unset, add, remove <key> [value]` · `<game> delete` · `<game> rename <new>` | admin |
| `/mga game <game> variant create <variant> <name>` · `variant <variant> info` · `set, unset, add, remove <key> [value]` · `delete` | admin |
| `/mga gametype list` · `/mga gametype <id> info` · `/mga options [gametype]` | admin |
| `/mga kit list` · `save <name>` (your inventory) · `preview <name>` (look without taking) · `get <name>` (into an empty inventory, to change and save again) · `delete <name>` | admin |
| `/mga loot list` · `info <table>` · `roll <table>` · `save <name>` (the item in your hand) · `delete <name>` | admin |
| `/mga config info` · `config set, unset, add, remove <key> [value]` · `/mga messages set <key> <text>` · `unset <key>` · `info <key>` (any message, `prefix` included; `unset` goes back to the bundled text) | admin |
| `/mga lobby set` · `/mga lobby tp` | admin |
| `/mga player <player> snapshot [restore]` | admin |
| `/mga join <game> <players> [variant|default] [arena]` | admin |
| `/mga stats add, set <player> <game> <stat> <amount>` · `reset <player> [game]` · `reset-game <game> [variant]` (each reset asks for `confirm`) | admin |
| `/mga placeholders [game]` (the placeholders that exist) | helper or ban (anyone who can use `/mga`) |
| `/mga reload` · `/mga doctor [game or arena]` · `/mga debug` | admin |

`add <key> <value>` and `remove <key> <value>` after any `set`/`unset` (config, arena, game, variant, night and schedule
`edit`) change one entry of a list, so a long list never has to fit in one command. Commands that use where you stand or
look (arena and spawn points, regions from your WorldEdit selection, map save and select, kit save, loot marking) need a
player; the rest also run from the console.

Where a command takes players (`join`, `leave`, `schedule join`, `match <match> add` and `kick`, `night add`, `kick` and
`team`), a name picks one player and a selector such as `@a` or `@a[distance=..30]` picks several. Commands that add
players pass over staff (`minigami.helper` or `minigami.host`) a selector picks, so `@a` doesn't bring in the host or the
admins; add one by name to bring them in.

## Permissions

| Permission | Default | Gives |
|---|---|---|
| `minigami.admin` | op | Set up arenas, games, kits and config, reload, restore players; includes `mod` |
| `minigami.mod` | op | Start, stop and change matches, run game nights; includes `helper`, `host` and `ban` |
| `minigami.helper` | op | List and inspect matches, kick players from matches and game nights |
| `minigami.host` | op | Run game nights |
| `minigami.ban` | op | Ban players with `/mga ban`, `/mga unban` and `/mga bans` |
| `minigami.play.<game>` | everyone (`minigami.play.*`) | Join that game; gives its variants too |
| `minigami.play.<game>.<variant>` | everyone (`minigami.play.<game>`) | Join that variant |
| `minigami.join.arena` | everyone | Pick the arena to join with `/mg join` |
| `minigami.night.join.<night>` | everyone (`minigami.night.join`) | Join that game night and hear when it opens |
| `minigami.schedule.join.<schedule>` | everyone (`minigami.schedule.join`) | Hear and join that schedule's games, whatever `minigami.play.<game>` or `.<game>.<variant>` says |

A game's node is also the parent of each of its variants' nodes, so a denial on the game reaches its variants. The base
game has no node of its own; it uses the game's node, because any name for it could also be a variant's id. Playing,
seeing or hearing about a variant asks only for the variant's node, never the game's as well.

| What an admin sets | What happens |
|---|---|
| nothing | every game and variant is playable |
| `minigami.play.<game>: false` | that game and all its variants are denied |
| `minigami.play.*: false` | every game and variant is denied |
| `minigami.play.<game>.<variant>: false` | only that variant is denied; the game and its other variants still work |
| the game `false` and a variant `true` | that variant is playable, so a rank can have only one variant: with LuckPerms a node set directly wins over one implied by its parent, so deny the game and allow one variant works; with plain Bukkit attachments the result can depend on order, so deny unwanted variants one by one when portability matters |
| the base game denied and its variants allowed | only under LuckPerms: set the game false and each variant true |

In LuckPerms, a wildcard such as `minigami.play.<game>.*` covers the variants but not the base game, which is the game's
own node. Game nights and schedules ignore these nodes, as their own permissions say.

To keep one schedule or night for a rank, set its own permission to false for everyone and true for that rank,
for instance `minigami.schedule.join.hour-game-solo`.

## Bans

`/mga ban <players> [scope] [length] [reason...]` keeps players out of part of the server, for a length like `30m`, `2h`,
`7d` or `1d12h`, or for good without one. The scope is `all` (everything below), `nights` (game nights and the games
schedules open), `game:<game>` (one game), or one another plugin registered, such as `koth`; without a scope the ban is
from `all`. The reason is free text after the scope or length, e.g. `/mga ban Steve game:spleef 7d griefing`. Banning again
in a scope replaces the ban there. `/mga unban <player> [scope]` lifts one scope or all of a player's bans, also of a player
who is offline, and `/mga bans [player]` lists the bans that have not ended.

A banned player can't join by any way in, a party, a game night, a schedule's call or staff adding them, and hears the
time left and the reason; a party leader hears it for their members. A player who is in a match or night the ban covers
is taken out at once, or when they log in if they were offline.
