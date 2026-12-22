// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import java.util.Iterator;
import java.util.UUID;
import org.bukkit.Bukkit;
import java.util.Locale;
import org.bukkit.entity.Player;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.TabCompleter;
import org.bukkit.command.CommandExecutor;

public class TeamCommand implements CommandExecutor, TabCompleter
{
    private static final MiniMessage MM;
    private static final long INVITE_MS = 60000L;
    private final ShopPlugin plugin;
    private final TeamManager teams;
    
    public TeamCommand(final ShopPlugin plugin) {
        this.plugin = plugin;
        this.teams = plugin.teams();
    }
    
    public boolean onCommand(final CommandSender sender, final Command cmd, final String label, final String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Players only.");
            return true;
        }
        final Player p = (Player)sender;
        if (cmd.getName().equalsIgnoreCase("tc")) {
            this.teamChat(p, args);
            return true;
        }
        if (args.length == 0) {
            this.help(p);
            return true;
        }
        final String lowerCase = args[0].toLowerCase(Locale.ROOT);
        switch (lowerCase) {
            case "create": {
                this.create(p, args);
                break;
            }
            case "invite": {
                this.invite(p, args);
                break;
            }
            case "accept": {
                this.accept(p);
                break;
            }
            case "deny": {
                this.deny(p);
                break;
            }
            case "leave": {
                this.leave(p);
                break;
            }
            case "kick": {
                this.kick(p, args);
                break;
            }
            case "disband": {
                this.disband(p);
                break;
            }
            case "info": {
                this.info(p, args);
                break;
            }
            case "list": {
                this.list(p);
                break;
            }
            case "chat": {
                this.teamChat(p, new String[0]);
                break;
            }
            case "pvp": {
                this.pvp(p, args);
                break;
            }
            case "help":
            case "?": {
                this.help(p);
                break;
            }
            case "gui":
            case "menu": {
                new TeamMenu(this.plugin, p, TeamMenu.Mode.MAIN).open();
                break;
            }
            default: {
                this.help(p);
                break;
            }
        }
        return true;
    }
    
    private void create(final Player p, final String[] args) {
        if (this.teams.teamOf(p.getUniqueId()) != null) {
            this.msg((CommandSender)p, "<red>You are already in a team. Use /team leave first.");
            return;
        }
        if (args.length < 2) {
            this.msg((CommandSender)p, "<red>Usage: /team create <name>");
            return;
        }
        if (!TeamManager.validName(args[1])) {
            this.msg((CommandSender)p, "<red>Team name must be 3-12 letters, numbers or _.");
            return;
        }
        if (this.teams.get(args[1]) != null) {
            this.msg((CommandSender)p, "<red>That team name is taken.");
            return;
        }
        final TeamManager.Team t = this.teams.create(args[1], p.getUniqueId());
        this.msg((CommandSender)p, "<green>Team <white>" + t.name + "<green> created. Invite players with <white>/team invite <player>");
    }
    
    private void invite(final Player p, final String[] args) {
        final TeamManager.Team t = this.teams.teamOf(p.getUniqueId());
        if (t == null) {
            this.msg((CommandSender)p, "<red>You are not in a team.");
            return;
        }
        if (!t.owner.equals(p.getUniqueId())) {
            this.msg((CommandSender)p, "<red>Only the team owner can invite.");
            return;
        }
        if (args.length < 2) {
            this.msg((CommandSender)p, "<red>Usage: /team invite <player>");
            return;
        }
        final Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            this.msg((CommandSender)p, "<red>Player is not online.");
            return;
        }
        if (target.equals((Object)p)) {
            this.msg((CommandSender)p, "<red>You can't invite yourself.");
            return;
        }
        if (this.teams.teamOf(target.getUniqueId()) != null) {
            this.msg((CommandSender)p, "<red>" + target.getName() + " is already in a team.");
            return;
        }
        if (t.members.size() >= this.teams.maxSize()) {
            this.msg((CommandSender)p, "<red>Your team is full (" + this.teams.maxSize() + ").");
            return;
        }
        this.teams.invite(target.getUniqueId(), new TeamManager.Invite(t.name, p.getUniqueId(), System.currentTimeMillis() + 60000L));
        this.msg((CommandSender)p, "<green>Invited <white>" + target.getName() + "<green>. The invite lasts 60 seconds.");
        this.msg((CommandSender)target, "<aqua>" + p.getName() + "<gray> invited you to team <white>" + t.name + "<gray>. Type <green>/team accept<gray> or <red>/team deny<gray>.");
    }
    
    private void accept(final Player p) {
        final TeamManager.Invite inv = this.teams.pendingInvite(p.getUniqueId());
        if (inv == null) {
            this.msg((CommandSender)p, "<red>You have no pending invite.");
            return;
        }
        if (this.teams.teamOf(p.getUniqueId()) != null) {
            this.msg((CommandSender)p, "<red>You are already in a team.");
            return;
        }
        final TeamManager.Team t = this.teams.get(inv.team());
        if (t == null) {
            this.teams.clearInvite(p.getUniqueId());
            this.msg((CommandSender)p, "<red>That team no longer exists.");
            return;
        }
        if (t.members.size() >= this.teams.maxSize()) {
            this.msg((CommandSender)p, "<red>That team is full.");
            return;
        }
        this.teams.addMember(t, p.getUniqueId());
        this.teams.broadcast(t, "<green>" + p.getName() + "<gray> joined the team!");
    }
    
    private void deny(final Player p) {
        final TeamManager.Invite inv = this.teams.pendingInvite(p.getUniqueId());
        if (inv == null) {
            this.msg((CommandSender)p, "<red>You have no pending invite.");
            return;
        }
        this.teams.clearInvite(p.getUniqueId());
        this.msg((CommandSender)p, "<gray>Invite declined.");
        final Player inviter = Bukkit.getPlayer(inv.inviter());
        if (inviter != null) {
            this.msg((CommandSender)inviter, "<red>" + p.getName() + " declined your invite.");
        }
    }
    
    private void leave(final Player p) {
        final TeamManager.Team t = this.teams.teamOf(p.getUniqueId());
        if (t == null) {
            this.msg((CommandSender)p, "<red>You are not in a team.");
            return;
        }
        final boolean wasOwner = t.owner.equals(p.getUniqueId());
        this.teams.removeMember(t, p.getUniqueId());
        this.msg((CommandSender)p, "<gray>You left team <white>" + t.name + "<gray>.");
        if (!t.members.isEmpty()) {
            this.teams.broadcast(t, "<red>" + p.getName() + "<gray> left the team." + (wasOwner ? (" <yellow>" + TeamManager.nameOf(t.owner) + "<gray> is the new owner.") : ""));
        }
    }
    
    private void kick(final Player p, final String[] args) {
        final TeamManager.Team t = this.teams.teamOf(p.getUniqueId());
        if (t == null) {
            this.msg((CommandSender)p, "<red>You are not in a team.");
            return;
        }
        if (!t.owner.equals(p.getUniqueId())) {
            this.msg((CommandSender)p, "<red>Only the team owner can kick.");
            return;
        }
        if (args.length < 2) {
            this.msg((CommandSender)p, "<red>Usage: /team kick <player>");
            return;
        }
        UUID target = null;
        for (final UUID id : t.members) {
            if (TeamManager.nameOf(id).equalsIgnoreCase(args[1])) {
                target = id;
                break;
            }
        }
        if (target == null) {
            this.msg((CommandSender)p, "<red>That player is not in your team.");
            return;
        }
        if (target.equals(p.getUniqueId())) {
            this.msg((CommandSender)p, "<red>Use /team disband to close your team.");
            return;
        }
        this.teams.removeMember(t, target);
        this.teams.broadcast(t, "<red>" + TeamManager.nameOf(target) + "<gray> was kicked from the team.");
        final Player kicked = Bukkit.getPlayer(target);
        if (kicked != null) {
            this.msg((CommandSender)kicked, "<red>You were kicked from team " + t.name + ".");
        }
    }
    
    private void disband(final Player p) {
        final TeamManager.Team t = this.teams.teamOf(p.getUniqueId());
        if (t == null) {
            this.msg((CommandSender)p, "<red>You are not in a team.");
            return;
        }
        if (!t.owner.equals(p.getUniqueId())) {
            this.msg((CommandSender)p, "<red>Only the team owner can disband.");
            return;
        }
        this.teams.broadcast(t, "<red>Team <white>" + t.name + "<red> was disbanded.");
        this.teams.disband(t);
    }
    
    private void info(final Player p, final String[] args) {
        final TeamManager.Team t = (args.length > 1) ? this.teams.get(args[1]) : this.teams.teamOf(p.getUniqueId());
        if (t == null) {
            this.msg((CommandSender)p, (args.length > 1) ? "<red>Team not found." : "<red>You are not in a team.");
            return;
        }
        final StringBuilder sb = new StringBuilder();
        for (final UUID id : t.members) {
            if (sb.length() > 0) {
                sb.append("<gray>, ");
            }
            final boolean online = Bukkit.getPlayer(id) != null;
            sb.append(online ? "<green>" : "<red>").append(TeamManager.nameOf(id));
            if (id.equals(t.owner)) {
                sb.append(" <yellow>(owner)");
            }
        }
        this.msg((CommandSender)p, "<aqua>Team <white>" + t.name + "<gray> (" + t.members.size() + "/" + this.teams.maxSize() + ")");
        this.msg((CommandSender)p, "<gray>Members: " + String.valueOf(sb));
        this.msg((CommandSender)p, "<gray>Team PvP: " + (t.pvp ? "<red>enabled" : "<green>disabled"));
    }
    
    private void list(final Player p) {
        if (this.teams.all().isEmpty()) {
            this.msg((CommandSender)p, "<gray>There are no teams yet.");
            return;
        }
        this.msg((CommandSender)p, "<aqua>Teams:");
        for (final TeamManager.Team t : this.teams.all()) {
            this.msg((CommandSender)p, "<gray>- <white>" + t.name + "<gray> (" + t.members.size() + " members)");
        }
    }
    
    private void pvp(final Player p, final String[] args) {
        final TeamManager.Team t = this.teams.teamOf(p.getUniqueId());
        if (t == null) {
            this.msg((CommandSender)p, "<red>You are not in a team.");
            return;
        }
        if (args.length < 2 || args[1].equalsIgnoreCase("status")) {
            this.msg((CommandSender)p, "<gray>Team PvP is " + (t.pvp ? "<red>enabled" : "<green>disabled") + "<gray>. Use /team pvp <enable|disable>");
            return;
        }
        if (!t.owner.equals(p.getUniqueId())) {
            this.msg((CommandSender)p, "<red>Only the team owner can change team PvP.");
            return;
        }
        final String lowerCase = args[1].toLowerCase(Locale.ROOT);
        switch (lowerCase) {
            case "enable":
            case "on": {
                this.teams.setPvp(t, true);
                this.teams.broadcast(t, "<red>Team PvP is now enabled. <gray>Teammates can hurt each other.");
                break;
            }
            case "disable":
            case "off": {
                this.teams.setPvp(t, false);
                this.teams.broadcast(t, "<green>Team PvP is now disabled. <gray>Teammates can't hurt each other.");
                break;
            }
            default: {
                this.msg((CommandSender)p, "<red>Usage: /team pvp <enable|disable>");
                break;
            }
        }
    }
    
    private void teamChat(final Player p, final String[] args) {
        if (this.teams.teamOf(p.getUniqueId()) == null) {
            this.msg((CommandSender)p, "<red>You are not in a team.");
            return;
        }
        if (args.length == 0) {
            final boolean on = this.teams.toggleChat(p.getUniqueId());
            this.msg((CommandSender)p, on ? "<aqua>Team chat <green>ON<aqua>. Everything you type goes to your team." : "<aqua>Team chat <red>OFF<aqua>. You are back in public chat.");
            return;
        }
        this.teams.chat(p, (Component)Component.text(String.join(" ", (CharSequence[])args)));
    }
    
    private void help(final Player p) {
        this.msg((CommandSender)p, "<dark_gray><strikethrough>        </strikethrough> <aqua><bold>Team Help</bold> <dark_gray><strikethrough>        </strikethrough>");
        this.line(p, "/team gui", "open the team menu");
        this.line(p, "/team create <name>", "create a team (3-12 letters, numbers or _)");
        this.line(p, "/team invite <player>", "invite a player (owner)");
        this.line(p, "/team accept", "accept an invite");
        this.line(p, "/team deny", "decline an invite");
        this.line(p, "/team leave", "leave your team");
        this.line(p, "/team kick <player>", "kick a member (owner)");
        this.line(p, "/team disband", "delete your team (owner)");
        this.line(p, "/team info [team]", "show a team's members and PvP state");
        this.line(p, "/team list", "list every team");
        this.line(p, "/team pvp <enable|disable>", "let teammates hurt each other (owner)");
        this.line(p, "/team chat", "toggle team chat");
        this.line(p, "/tc <message>", "send one message to your team");
        this.msg((CommandSender)p, "<dark_gray>Invites last 60 seconds. Teammates can't hurt each other by default.");
    }
    
    private void line(final Player p, final String command, final String what) {
        this.msg((CommandSender)p, "<aqua>" + command + " <dark_gray>- <gray>" + what);
    }
    
    private void msg(final CommandSender to, final String mini) {
        to.sendMessage(TeamCommand.MM.deserialize(mini));
    }
    
    public List<String> onTabComplete(final CommandSender sender, final Command cmd, final String label, final String[] args) {
        final List<String> out = new ArrayList<String>();
        if (cmd.getName().equalsIgnoreCase("tc")) {
            return out;
        }
        if (args.length == 1) {
            for (final String s : List.of(new String[] { "create", "invite", "accept", "deny", "leave", "kick", "disband", "info", "list", "chat", "pvp", "gui", "help" })) {
                if (s.startsWith(args[0].toLowerCase(Locale.ROOT))) {
                    out.add(s);
                }
            }
        }
        else if (args.length == 2) {
            final String a = args[1].toLowerCase(Locale.ROOT);
            final String lowerCase = args[0].toLowerCase(Locale.ROOT);
            switch (lowerCase) {
                case "invite": {
                    for (final Player o : Bukkit.getOnlinePlayers()) {
                        if (o.getName().toLowerCase(Locale.ROOT).startsWith(a)) {
                            out.add(o.getName());
                        }
                    }
                    break;
                }
                case "kick": {
                    if (sender instanceof final Player p) {
                        final TeamManager.Team t = this.teams.teamOf(p.getUniqueId());
                        if (t != null) {
                            for (final UUID id : t.members) {
                                final String n = TeamManager.nameOf(id);
                                if (n.toLowerCase(Locale.ROOT).startsWith(a)) {
                                    out.add(n);
                                }
                            }
                        }
                    }
                    break;
                }
                case "info": {
                    for (final TeamManager.Team t : this.teams.all()) {
                        if (t.name.toLowerCase(Locale.ROOT).startsWith(a)) {
                            out.add(t.name);
                        }
                    }
                    break;
                }
                case "pvp": {
                    for (final String s2 : List.of("enable", "disable", "status")) {
                        if (s2.startsWith(a)) {
                            out.add(s2);
                        }
                    }
                    break;
                }
            }
        }
        return out;
    }
    
    static {
        MM = MiniMessage.miniMessage();
    }
}
