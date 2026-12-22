package me.shop;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

/** /teamadmin add <team> <player> - works for admins and the console. */
public class TeamAdminCommand implements CommandExecutor, TabCompleter {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private final TeamManager teams;

    public TeamAdminCommand(ShopPlugin plugin) {
        this.teams = plugin.teams();
    }

    public static void register(ShopPlugin plugin) {
        PluginCommand cmd = plugin.getCommand("teamadmin");
        if (cmd == null) {
            return;
        }
        TeamAdminCommand handler = new TeamAdminCommand(plugin);
        cmd.setExecutor(handler);
        cmd.setTabCompleter(handler);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("shop.admin")) {
            msg(sender, "<red>You don't have permission.");
            return true;
        }
        if (args.length != 3 || !args[0].equalsIgnoreCase("add")) {
            msg(sender, "<red>Usage: /teamadmin add <team> <player>");
            return true;
        }
        add(sender, args[1], args[2]);
        return true;
    }

    private void add(CommandSender sender, String teamName, String playerName) {
        // Online players first, then players who joined the server before.
        OfflinePlayer target = Bukkit.getPlayerExact(playerName);
        if (target == null) {
            target = Bukkit.getOfflinePlayerIfCached(playerName);
        }
        if (target == null) {
            msg(sender, "<red>Unknown player. They must have joined the server before.");
            return;
        }
        UUID id = target.getUniqueId();
        String name = target.getName() != null ? target.getName() : playerName;

        TeamManager.Team team = teams.get(teamName);
        TeamManager.Team current = teams.teamOf(id);
        if (current != null) {
            if (current == team) {
                msg(sender, "<yellow>" + name + " is already in team " + current.name + ".");
            } else {
                msg(sender, "<red>" + name + " is already in team " + current.name + ". They must leave it first.");
            }
            return;
        }

        if (team == null) {
            if (!TeamManager.validName(teamName)) {
                msg(sender, "<red>Team name must be 3-12 letters, numbers or _.");
                return;
            }
            team = teams.create(teamName, id);
            teams.clearInvite(id);
            msg(sender, "<green>Team <white>" + team.name + "<green> created with <white>" + name + "<green> as owner.");
            Player online = Bukkit.getPlayer(id);
            if (online != null) {
                msg(online, "<green>You are now the owner of team <white>" + team.name + "<green>.");
            }
            return;
        }

        if (team.members.size() >= teams.maxSize()) {
            msg(sender, "<red>Team " + team.name + " is full (" + teams.maxSize() + ").");
            return;
        }
        teams.addMember(team, id);
        teams.broadcast(team, "<green>" + name + "<gray> joined the team!");
        msg(sender, "<green>Added <white>" + name + "<green> to team <white>" + team.name + "<green>.");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("shop.admin")) {
            return List.of();
        }
        Stream<String> options;
        if (args.length == 1) {
            options = Stream.of("add");
        } else if (args.length == 2 && args[0].equalsIgnoreCase("add")) {
            options = teams.all().stream().map(t -> t.name);
        } else if (args.length == 3 && args[0].equalsIgnoreCase("add")) {
            List<String> online = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                online.add(p.getName());
            }
            options = online.stream();
        } else {
            return List.of();
        }
        String typed = args[args.length - 1].toLowerCase();
        return options.filter(o -> o.toLowerCase().startsWith(typed)).toList();
    }

    private void msg(CommandSender to, String text) {
        to.sendMessage(MM.deserialize(text));
    }
}
