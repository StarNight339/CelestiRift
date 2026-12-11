package com.celestirift.util;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Inventory helpers shared by commands and menus. */
public final class Inventories {

    private Inventories() {}

    /** Give items to a player; whatever does not fit is dropped at their feet (never lost). */
    public static void giveOrDrop(Player player, ItemStack... items) {
        for (ItemStack left : player.getInventory().addItem(items).values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), left);
        }
    }
}
