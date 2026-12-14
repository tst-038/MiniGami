package io.github.tst_038.minigami.paper.game;

import io.github.tst_038.minigami.paper.config.Settings;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.api.config.ConfigProblem;
import io.github.tst_038.minigami.api.config.ConfigReader;
import io.github.tst_038.minigami.api.config.YamlFiles;
import io.github.tst_038.minigami.api.config.setting.Kind;
import io.github.tst_038.minigami.api.config.setting.Setting;
import io.github.tst_038.minigami.api.feature.Feature;
import io.github.tst_038.minigami.api.feature.FeatureFactory;
import io.github.tst_038.minigami.api.feature.MatchContext;
import io.github.tst_038.minigami.api.game.GameType;
import io.github.tst_038.minigami.api.region.Region;
import io.github.tst_038.minigami.api.registry.IdRegistry;
import io.github.tst_038.minigami.api.stat.StatGroup;
import io.github.tst_038.minigami.api.stat.StatTracker;
import io.github.tst_038.minigami.buildbattle.BuildBattle;
import io.github.tst_038.minigami.core.phase.Phase;
import io.github.tst_038.minigami.core.stat.Stat;
import io.github.tst_038.minigami.core.stat.StatFamily;
import io.github.tst_038.minigami.core.team.RoleShare;
import io.github.tst_038.minigami.core.win.LastManStanding;
import io.github.tst_038.minigami.core.win.WinCondition;
import io.github.tst_038.minigami.features.breakblocks.BreakBlocksFactory;
import io.github.tst_038.minigami.features.voidkills.VoidKillsFactory;
import io.github.tst_038.minigami.paper.arena.Arena;
import io.github.tst_038.minigami.paper.diagnosis.Hosting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.OptionalInt;
import java.util.Set;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import io.github.tst_038.minigami.api.colour.ColourNames;
import io.github.tst_038.minigami.paper.hud.Hud;
import io.github.tst_038.minigami.paper.sky.SkyChoices;
import io.github.tst_038.minigami.paper.sky.Weather;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.title.Title;
import java.time.Duration;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class GameLoaderTest {

    private static final GameType GAME = new GameType() {
        @Override
        public String id() {
            return "test";
        }

        @Override
        public List<Phase> phases() {
            return List.of(Phase.untimed("waiting"), Phase.untimed("playing"));
        }

        @Override
        public Map<String, List<Feature>> features() {
            return Map.of();
        }

        @Override
        public WinCondition winCondition() {
            return new LastManStanding();
        }
    };

    private final IdRegistry<GameType> games = new IdRegistry<>(GameType::id);
    private final IdRegistry<FeatureFactory> features = new IdRegistry<>(FeatureFactory::id);
    private final IdRegistry<StatGroup> statGroups = new IdRegistry<>(StatGroup::id);
    private final IdRegistry<Arena> arenas = new IdRegistry<>(Arena::id);
    private final YamlConfiguration hud = new YamlConfiguration();
    /** The start from config.yml in these tests; unlike Start.DEFAULT, so falling back to it shows. */
    private static final Start CONFIG_START = new Start(30, 5);

    /** A game whose code relies on a seeker and a hider. */
    private static final GameType HIDE = new GameType() {
        @Override
        public String id() {
            return "hide";
        }

        @Override
        public List<Phase> phases() {
            return GAME.phases();
        }

        @Override
        public Map<String, List<Feature>> features() {
            return Map.of();
        }

        @Override
        public WinCondition winCondition() {
            return new LastManStanding();
        }

        @Override
        public List<String> roles() {
            return List.of("seeker", "hider");
        }
    };

    /** A game whose code is written for exactly two teams. */
    private static final GameType PAIR = new GameType() {
        @Override
        public String id() {
            return "pair";
        }

        @Override
        public List<Phase> phases() {
            return GAME.phases();
        }

        @Override
        public Map<String, List<Feature>> features() {
            return Map.of();
        }

        @Override
        public WinCondition winCondition() {
            return new LastManStanding();
        }

        @Override
        public OptionalInt requiredTeams() {
            return OptionalInt.of(2);
        }
    };

    /** A game with a setting it renamed, still reading the old key. */
    private static final Setting<Boolean> GLOW = Setting.of("glow", Kind.bool(), "whether players glow").orElse(false).renamedFrom("shine", Kind.bool(), "");

    private static final GameType RENAMED = new GameType() {
        @Override
        public String id() {
            return "renamed";
        }

        @Override
        public List<Phase> phases() {
            return GAME.phases();
        }

        @Override
        public Map<String, List<Feature>> features() {
            return Map.of();
        }

        @Override
        public WinCondition winCondition() {
            return new LastManStanding();
        }

        @Override
        public GameType configure(ConfigReader config) {
            config.read(GLOW);
            return this;
        }

        @Override
        public List<Setting<?>> settings() {
            return List.of(GLOW);
        }
    };

    /** A game with a renamed setting inside each item of a list. */
    private static final Setting<Boolean> ITEM_GLOW = Setting.of("glow", Kind.bool(), "whether the item glows").orElse(false)
            .renamedFrom("shine", Kind.bool(), "");
    private static final Setting<List<ConfigReader>> ITEMS = Setting.of("items", Kind.sections(List.of(ITEM_GLOW), null), "the items").orElse(List.of());

    private static final GameType RENAMED_ITEM = new GameType() {
        @Override
        public String id() {
            return "renamed-item";
        }

        @Override
        public List<Phase> phases() {
            return GAME.phases();
        }

        @Override
        public Map<String, List<Feature>> features() {
            return Map.of();
        }

        @Override
        public WinCondition winCondition() {
            return new LastManStanding();
        }

        @Override
        public GameType configure(ConfigReader config) {
            config.read(ITEMS).forEach(item -> item.read(ITEM_GLOW));
            return this;
        }

        @Override
        public List<Setting<?>> settings() {
            return List.of(ITEMS);
        }
    };

    /** A game whose code relies on a king and a guard in each team. */
    private static final GameType RANKED = new GameType() {
        @Override
        public String id() {
            return "ranked";
        }

        @Override
        public List<Phase> phases() {
            return GAME.phases();
        }

        @Override
        public Map<String, List<Feature>> features() {
            return Map.of();
        }

        @Override
        public WinCondition winCondition() {
            return new LastManStanding();
        }

        @Override
        public List<String> ranks() {
            return List.of("king", "guard");
        }
    };

    /** A game whose code relies on a hill region in its arenas. */
    private static final GameType HILL = new GameType() {
        @Override
        public String id() {
            return "hill";
        }

        @Override
        public List<Phase> phases() {
            return GAME.phases();
        }

        @Override
        public Map<String, List<Feature>> features() {
            return Map.of();
        }

        @Override
        public WinCondition winCondition() {
            return new LastManStanding();
        }

        @Override
        public List<String> regions() {
            return List.of("hill");
        }
    };

    GameLoaderTest() {
        games.register(GAME);
        games.register(HIDE);
        games.register(HILL);
        games.register(RANKED);
        games.register(PAIR);
        arenas.register(new Arena("hills", null, List.of(new Arena.Spawn(new Location(null, 0, 64, 0), Optional.empty())), Optional.empty(), Optional.empty(),
                Map.of("hill", new Region("hill", null, 0, 64, 0, 4, 64, 4), "plot-1", new Region("plot-1", null, 0, 64, 0, 4, 64, 4),
                        "plot-2", new Region("plot-2", null, 0, 64, 0, 4, 64, 4), "plot-3", new Region("plot-3", null, 0, 64, 0, 4, 64, 4)),
                Optional.of(new Region("map", null, 0, 64, 0, 4, 64, 4))));
        features.register(new VoidKillsFactory());
        features.register(new BreakBlocksFactory());
        arenas.register(new Arena("demo", null, List.of(new Arena.Spawn(new Location(null, 0, 64, 0), Optional.empty())), Optional.empty(), Optional.empty(), Map.of(), Optional.empty()));
        arenas.register(new Arena("empty", null, List.of(), Optional.empty(), Optional.empty(), Map.of(), Optional.empty()));
    }

    /** The teams games hand out; the bundled palette unless a test sets its own. */
    private TeamPalette palette = Settings.DEFAULTS.teamPalette();

    private YamlFiles.Loaded<Game> load(String yaml) throws Exception {
        return load(yaml, true);
    }

    private YamlFiles.Loaded<Game> load(String yaml, boolean hasLobby) throws Exception {
        var config = new YamlConfiguration();
        config.loadFromString(yaml);
        return new GameLoader(games, features, statGroups, Hosting.checks(true, () -> io.github.tst_038.minigami.api.loot.LootTables.NONE), Set::of).load(new YamlFiles("games", Map.of("fall", config), List.of()), arenas, hasLobby, hud, CONFIG_START, Set.of("match.joined", "match.left", "match.onlookers.joined")::contains, palette);
    }

    private YamlFiles.Loaded<Game> loadAll(Map<String, String> yamlById) throws Exception {
        var files = new HashMap<String, YamlConfiguration>();
        for (var entry : yamlById.entrySet()) {
            var config = new YamlConfiguration();
            config.loadFromString(entry.getValue());
            files.put(entry.getKey(), config);
        }
        return new GameLoader(games, features, statGroups, Hosting.checks(true, () -> io.github.tst_038.minigami.api.loot.LootTables.NONE), Set::of).load(new YamlFiles("games", files, List.of()), arenas, true, hud, CONFIG_START, Set.of("match.joined", "match.left", "match.onlookers.joined")::contains, palette);
    }

    @Test
    void offersEveryKeyAGameOfItsTypeCanHave() {
        var loader = new GameLoader(games, features, statGroups, List.of(), () -> Set.of("match.joined"));

        var keys = loader.keys("hide").keySet();

        assertTrue(keys.containsAll(List.of("gametype", "min-players", "messages.match.joined", "roles.seeker.color", "roles.hider.features.playing.void-kills",
                "ranks", "features.waiting.void-kills.y", "hud.sidebar.playing", "hud.boss-bar.text.starting", "quit.then", "teams.count", "variants")),
                keys.toString());
        assertFalse(keys.contains("extends"));
        assertEquals(List.of("true", "false"), loader.keys("hide").get("advancements"));
        assertFalse(loader.keys("unknown").containsKey("roles.seeker"));
    }

    private static List<String> problems(YamlFiles.Loaded<Game> loaded) {
        return loaded.problems().stream().map(ConfigProblem::toString).toList();
    }

    @Test
    void loadsAValidGame() throws Exception {
        var loaded = load("""
                gametype: test
                name: "<gold>Void Fall"
                min-players: 2
                max-players: 8
                waiting: in-place
                arenas: [demo]
                features:
                  playing:
                    void-kills: { y: 0 }
                """);

        assertEquals(List.of(), problems(loaded));
        var variant = loaded.entries().find("fall").orElseThrow().base();
        assertEquals(GAME, variant.gametype());
        assertEquals("<gold>Void Fall", variant.name());
        assertEquals(2, variant.minPlayers());
        assertEquals(8, variant.maxPlayers());
        assertEquals(Waiting.IN_PLACE, variant.waiting());
        assertEquals(List.of("demo"), variant.arenas().stream().map(Arena::id).toList());
        assertEquals(1, variant.features().get("playing").size());
        assertEquals(0, variant.lives());
        assertEquals(Optional.empty(), variant.teams());
    }

    @Test
    void theHudOfConfigIsTheDefaultThatAGameOrVariantOverridesPartOf() throws Exception {
        hud.loadFromString("""
                sidebar: { waiting: ["%game%", "%players%"], default: ["%game%", "%time%"] }
                boss-bar: { color: yellow }
                titles: true
                sounds: { start: entity.player.levelup, win: false }
                """);
        var loaded = loadAll(Map.of("plain", """
                        gametype: test
                        min-players: 1
                        max-players: 2
                        waiting: arena
                        arenas: [demo]
                        variants:
                          own:
                            name: Own
                            hud:
                              sidebar: { playing: ["%team%", "", "%scores%", "<gray>discord.gg/x"] }
                              boss-bar: false
                              titles: { stay: 60 }
                          none: { name: None, hud: false }
                          quick: { name: Quick, hud: { titles: { fade-in: 5, stay: 20, fade-out: 5 } } }
                          quiet: { name: Quiet, hud: { titles: false } }
                        """,
                "broken", "{gametype: test, min-players: 1, max-players: 2, waiting: arena, arenas: [demo], variants: {odd: {name: Odd, hud: {sidebar: {fighting: [game], playing: [lives, \"%scores% left\", \"Top: %floors%\"]}, sounds: {jump: x}, titles: {stay: -1}}}}}"));

        var plain = loaded.entries().find("plain").orElseThrow();
        assertEquals(List.of("%game%", "%time%"), plain.base().hud().sidebar("playing"));
        assertEquals(Optional.of(BossBar.Color.YELLOW), plain.base().hud().bossBar().map(Hud.Bar::color));
        assertEquals(Optional.of(Title.DEFAULT_TIMES), plain.base().hud().titles());
        assertEquals(Map.of(Hud.Moment.START, Key.key("entity.player.levelup")), plain.base().hud().sounds());
        var own = plain.variants().get("own").hud();
        assertEquals(List.of("%game%", "%players%"), own.sidebar("waiting"));
        assertEquals(List.of("%team%", "", "%scores%", "<gray>discord.gg/x"), own.sidebar("playing"));
        assertEquals(Optional.empty(), own.bossBar());
        assertEquals(Optional.of(Title.Times.times(Duration.ofMillis(500), Duration.ofSeconds(3), Duration.ofSeconds(1))), own.titles());
        assertEquals(Hud.NONE, plain.variants().get("none").hud());
        assertEquals(Optional.of(Title.Times.times(Duration.ofMillis(250), Duration.ofSeconds(1), Duration.ofMillis(250))),
                plain.variants().get("quick").hud().titles());
        assertEquals(Optional.empty(), plain.variants().get("quiet").hud().titles());
        assertEquals(List.of("games/broken.yml: variants.odd.hud.sidebar.fighting: unknown phase; the game has: waiting, playing, or starting or default",
                "games/broken.yml: variants.odd.hud.sidebar.playing: 'lives': lines are texts now, such as \"<gray>Alive: <white>%alive%\"",
                "games/broken.yml: variants.odd.hud.sidebar.playing: %scores% must be a line of its own",
                "games/broken.yml: variants.odd.hud.sidebar.playing: %floors% must be a line of its own",
                "games/broken.yml: variants.odd.hud.titles.stay: must be at least 0",
                "games/broken.yml: variants.odd.hud.sounds.jump: unknown moment; moments: countdown, start, kill, out, win, podium, lose"), problems(loaded));
    }

    @Test
    void aGameHasItsOwnWordingThatVariantsOverlayAndTyposAreCaught() throws Exception {
        var loaded = loadAll(Map.of("plain", """
                        gametype: test
                        min-players: 1
                        max-players: 2
                        waiting: arena
                        arenas: [demo]
                        messages:
                          match: { joined: "in", left: "out" }
                        variants:
                          loud:
                            name: Loud
                            messages: { match: { left: "OUT", onlookers: { joined: "<join>[Join]</join>" } } }
                        """,
                "broken", "{gametype: test, min-players: 1, max-players: 2, waiting: arena, arenas: [demo], messages: {match: {joind: x}}}"));

        var plain = loaded.entries().find("plain").orElseThrow();
        assertEquals(Map.of("match.joined", "in", "match.left", "out"), plain.base().messages());
        assertEquals(Map.of("match.joined", "in", "match.left", "OUT", "match.onlookers.joined", "<join>[Join]</join>"),
                plain.variants().get("loud").messages());
        assertEquals(List.of("games/broken.yml: messages.match.joind: unknown message"), problems(loaded));
    }

    @Test
    void livesDefaultToTheGamesAndCanBeSet() throws Exception {
        games.register(new GameType() {
            @Override
            public String id() {
                return "one-life";
            }

            @Override
            public List<Phase> phases() {
                return GAME.phases();
            }

            @Override
            public Map<String, List<Feature>> features() {
                return Map.of();
            }

            @Override
            public WinCondition winCondition() {
                return new LastManStanding();
            }

            @Override
            public int lives() {
                return 1;
            }
        });

        var byGame = load("{gametype: one-life, min-players: 1, max-players: 1, waiting: arena, arenas: [demo]}");
        var set = load("{gametype: one-life, min-players: 1, max-players: 1, waiting: arena, arenas: [demo], lives: 3}");

        assertEquals(1, byGame.entries().find("fall").orElseThrow().base().lives());
        assertEquals(3, set.entries().find("fall").orElseThrow().base().lives());
    }

    @Test
    void aGameReadsItsOwnSettingsAndOtherGamesDontKnowThem() throws Exception {
        games.register(new BuildBattle());

        var buildBattle = load("{gametype: build-battle, min-players: 1, max-players: 1, waiting: arena, arenas: [hills], build-seconds: 60}");
        var other = load("{gametype: test, min-players: 1, max-players: 1, waiting: arena, arenas: [demo], build-seconds: 60}");

        assertEquals(List.of(), problems(buildBattle));
        assertEquals(60 * 20, buildBattle.entries().find("fall").orElseThrow().base().gametype().phases().get(1).durationTicks());
        assertEquals(List.of("games/fall.yml: build-seconds: unknown key"), problems(other));
    }

    @Test
    void nameDefaultsToTheIdAndFeaturesAreOptional() throws Exception {
        var variant = load("{gametype: test, min-players: 1, max-players: 1, waiting: arena, arenas: [demo]}")
                .entries().find("fall").orElseThrow().base();

        assertEquals("fall", variant.name());
        assertTrue(variant.features().isEmpty());
    }

    @Test
    void quittingPutsPlayersOutUnlessTheGameGivesThemAWayBack() throws Exception {
        var plain = load("{gametype: test, min-players: 1, max-players: 1, waiting: arena, arenas: [demo]}");
        var back = load("{gametype: test, min-players: 1, max-players: 1, waiting: arena, arenas: [demo], quit: {then: die, rejoin-seconds: 60}}");
        var stuck = load("{gametype: test, min-players: 1, max-players: 1, waiting: arena, arenas: [demo], quit: {then: stay}}");

        assertEquals(Quit.OUT, plain.entries().find("fall").orElseThrow().base().quit());
        assertEquals(new Quit(Quit.Then.DIE, 60), back.entries().find("fall").orElseThrow().base().quit());
        assertEquals(List.of("games/fall.yml: quit.then: stay needs rejoin-seconds above 0; without a way back quitting puts them out"),
                problems(stuck));
    }

    @Test
    void reportsEveryProblemOfAnInvalidGame() throws Exception {
        var loaded = load("""
                gametype: spleef
                min-players: 4
                max-players: 2
                waiting: anywhere
                arenas: [demo, nope, empty]
                features:
                  playing:
                    void-kills: { y: low }
                """);

        assertTrue(loaded.entries().ids().isEmpty());
        assertEquals(List.of(
                "games/fall.yml: gametype: unknown game type 'spleef'; known: hide, hill, pair, ranked, test",
                "games/fall.yml: max-players: must be at least min-players (4)",
                "games/fall.yml: waiting: must be one of: in-place, lobby, arena",
                "games/fall.yml: arenas: no valid arena 'nope'; arenas: demo, empty, hills",
                "games/fall.yml: features.playing.void-kills.y: must be a number"), problems(loaded));
    }

    @Test
    void anArenaWithoutSpawnsIsLeftOutUntilItHasSome() throws Exception {
        var loaded = load("{gametype: test, min-players: 1, max-players: 1, waiting: arena, arenas: [demo, empty]}");

        assertEquals(List.of(), problems(loaded));
        assertEquals(List.of("demo"), loaded.entries().find("fall").orElseThrow().base().arenas().stream().map(Arena::id).toList());
    }

    @Test
    void featuresMustBeInAPhaseOfTheGame() throws Exception {
        var loaded = load("""
                gametype: test
                min-players: 1
                max-players: 2
                waiting: arena
                arenas: [demo]
                features:
                  ending:
                    void-kills: { y: 0 }
                  playing:
                    void-kils: { y: 0 }
                """);

        assertEquals(List.of(
                "games/fall.yml: features.ending: unknown phase; test has: waiting, playing",
                "games/fall.yml: features.playing.void-kils: unknown feature; known: break-blocks, void-kills"), problems(loaded));
    }

    @Test
    void blocksCanOnlyChangeInPhasesWhereTheGameLetsPlayersDoIt() throws Exception {
        games.register(new GameType() {
            @Override
            public String id() {
                return "dig";
            }

            @Override
            public List<Phase> phases() {
                return GAME.phases();
            }

            @Override
            public Map<String, List<Feature>> features() {
                return Map.of();
            }

            @Override
            public WinCondition winCondition() {
                return new LastManStanding();
            }

            @Override
            public GameMode gameMode(String phase) {
                return phase.equals("playing") ? GameMode.SURVIVAL : GameMode.ADVENTURE;
            }
        });
        var header = "min-players: 1\nmax-players: 2\nwaiting: arena\narenas: [demo]\nfeatures:\n  playing:\n    break-blocks: {}\n";

        assertEquals(List.of(), problems(load("gametype: dig\n" + header)));
        assertEquals(List.of("games/fall.yml: features.playing.break-blocks: changes blocks, but test keeps players in adventure mode in playing, where they can't"),
                problems(load("gametype: test\n" + header)));
    }

    @Test
    void aVariantKeepsTheStatsOfItsStatGroups() throws Exception {
        var goals = new Stat("goals");
        record Scoring(String id, List<StatTracker> trackers) implements StatGroup { }
        statGroups.register(new Scoring("scoring", List.of(new StatTracker() {
            @Override
            public Stat stat() {
                return goals;
            }

            @Override
            public void track(MatchContext context) { }
        })));

        var loaded = loadAll(Map.of(
                "plain", "{gametype: test, min-players: 2, max-players: 8, waiting: arena, arenas: [demo], variants: {scored: {name: Scored, stats: [scoring]}}}",
                "typo", "{gametype: test, min-players: 2, max-players: 8, waiting: arena, arenas: [demo], variants: {typo: {name: Typo, stats: [scorign]}}}"));

        assertEquals(List.of("games/typo.yml: variants.typo.stats: unknown stat group 'scorign'; known: scoring"), problems(loaded));
        var plain = loaded.entries().find("plain").orElseThrow();
        assertEquals(Set.of(), plain.base().stats());
        assertEquals(Set.of(goals), plain.variants().get("scored").stats());
    }

    @Test
    void aGameKeepsEveryMemberOfItsStatFamiliesByTheirIds() throws Exception {
        var best = Stat.lowest("best", Stat.Unit.MILLIS);
        var sections = new StatFamily(Stat.lowest("section", Stat.Unit.MILLIS).perCourse());
        games.register(new GameType() {
            @Override
            public String id() {
                return "laps";
            }

            @Override
            public List<Phase> phases() {
                return GAME.phases();
            }

            @Override
            public Map<String, List<Feature>> features() {
                return Map.of();
            }

            @Override
            public WinCondition winCondition() {
                return new LastManStanding();
            }

            @Override
            public Set<Stat> stats() {
                return Set.of(best);
            }

            @Override
            public Set<StatFamily> statFamilies() {
                return Set.of(sections);
            }
        });

        var game = load("gametype: laps\nmin-players: 1\nmax-players: 2\nwaiting: arena\narenas: [demo]\n").entries().find("fall").orElseThrow();

        assertEquals(Set.of(sections), game.statFamilies());
        assertEquals(Optional.of(best), game.base().stat("best"));
        assertEquals(Optional.of(Stat.Scope.COURSE), game.base().stat("section-12").map(Stat::scope));
        assertEquals(Optional.of(Stat.Scope.COURSE), game.stat("section-1").map(Stat::scope));
        assertEquals(Optional.empty(), game.stat("section-0"));
        assertEquals(Optional.empty(), game.base().stat("lap"));
    }

    @Test
    void aVariantIsLaidOverItsGameKeyByKeyAndCanTurnItsFeaturesOff() throws Exception {
        var read = new ArrayList<String>();
        features.register(new FeatureFactory() {
            @Override
            public String id() {
                return "probe";
            }

            @Override
            public Feature create(ConfigReader config) {
                read.add(config.integer("a", 0, 9) + "," + config.integer("b", 0, 9));
                return context -> { };
            }
        });

        var game = load("""
                gametype: test
                min-players: 2
                max-players: 8
                waiting: arena
                arenas: [demo]
                features: { playing: { probe: { a: 1, b: 2 } } }
                variants:
                  changed: { name: Changed, min-players: 1, features: { playing: { probe: { b: 5 } } } }
                  calm: { name: Calm, features: { playing: { probe: false } } }
                """);

        assertEquals(List.of(), problems(game));
        assertEquals(List.of("1,2", "1,5"), read);
        var fall = game.entries().find("fall").orElseThrow();
        var changed = fall.variants().get("changed");
        assertEquals(1, changed.minPlayers());
        assertEquals(8, changed.maxPlayers());
        assertEquals("fall changed", changed.key());
        assertEquals("Changed", changed.name());
        assertTrue(fall.variants().get("calm").features().get("playing").isEmpty());
        assertEquals(Optional.of(changed), fall.variant(Optional.of("changed")));
        assertEquals(Optional.of(fall.base()), fall.variant(Optional.empty()));
    }

    @Test
    void aVariantNeedsANameAndTheGamesType() throws Exception {
        var loaded = load("""
                gametype: test
                min-players: 1
                max-players: 1
                waiting: arena
                arenas: [demo]
                variants:
                  nameless: { lives: 3 }
                  other: { name: Other, gametype: hide }
                  Bad: { name: Bad }
                  flat: 3
                """);

        assertTrue(loaded.entries().ids().isEmpty());
        assertEquals(List.of(
                "games/fall.yml: variants.Bad: use lower case letters, digits and dashes",
                "games/fall.yml: variants.flat: must be the settings that differ from the game, such as { name: ..., lives: 3 }",
                "games/fall.yml: variants.nameless: needs a name, so players can tell it from the game itself",
                "games/fall.yml: variants.other.gametype: a variant plays its game's game type; make another game for another type"),
                problems(loaded).stream().sorted().toList());
    }

    @Test
    void defaultIsReservedForTheGameItself() throws Exception {
        var loaded = load("""
                gametype: test
                min-players: 1
                max-players: 1
                waiting: arena
                arenas: [demo]
                variants:
                  default: { name: Default }
                """);

        assertTrue(loaded.entries().ids().isEmpty());
        assertEquals(List.of("games/fall.yml: variants.default: default is reserved for the game itself"), problems(loaded));
    }

    @Test
    void aVariantFindsItsOwnArenasById() throws Exception {
        var loaded = load("""
                gametype: test
                min-players: 1
                max-players: 1
                waiting: arena
                arenas: [demo, hills]
                variants:
                  duos: { name: Duos }
                """);

        assertEquals(List.of(), problems(loaded));
        var variant = loaded.entries().find("fall").orElseThrow().variants().get("duos");
        assertEquals(Optional.of(variant.arenas().getFirst()), variant.arena("demo"));
        assertEquals(Optional.empty(), variant.arena("nope"));
    }

    @Test
    void gamesDontExtendEachOther() throws Exception {
        var loaded = load("{gametype: test, extends: other, min-players: 1, max-players: 1, waiting: arena, arenas: [demo]}");

        assertEquals(List.of("games/fall.yml: extends: games don't extend each other; put what differs under variants, or copy the other game's file"),
                problems(loaded));
    }

    @Test
    void aVariantsOldKeyInsideAListItemIsReportedOnlyForTheVariantThatSetsIt() throws Exception {
        games.register(RENAMED_ITEM);
        var base = "gametype: renamed-item, min-players: 1, max-players: 2, waiting: arena, arenas: [demo]";
        var inherited = load("{" + base + ", items: [{shine: true}], variants: {more: {name: More}}}");
        var own = load("{" + base + ", variants: {more: {name: More, items: [{shine: true}]}}}");

        assertEquals(List.of("games/fall.yml: items[0].shine: renamed to 'glow'; the old name still works for now, a later version refuses it"),
                deprecations(inherited));
        assertEquals(List.of("games/fall.yml: variants.more.items[0].shine: renamed to 'glow'; the old name still works for now, a later version refuses it"),
                deprecations(own));
    }

    @Test
    void aVariantRepeatsNoProblemOfItsGame() throws Exception {
        var loaded = load("{gametype: test, min-players: 1, max-players: 1, waiting: arena, arenas: [nope], variants: {more: {name: More, lives: 3}}}");

        assertEquals(1, problems(loaded).size());
        assertTrue(problems(loaded).getFirst().startsWith("games/fall.yml: arenas"));
    }

    private static List<String> deprecations(YamlFiles.Loaded<Game> loaded) {
        return loaded.deprecations().stream().map(ConfigProblem::toString).toList();
    }

    @Test
    void aVariantsOldKeyIsReportedOnlyForTheVariantThatSetsIt() throws Exception {
        games.register(RENAMED);
        var base = "gametype: renamed, min-players: 1, max-players: 2, waiting: arena, arenas: [demo]";
        var inherited = load("{" + base + ", shine: true, variants: {more: {name: More}}}");
        var own = load("{" + base + ", variants: {more: {name: More, shine: true}}}");
        var broken = load("{" + base + ", variants: {more: {name: More, shine: true, max-players: 0}}}");

        assertEquals(List.of("games/fall.yml: shine: renamed to 'glow'; the old name still works for now, a later version refuses it"), deprecations(inherited));
        assertEquals(List.of("games/fall.yml: variants.more.shine: renamed to 'glow'; the old name still works for now, a later version refuses it"),
                deprecations(own));
        // A variant that doesn't load keeps its warning too.
        assertEquals(deprecations(own), deprecations(broken));
        assertTrue(problems(broken).stream().anyMatch(problem -> problem.startsWith("games/fall.yml: variants.more.max-players")), problems(broken).toString());
    }

    @Test
    void aVariantsNewKeyReplacesTheGamesOldKey() throws Exception {
        games.register(RENAMED);
        var loaded = load("{gametype: renamed, min-players: 1, max-players: 2, waiting: arena, arenas: [demo], shine: true, "
                + "variants: {more: {name: More, glow: false}}}");

        assertEquals(List.of("games/fall.yml: shine: renamed to 'glow'; the old name still works for now, a later version refuses it"), deprecations(loaded));
        assertEquals(List.of(), problems(loaded));
        assertTrue(loaded.entries().find("fall").orElseThrow().variants().containsKey("more"));
    }

    @Test
    void waitingInTheLobbyNeedsALobby() throws Exception {
        var yaml = "{gametype: test, min-players: 1, max-players: 1, waiting: lobby, arenas: [demo]}";

        assertEquals(List.of(), problems(load(yaml, true)));
        assertEquals(List.of("games/fall.yml: waiting: no lobby is set; set one with /mga lobby set or in config.yml"),
                problems(load(yaml, false)));
    }

    @Test
    void teamsAreAFixedNumberOrAFixedSize() throws Exception {
        var byCount = load("{gametype: test, min-players: 2, max-players: 8, waiting: arena, arenas: [demo], teams: {count: 2}}");
        var bySize = load("{gametype: test, min-players: 3, max-players: 8, waiting: arena, arenas: [demo], teams: {size: 2}}");

        assertEquals(List.of(), problems(byCount));
        assertEquals(List.of(), problems(bySize));
        var count = byCount.entries().find("fall").orElseThrow().base().teams().orElseThrow();
        var size = bySize.entries().find("fall").orElseThrow().base().teams().orElseThrow();
        assertEquals(2, count.teamsFor(7));
        assertEquals(4, size.teamsFor(7));
        assertEquals(1, size.teamsFor(1));
    }

    @Test
    void reportsTeamsThatCanNotWork() throws Exception {
        var variant = "gametype: test, waiting: arena, arenas: [demo], ";

        assertEquals(List.of("games/fall.yml: teams: set either count or size"),
                problems(load("{" + variant + "min-players: 2, max-players: 8, teams: {count: 2, size: 2}}")));
        assertEquals(List.of("games/fall.yml: min-players: must be at least the number of teams (3)"),
                problems(load("{" + variant + "min-players: 2, max-players: 8, teams: {count: 3}}")));
        assertEquals(List.of("games/fall.yml: teams.count: must be between 2 and 16"),
                problems(load("{" + variant + "min-players: 2, max-players: 8, teams: {count: 17}}")));
        assertEquals(List.of("games/fall.yml: teams.size: max-players makes 20 teams; the team-palette in config.yml has 16"),
                problems(load("{" + variant + "min-players: 3, max-players: 40, teams: {size: 2}}")));
        assertEquals(List.of("games/fall.yml: min-players: must be more than the team size (2), so there are at least two teams"),
                problems(load("{" + variant + "min-players: 2, max-players: 8, teams: {size: 2}}")));
    }

    @Test
    void rolesMayPlayAgainstSoloRunnersOrASingleTeam() throws Exception {
        var game = "{gametype: test, waiting: arena, arenas: [demo], roles: {hunter: {per: 5}}, ";

        assertEquals(List.of(), problems(load(game + "min-players: 2, max-players: 10, teams: {size: 1}}")));
        assertEquals(List.of(), problems(load(game + "min-players: 2, max-players: 10, teams: {size: 2}}")));
        assertEquals(List.of("games/fall.yml: teams.size: max-players leaves 18 players for teams, which makes 18 teams; the team-palette in config.yml has 16"),
                problems(load(game + "min-players: 2, max-players: 22, teams: {size: 1}}")));
    }

    @Test
    void theRolesPlayersDoNotCountTowardsTheTeamLimit() throws Exception {
        var game = "{gametype: test, min-players: 5, waiting: arena, arenas: [demo], roles: {seeker: {per: 5}}, teams: {size: 3}, ";

        assertEquals(List.of(), problems(load(game + "max-players: 27}")));
        assertEquals(List.of("games/fall.yml: teams.size: max-players leaves 60 players for teams, which makes 20 teams; the team-palette in config.yml has 16"),
                problems(load(game + "max-players: 75}")));
    }

    @Test
    void theTeamPaletteLimitsHowManyTeamsAGameMakes() throws Exception {
        palette = new TeamPalette(new java.util.LinkedHashMap<>(Map.of("red", NamedTextColor.RED, "blue", NamedTextColor.BLUE)));
        var variant = "gametype: test, waiting: arena, arenas: [demo], ";

        assertEquals(List.of(), problems(load("{" + variant + "min-players: 2, max-players: 8, teams: {count: 2}}")));
        assertEquals(List.of("games/fall.yml: teams.count: is more than the 2 teams of the team-palette in config.yml"),
                problems(load("{" + variant + "min-players: 3, max-players: 8, teams: {count: 3}}")));
        assertEquals(List.of("games/fall.yml: teams.size: max-players makes 3 teams; the team-palette in config.yml has 2"),
                problems(load("{" + variant + "min-players: 3, max-players: 6, teams: {size: 2}}")));
        assertEquals(palette, load("{" + variant + "min-players: 2, max-players: 8, teams: {count: 2}}").entries().find("fall").orElseThrow().base().palette());
    }

    @Test
    void aSpawnTaggedForNoTeamOfThePaletteAndNoRoleOfAnyGameIsAFinding() throws Exception {
        arenas.register(new Arena("tagged", null, List.of(new Arena.Spawn(new Location(null, 0, 64, 0), Optional.of("red")),
                new Arena.Spawn(new Location(null, 1, 64, 0), Optional.of("aqua")), new Arena.Spawn(new Location(null, 2, 64, 0), Optional.of("seeker"))),
                Optional.empty(), Optional.empty(), Map.of(), Optional.empty()));
        var game = "gametype: test, waiting: arena, arenas: [tagged], min-players: 2, max-players: 8, ";

        var loaded = loadAll(Map.of("teams", "{" + game + "teams: {count: 2}}", "roles", "{" + game + "roles: {seeker: {players: 1}, hider: {}}}",
                "alone", "{" + game + "}"));

        // seeker is the other game's role, so the arena it shares is fine for both; aqua is no team since the palette has none.
        Function<String, List<String>> findings = id -> loaded.entries().find(id).orElseThrow().base().findings().stream()
                .map(finding -> finding.code() + " " + finding.values().get("team")).toList();
        assertEquals(List.of("unknown-spawn-team aqua"), findings.apply("teams"));
        assertEquals(List.of("unknown-spawn-team aqua"), findings.apply("roles"));
        assertEquals(List.of(), findings.apply("alone"), "a game without teams or roles doesn't read tags");
    }

    @Test
    void rolesAreHandedOutInFileOrderWithTheirShareColourAndLives() throws Exception {
        var loaded = load("{gametype: test, min-players: 3, max-players: 8, waiting: arena, arenas: [demo], roles: {"
                + "seeker: {name: Seekers, color: dark_red, players: 1, lives: 0}, hider: {}, guard: {per: 4}}}");

        assertEquals(List.of(), problems(loaded));
        var variant = loaded.entries().find("fall").orElseThrow().base();
        assertEquals(List.of(
                new Role("seeker", "Seekers", NamedTextColor.DARK_RED, RoleShare.of(1), OptionalInt.of(0), Optional.empty(), Optional.empty(), Map.of()),
                new Role("hider", "hider", palette.colour(1), RoleShare.rest(), OptionalInt.empty(), Optional.empty(), Optional.empty(), Map.of()),
                new Role("guard", "guard", palette.colour(2), RoleShare.onePer(4), OptionalInt.empty(), Optional.empty(), Optional.empty(), Map.of())), variant.roles());
        assertEquals(ColourNames.parse("green_dye").orElseThrow(), variant.role("guard").orElseThrow().color(), "a role without a colour takes the palette's by its place");
        assertEquals(Optional.of("Seekers"), variant.role("seeker").map(Role::name));
    }

    @Test
    void aRoleColourIsHexATextColourOrADye() throws Exception {
        var loaded = load("{gametype: test, min-players: 5, max-players: 8, waiting: arena, arenas: [demo], roles: {"
                + "a: {color: '#102030', players: 1}, b: {color: DARK_RED, players: 1}, c: {color: light_blue, players: 1}, d: {color: green_dye}, e: {color: green, players: 1}}}");

        assertEquals(List.of(), problems(loaded));
        var variant = loaded.entries().find("fall").orElseThrow().base();
        assertEquals(List.of(TextColor.color(0x102030), NamedTextColor.DARK_RED, ColourNames.parse("light_blue_dye").orElseThrow(),
                ColourNames.parse("green_dye").orElseThrow(), NamedTextColor.GREEN), variant.roles().stream().map(Role::color).toList());
        assertNotEquals(NamedTextColor.GREEN, variant.role("d").orElseThrow().color());
    }

    @Test
    void rolesTakeTheirShareAndTeamsSplitThePlayersLeft() throws Exception {
        var loaded = load("{gametype: test, min-players: 4, max-players: 12, waiting: arena, arenas: [demo], "
                + "roles: {minotaur: {per: 5}}, teams: {count: 2}}");

        assertEquals(List.of(), problems(loaded));
        var variant = loaded.entries().find("fall").orElseThrow().base();
        assertEquals(List.of("minotaur"), variant.roles().stream().map(Role::id).toList());
        assertEquals(Optional.of(2), variant.teams().map(TeamSetup::count));
    }

    @Test
    void anArenaNeedsARegionForEveryTeamAMatchCanHaveToBeUsed() throws Exception {
        games.register(new BuildBattle());
        var variant = "{gametype: build-battle, min-players: 1, waiting: arena, arenas: [hills], ";

        assertEquals(List.of("hills"), arenaIds(load(variant + "max-players: 3}")));
        assertEquals(List.of("hills"), arenaIds(load(variant.replace("min-players: 1", "min-players: 3") + "max-players: 6, teams: {size: 2}}")));
        assertEquals(List.of(), arenaIds(load(variant + "max-players: 4}")));
    }

    @Test
    void aGameThatChangesBlocksOnlyPlaysInArenasWithASavedMap() throws Exception {
        games.register(new BuildBattle());
        var hills = arenas.find("hills").orElseThrow();
        arenas.register(new Arena("unmapped", null, hills.spawns(), Optional.empty(), Optional.empty(), hills.regions(), Optional.empty()));

        var loaded = load("{gametype: build-battle, min-players: 1, max-players: 3, waiting: arena, arenas: [hills, unmapped]}");

        assertEquals(List.of(), problems(loaded));
        assertEquals(List.of("hills"), arenaIds(loaded));
    }

    @Test
    void anArenaWithoutTheRegionsTheGameNeedsIsLeftOut() throws Exception {
        var variant = "{gametype: hill, min-players: 2, max-players: 8, waiting: arena, arenas: ";

        var loaded = load(variant + "[hills, demo, empty]}");

        // An arena lacking them is still being set up: left out, but no problem, so saving its regions can reload.
        assertEquals(List.of(), problems(loaded));
        assertEquals(List.of("hills"), arenaIds(loaded));
        // The findings say why the others are left out.
        assertEquals(List.of("demo missing-region", "empty no-spawns", "empty missing-region"), loaded.entries().find("fall").orElseThrow().base().findings().stream()
                .map(finding -> finding.arena() + " " + finding.code()).toList());
    }

    @Test
    void aGameCanPlayInOneRegionOfAnArenaAndUsesOnlyTheSpawnsInIt() throws Exception {
        arenas.register(new Arena("shared", null, List.of(new Arena.Spawn(new Location(null, 1, 64, 1), Optional.empty()), new Arena.Spawn(new Location(null, 50, 64, 50), Optional.empty())),
                Optional.empty(), Optional.empty(), Map.of("tnt", new Region("tnt", null, 0, 60, 0, 10, 70, 10), "spleef", new Region("spleef", null, 40, 60, 40, 60, 70, 60)),
                Optional.empty()));
        var variant = "{gametype: test, min-players: 2, max-players: 8, waiting: arena, arenas: [shared], region: ";

        var loaded = load(variant + "tnt}");

        assertEquals(List.of(), problems(loaded));
        var spawns = loaded.entries().find("fall").orElseThrow().base().arenas().getFirst().spawns();
        assertEquals(List.of(1), spawns.stream().map(spawn -> spawn.location().getBlockX()).toList());
        // The arena itself keeps all its spawns for the other games.
        assertEquals(2, arenas.find("shared").orElseThrow().spawns().size());
        assertEquals(List.of("shared missing-region"), load(variant + "nowhere}").entries().find("fall").orElseThrow().base().findings().stream()
                .map(finding -> finding.arena() + " " + finding.code()).toList());
    }

    @Test
    void aGameCanPlayInSeveralRegionsAndUsesTheSpawnsInAnyOfThem() throws Exception {
        arenas.register(new Arena("shared", null, List.of(new Arena.Spawn(new Location(null, 1, 64, 1), Optional.empty()), new Arena.Spawn(new Location(null, 50, 64, 50), Optional.empty()),
                new Arena.Spawn(new Location(null, 90, 64, 90), Optional.empty())), Optional.empty(), Optional.empty(),
                Map.of("tnt", new Region("tnt", null, 0, 60, 0, 10, 70, 10), "spleef", new Region("spleef", null, 40, 60, 40, 60, 70, 60)), Optional.empty()));

        var loaded = load("{gametype: test, min-players: 2, max-players: 8, waiting: arena, arenas: [shared], region: [tnt, spleef]}");

        assertEquals(List.of(), problems(loaded));
        assertEquals(List.of(1, 50), loaded.entries().find("fall").orElseThrow().base().arenas().getFirst().spawns().stream().map(spawn -> spawn.location().getBlockX()).toList());
    }

    @Test
    void aGameWhereEveryPlaceIsAsGoodAsTheNextNeedsNoSpawnsOnlyAnArea() throws Exception {
        games.register(new io.github.tst_038.minigami.laststanding.LastStanding());
        arenas.register(new Arena("flat", null, List.of(), Optional.empty(), Optional.empty(), Map.of(), Optional.of(new Region("map", null, 0, 60, 0, 10, 70, 10))));
        var variant = "{gametype: last-standing, min-players: 2, max-players: 8, waiting: arena, arenas: ";

        assertEquals(List.of("flat"), arenaIds(load(variant + "[flat]}")));
        assertEquals(List.of(), arenaIds(load(variant + "[flat], spawns: { mode: arena }}")));
        // Without a map or region there is no floor to pick from.
        assertEquals(List.of(), arenaIds(load(variant + "[empty]}")));
    }

    @Test
    void randomSpawnsWrittenOutIgnoresTheSpawnsOfTheArena() throws Exception {
        arenas.register(new Arena("spawned", null, List.of(new Arena.Spawn(new Location(null, 1, 64, 1), Optional.empty())), Optional.empty(), Optional.empty(), Map.of(),
                Optional.of(new Region("map", null, 0, 60, 0, 10, 70, 10))));
        var variant = "{gametype: test, min-players: 2, max-players: 8, waiting: arena, arenas: [spawned]";

        assertEquals(1, load(variant + "}").entries().find("fall").orElseThrow().base().arenas().getFirst().spawns().size());
        assertEquals(0, load(variant + ", spawns: { mode: random }}").entries().find("fall").orElseThrow().base().arenas().getFirst().spawns().size());
    }

    @Test
    void spawnOrderIsRandomUnlessTheGameAsksForTheArenasOrder() throws Exception {
        var variant = "{gametype: test, min-players: 2, max-players: 8, waiting: arena, arenas: [hills]";

        assertEquals(SpawnOrder.RANDOM, load(variant + "}").entries().find("fall").orElseThrow().base().spawnOrder());
        assertEquals(SpawnOrder.IN_ORDER, load(variant + ", spawns: { order: in-order }}").entries().find("fall").orElseThrow().base().spawnOrder());
        var game = load(variant + ", spawns: { order: in-order }, variants: {mixed: {name: Mixed, spawns: { order: random }}}}").entries().find("fall").orElseThrow();
        assertEquals(SpawnOrder.RANDOM, game.variants().get("mixed").spawnOrder());
        assertEquals(1, problems(load(variant + ", spawns: { order: sideways }}")).size());
    }

    @Test
    void arenaPickDefaultsToFirstAndCanBeSetForVariants() throws Exception {
        var base = "{gametype: test, min-players: 2, max-players: 8, waiting: arena, arenas: [demo]";

        assertEquals(ArenaPick.FIRST, load(base + "}").entries().find("fall").orElseThrow().base().arenaPick());
        assertEquals(ArenaPick.RANDOM, load(base + ", arena-pick: random}").entries().find("fall").orElseThrow().base().arenaPick());
        var game = load(base + ", arena-pick: random, variants: {calm: {name: Calm, arena-pick: first}}}").entries().find("fall").orElseThrow();
        assertEquals(ArenaPick.RANDOM, game.base().arenaPick());
        assertEquals(ArenaPick.FIRST, game.variants().get("calm").arenaPick());
        assertEquals(List.of("games/fall.yml: arena-pick: must be one of: first, random"),
                problems(load(base + ", arena-pick: last}")));
    }

    @Test
    void respawningOnTheHighestFloorNeedsTheRegionTheGamePlaysIn() throws Exception {
        var variant = "{gametype: test, min-players: 2, max-players: 8, waiting: arena, arenas: [hills], spawns: { respawn: highest-floor }";

        assertEquals(Respawn.HIGHEST_FLOOR, load(variant + ", region: hill}").entries().find("fall").orElseThrow().base().respawn());
        assertEquals(List.of("games/fall.yml: spawns.respawn: highest-floor needs the region the game plays in; set region"), problems(load(variant + "}")));
        assertEquals(Respawn.SPAWNS, load("{gametype: test, min-players: 2, max-players: 8, waiting: arena, arenas: [hills]}").entries().find("fall").orElseThrow().base().respawn());
    }

    @Test
    void respawnSecondsDelaysTheComebackAndCannotBeNegative() throws Exception {
        var base = "{gametype: test, min-players: 2, max-players: 8, waiting: arena, arenas: [hills]";

        assertEquals(0, load(base + "}").entries().find("fall").orElseThrow().base().respawnSeconds());
        assertEquals(5, load(base + ", respawn-seconds: 5}").entries().find("fall").orElseThrow().base().respawnSeconds());
        var game = load(base + ", respawn-seconds: 5, variants: {quick: {name: Quick, respawn-seconds: 2}}}").entries().find("fall").orElseThrow();
        assertEquals(2, game.variants().get("quick").respawnSeconds());
        assertEquals(List.of("games/fall.yml: respawn-seconds: must be between 0 and 3600"), problems(load(base + ", respawn-seconds: -1}")));
    }

    @Test
    void startComesFromConfigAndCanBeSetPerGameAndVariantKeyByKey() throws Exception {
        var base = "{gametype: test, min-players: 2, max-players: 8, waiting: arena, arenas: [hills]";

        assertEquals(CONFIG_START, load(base + "}").entries().find("fall").orElseThrow().base().start());
        var game = load(base + ", start: { seconds: 60 }, variants: {quick: {name: Quick, start: { seconds: 10, countdown-seconds: 2 }}}}")
                .entries().find("fall").orElseThrow();
        assertEquals(new Start(60, 5), game.base().start());
        assertEquals(new Start(10, 2), game.variants().get("quick").start());
        var partial = load(base + ", start: { seconds: 60 }, variants: {slow: {name: Slow, start: { countdown-seconds: 2 }}}}")
                .entries().find("fall").orElseThrow();
        assertEquals(new Start(60, 2), partial.variants().get("slow").start());
        assertEquals(List.of("games/fall.yml: start.seconds: must be more than countdown-seconds (5)"),
                problems(load(base + ", start: { seconds: 5 }}")));
        assertEquals(List.of("games/fall.yml: start.countdown-seconds: must be less than seconds (30)"),
                problems(load(base + ", start: { countdown-seconds: 30 }}")));
    }

    @Test
    void endingSecondsIsReadAndLeftAloneWithoutAnEndingPhase() throws Exception {
        var base = "{gametype: test, min-players: 2, max-players: 8, waiting: arena, arenas: [hills]";

        assertEquals(0, load(base + "}").entries().find("fall").orElseThrow().base().endingSeconds());
        var longer = load(base + ", ending-seconds: 10}").entries().find("fall").orElseThrow().base();
        assertEquals(10, longer.endingSeconds());
        assertEquals(longer.gametype().phases(), longer.phases());
    }

    @Test
    void daytimeIsOneOrAListOfNamesAndTicksAndAVariantCanGoBackToTheWorlds() throws Exception {
        var base = "{gametype: test, min-players: 2, max-players: 8, waiting: arena, arenas: [hills]";

        assertEquals(SkyChoices.WORLDS, load(base + "}").entries().find("fall").orElseThrow().base().sky());
        assertEquals(List.of(13000), load(base + ", daytime: night}").entries().find("fall").orElseThrow().base().sky().times());
        assertEquals(List.of(6000), load(base + ", daytime: 6000}").entries().find("fall").orElseThrow().base().sky().times());
        var game = load(base + ", daytime: [day, noon, sunset, night, midnight, sunrise, 0, 23999], variants: {"
                + "dark: {name: Dark, daytime: midnight}, plain: {name: Plain, daytime: []}, same: {name: Same}}}").entries().find("fall").orElseThrow();
        assertEquals(List.of(1000, 6000, 12000, 13000, 18000, 23000, 0, 23999), game.base().sky().times());
        assertEquals(List.of(18000), game.variants().get("dark").sky().times());
        assertEquals(SkyChoices.WORLDS, game.variants().get("plain").sky());
        assertEquals(game.base().sky(), game.variants().get("same").sky());
        var unknown = "unknown time of day '%s'; use ticks from 0 to 23999 or one of: day, noon, sunset, night, midnight, sunrise";
        assertEquals(List.of("games/fall.yml: daytime: " + unknown.formatted("dusk"), "games/fall.yml: daytime: " + unknown.formatted("24000"),
                "games/fall.yml: daytime: " + unknown.formatted("-1")), problems(load(base + ", daytime: [day, dusk, 24000, -1]}")));
    }

    @Test
    void weatherIsOneOrAListAndAVariantCanGoBackToTheWorlds() throws Exception {
        var base = "{gametype: test, min-players: 2, max-players: 8, waiting: arena, arenas: [hills]";

        assertEquals(SkyChoices.WORLDS, load(base + "}").entries().find("fall").orElseThrow().base().sky());
        assertEquals(List.of(Weather.STORM), load(base + ", weather: storm}").entries().find("fall").orElseThrow().base().sky().weathers());
        assertEquals(List.of(Weather.SUN), load(base + ", weather: sun}").entries().find("fall").orElseThrow().base().sky().weathers());
        var game = load(base + ", weather: [sun, storm], variants: {"
                + "dry: {name: Dry, weather: sun}, plain: {name: Plain, weather: []}, same: {name: Same}}}").entries().find("fall").orElseThrow();
        assertEquals(List.of(Weather.SUN, Weather.STORM), game.base().sky().weathers());
        assertEquals(List.of(Weather.SUN), game.variants().get("dry").sky().weathers());
        assertEquals(SkyChoices.WORLDS, game.variants().get("plain").sky());
        assertEquals(game.base().sky(), game.variants().get("same").sky());
        assertEquals(List.of("games/fall.yml: weather: unknown weather 'thunder'; use one of: sun, storm"),
                problems(load(base + ", weather: [sun, thunder]}")));
        var both = load(base + ", daytime: night, weather: storm}").entries().find("fall").orElseThrow().base().sky();
        assertEquals(List.of(13000), both.times());
        assertEquals(List.of(Weather.STORM), both.weathers());
    }

    private static List<String> arenaIds(YamlFiles.Loaded<Game> loaded) {
        return loaded.entries().find("fall").orElseThrow().base().arenas().stream().map(Arena::id).toList();
    }

    @Test
    void aRoleCanSwitchItsMembersToAnotherRoleInsteadOfTheirGoingOut() throws Exception {
        var variant = "{gametype: test, min-players: 2, max-players: 8, waiting: arena, arenas: [demo], roles: {seeker: {players: 1}, ";

        var loaded = load(variant + "hider: {on-out: seeker}}}");
        assertEquals(List.of(), problems(loaded));
        assertEquals(Optional.of("seeker"), loaded.entries().find("fall").orElseThrow().base().role("hider").orElseThrow().onOut());
        assertEquals(List.of("games/fall.yml: roles.hider.on-out: must be one of the other roles: seeker"), problems(load(variant + "hider: {on-out: zombie}}}")));
        assertEquals(List.of("games/fall.yml: roles.hider.on-out: must be one of the other roles: seeker"), problems(load(variant + "hider: {on-out: hider}}}")));
    }

    @Test
    void aRoleHasItsOwnFeaturesInPhasesOfTheGame() throws Exception {
        var loaded = load("{gametype: test, min-players: 2, max-players: 8, waiting: arena, arenas: [demo], roles: {"
                + "seeker: {players: 1, features: {playing: {void-kills: {y: 0}}}}, hider: {features: {fighting: {void-kills: {}}}}}}");

        assertEquals(List.of("games/fall.yml: roles.hider.features.fighting: unknown phase; test has: waiting, playing"), problems(loaded));
        var good = load("{gametype: test, min-players: 2, max-players: 8, waiting: arena, arenas: [demo], roles: {"
                + "seeker: {players: 1, features: {playing: {void-kills: {y: 0}}}}, hider: {}}}");
        var seeker = good.entries().find("fall").orElseThrow().base().role("seeker").orElseThrow();
        assertEquals(1, seeker.features().get("playing").size());
        assertEquals(Map.of(), good.entries().find("fall").orElseThrow().base().features());
    }

    @Test
    void aDisabledGameIsLeftOut() throws Exception {
        var loaded = loadAll(Map.of(
                "off", "enabled: false\ngametype: nonsense",
                "on", "enabled: true\ngametype: nonsense"));
        // The disabled file isn't even read; the enabled one is checked like any other.
        assertFalse(problems(loaded).isEmpty());
        assertTrue(problems(loaded).stream().allMatch(problem -> problem.contains("on.yml")));
        assertTrue(loaded.entries().ids().isEmpty());
    }

    @Test
    void reportsRolesThatCanNotWork() throws Exception {
        var variant = "gametype: test, waiting: arena, arenas: [demo], max-players: 8, ";

        assertEquals(List.of("games/fall.yml: roles: with teams, the players left after the roles form the teams; give players or per to b"),
                problems(load("{" + variant + "min-players: 4, teams: {count: 2}, roles: {a: {players: 1}, b: {}}}")));
        assertEquals(List.of("games/fall.yml: min-players: must be at least 5: the roles ask for 3 players and the teams need 2 more"),
                problems(load("{" + variant + "min-players: 4, teams: {count: 2}, roles: {a: {players: 1}, b: {per: 2}}}")));
        assertEquals(List.of("games/fall.yml: min-players: must be at least 4: the roles ask for 3 players and the teams need 1 more"),
                problems(load("{" + variant + "min-players: 3, teams: {size: 3}, roles: {a: {players: 3}}}")));
        assertEquals(List.of("games/fall.yml: roles: needs at least two roles"),
                problems(load("{" + variant + "min-players: 2, roles: {a: {}}}")));
        assertEquals(List.of("games/fall.yml: roles: exactly one role must leave out players and per, to get everyone left over; a, b do"),
                problems(load("{" + variant + "min-players: 2, roles: {a: {}, b: {}}}")));
        assertEquals(List.of("games/fall.yml: roles: exactly one role must leave out players and per, to get everyone left over; none does"),
                problems(load("{" + variant + "min-players: 2, roles: {a: {players: 1}, b: {per: 2}}}")));
        assertEquals(List.of("games/fall.yml: min-players: must be more than the 2 players the other roles ask for, so c gets at least one"),
                problems(load("{" + variant + "min-players: 2, roles: {a: {players: 1}, b: {per: 5}, c: {}}}")));
        assertEquals(List.of("games/fall.yml: roles.a.per: set either players or per"),
                problems(load("{" + variant + "min-players: 3, roles: {a: {players: 1, per: 2}, b: {}}}")));
        assertEquals(List.of("games/fall.yml: roles.a.color: unknown colour 'teal'; use " + ColourNames.accepted()),
                problems(load("{" + variant + "min-players: 2, roles: {a: {players: 1, color: teal}, b: {}}}")));
        assertEquals(List.of("games/fall.yml: roles.Big_One: use lower case letters, digits and dashes"),
                problems(load("{" + variant + "min-players: 2, roles: {Big_One: {players: 1}, b: {}}}")));
    }

    @Test
    void aGameDefinesExactlyTheRolesItsGameNeeds() throws Exception {
        var variant = "gametype: hide, waiting: arena, arenas: [demo], min-players: 2, max-players: 8, ";

        assertEquals(List.of(), problems(load("{" + variant + "roles: {hider: {}, seeker: {players: 1}}}")));
        assertEquals(List.of("games/fall.yml: roles: hide needs the roles seeker, hider"), problems(load("{" + variant + "}")));
        assertEquals(List.of("games/fall.yml: roles: hide needs exactly the roles seeker, hider; missing: hider; unknown: runner"),
                problems(load("{" + variant + "roles: {seeker: {players: 1}, runner: {}}}")));
    }

    @Test
    void ranksSplitEachTeamWithTheirShareAndOwnFeatures() throws Exception {
        var loaded = load("{gametype: ranked, waiting: arena, arenas: [demo], min-players: 4, max-players: 8, teams: {count: 2}, ranks: {"
                + "king: {players: 1, features: {playing: {void-kills: {y: 0}}}}, guard: {}}}");

        assertEquals(List.of(), problems(loaded));
        var variant = loaded.entries().find("fall").orElseThrow().base();
        assertEquals(List.of("king", "guard"), variant.ranks().stream().map(Rank::id).toList());
        assertEquals(RoleShare.of(1), variant.rank("king").orElseThrow().share());
        assertTrue(variant.rank("guard").orElseThrow().share().isRest());
        assertEquals(1, variant.rank("king").orElseThrow().features().get("playing").size());
        assertEquals(Map.of(), variant.features());
    }

    @Test
    void aGameDefinesTheRanksItsGameNeeds() throws Exception {
        var variant = "gametype: ranked, waiting: arena, arenas: [demo], min-players: 4, max-players: 8, teams: {count: 2}, ";

        assertEquals(List.of("games/fall.yml: ranks: ranked needs the ranks king, guard"), problems(load("{" + variant + "}")));
        assertEquals(List.of("games/fall.yml: ranks: ranked needs the ranks king, guard; missing: king"),
                problems(load("{" + variant + "ranks: {guard: {}}}")));
    }

    @Test
    void reportsRanksThatCanNotWork() throws Exception {
        var variant = "gametype: test, waiting: arena, arenas: [demo], min-players: 4, max-players: 8, ";

        assertEquals(List.of("games/fall.yml: ranks: exactly one rank must leave out players and per, to get everyone left over; a, b do"),
                problems(load("{" + variant + "teams: {count: 2}, ranks: {a: {}, b: {}}}")));
        assertEquals(List.of("games/fall.yml: ranks: exactly one rank must leave out players and per, to get everyone left over; none does"),
                problems(load("{" + variant + "teams: {count: 2}, ranks: {a: {players: 1}}}")));
        assertEquals(List.of("games/fall.yml: ranks: ranks split a team; set teams or roles"), problems(load("{" + variant + "ranks: {a: {players: 1}, b: {}}}")));
        assertEquals(List.of("games/fall.yml: ranks.a.per: set either players or per"),
                problems(load("{" + variant + "teams: {count: 2}, ranks: {a: {players: 1, per: 2}, b: {}}}")));
        assertEquals(List.of("games/fall.yml: ranks.Big_One: use lower case letters, digits and dashes"),
                problems(load("{" + variant + "teams: {count: 2}, ranks: {Big_One: {players: 1}, b: {}}}")));
    }

    @Test
    void aGameDemandsTheExactNumberOfTeamsItIsWrittenFor() throws Exception {
        var variant = "gametype: pair, waiting: arena, arenas: [demo], min-players: 4, max-players: 8, ";

        assertEquals(List.of(), problems(load("{" + variant + "teams: {count: 2}}")));
        assertEquals(List.of("games/fall.yml: teams: pair needs exactly 2 teams; set teams: { count: 2 }"), problems(load("{" + variant + "}")));
        assertEquals(List.of("games/fall.yml: teams: pair needs exactly 2 teams; set teams: { count: 2 }, it has 3"),
                problems(load("{" + variant + "teams: {count: 3}}")));
        assertEquals(List.of("games/fall.yml: teams: pair needs exactly 2 teams; set teams: { count: 2 }"),
                problems(load("{" + variant + "teams: {size: 2}}")));
    }

    @Test
    void aGameWithoutRequiredTeamsTakesAnyNumber() throws Exception {
        var variant = "gametype: test, waiting: arena, arenas: [demo], min-players: 4, max-players: 8, ";

        assertEquals(List.of(), problems(load("{" + variant + "teams: {count: 3}}")));
        assertEquals(List.of(), problems(load("{" + variant + "}")));
    }
}
