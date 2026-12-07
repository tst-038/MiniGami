package io.github.tst_038.minigami.paper.command;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tst_038.minigami.paper.stats.StatsView;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.lang.reflect.Proxy;
import java.util.Set;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.Test;

class StatsCommandsTest {

    @Test
    void statsAdminNeedsAdminPermission() {
        var node = StatsCommands.admin(null, new StatsView(null, null, null, null, null, null), null).build();

        assertFalse(node.getRequirement().test(sourceWith(Set.of("minigami.helper"))));
        assertTrue(node.getRequirement().test(sourceWith(Set.of("minigami.admin"))));
    }

    private static CommandSourceStack sourceWith(Set<String> permissions) {
        var sender = (CommandSender) Proxy.newProxyInstance(CommandSender.class.getClassLoader(), new Class<?>[] {CommandSender.class},
                (proxy, method, args) -> permissions.contains((String) args[0]));
        return (CommandSourceStack) Proxy.newProxyInstance(CommandSourceStack.class.getClassLoader(), new Class<?>[] {CommandSourceStack.class},
                (proxy, method, args) -> sender);
    }
}
