package io.github.tst_038.minigami.paper.message;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import io.github.tst_038.minigami.api.message.FormerDefaults;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Keeps {@code messages/en-former-defaults.yml} complete: a text changed since the last release must list its old wording there. */
class BundledFormerDefaultsTest {

    private static final String EN = "paper/src/main/resources/messages/en.yml";

    private static YamlConfiguration current() throws Exception {
        try (var in = BundledFormerDefaultsTest.class.getResourceAsStream("/messages/en.yml")) {
            var texts = new YamlConfiguration();
            texts.loadFromString(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            return texts;
        }
    }

    private static FormerDefaults former() throws IOException {
        try (var in = BundledFormerDefaultsTest.class.getResourceAsStream("/messages/en-former-defaults.yml")) {
            return FormerDefaults.read(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
    }

    /** Runs git in the repository; empty if git, the repository or the tag is not there, such as in a build from a source archive. */
    private static String git(String... args) {
        try {
            var command = new ArrayList<>(List.of("git"));
            command.addAll(List.of(args));
            var process = new ProcessBuilder(command).redirectErrorStream(true).start();
            var out = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            return process.waitFor(30, TimeUnit.SECONDS) && process.exitValue() == 0 ? out : "";
        } catch (IOException | InterruptedException e) {
            return "";
        }
    }

    @Test
    void everyTextChangedSinceTheLastReleaseListsItsOldWording() throws Exception {
        // The newest release by version, not the nearest by history: releases are tagged on main, which staging doesn't contain.
        var tag = git("tag", "--list", "v*", "--sort=-v:refname").lines().findFirst().orElse("").strip();
        var released = git("show", tag + ":" + EN);
        assumeTrue(!tag.isEmpty() && !released.isEmpty(), "no release tag in this checkout");
        var old = new YamlConfiguration();
        old.loadFromString(released);
        var current = current();
        var former = former();

        var missing = old.getKeys(true).stream()
                .filter(key -> old.isString(key) && current.isString(key) && !old.getString(key).equals(current.getString(key)))
                .filter(key -> !former.of(key).contains(old.getString(key)))
                .toList();

        assertEquals(List.of(), missing, "Text changed since " + tag + "; append its old text to messages/en-former-defaults.yml");
    }

    @Test
    void noFormerTextEqualsTheCurrentOneAndEveryKeyStillExists() throws Exception {
        var current = current();
        var former = former();
        var file = new YamlConfiguration();
        file.options().pathSeparator('/');
        try (var in = getClass().getResourceAsStream("/messages/en-former-defaults.yml")) {
            file.loadFromString(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }

        var problems = new ArrayList<String>();
        for (var key : file.getKeys(false)) {
            if (!current.isString(key)) {
                problems.add(key + " is not a text of messages/en.yml any more");
            } else if (former.of(key).contains(current.getString(key))) {
                problems.add(key + " lists its current text as a former one");
            }
        }

        assertEquals(List.of(), problems);
    }
}
