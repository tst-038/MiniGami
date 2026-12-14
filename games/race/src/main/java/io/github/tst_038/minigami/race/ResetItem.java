package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.feature.MatchContext;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** The item racers right click to go back to their last checkpoint. */
final class ResetItem {

    private static final NamespacedKey KEY = new NamespacedKey("minigami", "race-reset");
    private static final int SLOT = 8;

    private ResetItem() {
    }

    /** Puts the item in the racer's last hotbar slot. */
    static void give(MatchContext context, Player player, Material material) {
        var item = ItemStack.of(material);
        item.editMeta(meta -> {
            meta.itemName(context.messages().render("race.reset-item"));
            meta.getPersistentDataContainer().set(KEY, PersistentDataType.BOOLEAN, true);
        });
        player.getInventory().setItem(SLOT, item);
    }

    static boolean isResetItem(ItemStack item) {
        return item != null && item.hasItemMeta() && item.getItemMeta().getPersistentDataContainer().has(KEY);
    }

    /** Takes the item away if the racer still holds it, leaving whatever else is in the slot. */
    static void take(Player player) {
        var inventory = player.getInventory();
        if (isResetItem(inventory.getItem(SLOT))) {
            inventory.setItem(SLOT, null);
        }
    }
}
