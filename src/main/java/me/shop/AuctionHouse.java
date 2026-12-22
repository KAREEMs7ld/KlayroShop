// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import java.util.Comparator;
import java.util.ArrayList;
import java.util.List;
import java.io.IOException;
import org.bukkit.inventory.ItemStack;
import java.util.Iterator;
import org.bukkit.configuration.ConfigurationSection;
import java.util.UUID;
import org.bukkit.configuration.file.YamlConfiguration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.io.File;

public class AuctionHouse
{
    private final ShopPlugin plugin;
    private final File file;
    private final Map<String, Listing> listings;
    
    public AuctionHouse(final ShopPlugin plugin) {
        this.listings = new LinkedHashMap<String, Listing>();
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "ah.yml");
        this.load();
    }
    
    private void load() {
        final YamlConfiguration y = YamlConfiguration.loadConfiguration(this.file);
        final ConfigurationSection root = y.getConfigurationSection("listings");
        if (root == null) {
            return;
        }
        for (final String id : root.getKeys(false)) {
            final ConfigurationSection s = root.getConfigurationSection(id);
            if (s == null) {
                continue;
            }
            final ItemStack item = s.getItemStack("item");
            final String seller = s.getString("seller");
            if (item == null) {
                continue;
            }
            if (seller == null) {
                continue;
            }
            try {
                this.listings.put(id, new Listing(id, UUID.fromString(seller), s.getString("seller-name", "?"), item, s.getDouble("price"), s.getLong("created"), s.getLong("expires")));
            }
            catch (final IllegalArgumentException ignored) {
                this.plugin.getLogger().warning("Bad listing in ah.yml: " + id);
            }
        }
    }
    
    public void save() {
        final YamlConfiguration y = new YamlConfiguration();
        for (final Listing l : this.listings.values()) {
            final String p = "listings." + l.id + ".";
            y.set(p + "seller", (Object)l.seller.toString());
            y.set(p + "seller-name", (Object)l.sellerName);
            y.set(p + "item", (Object)l.item);
            y.set(p + "price", (Object)l.price);
            y.set(p + "created", (Object)l.created);
            y.set(p + "expires", (Object)l.expires);
        }
        try {
            y.save(this.file);
        }
        catch (final IOException e) {
            this.plugin.getLogger().severe("Could not save ah.yml: " + e.getMessage());
        }
    }
    
    public void add(final Listing l) {
        this.listings.put(l.id, l);
        this.save();
    }
    
    public boolean remove(final String id) {
        final boolean removed = this.listings.remove(id) != null;
        if (removed) {
            this.save();
        }
        return removed;
    }
    
    public boolean contains(final String id) {
        return this.listings.containsKey(id);
    }
    
    public List<Listing> active() {
        final List<Listing> out = new ArrayList<Listing>();
        final Iterator<Listing> iterator = this.listings.values().iterator();
        Listing l = null;
        while (iterator.hasNext()) {
            l = iterator.next();
            if (!l.expired()) {
                out.add(l);
            }
        }
        out.sort(Comparator.comparingLong(l -> l.created).reversed());
        return out;
    }
    
    public List<Listing> byPlayer(final UUID id) {
        final List<Listing> out = new ArrayList<Listing>();
        final Iterator<Listing> iterator = this.listings.values().iterator();
        Listing l = null;
        while (iterator.hasNext()) {
            l = iterator.next();
            if (l.seller.equals(id)) {
                out.add(l);
            }
        }
        out.sort(Comparator.comparingLong(l -> l.created).reversed());
        return out;
    }
    
    public int countBy(final UUID id) {
        return this.byPlayer(id).size();
    }
    
    public static class Listing
    {
        public final String id;
        public final UUID seller;
        public final String sellerName;
        public final ItemStack item;
        public final double price;
        public final long created;
        public final long expires;
        
        public Listing(final String id, final UUID seller, final String sellerName, final ItemStack item, final double price, final long created, final long expires) {
            this.id = id;
            this.seller = seller;
            this.sellerName = sellerName;
            this.item = item;
            this.price = price;
            this.created = created;
            this.expires = expires;
        }
        
        public boolean expired() {
            return System.currentTimeMillis() >= this.expires;
        }
    }
}
