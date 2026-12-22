// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.entity.HumanEntity;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.event.inventory.InventoryClickEvent;
import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.event.EventPriority;
import org.bukkit.event.EventHandler;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.event.Listener;

public class TeamListener implements Listener
{
    private static final MiniMessage MM;
    private final ShopPlugin plugin;
    
    public TeamListener(final ShopPlugin plugin) {
        this.plugin = plugin;
    }
    
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(final EntityDamageByEntityEvent e) {
        final Entity entity = e.getEntity();
        if (!(entity instanceof Player)) {
            return;
        }
        final Player victim = (Player)entity;
        Player attacker = null;
        final Entity damager = e.getDamager();
        if (damager instanceof final Player player2) {
            final Player direct = attacker = player2;
        }
        else {
            final Entity damager2 = e.getDamager();
            if (damager2 instanceof final Projectile proj) {
                final ProjectileSource shooter2 = proj.getShooter();
                if (shooter2 instanceof final Player player) {
                    final Player shooter = attacker = player;
                }
            }
        }
        if (attacker == null || attacker.equals((Object)victim)) {
            return;
        }
        final TeamManager teams = this.plugin.teams();
        final TeamManager.Team team = teams.teamOf(attacker.getUniqueId());
        if (team == null || team != teams.teamOf(victim.getUniqueId())) {
            return;
        }
        if (!team.pvp) {
            e.setCancelled(true);
            attacker.sendActionBar(TeamListener.MM.deserialize("<red>You can't hurt your teammate <gray>(/team pvp enable)"));
        }
    }
    
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChat(final AsyncChatEvent e) {
        final Player p = e.getPlayer();
        final TeamManager teams = this.plugin.teams();
        if (!teams.isChatOn(p.getUniqueId())) {
            return;
        }
        if (teams.teamOf(p.getUniqueId()) == null) {
            teams.setChat(p.getUniqueId(), false);
            return;
        }
        e.setCancelled(true);
        teams.chat(p, e.message());
    }
    
    @EventHandler
    public void onMenuClick(final InventoryClickEvent e) {
        final InventoryHolder holder = e.getInventory().getHolder();
        if (!(holder instanceof TeamMenu)) {
            return;
        }
        final TeamMenu menu = (TeamMenu)holder;
        e.setCancelled(true);
        if (e.getClickedInventory() != e.getInventory()) {
            return;
        }
        final HumanEntity whoClicked = e.getWhoClicked();
        if (whoClicked instanceof final Player p) {
            menu.click(p, e.getRawSlot(), e.getClick());
        }
    }
    
    @EventHandler
    public void onMenuDrag(final InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof TeamMenu) {
            e.setCancelled(true);
        }
    }
    
    @EventHandler
    public void onQuit(final PlayerQuitEvent e) {
        this.plugin.teams().setChat(e.getPlayer().getUniqueId(), false);
    }
    
    static {
        MM = MiniMessage.miniMessage();
    }
}
