// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import java.util.Arrays;
import java.util.stream.Stream;
import java.util.List;
import org.bukkit.OfflinePlayer;
import org.bukkit.inventory.ItemStack;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.command.Command;
import java.util.Iterator;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.command.PluginCommand;
import java.io.InputStream;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import java.util.Objects;
import org.bukkit.Bukkit;
import org.bukkit.command.TabCompleter;
import org.bukkit.command.CommandExecutor;
import org.bukkit.plugin.Plugin;
import org.bukkit.event.Listener;
import org.bukkit.configuration.Configuration;
import java.io.Reader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import org.bukkit.configuration.file.FileConfiguration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.plugin.java.JavaPlugin;

public class ShopPlugin extends JavaPlugin
{
    private static final MiniMessage MM;
    private Economy economy;
    private FileConfiguration shopConfig;
    private SellPrices sellPrices;
    private AuctionHouse auctionHouse;
    private CombatManager combat;
    private TeamManager teams;
    private OrderBook orders;
    private Sounds sounds;
    
    public void onEnable() {
        this.saveDefaultConfig();
        this.saveResource("shop.yml", false);
        this.saveResource("sell.yml", false);
        this.shopConfig = (FileConfiguration)YamlConfiguration.loadConfiguration(new File(this.getDataFolder(), "shop.yml"));
        final InputStream defaults = this.getResource("shop.yml");
        if (defaults != null) {
            this.shopConfig.setDefaults((Configuration)YamlConfiguration.loadConfiguration((Reader)new InputStreamReader(defaults, StandardCharsets.UTF_8)));
        }
        this.economy = new Economy(this);
        this.sellPrices = new SellPrices(this);
        this.auctionHouse = new AuctionHouse(this);
        this.combat = new CombatManager(this);
        this.teams = new TeamManager(this);
        this.orders = new OrderBook(this);
        this.sounds = new Sounds(this);
        this.getServer().getPluginManager().registerEvents((Listener)new ShopListener(this), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new SellListener(this), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new AuctionListener(this), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new CombatListener(this), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new TeamListener(this), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new OrdersListener(this), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new ExpiryManager(this), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new HammerListener(), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)this.sounds, (Plugin)this);
        final PluginCommand ordersCmd = this.getCommand("orders");
        if (ordersCmd != null) {
            ordersCmd.setTabCompleter((sender, c, alias, a) -> {
                if (a.length == 1) {
                    return Stream.of("create").filter(x -> x.startsWith(a[0].toLowerCase())).toList();
                }
                if (a.length == 2 && a[0].equalsIgnoreCase("create")) {
                    final String pre = a[1].toLowerCase();
                    return Arrays.stream(Material.values()).filter(m -> m.isItem() && !m.isAir()).map(m -> m.name().toLowerCase()).filter(n -> n.startsWith(pre)).limit(50L).toList();
                }
                return List.of();
            });
        }
        final TeamCommand teamCommand = new TeamCommand(this);
        for (final String name : new String[] { "team", "tc" }) {
            final PluginCommand pc = this.getCommand(name);
            if (pc != null) {
                pc.setExecutor((CommandExecutor)teamCommand);
                pc.setTabCompleter((TabCompleter)teamCommand);
            }
        }
        if (this.getConfig().getBoolean("sell-tooltip.enabled", true)) {
            if (this.getServer().getPluginManager().getPlugin("packetevents") != null) {
                new PriceTooltip(this).register();
                this.getLogger().info("PacketEvents found: sell prices will show on item tooltips.");
            }
            else {
                this.getLogger().warning("Install the PacketEvents plugin to show sell prices on item tooltips.");
            }
        }
        if (this.getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new ShopExpansion(this).register();
            this.getLogger().info("PlaceholderAPI found: registered %shop_money% and %shop_shards%.");
        }
        final BukkitScheduler scheduler = Bukkit.getScheduler();
        final Economy economy = this.economy;
        Objects.requireNonNull(economy);
        scheduler.runTaskTimer((Plugin)this, economy::save, 6000L, 6000L);
        if (this.getConfig().getBoolean("shard-reward.enabled", true)) {
            final double amount = this.getConfig().getDouble("shard-reward.amount", 1.0);
            final long ticks = Math.max(1L, this.getConfig().getLong("shard-reward.interval-minutes", 3L)) * 60L * 20L;
            Bukkit.getScheduler().runTaskTimer((Plugin)this, () -> {
                for (final Player p : Bukkit.getOnlinePlayers()) {
                    this.economy.add(p.getUniqueId(), "shards", amount);
                    this.msg((CommandSender)p, "<light_purple>+" + this.economy.format("shards", amount) + "<gray> for playing!");
                }
            }, ticks, ticks);
        }
        TeamAdminCommand.register(this);
    }
    
    public void onDisable() {
        if (this.economy != null) {
            this.economy.save();
        }
        if (this.teams != null) {
            this.teams.save();
        }
        if (this.orders != null) {
            this.orders.save();
        }
    }
    
    public Economy economy() {
        return this.economy;
    }
    
    public SellPrices sellPrices() {
        return this.sellPrices;
    }
    
    public OrderBook orders() {
        return this.orders;
    }
    
    public Sounds sounds() {
        return this.sounds;
    }
    
    public TeamManager teams() {
        return this.teams;
    }
    
    public CombatManager combat() {
        return this.combat;
    }
    
    public AuctionHouse auctionHouse() {
        return this.auctionHouse;
    }
    
    public FileConfiguration shopConfig() {
        return this.shopConfig;
    }
    
    public boolean onCommand(final CommandSender sender, final Command cmd, final String label, final String[] args) {
        final String lowerCase = cmd.getName().toLowerCase();
        switch (lowerCase) {
            case "shop": {
                if (sender instanceof final Player p) {
                    new ShopMenu(this, null).open(p);
                    break;
                }
                sender.sendMessage("Players only.");
                return true;
            }
            case "shardshop": {
                if (sender instanceof final Player p) {
                    ShopMenu.shardShop(this).open(p);
                    break;
                }
                sender.sendMessage("Players only.");
                return true;
            }
            case "orders": {
                if (!(sender instanceof Player)) {
                    sender.sendMessage("Players only.");
                    return true;
                }
                final Player p = (Player)sender;
                if (args.length == 0) {
                    new OrdersMenu(this, p, OrdersMenu.Mode.BROWSE, 0).open();
                    return true;
                }
                if (args[0].equalsIgnoreCase("mine")) {
                    new OrdersMenu(this, p, OrdersMenu.Mode.MINE, 0).open();
                    return true;
                }
                if (!args[0].equalsIgnoreCase("create") || args.length < 2) {
                    this.msg((CommandSender)p, "<red>Usage: /orders, /orders mine, /orders create <item>");
                    return true;
                }
                final Material mat = Material.matchMaterial(args[1]);
                if (mat == null || !mat.isItem() || mat.isAir()) {
                    this.msg((CommandSender)p, "<red>Unknown item: " + args[1]);
                    return true;
                }
                new OrderCreateMenu(this, p, mat).open();
                break;
            }
            case "balance": {
                OfflinePlayer target;
                if (args.length > 0) {
                    target = Bukkit.getOfflinePlayerIfCached(args[0]);
                }
                else {
                    if (!(sender instanceof Player)) {
                        sender.sendMessage("Usage: /balance <player>");
                        return true;
                    }
                    final Player p2 = (Player)(target = (OfflinePlayer)sender);
                }
                if (target == null) {
                    this.msg(sender, "<red>Player not found.");
                    return true;
                }
                this.msg(sender, "<gray>" + target.getName() + ": <green>" + this.economy.format("money", this.economy.get(target.getUniqueId(), "money")) + "<gray> | <light_purple>" + this.economy.format("shards", this.economy.get(target.getUniqueId(), "shards")));
                break;
            }
            case "pay": {
                if (!(sender instanceof Player)) {
                    sender.sendMessage("Players only.");
                    return true;
                }
                final Player p = (Player)sender;
                if (args.length < 2) {
                    this.msg((CommandSender)p, "<red>Usage: /pay <player> <amount>");
                    return true;
                }
                final Player target2 = Bukkit.getPlayerExact(args[0]);
                final Double amount = this.parse(args[1]);
                if (target2 == null) {
                    this.msg((CommandSender)p, "<red>Player is not online.");
                    return true;
                }
                if (amount == null || amount <= 0.0) {
                    this.msg((CommandSender)p, "<red>Invalid amount.");
                    return true;
                }
                if (target2.equals((Object)p)) {
                    this.msg((CommandSender)p, "<red>You can't pay yourself.");
                    return true;
                }
                if (!this.economy.withdraw(p.getUniqueId(), "money", amount)) {
                    this.msg((CommandSender)p, "<red>Not enough money.");
                    return true;
                }
                this.economy.add(target2.getUniqueId(), "money", amount);
                this.msg((CommandSender)p, "<green>You paid <white>" + target2.getName() + " " + this.economy.format(amount));
                this.msg((CommandSender)target2, "<green>" + p.getName() + " paid you <white>" + this.economy.format(amount));
                break;
            }
            case "sell": {
                if (sender instanceof final Player p) {
                    p.openInventory(new SellMenu().getInventory());
                    this.msg((CommandSender)p, "<gray>Put items in and close the menu to sell them.");
                    break;
                }
                sender.sendMessage("Players only.");
                return true;
            }
            case "ah": {
                if (!(sender instanceof Player)) {
                    sender.sendMessage("Players only.");
                    return true;
                }
                final Player p = (Player)sender;
                if (args.length == 0) {
                    new AuctionMenu(this, p, AuctionMenu.Mode.BROWSE, 0).open();
                    return true;
                }
                if (args[0].equalsIgnoreCase("mine")) {
                    new AuctionMenu(this, p, AuctionMenu.Mode.MINE, 0).open();
                    return true;
                }
                if (!args[0].equalsIgnoreCase("sell")) {
                    this.msg((CommandSender)p, "<red>Usage: /ah, /ah mine, /ah sell <price>");
                    return true;
                }
                if (args.length < 2) {
                    this.msg((CommandSender)p, "<red>Usage: /ah sell <price>");
                    return true;
                }
                final Double price = this.parse(args[1]);
                if (price == null || price <= 0.0 || price > 1.0E12) {
                    this.msg((CommandSender)p, "<red>Invalid price.");
                    return true;
                }
                final ItemStack hand = p.getInventory().getItemInMainHand();
                if (hand.getType().isAir()) {
                    this.msg((CommandSender)p, "<red>Hold the item you want to sell.");
                    return true;
                }
                final int max = this.getConfig().getInt("auction.max-listings", 10);
                if (this.auctionHouse.countBy(p.getUniqueId()) >= max) {
                    this.msg((CommandSender)p, "<red>You already have " + max + " listings.");
                    return true;
                }
                final long now = System.currentTimeMillis();
                final long hours = this.getConfig().getLong("auction.duration-hours", 48L);
                this.auctionHouse.add(new AuctionHouse.Listing(UUID.randomUUID().toString(), p.getUniqueId(), p.getName(), hand.clone(), price, now, now + hours * 3600000L));
                p.getInventory().setItemInMainHand((ItemStack)null);
                this.msg((CommandSender)p, "<green>Listed for <white>" + this.economy.format(price) + "<green>. It expires in " + hours + "h.");
                break;
            }
            case "giveshards": {
                if (!sender.hasPermission("shop.admin")) {
                    this.msg(sender, "<red>No permission.");
                    return true;
                }
                if (args.length < 1) {
                    this.msg(sender, "<red>Usage: /giveshards <amount> [player]");
                    return true;
                }
                final Double amount2 = this.parse(args[0]);
                if (amount2 == null || amount2 < 0.0) {
                    this.msg(sender, "<red>Invalid amount.");
                    return true;
                }
                OfflinePlayer target3;
                if (args.length > 1) {
                    target3 = Bukkit.getOfflinePlayerIfCached(args[1]);
                }
                else {
                    if (!(sender instanceof Player)) {
                        this.msg(sender, "<red>Console must name a player: /giveshards <amount> <player>");
                        return true;
                    }
                    final Player p3 = (Player)(target3 = (OfflinePlayer)sender);
                }
                if (target3 == null) {
                    this.msg(sender, "<red>Player not found.");
                    return true;
                }
                final UUID id = target3.getUniqueId();
                if (amount2 == 0.0) {
                    this.economy.set(id, "shards", 0.0);
                    this.msg(sender, "<green>Set <white>" + target3.getName() + "<green> to <light_purple>" + this.economy.format("shards", 0.0));
                    return true;
                }
                this.economy.add(id, "shards", amount2);
                this.msg(sender, "<green>Gave <light_purple>" + this.economy.format("shards", amount2) + "<green> to <white>" + target3.getName() + "<green>. Now: <light_purple>" + this.economy.format("shards", this.economy.get(id, "shards")));
                break;
            }
            case "eco": {
                if (args.length < 3) {
                    this.msg(sender, "<red>Usage: /eco <give|take|set> <player> <amount> [money|shards]");
                    return true;
                }
                final OfflinePlayer target = Bukkit.getOfflinePlayerIfCached(args[1]);
                final Double amount3 = this.parse(args[2]);
                final String cur = (args.length > 3) ? args[3].toLowerCase() : "money";
                if (target == null) {
                    this.msg(sender, "<red>Player not found.");
                    return true;
                }
                if (amount3 == null || amount3 < 0.0) {
                    this.msg(sender, "<red>Invalid amount.");
                    return true;
                }
                if (!Economy.isCurrency(cur)) {
                    this.msg(sender, "<red>Currency must be money or shards.");
                    return true;
                }
                final UUID id = target.getUniqueId();
                final String lowerCase2 = args[0].toLowerCase();
                switch (lowerCase2) {
                    case "give": {
                        this.economy.add(id, cur, amount3);
                        break;
                    }
                    case "take": {
                        this.economy.set(id, cur, this.economy.get(id, cur) - amount3);
                        break;
                    }
                    case "set": {
                        this.economy.set(id, cur, amount3);
                        break;
                    }
                    default: {
                        this.msg(sender, "<red>Use give, take or set.");
                        return true;
                    }
                }
                this.msg(sender, "<green>" + target.getName() + " now has <white>" + this.economy.format(cur, this.economy.get(id, cur)));
                break;
            }
        }
        return true;
    }
    
    private Double parse(final String s) {
        try {
            final double v = Double.parseDouble(s);
            return Double.isFinite(v) ? Double.valueOf(v) : null;
        }
        catch (final NumberFormatException e) {
            return null;
        }
    }
    
    private void msg(final CommandSender to, final String mini) {
        to.sendMessage(ShopPlugin.MM.deserialize(mini));
    }
    
    static {
        MM = MiniMessage.miniMessage();
    }
}
