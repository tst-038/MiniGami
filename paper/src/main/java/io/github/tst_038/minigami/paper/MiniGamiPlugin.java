package io.github.tst_038.minigami.paper;

import io.github.tst_038.minigami.api.config.ConfigFiles;
import io.github.tst_038.minigami.api.config.ConfigProblem;
import io.github.tst_038.minigami.api.config.FileEditor;
import io.github.tst_038.minigami.api.config.YamlFiles;
import java.util.Map;
import io.github.tst_038.minigami.api.feature.FeatureFactory;
import io.github.tst_038.minigami.api.game.GameType;
import io.github.tst_038.minigami.api.loot.ItemCatalog;
import io.github.tst_038.minigami.api.loot.MiniGamiSavedItems;
import io.github.tst_038.minigami.api.ban.MiniGamiBans;
import io.github.tst_038.minigami.api.board.MiniGamiBoards;
import io.github.tst_038.minigami.api.setup.MiniGamiSetup;
import io.github.tst_038.minigami.api.loot.LootTables;
import io.github.tst_038.minigami.api.terrain.BlockCatalog;
import io.github.tst_038.minigami.api.terrain.TerrainStyles;
import io.github.tst_038.minigami.api.menu.MenuListener;
import io.github.tst_038.minigami.api.message.MessageEditor;
import io.github.tst_038.minigami.api.message.FormerDefaults;
import io.github.tst_038.minigami.api.message.Messages;
import io.github.tst_038.minigami.api.presence.MiniGamiPlayers;
import io.github.tst_038.minigami.api.reward.RewardReader;
import io.github.tst_038.minigami.api.stat.MiniGamiStats;
import io.github.tst_038.minigami.api.registry.IdRegistry;
import io.github.tst_038.minigami.api.stat.StatGroup;
import io.github.tst_038.minigami.core.storage.Migrations;
import io.github.tst_038.minigami.core.storage.SqliteStorage;
import io.github.tst_038.minigami.core.storage.Storage;
import io.github.tst_038.minigami.gamenight.template.NightTemplate;
import io.github.tst_038.minigami.itemrace.ItemRace;
import io.github.tst_038.minigami.paper.ban.BanAdmin;
import io.github.tst_038.minigami.paper.ban.PluginBans;
import io.github.tst_038.minigami.paper.arena.Arena;
import io.github.tst_038.minigami.paper.arena.ArenaLoader;
import io.github.tst_038.minigami.paper.arena.ArenaMaps;
import io.github.tst_038.minigami.paper.setup.PluginSetup;
import io.github.tst_038.minigami.paper.arena.ArenaSetup;
import io.github.tst_038.minigami.paper.arena.LootSetup;
import io.github.tst_038.minigami.paper.arena.TerrainSetup;
import io.github.tst_038.minigami.paper.command.GamesCommand;
import io.github.tst_038.minigami.paper.config.Settings;
import io.github.tst_038.minigami.paper.config.SettingsLoader;
import io.github.tst_038.minigami.paper.diagnosis.Doctor;
import io.github.tst_038.minigami.paper.diagnosis.Hosting;
import io.github.tst_038.minigami.paper.edit.ConfigEditor;
import io.github.tst_038.minigami.paper.edit.GameRenamer;
import io.github.tst_038.minigami.paper.info.ConfigInfo;
import io.github.tst_038.minigami.paper.match.ActiveMatches;
import io.github.tst_038.minigami.paper.match.MatchAdmin;
import io.github.tst_038.minigami.paper.match.PublicMatches;
import io.github.tst_038.minigami.paper.match.RunningMatches;
import io.github.tst_038.minigami.paper.game.Game;
import io.github.tst_038.minigami.paper.game.GameLoader;
import io.github.tst_038.minigami.paper.hud.MatchValues;
import io.github.tst_038.minigami.paper.item.InventoryPreview;
import io.github.tst_038.minigami.paper.kit.KitAdmin;
import io.github.tst_038.minigami.paper.kit.SavedKits;
import io.github.tst_038.minigami.paper.loot.LootAdmin;
import io.github.tst_038.minigami.paper.loot.SavedItems;
import io.github.tst_038.minigami.paper.night.NightReport;
import io.github.tst_038.minigami.paper.board.PluginBoards;
import io.github.tst_038.minigami.paper.night.NightSidebar;
import io.github.tst_038.minigami.paper.night.NightStore;
import io.github.tst_038.minigami.paper.night.NightTemplateLoader;
import io.github.tst_038.minigami.paper.night.NightValues;
import io.github.tst_038.minigami.paper.night.Nights;
import io.github.tst_038.minigami.paper.schedule.Schedule;
import io.github.tst_038.minigami.paper.schedule.ScheduleLoader;
import io.github.tst_038.minigami.paper.schedule.ScheduleRewards;
import io.github.tst_038.minigami.paper.schedule.Schedules;
import io.github.tst_038.minigami.paper.party.PartyService;
import io.github.tst_038.minigami.paper.permission.PlayPermissions;
import io.github.tst_038.minigami.paper.presence.PlayerPresence;
import io.github.tst_038.minigami.paper.session.PlayerSessions;
import io.github.tst_038.minigami.paper.session.SnapshotAdmin;
import io.github.tst_038.minigami.paper.session.SnapshotStore;
import io.github.tst_038.minigami.paper.stats.BestRuns;
import io.github.tst_038.minigami.paper.stats.CourseStats;
import io.github.tst_038.minigami.paper.stats.DayRollover;
import io.github.tst_038.minigami.paper.stats.Leaderboards;
import io.github.tst_038.minigami.paper.stats.PlayerProfiles;
import io.github.tst_038.minigami.paper.stats.PluginStats;
import io.github.tst_038.minigami.paper.stats.StatPlaceholders;
import io.github.tst_038.minigami.paper.stats.StatsExpansion;
import io.github.tst_038.minigami.paper.stats.StatsRecorder;
import io.github.tst_038.minigami.paper.stats.PlaceholderGuide;
import io.github.tst_038.minigami.paper.stats.StatsAdmin;
import io.github.tst_038.minigami.paper.stats.StatsView;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import net.kyori.adventure.audience.Audience;
import org.bukkit.command.CommandSender;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.event.HandlerList;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

public final class MiniGamiPlugin extends JavaPlugin {

    /** Example games written to games/ on the first start only; admins change or delete them like any other game. */
    static final List<String> EXAMPLE_GAMES = List.of("spleef.yml", "king-of-the-hill.yml", "domination.yml", "team-deathmatch.yml",
            "hide-and-seek.yml", "infection.yml", "build-battle.yml", "the-wall.yml", "shifting-maze.yml", "tnt-run.yml", "pole-duel.yml", "paint.yml", "king.yml", "item-race.yml",
            "boat-race.yml", "elytra-race.yml");

    /** Example loot tables written to loot/ the first time the folder is missing, which games and loot points can use as they are. */
    static final List<String> EXAMPLE_LOOT = List.of("junk.yml", "common.yml", "rare.yml", "op.yml", "chest.yml", "christmas/junk.yml", "christmas/rare.yml",
            "old-rares/op.yml");

    /** Example terrain styles written to terrain/ the first time the folder is missing. */
    static final List<String> EXAMPLE_TERRAIN = List.of("plains.yml", "desert.yml", "snowy.yml", "forest.yml", "badlands.yml", "ores/vanilla.yml");

    private static final String MESSAGES = "messages/en.yml";
    private static final String FORMER_MESSAGES = "messages/en-former-defaults.yml";

    private final IdRegistry<GameType> gametypes = new IdRegistry<>(GameType::id);
    private final IdRegistry<FeatureFactory> features = new IdRegistry<>(FeatureFactory::id);
    private final IdRegistry<StatGroup> statGroups = new IdRegistry<>(StatGroup::id);
    private SavedKits kits;
    private SavedItems savedItems;
    private RewardReader rewardReader;
    /** The tables of the last load; a game keeps the ones it was loaded with. */
    private volatile LootTables lootTables = LootTables.NONE;
    private volatile TerrainStyles terrainStyles = TerrainStyles.NONE;
    private GameLoader gameLoader;
    private IdRegistry<Arena> arenas = new IdRegistry<>(Arena::id);
    private ArenaMaps maps;
    private IdRegistry<Game> games = new IdRegistry<>(Game::id);
    private IdRegistry<NightTemplate> nightTemplates = new IdRegistry<>(NightTemplate::id);
    private IdRegistry<Schedule> schedules = new IdRegistry<>(Schedule::id);
    /** Read from other threads too, such as the storage thread refreshing leaderboards. */
    private volatile Settings settings = Settings.DEFAULTS;
    private Leaderboards leaderboards;
    /** Rescheduled, and so refreshed at once, when a load changes the leaderboard settings; started by the first load, so the first boards have the configured size. */
    private ScheduledTask leaderboardRefresh;
    private ActiveMatches matches;
    private SnapshotStore snapshots;
    private Nights nights;
    private Storage storage;
    private DayRollover dayRollover;
    private ConfigEditor editor;
    private ConfigInfo info;
    private Doctor doctor;
    private Messages messages;
    private PlayPermissions playPermissions;
    /** Counts config loads, so one that finishes after a newer one doesn't overwrite it. */
    private final AtomicInteger configLoads = new AtomicInteger();
    /** Who asked for a load that hasn't finished; the newest load answers them all, also those of loads it overtook. */
    private final Queue<Audience> requesters = new ConcurrentLinkedQueue<>();
    /** Whether anyone waiting asked for a reload that any problem stops. */
    private YamlConfiguration bundledMessages;
    private FormerDefaults formerMessages;

    @Override
    public void onEnable() {
        bundledMessages = loadBundledMessages();
        formerMessages = loadFormerMessages();
        // Until the first load has read the admin's copy.
        messages = new Messages(bundledMessages, getLogger());
        kits = new SavedKits(getDataPath().resolve("kits"), getLogger());
        savedItems = new SavedItems(getDataPath().resolve("items"), getLogger(), task -> getServer().getAsyncScheduler().runNow(this, ignored -> task.run()));
        // Plugins that use saved items read them in their onEnable, before the first config load has finished.
        savedItems.replace(savedItems.read());
        playPermissions = new PlayPermissions(getServer().getPluginManager());
        snapshots = new SnapshotStore(getDataPath().resolve("snapshots"), getLogger());
        storage = new SqliteStorage(getDataPath().resolve("stats.db"), new Migrations(getClass().getClassLoader(), "storage/sqlite"), "MiniGami storage", getLogger());
        Executor serverThread = task -> getServer().getGlobalRegionScheduler().execute(this, task);
        var profiles = new PlayerProfiles(storage, serverThread, Clock.systemDefaultZone(), getLogger());
        getServer().getPluginManager().registerEvents(profiles, this);
        // Players already online after a reload of the plugin.
        getServer().getOnlinePlayers().forEach(player -> profiles.join(player.getUniqueId(), player.getName()));
        leaderboards = new Leaderboards(storage, serverThread, getLogger(), Clock.systemDefaultZone(), this::cachedName, () -> settings.leaderboards().size(),
                (game, stat) -> games.find(game).flatMap(found -> found.stat(stat)));
        // The weekly and monthly stats change with the date, not only with matches.
        // Paper's async scheduler rejects a delay below 1.
        dayRollover = new DayRollover(Clock.systemDefaultZone(), (delay, task) -> getServer().getAsyncScheduler().runDelayed(this,
                ignored -> serverThread.execute(task), Math.max(1, delay.toMillis()), TimeUnit.MILLISECONDS)::cancel, () -> {
            profiles.reloadOnline();
            leaderboards.refresh();
        });
        dayRollover.start();
        getServer().getPluginManager().registerEvents(new StatsRecorder(storage, profiles, Clock.systemDefaultZone(), getLogger()), this);
        getServer().getPluginManager().registerEvents(leaderboards, this);
        var parties = new PartyService(this, storage, messages, () -> settings.partyInviteTicks());
        parties.load();
        var matchValues = new MatchValues();
        var nightValues = new NightValues();
        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            StatsExpansion.register(this, new StatPlaceholders(leaderboards, profiles), matchValues, nightValues);
        }
        getServer().getServicesManager().register(MiniGamiSavedItems.class, savedItems, this, ServicePriority.Normal);
        rewardReader = new RewardReader(savedItems);
        var presence = new PlayerPresence(getServer());
        getServer().getServicesManager().register(MiniGamiPlayers.class, presence, this, ServicePriority.Normal);
        getServer().getServicesManager().register(MiniGamiStats.class, new PluginStats(storage, profiles, leaderboards, serverThread, Clock.systemDefaultZone(), getLogger()), this,
                ServicePriority.Normal);
        var sessions = new PlayerSessions(this, snapshots, getLogger(), presence);
        getServer().getPluginManager().registerEvents(sessions, this);
        matches = new ActiveMatches(getLogger());
        BuiltIns.gametypes(ItemRace::obtainable).forEach(gametypes::register);
        BuiltIns.features(kits::find, () -> lootTables, savedItems::find, () -> terrainStyles,
                task -> getServer().getAsyncScheduler().runNow(this, ignored -> task.run()), getLogger()::info,
                () -> getServer().filterAudience(audience -> audience instanceof CommandSender sender && sender.hasPermission("minigami.admin"))).forEach(features::register);
        BuiltIns.statGroups().forEach(statGroups::register);
        var boards = new PluginBoards(getServer());
        getServer().getPluginManager().registerEvents(boards, this);
        getServer().getServicesManager().register(MiniGamiBoards.class, boards, this, ServicePriority.Normal);
        var bans = new PluginBans(storage, () -> games.ids(), getServer(), messages, serverThread, Clock.systemUTC(), getLogger());
        bans.load();
        getServer().getPluginManager().registerEvents(bans, this);
        getServer().getServicesManager().register(MiniGamiBans.class, bans, this, ServicePriority.Normal);
        var setup = new PluginSetup(this);
        getServer().getServicesManager().register(MiniGamiSetup.class, setup, this, ServicePriority.Normal);
        maps = new ArenaMaps(this, messages, () -> settings.blocksPerTick(), setup);
        gameLoader = new GameLoader(gametypes, features, statGroups, Hosting.checks(maps.hasWorldEdit(), () -> lootTables), messages::keys);
        doctor = new Doctor(messages, getLogger(), () -> games);
        var running = new RunningMatches(this, () -> settings.lobby(), () -> settings.playerColours(), sessions, messages, matches, maps, matchValues, boards, bans, new BestRuns(storage, serverThread, getLogger()), new CourseStats(storage, serverThread, getLogger()), RandomGenerator.getDefault());
        getServer().getPluginManager().registerEvents(running, this);
        var publicMatches = new PublicMatches(this, () -> games, messages, running, parties, bans, doctor);
        var nightReport = new NightReport(getServer(), messages, () -> settings.teamPalette());
        nights = new Nights(this, messages, () -> nightTemplates, () -> games, running, () -> settings.lobby(), sessions, parties, new NightStore(storage, getLogger()), nightReport,
                new NightSidebar(this, messages, nightReport, boards), nightValues, Clock.systemUTC(), RandomGenerator.getDefault(), doctor, bans);
        getServer().getPluginManager().registerEvents(nights, this);
        // The server's own time zone: schedules are written in server time.
        var scheduleRewards = new ScheduleRewards(this, messages, RandomGenerator.getDefault());
        getServer().getPluginManager().registerEvents(scheduleRewards, this);
        var scheduled = new Schedules(this, messages, () -> schedules, () -> games, publicMatches, running, nights::isRunning, scheduleRewards,
                Clock.systemDefaultZone(), RandomGenerator.getDefault(), bans);
        getServer().getPluginManager().registerEvents(new InventoryPreview(), this);
        getServer().getPluginManager().registerEvents(new MenuListener(), this);
        var snapshotAdmin = new SnapshotAdmin(this, snapshots, sessions, messages);
        var fileEditor = new FileEditor(getDataPath(), messages, task -> getServer().getAsyncScheduler().runNow(this, ignored -> task.run()), serverThread,
                this::loadAfterEdit, getLogger());
        editor = new ConfigEditor(this, fileEditor, messages, gametypes, gameLoader, () -> arenas, () -> games, () -> settings, rewardReader, running::isArenaInUse, this::loadAfterEdit);
        var arenaSetup = new ArenaSetup(() -> arenas, editor, maps, running::isArenaInUse, messages, setup, () -> settings.teamPalette());
        var lootSetup = new LootSetup(() -> arenas, () -> lootTables, editor, maps, messages, this);
        getServer().getPluginManager().registerEvents(lootSetup, this);
        var terrainSetup = new TerrainSetup(() -> arenas, () -> terrainStyles, maps, running::isArenaInUse,
                task -> getServer().getAsyncScheduler().runNow(this, ignored -> task.run()), messages, this);
        info = new ConfigInfo(messages, editor, fileEditor, gametypes, features, () -> arenas, () -> games, () -> nightTemplates, () -> schedules, running::isArenaInUse);
        var statsView = new StatsView(profiles, leaderboards, () -> games, getServer(), messages, getLogger());
        var statsAdmin = new StatsAdmin(storage, profiles, leaderboards, statsView, serverThread, messages, getLogger());
        var gameRenamer = new GameRenamer(this, messages, editor, running::isGameInUse, statsAdmin::renameGame, this::loadAfterEdit);
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            event.registrar().register(GamesCommand.playerRoot(messages, publicMatches, running, parties, nights, scheduled, statsView), "Join, leave and see stats of minigames");
            event.registrar().register(GamesCommand.adminRoot(messages, publicMatches, running, new MatchAdmin(running, messages, getServer(), bans), editor, gameRenamer, arenaSetup, lootSetup, terrainSetup, info,
                    new MessageEditor(fileEditor, messages, MESSAGES, bundledMessages,
                            () -> settings.teamPalette().ids().stream().map(id -> "team." + id).toList()), gametypes.ids(), snapshotAdmin, new KitAdmin(this, kits, messages), new LootAdmin(this, () -> lootTables, savedItems, messages), nights, scheduled,
                    statsView, statsAdmin, new PlaceholderGuide(statsView, messages), new BanAdmin(bans, messages, getServer(), getLogger()), bans::scopes, doctor, () -> settings.lobby(), this::loadAfterEdit), "Manage minigames");
        });
        loadConfig(null);
        // The global region scheduler is the main thread on Paper and keeps the door open for Folia.
        getServer().getGlobalRegionScheduler().runAtFixedRate(this, task -> matches.tick(), 1, 1);
        getServer().getGlobalRegionScheduler().runAtFixedRate(this, task -> scheduled.tick(), 20, 20);
    }

    /** Refreshes the leaderboards now, and then as often as the settings say. */
    private void scheduleLeaderboards() {
        if (leaderboardRefresh != null) {
            leaderboardRefresh.cancel();
        }
        leaderboardRefresh = getServer().getGlobalRegionScheduler().runAtFixedRate(this, task -> leaderboards.refresh(), 1, settings.leaderboards().refreshTicks());
    }

    /** From the server's user cache only, so it never blocks; empty for players it has forgotten. */
    private Optional<String> cachedName(UUID id) {
        var profile = getServer().createProfile(id);
        return profile.completeFromCache() ? Optional.ofNullable(profile.getName()) : Optional.empty();
    }

    /**
     * Reads the files, messages included, off the server thread, then validates them on it, since that looks up worlds.
     * At startup whatever is valid is loaded, so the server comes up; after that, a load with any
     * problem changes nothing, and running matches keep the config they started with either way.
     *
     * @param requester who asked for the load and hears how it went; {@code null} at startup
     */
    private void loadConfig(Audience requester) {
        if (requester != null) {
            requesters.add(requester);
        }
        var load = configLoads.incrementAndGet();
        getServer().getAsyncScheduler().runNow(this, task -> {
            var fileProblems = new ArrayList<ConfigProblem>();
            var settingsText = readSettings(fileProblems);
            var messageTexts = readMessages(fileProblems);
            saveExample("arenas", "example/" + ArenaLoader.FILE);
            // The example night and schedule play the bundled games, so they only make sense next to them.
            if (saveExamples("games", EXAMPLE_GAMES)) {
                saveExample(NightTemplateLoader.FOLDER, "example.yml");
                saveExample(ScheduleLoader.FOLDER, "example.yml");
            }
            saveExamples("loot", EXAMPLE_LOOT);
            saveExamples("terrain", EXAMPLE_TERRAIN);
            warnOldModes();
            var arenaFiles = YamlFiles.readFolders(getDataPath().resolve("arenas"), ArenaLoader.FILE);
            var lootFiles = YamlFiles.readTree(getDataPath().resolve("loot"));
            var terrainFiles = YamlFiles.readTree(getDataPath().resolve("terrain"));
            var gameFiles = YamlFiles.read(getDataPath().resolve("games"));
            var nightFiles = YamlFiles.read(getDataPath().resolve(NightTemplateLoader.FOLDER));
            var scheduleFiles = YamlFiles.read(getDataPath().resolve(ScheduleLoader.FOLDER));
            var loadedKits = kits.read();
            var loadedItems = savedItems.read();
            if (!isEnabled()) {
                return;
            }
            getServer().getGlobalRegionScheduler().execute(this, () -> {
                if (load != configLoads.get()) {
                    return;
                }
                var loadedSettings = SettingsLoader.load(settingsText, getServer()::getWorld);
                var loadedArenas = ArenaLoader.load(arenaFiles, getServer()::getWorld, loadedSettings.settings().teamPalette());
                // Before the loot tables, which check the saved items they name.
                savedItems.replace(loadedItems);
                var loadedLoot = LootTables.load(lootFiles, ItemCatalog.server(savedItems::has));
                // Before the games, which check the kit names and loot styles they use.
                kits.replace(loadedKits);
                lootTables = loadedLoot.tables();
                var loadedTerrain = TerrainStyles.load(terrainFiles, BlockCatalog.server());
                terrainStyles = loadedTerrain.styles();
                var loadedGames = gameLoader.load(gameFiles, loadedArenas.entries(), loadedSettings.settings().lobby().isPresent(), loadedSettings.settings().hud(), loadedSettings.settings().start(), messageTexts::isString, loadedSettings.settings().teamPalette());
                var loadedNights = NightTemplateLoader.load(nightFiles, loadedGames.entries());
                var loadedSchedules = ScheduleLoader.load(scheduleFiles, loadedGames.entries(), rewardReader);
                // Also for files with problems, so they can be fixed by command.
                var problems = new ArrayList<>(fileProblems);
                problems.addAll(loadedSettings.problems());
                problems.addAll(loadedLoot.problems());
                problems.addAll(loadedTerrain.problems());
                problems.addAll(loadedArenas.problems());
                problems.addAll(loadedGames.problems());
                problems.addAll(loadedNights.problems());
                problems.addAll(loadedSchedules.problems());
                var deprecations = new ArrayList<ConfigProblem>();
                deprecations.addAll(loadedSettings.deprecations());
                deprecations.addAll(loadedArenas.deprecations());
                deprecations.addAll(loadedGames.deprecations());
                deprecations.addAll(loadedNights.deprecations());
                deprecations.addAll(loadedSchedules.deprecations());
                var gametypeOf = new HashMap<String, String>();
                gameFiles.files().forEach((id, file) -> gametypeOf.put(id, file.getString("gametype", "")));
                var settingsFile = parsed(settingsText);
                editor.keysLoaded(loadedSettings.keys(), loadedArenas.keys(), loadedGames.keys(), gametypeOf, loadedNights.keys(), loadedSchedules.keys(),
                        Map.of(ConfigEditor.Kind.CONFIG, Map.of("", settingsFile), ConfigEditor.Kind.ARENA, Map.copyOf(arenaFiles.files()),
                                ConfigEditor.Kind.GAME, Map.copyOf(gameFiles.files()), ConfigEditor.Kind.NIGHT, Map.copyOf(nightFiles.files()),
                                ConfigEditor.Kind.SCHEDULE, Map.copyOf(scheduleFiles.files())));
                info.loaded(settingsFile, arenaFiles.files(), gameFiles.files(), nightFiles.files(), scheduleFiles.files(), problems, deprecations);
                var waiting = new ArrayList<Audience>();
                for (Audience next; (next = requesters.poll()) != null; ) {
                    waiting.add(next);
                }
                messages.replace(messageTexts);
                loadedSettings.settings().teamPalette().warnings(messages).forEach(getLogger()::warning);
                var boards = settings.leaderboards();
                settings = loadedSettings.settings();
                if (leaderboardRefresh == null || !settings.leaderboards().equals(boards)) {
                    scheduleLeaderboards();
                } else {
                    // The games below may keep their stats differently now, such as per course; the refresh lands after they are set.
                    leaderboards.refresh();
                }
                arenas = loadedArenas.entries();
                games = loadedGames.entries();
                playPermissions.sync(games.ids().stream().collect(Collectors.toMap(Function.identity(), id -> games.find(id).orElseThrow().variants().keySet())));
                nightTemplates = loadedNights.entries();
                playPermissions.syncNights(nightTemplates.ids());
                schedules = loadedSchedules.entries();
                playPermissions.syncSchedules(schedules.ids());
                fileProblems.forEach(problem -> getLogger().warning("Using defaults: " + problem));
                loadedSettings.problems().forEach(problem -> getLogger().warning("Using defaults: " + problem));
                loadedLoot.problems().forEach(problem -> getLogger().warning("Skipped: " + problem));
                loadedArenas.problems().forEach(problem -> getLogger().warning("Skipped: " + problem));
                loadedGames.problems().forEach(problem -> getLogger().warning("Skipped: " + problem));
                loadedNights.problems().forEach(problem -> getLogger().warning("Skipped: " + problem));
                loadedSchedules.problems().forEach(problem -> getLogger().warning("Skipped: " + problem));
                deprecations.forEach(deprecation -> getLogger().warning("Deprecated: " + deprecation));
                getLogger().info("Loaded arenas: " + arenas.ids() + ", games: " + games.ids() + ", loot tables: " + lootTables.ids().size() + ", game nights: " + nightTemplates.ids() + ", schedules: " + schedules.ids());
                var blocking = doctor.loaded(problems, deprecations, gameFiles.files().keySet(), arenaFiles.files().keySet());
                if (requester == null) {
                    // A match the server stopped in the middle of left its arena changed.
                    maps.resetAll(arenas.ids().stream().map(id -> arenas.find(id).orElseThrow()).toList());
                }
                for (Audience audience : waiting) {
                    messages.send(audience, "reload.done", Formatter.number("arenas", arenas.ids().size()),
                            Formatter.number("games", games.ids().size()), Formatter.number("nights", nightTemplates.ids().size()));
                    if (blocking > 0) {
                        messages.send(audience, "reload.findings", Formatter.number("findings", blocking));
                    }
                    if (!problems.isEmpty()) {
                        messages.send(audience, "reload.skipped", Formatter.number("problems", problems.size()));
                        problems.forEach(problem -> messages.send(audience, "reload.problem", Placeholder.unparsed("problem", problem.toString())));
                    }
                    if (!deprecations.isEmpty()) {
                        messages.send(audience, "reload.deprecated", Formatter.number("count", deprecations.size()));
                        deprecations.forEach(deprecation -> messages.send(audience, "reload.deprecation", Placeholder.unparsed("problem", deprecation.toString())));
                    }
                }
            });
        });
    }

    /**
     * After a setup, edit or {@code /mga reload}: loads everything that is valid, so a problem in
     * one file doesn't keep the others out; files with problems are left out and reported.
     */
    private void loadAfterEdit(Audience requester) {
        loadConfig(requester);
    }

    /** Blocking IO. Games used to be called modes; their old files load no more until moved to games/ and converted. */
    private void warnOldModes() {
        var folder = getDataPath().resolve("modes");
        if (!Files.isDirectory(folder)) {
            return;
        }
        try (var paths = Files.list(folder)) {
            var old = paths.map(path -> path.getFileName().toString()).filter(name -> name.endsWith(".yml")).sorted().toList();
            if (!old.isEmpty()) {
                getLogger().warning("The modes/ folder is no longer read; convert " + old + " into games/<id>.yml, with variants under 'variants:'");
            }
        } catch (IOException e) {
            getLogger().warning("Can't read the old modes/ folder: " + e.getMessage());
        }
    }

    /** Blocking IO. See {@link #saveExamples}. */
    private boolean saveExample(String folder, String file) {
        return saveExamples(folder, List.of(file));
    }

    /** Blocking IO. On a fresh install, writes the bundled files into the folder so admins have examples to copy; true if it did. */
    private boolean saveExamples(String folder, List<String> files) {
        if (Files.exists(getDataPath().resolve(folder))) {
            return false;
        }
        files.forEach(file -> saveResource(folder + "/" + file, false));
        return true;
    }

    /** Blocking IO. Writes the bundled file first if the admin has none; an unreadable file counts as empty and is a problem. */
    private String readSettings(List<ConfigProblem> problems) {
        try {
            return readOrSaveBundled(SettingsLoader.FILE);
        } catch (IOException | IllegalArgumentException e) {
            problems.add(new ConfigProblem(SettingsLoader.FILE, "", "can't be read: " + e.getMessage()));
            return "";
        }
    }

    /**
     * Blocking IO. The admin's copy, falling back to the bundled text for keys it lacks; just the
     * bundled text, and a problem, if the copy can't be read.
     */
    private YamlConfiguration readMessages(List<ConfigProblem> problems) {
        var texts = new YamlConfiguration();
        try {
            texts.loadFromString(readOrSaveBundled(MESSAGES));
            if (!formerMessages.outdated(texts, bundledMessages).isEmpty()) {
                texts = upgradeMessages();
            }
            formerMessages.lostPlaceholders(texts, bundledMessages).forEach(line -> getLogger().warning(MESSAGES + ": " + line));
        } catch (IOException | IllegalArgumentException | InvalidConfigurationException e) {
            problems.add(new ConfigProblem(MESSAGES, "", "can't be read: " + e.getMessage()));
            texts = new YamlConfiguration();
        }
        texts.setDefaults(bundledMessages);
        return texts;
    }

    /**
     * Blocking IO. Writes the current default over each text of the admin's file that still is one an earlier release shipped, and
     * returns the file as it is then.
     */
    private YamlConfiguration upgradeMessages() throws IOException, InvalidConfigurationException {
        var count = new AtomicInteger();
        ConfigFiles.update(getDataPath().resolve(MESSAGES), config -> count.set(formerMessages.upgrade(config, bundledMessages).size()));
        getLogger().info("Updated " + count + " texts of " + MESSAGES + " to this version's defaults; they were the defaults of an earlier version, not edited");
        var texts = new YamlConfiguration();
        texts.loadFromString(Files.readString(getDataPath().resolve(MESSAGES)));
        return texts;
    }

    private String readOrSaveBundled(String file) throws IOException {
        var path = getDataPath().resolve(file);
        if (!Files.exists(path)) {
            saveResource(file, false);
        }
        return Files.readString(path);
    }

    @Override
    public void onDisable() {
        if (nights != null) {
            HandlerList.unregisterAll(nights);
        }
        if (matches != null) {
            matches.disposeAll();
        }
        if (nights != null) {
            nights.shutdown();
        }
        // After the matches, so the leave events of players they restore still fire to those who listen.
        getServer().getServicesManager().unregisterAll(this);
        // After the matches: disposing them restores players and queues the deletes of their snapshot files.
        if (snapshots != null) {
            snapshots.close();
        }
        // Before the storage closes: the rollover reschedules itself.
        if (dayRollover != null) {
            dayRollover.stop();
        }
        if (storage != null) {
            storage.close();
        }
    }

    private FormerDefaults loadFormerMessages() {
        try (var reader = new InputStreamReader(Objects.requireNonNull(getResource(FORMER_MESSAGES)), StandardCharsets.UTF_8)) {
            return FormerDefaults.read(reader);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private YamlConfiguration loadBundledMessages() {
        try (var reader = new InputStreamReader(Objects.requireNonNull(getResource(MESSAGES)), StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The settings as read, for completion and info; empty if they don't parse, which the load already reported. */
    private static YamlConfiguration parsed(String text) {
        var config = new YamlConfiguration();
        try {
            config.loadFromString(text);
        } catch (InvalidConfigurationException e) {
            // Already one of the problems.
        }
        return config;
    }
}
