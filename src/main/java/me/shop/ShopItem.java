// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import java.util.Objects;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;
import net.kyori.adventure.text.Component;
import java.util.ArrayList;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.block.BlockState;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.ItemStack;
import java.util.Iterator;
import java.util.LinkedHashMap;
import org.bukkit.configuration.ConfigurationSection;
import java.util.Map;
import java.util.List;
import org.bukkit.entity.EntityType;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import net.kyori.adventure.text.minimessage.MiniMessage;

public class ShopItem
{
    private static final MiniMessage MM;
    public static final NamespacedKey HAMMER;
    public static final NamespacedKey EXPIRES;
    public final Material material;
    public final EntityType entity;
    public final String name;
    public final double money;
    public final double shards;
    public final double giveShards;
    public final List<String> lore;
    public final Map<String, Integer> enchants;
    public final boolean unbreakable;
    public final double durationHours;
    public final String itemModel;
    public final boolean single;
    public final boolean hammer;
    
    private ShopItem(final Material material, final EntityType entity, final String name, final double money, final double shards, final double giveShards, final List<String> lore, final Map<String, Integer> enchants, final boolean unbreakable, final double durationHours, final String itemModel, final boolean single, final boolean hammer) {
        this.material = material;
        this.entity = entity;
        this.name = name;
        this.money = money;
        this.shards = shards;
        this.giveShards = giveShards;
        this.lore = lore;
        this.enchants = enchants;
        this.unbreakable = unbreakable;
        this.durationHours = durationHours;
        this.itemModel = itemModel;
        this.single = single;
        this.hammer = hammer;
    }
    
    public static ShopItem parse(final ConfigurationSection items, final String key) {
        if (items == null) {
            return null;
        }
        if (items.isConfigurationSection(key)) {
            final ConfigurationSection s = items.getConfigurationSection(key);
            final Material mat = Material.matchMaterial(s.getString("material", key));
            if (mat == null || !mat.isItem()) {
                return null;
            }
            EntityType ent = null;
            final String e = s.getString("entity");
            if (e != null) {
                try {
                    ent = EntityType.valueOf(e.toUpperCase());
                }
                catch (final IllegalArgumentException ex) {
                    return null;
                }
            }
            final Map<String, Integer> ench = new LinkedHashMap<String, Integer>();
            final ConfigurationSection es = s.getConfigurationSection("enchants");
            if (es != null) {
                for (final String k : es.getKeys(false)) {
                    ench.put(k.toLowerCase(), es.getInt(k, 1));
                }
            }
            return new ShopItem(mat, ent, s.getString("name"), s.getDouble("money"), s.getDouble("shards"), s.getDouble("give-shards"), s.getStringList("lore"), ench, s.getBoolean("unbreakable", false), s.getDouble("duration-hours", 0.0), s.getString("item-model"), s.getBoolean("single", false), s.getBoolean("hammer", false));
        }
        else {
            final Material mat2 = Material.matchMaterial(key);
            if (mat2 == null || !mat2.isItem()) {
                return null;
            }
            return new ShopItem(mat2, null, null, items.getDouble(key), 0.0, 0.0, List.of(), Map.of(), false, 0.0, null, false, false);
        }
    }
    
    public boolean either() {
        return this.money > 0.0 && this.shards > 0.0 && !this.givesShards();
    }
    
    public boolean givesShards() {
        return this.giveShards > 0.0;
    }
    
    public String displayName() {
        if (this.name != null) {
            return this.name;
        }
        if (this.entity != null) {
            return pretty(this.entity.name()) + " Spawner";
        }
        return pretty(this.material.name());
    }
    
    public ItemStack create(final int amount) {
        final ItemStack item = new ItemStack(this.material, amount);
        final ItemMeta meta = item.getItemMeta();
        if (this.material == Material.SPAWNER && this.entity != null && meta instanceof BlockStateMeta) {
            final BlockStateMeta bsm = (BlockStateMeta)meta;
            final BlockState blockState = bsm.getBlockState();
            if (blockState instanceof final CreatureSpawner cs) {
                cs.setSpawnedType(this.entity);
                bsm.setBlockState((BlockState)cs);
            }
        }
        if (this.name != null || this.entity != null) {
            meta.displayName(ShopItem.MM.deserialize(((this.name != null) ? this.name : ("<white>" + this.displayName()))).decoration(TextDecoration.ITALIC, false));
        }
        if (!this.lore.isEmpty()) {
            final List<Component> lines = new ArrayList<Component>();
            for (final String l : this.lore) {
                lines.add(ShopItem.MM.deserialize(l).decoration(TextDecoration.ITALIC, false));
            }
            meta.lore((List)lines);
        }
        for (final Map.Entry<String, Integer> en : this.enchants.entrySet()) {
            final Enchantment enchantment = (Enchantment)Registry.ENCHANTMENT.get(NamespacedKey.minecraft((String)en.getKey()));
            if (enchantment != null) {
                meta.addEnchant(enchantment, (int)en.getValue(), true);
            }
        }
        if (this.unbreakable) {
            meta.setUnbreakable(true);
        }
        if (this.itemModel != null && !this.itemModel.isBlank()) {
            final NamespacedKey model = NamespacedKey.fromString(this.itemModel.toLowerCase());
            if (model != null) {
                meta.setItemModel(model);
            }
        }
        if (this.hammer) {
            meta.getPersistentDataContainer().set(ShopItem.HAMMER, PersistentDataType.BYTE, (Object)1);
        }
        if (this.durationHours > 0.0) {
            final long expires = System.currentTimeMillis() + (long)(this.durationHours * 3600000.0);
            meta.getPersistentDataContainer().set(ShopItem.EXPIRES, PersistentDataType.LONG, (Object)expires);
        }
        item.setItemMeta(meta);
        return item;
    }
    
    public static String pretty(final String enumName) {
        final String s = enumName.toLowerCase().replace('_', ' ');
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
    
    static {
        MM = MiniMessage.miniMessage();
        HAMMER = Objects.requireNonNull(NamespacedKey.fromString("shop:hammer"));
        EXPIRES = Objects.requireNonNull(NamespacedKey.fromString("shop:expires"));
    }
}
