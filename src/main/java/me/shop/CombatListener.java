// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.Bukkit;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.EventPriority;
import org.bukkit.event.EventHandler;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.event.Listener;

public class CombatListener implements Listener
{
    private static final MiniMessage MM;
    private final ShopPlugin plugin;
    
    public CombatListener(final ShopPlugin plugin) {
        this.plugin = plugin;
    }
    
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(final EntityDamageByEntityEvent e) {
        final Entity entity = e.getEntity();
        if (!(entity instanceof Player)) {
            return;
        }
        final Player victim = (Player)entity;
        Player attacker = null;
        final Entity damager = e.getDamager();
        if (damager instanceof final Player player2) {
            final Player p = attacker = player2;
        }
        else if (damager instanceof final Projectile proj) {
            final ProjectileSource shooter = proj.getShooter();
            if (shooter instanceof final Player player) {
                final Player p2 = attacker = player;
            }
        }
        if (attacker == null || attacker.equals((Object)victim)) {
            return;
        }
        this.plugin.combat().tag(victim);
        this.plugin.combat().tag(attacker);
    }
    
    @EventHandler
    public void onQuit(final PlayerQuitEvent e) {
        final Player p = e.getPlayer();
        if (!this.plugin.combat().isTagged(p)) {
            return;
        }
        this.plugin.combat().clear(p.getUniqueId());
        if (Bukkit.isStopping()) {
            return;
        }
        if (e.getReason() == PlayerQuitEvent.QuitReason.KICKED) {
            return;
        }
        if (!this.plugin.combat().killOnLogout()) {
            return;
        }
        p.setHealth(0.0);
        Bukkit.broadcast(CombatListener.MM.deserialize(("<red>" + p.getName() + " logged out in combat and died!")));
    }
    
    @EventHandler
    public void onDeath(final PlayerDeathEvent e) {
        this.plugin.combat().clear(e.getPlayer().getUniqueId());
    }
    
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommand(final PlayerCommandPreprocessEvent e) {
        final Player p = e.getPlayer();
        if (!this.plugin.combat().isTagged(p)) {
            return;
        }
        final String msg = e.getMessage();
        if (msg.length() < 2) {
            return;
        }
        String cmd = msg.substring(1).split(" ")[0].toLowerCase();
        final int colon = cmd.indexOf(58);
        if (colon >= 0) {
            cmd = cmd.substring(colon + 1);
        }
        if (this.plugin.combat().blockedCommands().contains(cmd)) {
            e.setCancelled(true);
            p.sendMessage(CombatListener.MM.deserialize(("<red>You can't use /" + cmd + " while in combat! <white>(" + this.plugin.combat().remaining(p) + "s)")));
        }
    }
    
    static {
        MM = MiniMessage.miniMessage();
    }
}
