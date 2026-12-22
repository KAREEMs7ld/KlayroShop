// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import org.bukkit.event.EventPriority;
import org.bukkit.event.EventHandler;
import org.bukkit.inventory.ItemStack;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.inventory.InventoryClickEvent;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import java.util.HashMap;
import java.util.UUID;
import java.util.Map;
import org.bukkit.event.Listener;

public class Sounds implements Listener
{
    private final ShopPlugin plugin;
    private final Map<UUID, Integer> special;
    
    public Sounds(final ShopPlugin plugin) {
        this.special = new HashMap<UUID, Integer>();
        this.plugin = plugin;
    }
    
    public void play(final Player player, final String name) {
        if (!this.plugin.getConfig().getBoolean("sounds.enabled", true)) {
            return;
        }
        final String raw = this.plugin.getConfig().getString("sounds." + name);
        if (raw == null || raw.isBlank()) {
            return;
        }
        if (!name.equals("click")) {
            this.special.put(player.getUniqueId(), Bukkit.getCurrentTick());
        }
        final String[] parts = raw.split(",");
        try {
            final float volume = (parts.length > 1) ? Float.parseFloat(parts[1].trim()) : 1.0f;
            final float pitch = (parts.length > 2) ? Float.parseFloat(parts[2].trim()) : 1.0f;
            player.playSound(Sound.sound(Key.key(parts[0].trim().toLowerCase()), Sound.Source.MASTER, volume, pitch));
        }
        catch (final RuntimeException ex) {
            this.plugin.getLogger().warning("Invalid sound in config.yml (sounds." + name + "): " + raw);
        }
    }
    
    private static boolean isOurMenu(final Object holder) {
        return holder instanceof ShopMenu || holder instanceof AuctionMenu || holder instanceof TeamMenu || holder instanceof OrdersMenu || holder instanceof OrderCreateMenu;
    }
    
    @EventHandler(priority = EventPriority.MONITOR)
    public void onClick(final InventoryClickEvent e) {
        if (!isOurMenu(e.getInventory().getHolder())) {
            return;
        }
        if (e.getClickedInventory() != e.getInventory()) {
            return;
        }
        final HumanEntity whoClicked = e.getWhoClicked();
        if (!(whoClicked instanceof Player)) {
            return;
        }
        final Player player = (Player)whoClicked;
        final ItemStack clicked = e.getCurrentItem();
        if (clicked == null || clicked.getType().isAir()) {
            return;
        }
        final Integer last = this.special.get(player.getUniqueId());
        if (last != null && last == Bukkit.getCurrentTick()) {
            return;
        }
        this.play(player, "click");
    }
}
