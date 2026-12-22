// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.plugin.Plugin;
import java.util.Iterator;
import java.util.function.Function;
import java.util.ArrayList;
import java.util.UUID;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.OfflinePlayer;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.inventory.ItemStack;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.Bukkit;
import java.util.HashMap;
import org.bukkit.event.inventory.ClickType;
import java.util.function.Consumer;
import java.util.Map;
import org.bukkit.inventory.Inventory;
import org.bukkit.entity.Player;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.inventory.InventoryHolder;

public class TeamMenu implements InventoryHolder
{
    private static final MiniMessage MM;
    private final ShopPlugin plugin;
    private final Player viewer;
    private final TeamManager teams;
    private final Inventory inventory;
    private final Map<Integer, Consumer<ClickType>> actions;
    
    public TeamMenu(final ShopPlugin plugin, final Player viewer, final Mode mode) {
        this.actions = new HashMap<Integer, Consumer<ClickType>>();
        this.plugin = plugin;
        this.viewer = viewer;
        this.teams = plugin.teams();
        final String title = switch (mode.ordinal()) {
            default -> throw new MatchException(null, null);
            case 0 -> "<aqua><bold>Team Manager";
            case 1 -> "<aqua><bold>Invite Player";
            case 2 -> "<aqua><bold>Team Members";
            case 3 -> "<aqua><bold>All Teams";
        };
        this.inventory = Bukkit.createInventory((InventoryHolder)this, 54, TeamMenu.MM.deserialize(title));
        final TeamManager.Team team = this.teams.teamOf(viewer.getUniqueId());
        switch (mode.ordinal()) {
            case 0: {
                if (team == null) {
                    this.buildNoTeam();
                    break;
                }
                this.buildTeam(team);
                break;
            }
            case 1: {
                this.buildInvite(team);
                break;
            }
            case 2: {
                this.buildMembers(team);
                break;
            }
            case 3: {
                this.buildTeams();
                break;
            }
        }
    }
    
    public void open() {
        this.viewer.openInventory(this.inventory);
    }
    
    public Inventory getInventory() {
        return this.inventory;
    }
    
    public void click(final Player p, final int slot, final ClickType click) {
        final Consumer<ClickType> action = this.actions.get(slot);
        if (action != null) {
            action.accept(click);
        }
    }
    
    private void buildTeam(final TeamManager.Team team) {
        final boolean owner = team.owner.equals(this.viewer.getUniqueId());
        final boolean chat = this.teams.isChatOn(this.viewer.getUniqueId());
        this.set(13, Material.LIGHT_BLUE_BANNER, "<aqua><bold>" + team.name.toUpperCase(), List.of("<gray>Members: <white>" + team.members.size() + "/" + this.teams.maxSize(), "<gray>Owner: <white>" + TeamManager.nameOf(team.owner), "<gray>Team PvP: " + flag(team.pvp)), null);
        this.set(20, Material.COMPASS, "<aqua><bold>TEAMS", List.of("<gray>Browse every team", "", left("open the list")), c -> this.reopen(Mode.TEAMS));
        this.set(21, Material.ENDER_PEARL, "<aqua><bold>INVITE", owner ? List.of("<gray>Invite an online player", "", left("pick a player")) : List.of("<gray>Invite an online player", "", "<dark_gray>Only the owner can invite"), c -> {
            if (owner) {
                this.reopen(Mode.INVITE);
            }
            return;
        });
        final ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        final SkullMeta sm = (SkullMeta)head.getItemMeta();
        sm.setOwningPlayer((OfflinePlayer)this.viewer);
        sm.displayName(plain("<aqua><bold>MEMBERS"));
        sm.lore((List)List.of(plain("<gray>See who is in your team"), plain(""), plain(left("open the list"))));
        head.setItemMeta((ItemMeta)sm);
        this.inventory.setItem(22, head);
        this.actions.put(22, c -> this.reopen(Mode.MEMBERS));
        this.set(23, Material.DIAMOND_SWORD, "<aqua><bold>TEAM PvP", owner ? List.of("<gray>enabled: " + flag(team.pvp), "", left("enable/disable team PvP")) : List.of("<gray>enabled: " + flag(team.pvp), "", "<dark_gray>Only the owner can change this"), c -> {
            if (owner && c.isLeftClick()) {
                this.run("team pvp " + (team.pvp ? "disable" : "enable"), Mode.MAIN);
            }
            return;
        });
        this.set(24, Material.WRITABLE_BOOK, "<aqua><bold>TEAM CHAT", List.of("<gray>enabled: " + flag(chat), "", left("toggle team chat"), "<dark_gray>Or use /tc <message>"), c -> {
            if (c.isLeftClick()) {
                this.run("team chat", Mode.MAIN);
            }
            return;
        });
        this.set(31, Material.NETHERITE_SWORD, "<red><bold>DISBAND", owner ? List.of("<gray>Deletes the team for everyone", "", "<dark_red><bold>SHIFT + CLICK</bold> <gray>to disband") : List.of("<gray>Deletes the team for everyone", "", "<dark_gray>Only the owner can disband"), c -> {
            if (owner && c.isShiftClick()) {
                this.viewer.performCommand("team disband");
                this.viewer.closeInventory();
            }
            return;
        });
        this.set(40, Material.OAK_DOOR, "<red><bold>LEAVE", List.of("<gray>Leave your team", "", left("leave")), c -> {
            if (c.isLeftClick()) {
                this.viewer.performCommand("team leave");
                this.viewer.closeInventory();
            }
            return;
        });
        this.closeButton();
    }
    
    private void buildNoTeam() {
        this.set(13, Material.LIGHT_BLUE_BANNER, "<aqua><bold>NO TEAM", List.of("<gray>You are not in a team"), null);
        this.set(20, Material.COMPASS, "<aqua><bold>TEAMS", List.of("<gray>Browse every team", "", left("open the list")), c -> this.reopen(Mode.TEAMS));
        this.set(22, Material.BOOK, "<aqua><bold>CREATE", List.of("<gray>Type <white>/team create <name>", "<dark_gray>(3-12 letters, numbers or _)", "", left("get the command")), c -> {
            this.viewer.closeInventory();
            this.viewer.sendMessage(TeamMenu.MM.deserialize("<aqua>Type <white>/team create <name> <aqua>to create your team."));
            return;
        });
        final TeamManager.Invite inv = this.teams.pendingInvite(this.viewer.getUniqueId());
        if (inv == null) {
            this.set(23, Material.GRAY_STAINED_GLASS_PANE, "<gray>No pending invites", List.of(), null);
        }
        else {
            this.set(23, Material.EMERALD, "<green><bold>ACCEPT", List.of("<gray>Team: <white>" + inv.team(), "<gray>From: <white>" + TeamManager.nameOf(inv.inviter()), "", left("accept")), c -> this.run("team accept", Mode.MAIN));
            this.set(24, Material.RED_STAINED_GLASS_PANE, "<red><bold>DECLINE", List.of("<gray>Decline the invite", "", left("decline")), c -> this.run("team deny", Mode.MAIN));
        }
        this.closeButton();
    }
    
    private void buildMembers(final TeamManager.Team team) {
        if (team == null) {
            this.backButton();
            return;
        }
        final boolean owner = team.owner.equals(this.viewer.getUniqueId());
        int i = 0;
        for (final UUID id : team.members) {
            if (i >= 45) {
                break;
            }
            final OfflinePlayer op = Bukkit.getOfflinePlayer(id);
            final String name = TeamManager.nameOf(id);
            final boolean online = Bukkit.getPlayer(id) != null;
            final boolean kickable = owner && !id.equals(this.viewer.getUniqueId());
            final List<String> lore = new ArrayList<String>();
            lore.add(id.equals(team.owner) ? "<yellow>Owner" : "<gray>Member");
            lore.add(online ? "<green>Online" : "<red>Offline");
            if (kickable) {
                lore.add("");
                lore.add("<dark_red><bold>SHIFT + CLICK</bold> <gray>to kick");
            }
            final ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            final SkullMeta sm = (SkullMeta)head.getItemMeta();
            sm.setOwningPlayer(op);
            sm.displayName(plain("<aqua><bold>" + name));
            sm.lore((List)lore.stream().map((Function<? super Object, ?>)TeamMenu::plain).toList());
            head.setItemMeta((ItemMeta)sm);
            this.inventory.setItem(i, head);
            if (kickable) {
                this.actions.put(i, c -> {
                    if (c.isShiftClick()) {
                        this.run("team kick " + name, Mode.MEMBERS);
                    }
                    return;
                });
            }
            ++i;
        }
        this.backButton();
    }
    
    private void buildInvite(final TeamManager.Team team) {
        int i = 0;
        for (final Player o : Bukkit.getOnlinePlayers()) {
            if (i >= 45) {
                break;
            }
            if (o.equals((Object)this.viewer)) {
                continue;
            }
            if (this.teams.teamOf(o.getUniqueId()) != null) {
                continue;
            }
            final ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            final SkullMeta sm = (SkullMeta)head.getItemMeta();
            sm.setOwningPlayer((OfflinePlayer)o);
            sm.displayName(plain("<aqua><bold>" + o.getName()));
            sm.lore((List)List.of(plain(left("invite"))));
            head.setItemMeta((ItemMeta)sm);
            this.inventory.setItem(i, head);
            final String name = o.getName();
            this.actions.put(i, c -> {
                if (c.isLeftClick()) {
                    this.run("team invite " + name, Mode.MAIN);
                }
                return;
            });
            ++i;
        }
        if (i == 0) {
            this.set(22, Material.GRAY_STAINED_GLASS_PANE, "<gray>No players to invite", List.of("<dark_gray>Everyone online is already in a team"), null);
        }
        this.backButton();
    }
    
    private void buildTeams() {
        int i = 0;
        for (final TeamManager.Team t : this.teams.all()) {
            if (i >= 45) {
                break;
            }
            this.set(i++, Material.LIGHT_BLUE_BANNER, "<aqua><bold>" + t.name.toUpperCase(), List.of("<gray>Members: <white>" + t.members.size() + "/" + this.teams.maxSize(), "<gray>Owner: <white>" + TeamManager.nameOf(t.owner), "<gray>Team PvP: " + flag(t.pvp)), null);
        }
        if (i == 0) {
            this.set(22, Material.GRAY_STAINED_GLASS_PANE, "<gray>There are no teams yet", List.of(), null);
        }
        this.backButton();
    }
    
    private void closeButton() {
        this.set(49, Material.BARRIER, "<red><bold>CLOSE", List.of(), c -> this.viewer.closeInventory());
    }
    
    private void backButton() {
        this.set(49, Material.ARROW, "<yellow><bold>BACK", List.of(), c -> this.reopen(Mode.MAIN));
    }
    
    private static String flag(final boolean on) {
        return on ? "<green><bold>TRUE" : "<red><bold>FALSE";
    }
    
    private static String left(final String what) {
        return "<dark_gray><bold>LEFT CLICK</bold> <gray>to " + what;
    }
    
    private void run(final String command, final Mode next) {
        this.viewer.performCommand(command);
        this.reopen(next);
    }
    
    private void reopen(final Mode next) {
        Bukkit.getScheduler().runTask((Plugin)this.plugin, () -> new TeamMenu(this.plugin, this.viewer, next).open());
    }
    
    private void set(final int slot, final Material mat, final String name, final List<String> lore, final Consumer<ClickType> action) {
        final ItemStack item = new ItemStack(mat);
        final ItemMeta meta = item.getItemMeta();
        meta.displayName(plain(name));
        if (!lore.isEmpty()) {
            meta.lore((List)lore.stream().map((Function<? super Object, ?>)TeamMenu::plain).toList());
        }
        meta.addItemFlags(new ItemFlag[] { ItemFlag.HIDE_ATTRIBUTES });
        item.setItemMeta(meta);
        this.inventory.setItem(slot, item);
        if (action != null) {
            this.actions.put(slot, action);
        }
    }
    
    private static Component plain(final String mini) {
        return TeamMenu.MM.deserialize(mini).decoration(TextDecoration.ITALIC, false);
    }
    
    static {
        MM = MiniMessage.miniMessage();
    }
    
    public enum Mode
    {
        MAIN, 
        INVITE, 
        MEMBERS, 
        TEAMS;
    }
}
