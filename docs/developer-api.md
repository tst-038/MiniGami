# Developer API

MiniGami saves a player's own state (inventory, health, location) when it takes them over and gives it back
afterwards. A player is **in a match** from the moment MiniGami takes them over, until their own state is back: waiting
for a match (also in place), playing, eliminated, spectating, and the whole of a game night including the breaks
between games. Anything you give a player in that span is lost, so check first or wait for the leave event.

Depend on the api (`compileOnly("io.github.tst-038:minigami-api:<version>")`; every release is on
[GitHub Packages](https://github.com/tst-038?tab=packages&repo_name=MiniGami), add
`maven("https://maven.pkg.github.com/tst-038/MiniGami")` with a GitHub token that can read packages) and list
it in your `paper-plugin.yml` under `dependencies: server: MiniGami: { load: BEFORE, required: false, join-classpath: true }`
(`join-classpath` lets your plugin see MiniGami's classes; or `softdepend: [MiniGami]` in `plugin.yml`), and guard your
code for it being absent. The types are in `io.github.tst_038.minigami.api.presence`:

- `MiniGamiPlayers`, a Bukkit service: `isInMatch(UUID)`
- `MiniGamiPlayerJoinEvent`: MiniGami took the player over (once, even when a game night moves them between games)
- `MiniGamiPlayerLeaveEvent`: the player has their own state back, so it is safe to give items here; fired exactly
  once per join, also when a match is stopped, a player is kicked, or the plugin is disabled. Players who quit for good get it
  during their quit. A player who quit with time to rejoin still counts as in the match (rejoining is not a new
  join); the event fires when their time runs out or the match ends, usually while they are offline, so
  `getPlayer()` is empty and you should use `getPlayerId()`.

```java
var players = getServer().getServicesManager().load(MiniGamiPlayers.class); // null without MiniGami

// Don't pick players who are in a match
var candidates = getServer().getOnlinePlayers().stream()
        .filter(p -> players == null || !players.isInMatch(p.getUniqueId())).toList();

// Hold a reward until the player is out
@EventHandler
public void onLeave(MiniGamiPlayerLeaveEvent event) {
    event.getPlayer().ifPresent(player -> giveHeldReward(player));
}
```

Both events run synchronously on the server thread. After a server crash, the saved state is given back at the
player's next login without a leave event, since no join was seen since the restart.

## Rewards

To read the same `saved:` items in your own config, the `io.github.tst_038.minigami.api.loot` package has
`MiniGamiSavedItems`, another Bukkit service: `find(name)` gives a copy of the item saved with `/mga loot save <name>`,
`has(name)` whether there is one. Items can be saved and deleted while the server runs, so look one up when you need it.
`save(name, item)` saves one of an item the way `/mga loot save` does, replacing one of that name (names are lower-case letters,
digits, `_` and `-`, see `isValidName`); it can be found at once, and the returned future completes, off the server thread,
once its file is written. Prefix the names with your plugin's, as they share one folder with every other saved item.
`io.github.tst_038.minigami.api.reward.RewardReader` reads reward entries (`{ saved: crate-key }`, `{ item: diamond }`,
`{ command: ..., name: ... }`) into `Reward`s you can `give(player)`, which throws a `RewardFailedException` when it
couldn't be given (a saved item since deleted, a command that failed); create it with the service:
`new RewardReader(getServer().getServicesManager().load(MiniGamiSavedItems.class))`.
`io.github.tst_038.minigami.api.item.ItemLook` reads how an item looks from the keys next to it, `glow: true` (the
enchantment glint without an enchantment, `false` hides it), `item-model: <key>` (another item's model or one from a
resource pack, such as `myserver:ruby`) and `custom-model-data: <number>`, and `applyTo(item)` puts it on a stack, on
top of a saved item too. Loot table items and saved items take the same keys.

## Keeping stats outside matches

`MiniGamiStats`, a Bukkit service in `io.github.tst_038.minigami.api.stat` (a stat is
`io.github.tst_038.minigami.core.stat.Stat`), lets your plugin keep stats that show up in MiniGami's stats commands,
leaderboards (all time, weekly and monthly) and `%mg_...%` placeholders. Pick a game id no MiniGami game uses (lower
case letters, digits and dashes) and call it from the server thread. Amounts are added as of today, negative ones take
away, and `played` and `wins` are MiniGami's own and refused, as are stats kept per course (`Stat.perCourse()`), since these
amounts have no arena or variant. Storing happens in the background and failures are
logged by MiniGami. Profiles of players who are online and the leaderboards load the change again on the next server tick, in the background.

Give each stat a display name in MiniGami's `messages/en.yml`, as `stats.name.<stat>` (`seconds-on-hill` in the
example below). Games that were removed from the configuration but still have stored stats appear in `/mg stats`.

```java
var stats = getServer().getServicesManager().load(MiniGamiStats.class); // null without MiniGami
if (stats != null) {
    stats.add("koth", Map.of(player.getUniqueId(), Map.of(new Stat("seconds-on-hill"), 1L)));
}
```

## Reading a course's saved stats

A `Feature` reads what a player has done on the match's course through its `MatchContext`: `bestRuns(ids)` gives each
one's fastest whole run with its splits, and `courseStats(ids, stats)` the per-course stats such as a race's
`section-1` (`Stat.perCourse()`), keyed as storage keeps them. A player or stat without an amount is left out. Both
complete on the server thread, with nothing when nothing is stored or it can't be read, and `courseStats` refuses a stat
not kept per course. Features still only write stats with `count`, so these are the saved amounts, updated when a match
ends with a result.

## Setting up regions

`MiniGamiSetup`, a Bukkit service in `io.github.tst_038.minigami.api.setup`, gives your plugin the tools MiniGami's
arena commands use, for regions you keep in your own config: `selection(player, id)` is the box around the player's WorldEdit
selection as a `Region` (empty without WorldEdit, `hasWorldEdit()` tells it from nothing being selected), `select(player, region)`
makes a region their selection, and `show(player, region)` outlines it in particles for them alone for a few seconds. Write
what you save with `Region.toConfig()` and `ConfigLocations.write(location)`; they read back with `Region.read` and `ConfigLocations.read`.
`ConfigFiles.update(path, change)`, in `io.github.tst_038.minigami.api.config`, changes a YAML file the way MiniGami's own commands
do: it keeps the comments, writes through a temp file and makes one change at a time. It is blocking IO, so run it off the server thread.
`DyedBlocks.scan(region, DyedBlocks.DYED)` (or `DyedBlocks.GLASS`, or any `Predicate<Material>`), in `io.github.tst_038.minigami.api.region`,
remembers a region's dyeable blocks once; `paint(DyeColor)` colours those, keeping their facing, and `restore()` puts them back as they were. Use it on the server thread.

```java
var setup = getServer().getServicesManager().load(MiniGamiSetup.class); // null without MiniGami
setup.selection(player, "hill").ifPresentOrElse(hill -> {
    getConfig().set("hill", hill.toConfig());
    getConfig().set("spawn", ConfigLocations.write(player.getLocation()));
    saveConfig();
    setup.show(player, hill);
}, () -> player.sendMessage(setup.hasWorldEdit() ? "Select the hill first." : "Install WorldEdit."));
```

## Commands that edit your files

`io.github.tst_038.minigami.api.config` and `api.command` give your plugin the `set`/`unset`/`add`/`remove`/`info` commands MiniGami has,
for its own config and messages, so admins set everything up in game the same way everywhere:

- `FileEditor(folder, messages, fileIo, serverThread, reload, logger)` is the one write path: `edit(sender, file, change, check)`
  changes the file off the server thread, runs your loader's `check` on the server thread, and writes it (comments kept) only
  when it has no problems; `editAndReload(...)` then tells the sender and calls your reload. A change throws
  `FileEditor.Refusal(messageKey, tags...)` to refuse with a message of yours, or `IllegalArgumentException` to show a problem.
  `set(sender, file, key, text, check)` reads the text as YAML (`5`, `[a, b]`, `{ y: 0 }`, quotes for text, `here` for the
  player's location), makes a single value a list of one where your loader wants a list, and `unset` takes a key out.
  `add(sender, file, key, text, check)` puts one value at the end of a key's list (starting it if missing) and `remove` takes the
  first entry matching the text off it, so lists longer than a chat line can be edited.
- `EditableFile(fileEditor, "config.yml", check)` is one file to edit by command; hand it each load with
  `loaded(config, YamlFiles.keys(config, reader), problems)` so keys and values complete from what your `ConfigReader` asked for.
- `MessageEditor(fileEditor, messages, "messages/en.yml", bundled)` sets, unsets and shows texts of your messages file; only keys
  it has can be set.
- `EditCommands.config("config", file, "/myplugin config set ")` and `EditCommands.messages("messages", messageEditor,
  "/myplugin messages set ")` are the Brigadier nodes; add your permission with `.requires(...)`. `EditCommands.set`/`unset`/`add`/`remove`
  build the bare nodes for files of your own kind.

The texts these send (`edit.set`, `edit.invalid`, `info.value`, `edit.message-set`, ...) come with the api, in
`api-messages.yml` next to `Messages`, so your messages file needs none of them; put a key in it only to word that text
differently, with the same placeholders. `%prefix%` is your own prefix.

```java
var files = new FileEditor(getDataPath(), messages, task -> getServer().getAsyncScheduler().runNow(this, t -> task.run()),
        task -> getServer().getGlobalRegionScheduler().execute(this, task), this::reload, getLogger());
var config = new EditableFile(files, "config.yml", yaml -> MyConfigLoader.load(yaml).problems());
commands.then(EditCommands.config("config", config, "/myplugin config set ").requires(admin))
        .then(EditCommands.messages("messages", new MessageEditor(files, messages, "messages/en.yml", bundled),
                "/myplugin messages set ").requires(admin));
```

## Commands that act on several players

`PlayerTargets` in `io.github.tst_038.minigami.api.command` gives your commands MiniGami's way with players: take the
argument from `PlayerTargets.argument()` (a name or a selector), read it with `PlayerTargets.resolve(context, name)`, and
act with `PlayerTargets.each(messages, sender, players, action, noneKey, summaryKey, tags...)`. The action does it for one
player and tells the audience it is given how it went; with one player that is the sender, with several it is silent and the
sender hears `summaryKey` once, with `%count%` and `%total%`. With none, the sender hears `noneKey`.

## Bans

`MiniGamiBans`, a Bukkit service in `io.github.tst_038.minigami.api.ban`, shares the bans of [`/mga ban`](operations/commands-permissions.md#bans) with your
plugin. `register(plugin, scope)` adds a scope players can be banned from (lower-case letters, digits, `_` and `-`; not
`all` or `nights`); register it when your plugin enables, and it goes when your plugin is disabled. `ban(player, scope)`
is the ban that keeps the player out of that scope, a ban from `all` too, or empty; it reads memory, so check it on
every way into your activity. `bans()` lists those that have not ended. `ban(...)` and `unban(player, scope)` change bans
and return futures that complete on the server thread once storage has them. `MiniGamiPlayerBannedEvent` fires on the
server thread when a ban is made; `getBan().covers(scope)` says whether it is one for you, so take the player out then.

```java
var bans = getServer().getServicesManager().load(MiniGamiBans.class); // null without MiniGami
bans.register(this, "koth");

// On each way in
var ban = bans.ban(player.getUniqueId(), "koth");
if (ban.isPresent()) {
    player.sendMessage("Banned from KOTH: " + ban.get().reason().orElse("no reason"));
    return;
}

@EventHandler
public void onBanned(MiniGamiPlayerBannedEvent event) {
    if (event.getBan().covers("koth")) {
        event.getPlayer().ifPresent(this::sendOut);
    }
}
```

## Showing a sidebar

MiniGami's matches and game nights set players' scoreboards too, so don't call `player.setScoreboard` for a sidebar of your own:
the boards would overwrite each other and give back stale ones. `MiniGamiBoards`, a Bukkit service in
`io.github.tst_038.minigami.api.board`, owns it. `claim(plugin, player, board, priority)` shows your board and returns a
`BoardClaim`; `release()` gives it up. A player sees the claim with the highest `BoardPriority` (`MATCH`, `NIGHT`, then
`PLUGIN`, the one to use), of equal ones the latest. When a claim is released the next one shows, and when none is left the
player gets the board they had before the first claim. A player's claims are dropped when they quit and a plugin's when it is
disabled. Call it on the server thread.

```java
var boards = getServer().getServicesManager().load(MiniGamiBoards.class); // null without MiniGami
var claim = boards.claim(this, player, myBoard, BoardPriority.PLUGIN);
// ... later, when the player leaves your area:
claim.release();
```

## Menus

`io.github.tst_038.minigami.api.menu` makes paged chest menus, such as a shop. A `Menu` is always a double chest: the top
five rows hold your items (45 a page), the bottom row is the bar, with a previous-page arrow in its first slot and a
next-page arrow in its last, each only where there is a page to go to, and an item of yours in the middle. Implement
`MenuContent`: the `title()`, the `items()`, the `centre()` item, the two arrows for a page (counted from 0) and the
page count, and optionally a `filler()` for the rest of the bar and `clickEmpty` for clicks on empty slots. You word
everything, page numbers included. A `MenuItem` has an icon, a click handler that gets a `MenuClick` (player, click
type, menu and `Place`), and optionally a `Place` (page and slot 0-44); items without one fill the next free slot.
`Menu.open(player, content)` opens it, `refresh()` asks the content again and redraws it in place (after a purchase,
say), `page(n)` turns the page, and `Menu.of(player)` finds the menu a player has open. MiniGami cancels every click
and drag in a menu, shift-clicks from the player's own inventory too, and hands the clicks on, so menus need MiniGami
enabled. Use them on the server thread.

```java
Menu.open(player, new MenuContent() {
    public Component title() { return Component.text("Shop"); }
    public List<MenuItem> items() { return List.of(MenuItem.of(ItemStack.of(Material.DIAMOND), click -> buy(click.player()))); }
    public Optional<MenuItem> centre() { return Optional.empty(); }
    public ItemStack previous(int page, int pages) { return arrow("Page " + page + "/" + pages); }
    public ItemStack next(int page, int pages) { return arrow("Page " + (page + 2) + "/" + pages); }
});
```

## Renaming a config key

A `Setting` can name the key it had before, so files that still use the old name load for one minor release instead of
failing:

```java
Setting.of("vehicles", Kind.choices(VehicleType.class), "what racers ride")
        .renamedFrom("vehicle", Kind.choice(FormerVehicle.class).map(FormerVehicle::vehicles),
                "boat is [oak-boat], none is []")
        .orElse(Set.of())
```

`renamedFrom(old, kind, hint)` reads the old key through `ConfigReader.read` using `kind`, which turns the old value into
the setting's, and adds `hint` to the warning. Setting both names is reported as a problem. To retire the old name, stop
declaring `renamedFrom` and call `ConfigReader.refuse(old, "renamed to '<new>'")` in the loader for one release, then
delete that line.

## Building from source

Requires Java 25. The Gradle wrapper downloads everything else.

```bash
./gradlew build
```

The plugin jar ends up in `paper/build/libs/`. `./gradlew runServer` starts a local Paper test server with the plugin.
`./gradlew publishToMavenLocal` publishes `minigami-api` and `minigami-core` for other plugins to compile against, and
`minigami-plugin`, the plugin jar, for their test servers. Publishing a GitHub release puts the same on GitHub Packages.

Changing a text in `paper/src/main/resources/messages/en.yml` means appending the text it had in the last release to its key in
`messages/en-former-defaults.yml` (the header there says why); servers keep the file they were installed with, and the old text
is how an unedited one is told apart from an admin's. `BundledFormerDefaultsTest` fails until you do (it compares with the last
`v*` tag, so it is skipped in a checkout without tags).

The project is split into modules: `core` (game logic, no server code), `api` (what games and features build on),
`features`, `stats`, `gamenight`, the `games/*`, and `paper` (the plugin itself).
