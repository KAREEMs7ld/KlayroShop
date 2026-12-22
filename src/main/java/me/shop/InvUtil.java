// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import org.bukkit.inventory.ItemStack;
import org.bukkit.entity.Player;

public final class InvUtil
{
    private InvUtil() {
    }
    
    public static boolean canFit(final Player player, final ItemStack sample, final int amount) {
        final int max = sample.getMaxStackSize();
        int room = 0;
        for (final ItemStack s : player.getInventory().getStorageContents()) {
            if (s == null || s.getType().isAir()) {
                room += max;
            }
            else if (s.isSimilar(sample)) {
                room += Math.max(0, max - s.getAmount());
            }
            if (room >= amount) {
                return true;
            }
        }
        return room >= amount;
    }
}
