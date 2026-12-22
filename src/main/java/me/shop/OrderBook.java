// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import java.util.Comparator;
import java.util.ArrayList;
import java.util.List;
import java.io.IOException;
import java.util.Iterator;
import org.bukkit.configuration.ConfigurationSection;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.io.File;

public class OrderBook
{
    private final ShopPlugin plugin;
    private final File file;
    private final Map<String, Order> orders;
    
    public OrderBook(final ShopPlugin plugin) {
        this.orders = new LinkedHashMap<String, Order>();
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "orders.yml");
        this.load();
    }
    
    private void load() {
        final YamlConfiguration y = YamlConfiguration.loadConfiguration(this.file);
        final ConfigurationSection root = y.getConfigurationSection("orders");
        if (root == null) {
            return;
        }
        for (final String id : root.getKeys(false)) {
            final ConfigurationSection s = root.getConfigurationSection(id);
            if (s == null) {
                continue;
            }
            final Material mat = Material.matchMaterial(s.getString("material", ""));
            final String owner = s.getString("owner");
            if (mat == null) {
                continue;
            }
            if (owner == null) {
                continue;
            }
            try {
                this.orders.put(id, new Order(id, UUID.fromString(owner), s.getString("owner-name", "?"), mat, s.getDouble("price"), s.getInt("total"), s.getInt("remaining"), s.getInt("stored"), s.getLong("created")));
            }
            catch (final IllegalArgumentException ex) {
                this.plugin.getLogger().warning("Bad order in orders.yml: " + id);
            }
        }
    }
    
    public void save() {
        final YamlConfiguration y = new YamlConfiguration();
        for (final Order o : this.orders.values()) {
            final String p = "orders." + o.id + ".";
            y.set(p + "owner", (Object)o.owner.toString());
            y.set(p + "owner-name", (Object)o.ownerName);
            y.set(p + "material", (Object)o.material.name());
            y.set(p + "price", (Object)o.price);
            y.set(p + "total", (Object)o.total);
            y.set(p + "remaining", (Object)o.remaining);
            y.set(p + "stored", (Object)o.stored);
            y.set(p + "created", (Object)o.created);
        }
        try {
            y.save(this.file);
        }
        catch (final IOException e) {
            this.plugin.getLogger().severe("Could not save orders.yml: " + e.getMessage());
        }
    }
    
    public void add(final Order o) {
        this.orders.put(o.id, o);
        this.save();
    }
    
    public Order get(final String id) {
        return this.orders.get(id);
    }
    
    public void remove(final String id) {
        if (this.orders.remove(id) != null) {
            this.save();
        }
    }
    
    public void cleanup(final Order o) {
        if (o.remaining <= 0 && o.stored <= 0) {
            this.orders.remove(o.id);
        }
        this.save();
    }
    
    public List<Order> open() {
        final List<Order> out = new ArrayList<Order>();
        final Iterator<Order> iterator = this.orders.values().iterator();
        Order o = null;
        while (iterator.hasNext()) {
            o = iterator.next();
            if (o.remaining > 0) {
                out.add(o);
            }
        }
        out.sort(Comparator.comparingLong(o -> o.created).reversed());
        return out;
    }
    
    public List<Order> byPlayer(final UUID id) {
        final List<Order> out = new ArrayList<Order>();
        final Iterator<Order> iterator = this.orders.values().iterator();
        Order o = null;
        while (iterator.hasNext()) {
            o = iterator.next();
            if (o.owner.equals(id)) {
                out.add(o);
            }
        }
        out.sort(Comparator.comparingLong(o -> o.created).reversed());
        return out;
    }
    
    public int countBy(final UUID id) {
        return this.byPlayer(id).size();
    }
    
    public static class Order
    {
        public final String id;
        public final UUID owner;
        public final String ownerName;
        public final Material material;
        public final double price;
        public final int total;
        public final long created;
        public int remaining;
        public int stored;
        
        public Order(final String id, final UUID owner, final String ownerName, final Material material, final double price, final int total, final int remaining, final int stored, final long created) {
            this.id = id;
            this.owner = owner;
            this.ownerName = ownerName;
            this.material = material;
            this.price = price;
            this.total = total;
            this.remaining = remaining;
            this.stored = stored;
            this.created = created;
        }
    }
}
