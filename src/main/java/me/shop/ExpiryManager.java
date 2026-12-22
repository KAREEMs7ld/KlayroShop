// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import org.bukkit.entity.Entity;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.inventory.ItemStack;
import java.util.Iterator;
import org.bukkit.plugin.Plugin;
import org.bukkit.entity.Player;
import org.bukkit.Bukkit;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.event.Listener;

public class ExpiryManager implements Listener
{
    private static final MiniMessage MM;
    private final ShopPlugin plugin;
    
    public ExpiryManager(final ShopPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getScheduler().runTaskTimer((Plugin)plugin, () -> {
            for (final Player p : Bukkit.getOnlinePlayers()) {
                this.scan(p);
            }
        }, 200L, 200L);
    }
    
    public static boolean expired(final ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return false;
        }
        final Long at = (Long)item.getItemMeta().getPersistentDataContainer().get(ShopItem.EXPIRES, PersistentDataType.LONG);
        return at != null && at <= System.currentTimeMillis();
    }
    
    private void scan(final Player p) {
        this.scan(p, (Inventory)p.getInventory());
        this.scan(p, p.getEnderChest());
    }
    
    private void scan(final Player p, final Inventory inv) {
        for (int i = 0; i < inv.getSize(); ++i) {
            final ItemStack item = inv.getItem(i);
            if (expired(item)) {
                inv.setItem(i, (ItemStack)null);
                this.notice(p, item);
            }
        }
    }
    
    private void notice(final Player p, final ItemStack item) {
        final String name = (String)(item.getItemMeta().hasDisplayName() ? ExpiryManager.MM.serialize(item.getItemMeta().displayName()) : item.getType().name());
        p.sendMessage(ExpiryManager.MM.deserialize(("<red>Your <white>" + ExpiryManager.MM.stripTags(name) + "<red> has expired.")));
        this.plugin.sounds().play(p, "cancel");
    }
    
    private boolean blockIfExpired(final Player p) {
        final ItemStack hand = p.getInventory().getItemInMainHand();
        if (!expired(hand)) {
            return false;
        }
        p.getInventory().setItemInMainHand((ItemStack)null);
        this.notice(p, hand);
        return true;
    }
    
    @EventHandler
    public void onJoin(final PlayerJoinEvent e) {
        this.scan(e.getPlayer());
    }
    
    @EventHandler
    public void onBreak(final BlockBreakEvent e) {
        if (this.blockIfExpired(e.getPlayer())) {
            e.setCancelled(true);
        }
    }
    
    @EventHandler
    public void onInteract(final PlayerInteractEvent e) {
        if (this.blockIfExpired(e.getPlayer())) {
            e.setCancelled(true);
        }
    }
    
    @EventHandler
    public void onHit(final EntityDamageByEntityEvent e) {
        final Entity damager = e.getDamager();
        if (damager instanceof final Player p) {
            if (this.blockIfExpired(p)) {
                e.setCancelled(true);
            }
        }
    }
    
    static {
        MM = MiniMessage.miniMessage();
    }
}
