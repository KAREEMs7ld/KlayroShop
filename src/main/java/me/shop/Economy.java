// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import java.io.IOException;
import java.util.UUID;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;

public class Economy
{
    public static final String MONEY = "money";
    public static final String SHARDS = "shards";
    private final ShopPlugin plugin;
    private final File file;
    private final YamlConfiguration data;
    
    public Economy(final ShopPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "balances.yml");
        this.data = YamlConfiguration.loadConfiguration(this.file);
    }
    
    public static boolean isCurrency(final String s) {
        return "money".equalsIgnoreCase(s) || "shards".equalsIgnoreCase(s);
    }
    
    private String path(final UUID id, final String cur) {
        return String.valueOf(id) + "." + cur;
    }
    
    public double get(final UUID id, final String cur) {
        final double def = cur.equals("shards") ? this.plugin.getConfig().getDouble("starting-shards", 0.0) : this.plugin.getConfig().getDouble("starting-balance", 0.0);
        return this.data.getDouble(this.path(id, cur), def);
    }
    
    public double get(final UUID id) {
        return this.get(id, "money");
    }
    
    public void set(final UUID id, final String cur, final double amount) {
        this.data.set(this.path(id, cur), (Object)Math.max(0.0, amount));
    }
    
    public void add(final UUID id, final String cur, final double amount) {
        this.set(id, cur, this.get(id, cur) + amount);
    }
    
    public boolean has(final UUID id, final String cur, final double amount) {
        return this.get(id, cur) >= amount;
    }
    
    public boolean withdraw(final UUID id, final String cur, final double amount) {
        if (!this.has(id, cur, amount)) {
            return false;
        }
        this.set(id, cur, this.get(id, cur) - amount);
        return true;
    }
    
    public void save() {
        try {
            this.data.save(this.file);
        }
        catch (final IOException e) {
            this.plugin.getLogger().severe("Could not save balances.yml: " + e.getMessage());
        }
    }
    
    public String format(final String cur, final double v) {
        final String num = (v == Math.floor(v)) ? String.format("%,d", (long)v) : String.format("%,.2f", v);
        if (cur.equals("shards")) {
            return num + " " + this.plugin.getConfig().getString("shards-name", "shards");
        }
        return this.plugin.getConfig().getString("currency-symbol", "$") + num;
    }
    
    public String plain(final double v) {
        return (v == Math.floor(v)) ? String.format("%,d", (long)v) : String.format("%,.2f", v);
    }
    
    public String format(final double v) {
        return this.format("money", v);
    }
}
