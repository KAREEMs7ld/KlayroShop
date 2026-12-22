// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import java.util.Iterator;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.util.function.BiFunction;
import java.util.EnumMap;
import org.bukkit.Material;
import java.util.Map;

public class SellPrices
{
    private final Map<Material, Double> prices;
    private final double defaultPrice;
    
    public SellPrices(final ShopPlugin plugin) {
        this.prices = new EnumMap<Material, Double>(Material.class);
        final double fraction = plugin.getConfig().getDouble("sell-fraction", 0.5);
        this.defaultPrice = Math.max(0.0, plugin.getConfig().getDouble("default-sell-price", 1.0));
        final ConfigurationSection cats = plugin.shopConfig().getConfigurationSection("categories");
        if (cats != null) {
            for (final String cat : cats.getKeys(false)) {
                final ConfigurationSection items = cats.getConfigurationSection(cat + ".items");
                if (items == null) {
                    continue;
                }
                for (final String key : items.getKeys(false)) {
                    final ShopItem item = ShopItem.parse(items, key);
                    if (item != null && !item.givesShards()) {
                        if (item.entity != null) {
                            continue;
                        }
                        if (item.money <= 0.0) {
                            continue;
                        }
                        if (item.shards > 0.0) {
                            continue;
                        }
                        this.prices.merge(item.material, item.money * fraction, Math::max);
                    }
                }
            }
        }
        final YamlConfiguration sell = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "sell.yml"));
        for (final String key2 : sell.getKeys(false)) {
            final Material m = Material.matchMaterial(key2);
            if (m == null) {
                plugin.getLogger().warning("Unknown material in sell.yml: " + key2);
            }
            else {
                this.prices.put(m, sell.getDouble(key2));
            }
        }
    }
    
    public double price(final Material m) {
        if (m.isAir() || !m.isItem()) {
            return 0.0;
        }
        return this.prices.getOrDefault(m, this.defaultPrice);
    }
}
