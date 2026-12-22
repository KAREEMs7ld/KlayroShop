// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import java.util.LinkedHashSet;
import java.util.List;
import java.io.IOException;
import java.util.ArrayList;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import java.util.Iterator;
import org.bukkit.Bukkit;
import java.util.Collection;
import java.util.HashSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Set;
import java.util.UUID;
import java.util.Map;
import java.io.File;
import net.kyori.adventure.text.minimessage.MiniMessage;

public class TeamManager
{
    private static final MiniMessage MM;
    private final ShopPlugin plugin;
    private final File file;
    private final Map<String, Team> teams;
    private final Map<UUID, String> byPlayer;
    private final Map<UUID, Invite> invites;
    private final Set<UUID> chatOn;
    
    public TeamManager(final ShopPlugin plugin) {
        this.teams = new LinkedHashMap<String, Team>();
        this.byPlayer = new HashMap<UUID, String>();
        this.invites = new HashMap<UUID, Invite>();
        this.chatOn = new HashSet<UUID>();
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "teams.yml");
        this.load();
    }
    
    public static boolean validName(final String name) {
        return name != null && name.matches("[A-Za-z0-9_]{3,12}");
    }
    
    public int maxSize() {
        return Math.max(2, this.plugin.getConfig().getInt("team.max-size", 10));
    }
    
    public Team get(final String name) {
        return (name == null) ? null : this.teams.get(name.toLowerCase());
    }
    
    public Team teamOf(final UUID player) {
        final String key = this.byPlayer.get(player);
        return (key == null) ? null : this.teams.get(key);
    }
    
    public boolean sameTeam(final UUID a, final UUID b) {
        final Team ta = this.teamOf(a);
        return ta != null && ta == this.teamOf(b);
    }
    
    public Collection<Team> all() {
        return this.teams.values();
    }
    
    public static String nameOf(final UUID id) {
        final String n = Bukkit.getOfflinePlayer(id).getName();
        return (n == null) ? id.toString().substring(0, 8) : n;
    }
    
    public Team create(final String name, final UUID owner) {
        final Team t = new Team(name, owner);
        this.teams.put(name.toLowerCase(), t);
        this.byPlayer.put(owner, name.toLowerCase());
        this.save();
        return t;
    }
    
    public void addMember(final Team t, final UUID id) {
        t.members.add(id);
        this.byPlayer.put(id, t.name.toLowerCase());
        this.invites.remove(id);
        this.save();
    }
    
    public void removeMember(final Team t, final UUID id) {
        t.members.remove(id);
        this.byPlayer.remove(id);
        this.chatOn.remove(id);
        if (t.members.isEmpty()) {
            this.teams.remove(t.name.toLowerCase());
        }
        else if (t.owner.equals(id)) {
            t.owner = t.members.iterator().next();
        }
        this.save();
    }
    
    public void disband(final Team t) {
        for (final UUID id : t.members) {
            this.byPlayer.remove(id);
            this.chatOn.remove(id);
        }
        this.teams.remove(t.name.toLowerCase());
        this.save();
    }
    
    public void setPvp(final Team t, final boolean pvp) {
        t.pvp = pvp;
        this.save();
    }
    
    public void invite(final UUID target, final Invite invite) {
        this.invites.put(target, invite);
    }
    
    public Invite pendingInvite(final UUID target) {
        final Invite inv = this.invites.get(target);
        if (inv == null) {
            return null;
        }
        if (inv.expires() < System.currentTimeMillis()) {
            this.invites.remove(target);
            return null;
        }
        return inv;
    }
    
    public void clearInvite(final UUID target) {
        this.invites.remove(target);
    }
    
    public boolean isChatOn(final UUID id) {
        return this.chatOn.contains(id);
    }
    
    public boolean toggleChat(final UUID id) {
        if (!this.chatOn.remove(id)) {
            this.chatOn.add(id);
            return true;
        }
        return false;
    }
    
    public void setChat(final UUID id, final boolean on) {
        if (on) {
            this.chatOn.add(id);
        }
        else {
            this.chatOn.remove(id);
        }
    }
    
    public void chat(final Player from, final Component message) {
        final Team t = this.teamOf(from.getUniqueId());
        if (t == null) {
            return;
        }
        final Component line = TeamManager.MM.deserialize(("<dark_aqua>[Team] <aqua>" + from.getName() + "<gray>: ")).append(message.colorIfAbsent((TextColor)NamedTextColor.WHITE));
        for (final UUID id : t.members) {
            final Player p = Bukkit.getPlayer(id);
            if (p != null) {
                p.sendMessage(line);
            }
        }
        Bukkit.getConsoleSender().sendMessage(line);
    }
    
    public void broadcast(final Team t, final String mini) {
        final Component line = TeamManager.MM.deserialize(mini);
        for (final UUID id : t.members) {
            final Player p = Bukkit.getPlayer(id);
            if (p != null) {
                p.sendMessage(line);
            }
        }
    }
    
    private void load() {
        if (!this.file.exists()) {
            return;
        }
        final YamlConfiguration y = YamlConfiguration.loadConfiguration(this.file);
        final ConfigurationSection sec = y.getConfigurationSection("teams");
        if (sec == null) {
            return;
        }
        for (final String key : sec.getKeys(false)) {
            final ConfigurationSection s = sec.getConfigurationSection(key);
            if (s == null) {
                continue;
            }
            UUID owner;
            try {
                owner = UUID.fromString(s.getString("owner", ""));
            }
            catch (final IllegalArgumentException e) {
                continue;
            }
            final Team t = new Team(s.getString("name", key), owner);
            t.pvp = s.getBoolean("pvp", false);
            for (final String m : s.getStringList("members")) {
                try {
                    t.members.add(UUID.fromString(m));
                }
                catch (final IllegalArgumentException ex) {}
            }
            this.teams.put(t.name.toLowerCase(), t);
            for (final UUID id : t.members) {
                this.byPlayer.put(id, t.name.toLowerCase());
            }
        }
    }
    
    public void save() {
        final YamlConfiguration y = new YamlConfiguration();
        for (final Team t : this.teams.values()) {
            final String base = "teams." + t.name.toLowerCase();
            y.set(base + ".name", (Object)t.name);
            y.set(base + ".owner", (Object)t.owner.toString());
            y.set(base + ".pvp", (Object)t.pvp);
            final List<String> members = new ArrayList<String>();
            for (final UUID id : t.members) {
                members.add(id.toString());
            }
            y.set(base + ".members", (Object)members);
        }
        try {
            this.plugin.getDataFolder().mkdirs();
            y.save(this.file);
        }
        catch (final IOException e) {
            this.plugin.getLogger().warning("Could not save teams.yml: " + e.getMessage());
        }
    }
    
    static {
        MM = MiniMessage.miniMessage();
    }
    
    public static class Team
    {
        public final String name;
        public UUID owner;
        public boolean pvp;
        public final Set<UUID> members;
        
        public Team(final String name, final UUID owner) {
            this.pvp = false;
            this.members = new LinkedHashSet<UUID>();
            this.name = name;
            this.owner = owner;
            this.members.add(owner);
        }
    }
    
    record Invite(String team, UUID inviter, long expires) {}
}
