package io.github.tst_038.minigami.paper.diagnosis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.api.config.ConfigProblem;
import io.github.tst_038.minigami.api.message.Messages;
import io.github.tst_038.minigami.api.registry.IdRegistry;
import io.github.tst_038.minigami.paper.game.Game;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class DoctorTest {

    private final List<String> lines = new ArrayList<>();
    private final IdRegistry<Game> games = new IdRegistry<>(Game::id);
    private final Doctor doctor = new Doctor(messages(), Logger.getAnonymousLogger(), () -> games);
    private final CommandSender sender = sender();

    @Test
    void listsAnArenaThatOnlyHasADeprecation() {
        doctor.loaded(List.of(), List.of(new ConfigProblem("arenas/a/arena.yml", "vehicle", "renamed to 'vehicles'")),
                Set.of(), Set.of("a"));

        doctor.show(sender);

        assertTrue(lines.contains("ready a"));
        assertTrue(lines.stream().anyMatch(line -> line.equals("deprecated arenas/a/arena.yml: vehicle: renamed to 'vehicles'")));
    }

    @Test
    void leavesOutAnArenaWithNothingToSay() {
        doctor.loaded(List.of(), List.of(), Set.of(), Set.of("a"));

        doctor.show(sender);

        assertEquals(List.of("Doctor", "No games"), lines);
    }

    @Test
    void listsAGameThatOnlyHasADeprecation() {
        doctor.loaded(List.of(), List.of(new ConfigProblem("games/spleef.yml", "vehicle", "renamed to 'vehicles'")),
                Set.of("spleef"), Set.of());

        doctor.show(sender);

        assertTrue(lines.contains("not loaded spleef"));
        assertTrue(lines.stream().anyMatch(line -> line.equals("deprecated games/spleef.yml: vehicle: renamed to 'vehicles'")));
    }

    private static Messages messages() {
        var texts = new YamlConfiguration();
        texts.set("doctor.header", "Doctor");
        texts.set("doctor.no-games", "No games");
        texts.set("doctor.arena-ready", "ready %arena%");
        texts.set("doctor.arena", "arena %arena%");
        texts.set("doctor.arena-not-loaded", "not loaded %arena%");
        texts.set("doctor.game-not-loaded", "not loaded %game%");
        texts.set("doctor.problem", "problem %problem%");
        texts.set("doctor.deprecation", "deprecated %problem%");
        return new Messages(texts, Logger.getAnonymousLogger());
    }

    private CommandSender sender() {
        return (CommandSender) Proxy.newProxyInstance(CommandSender.class.getClassLoader(), new Class<?>[] {CommandSender.class},
                (self, method, args) -> {
                    if (method.getName().equals("sendMessage") && args != null && args.length == 1 && args[0] instanceof Component component) {
                        lines.add(PlainTextComponentSerializer.plainText().serialize(component));
                    }
                    return null;
                });
    }
}
