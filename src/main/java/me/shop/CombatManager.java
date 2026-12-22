// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import java.util.Iterator;
import org.bukkit.entity.Player;
import java.util.Locale;
import org.bukkit.plugin.Plugin;
import org.bukkit.Bukkit;
import java.util.HashMap;
import java.util.UUID;
import java.util.Map;
import java.util.List;
import net.kyori.adventure.text.minimessage.MiniMessage;

public class CombatManager
{
    private static final MiniMessage MM;
    private static final List<String> DEFAULT_BLOCKED;
    private final ShopPlugin plugin;
    private final Map<UUID, Long> until;
    
    public CombatManager(final ShopPlugin plugin) {
        this.until = new HashMap<UUID, Long>();
        this.plugin = plugin;
        Bukkit.getScheduler().runTaskTimer((Plugin)plugin, this::tick, 20L, 20L);
    }
    
    public boolean enabled() {
        return this.plugin.getConfig().getBoolean("combat.enabled", true);
    }
    
    public int seconds() {
        return Math.max(1, this.plugin.getConfig().getInt("combat.seconds", 20));
    }
    
    public boolean killOnLogout() {
        return this.plugin.getConfig().getBoolean("combat.kill-on-logout", true);
    }
    
    public List<String> blockedCommands() {
        final List<String> list = this.plugin.getConfig().isList("combat.blocked-commands") ? this.plugin.getConfig().getStringList("combat.blocked-commands") : CombatManager.DEFAULT_BLOCKED;
        return list.stream().map(s -> s.toLowerCase(Locale.ROOT)).toList();
    }
    
    public void tag(final Player p) {
        if (!this.enabled() || p.hasPermission("shop.combat.bypass") || p.hasMetadata("NPC")) {
            return;
        }
        final boolean already = this.isTagged(p);
        this.until.put(p.getUniqueId(), System.currentTimeMillis() + this.seconds() * 1000L);
        if (!already) {
            p.sendMessage(CombatManager.MM.deserialize(("<red>You are in combat! Don't log out for <white>" + this.seconds() + "s<red>, and you can't use tpa, rtp, home, spawn or the shop.")));
        }
    }
    
    public boolean isTagged(final Player p) {
        if (!this.enabled()) {
            return false;
        }
        final Long t = this.until.get(p.getUniqueId());
        return t != null && t > System.currentTimeMillis();
    }
    
    public int remaining(final Player p) {
        final Long t = this.until.get(p.getUniqueId());
        if (t == null) {
            return 0;
        }
        return (int)Math.max(0L, (t - System.currentTimeMillis() + 999L) / 1000L);
    }
    
    public void clear(final UUID id) {
        this.until.remove(id);
    }
    
    private void tick() {
        final long now = System.currentTimeMillis();
        final Iterator<Map.Entry<UUID, Long>> it = this.until.entrySet().iterator();
        while (it.hasNext()) {
            final Map.Entry<UUID, Long> en = it.next();
            final Player p = Bukkit.getPlayer((UUID)en.getKey());
            if (en.getValue() <= now) {
                it.remove();
                if (p == null) {
                    continue;
                }
                p.sendMessage(CombatManager.MM.deserialize("<green>You are no longer in combat."));
            }
            else {
                if (p == null) {
                    continue;
                }
                final int left = (int)((en.getValue() - now + 999L) / 1000L);
                p.sendActionBar(CombatManager.MM.deserialize(("<red>Combat: <white>" + left + "s")));
            }
        }
    }
    
    static {
        MM = MiniMessage.miniMessage();
        DEFAULT_BLOCKED = List.of(new String[] { "tpa", "tpahere", "tpaccept", "tpyes", "rtp", "randomtp", "home", "homes", "spawn", "warp", "back" });
    }
}
