// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import org.bukkit.block.BlockState;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.block.Container;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.event.EventHandler;
import java.util.Map;
import org.bukkit.entity.HumanEntity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.event.Listener;

public class SellListener implements Listener
{
    private static final MiniMessage MM;
    private final ShopPlugin plugin;
    
    public SellListener(final ShopPlugin plugin) {
        this.plugin = plugin;
    }
    
    @EventHandler
    public void onClose(final InventoryCloseEvent e) {
        if (!(e.getInventory().getHolder() instanceof SellMenu)) {
            return;
        }
        final HumanEntity player2 = e.getPlayer();
        if (player2 instanceof final Player player) {
            final Economy eco = this.plugin.economy();
            double total = 0.0;
            int sold = 0;
            int returned = 0;
            final ItemStack[] contents = e.getInventory().getContents();
            for (int length = contents.length, i = 0; i < length; ++i) {
                final ItemStack item = contents[i];
                if (item != null) {
                    if (!item.getType().isAir()) {
                        final double price = this.plugin.sellPrices().price(item.getType());
                        if (price > 0.0 && !this.hasContents(item)) {
                            total += price * item.getAmount();
                            sold += item.getAmount();
                        }
                        else {
                            returned += item.getAmount();
                            final Map<Integer, ItemStack> overflow = player.getInventory().addItem(new ItemStack[] { item });
                            overflow.values().forEach(i -> player.getWorld().dropItem(player.getLocation(), i));
                        }
                    }
                }
            }
            e.getInventory().clear();
            if (sold > 0) {
                eco.add(player.getUniqueId(), "money", total);
                player.sendMessage(SellListener.MM.deserialize(("<green>Sold <white>" + sold + " items<green> for <white>" + eco.format(total))));
            }
            if (returned > 0) {
                player.sendMessage(SellListener.MM.deserialize(("<yellow>" + returned + " item(s) were returned (unsellable, or a container with items inside).")));
            }
        }
    }
    
    private boolean hasContents(final ItemStack item) {
        final ItemMeta meta = item.getItemMeta();
        if (meta instanceof final BundleMeta bundle) {
            if (bundle.hasItems()) {
                return true;
            }
        }
        if (meta instanceof final BlockStateMeta bsm) {
            if (bsm.hasBlockState()) {
                final BlockState blockState = bsm.getBlockState();
                if (blockState instanceof final Container c) {
                    for (final ItemStack s : c.getInventory().getContents()) {
                        if (s != null && !s.getType().isAir()) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }
    
    static {
        MM = MiniMessage.miniMessage();
    }
}
