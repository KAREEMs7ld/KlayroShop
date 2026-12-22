// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import org.bukkit.entity.Player;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.inventory.meta.ItemMeta;
import java.util.Iterator;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Material;
import java.util.List;
import java.util.Collection;
import java.util.ArrayList;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.Bukkit;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.Inventory;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.inventory.InventoryHolder;

public class ShopMenu implements InventoryHolder
{
    private static final int MAX_ITEMS = 28;
    private static final int PER_ROW = 7;
    private static final MiniMessage MM;
    private final ShopPlugin plugin;
    private final String category;
    private final boolean shardShop;
    private final Inventory inventory;
    private final int itemCount;
    private final int[] slots;
    private final int backSlot;
    private final int infoSlot;
    
    public ShopMenu(final ShopPlugin plugin, final String category) {
        this(plugin, category, false);
    }
    
    public static ShopMenu shardShop(final ShopPlugin plugin) {
        return new ShopMenu(plugin, null, true);
    }
    
    private ShopMenu(final ShopPlugin plugin, final String category, final boolean shardShop) {
        this.plugin = plugin;
        this.category = category;
        this.shardShop = shardShop;
        final String title = shardShop ? plugin.shopConfig().getString("shardshop.title", "Shard Shop") : ((category == null) ? plugin.shopConfig().getString("main-title", "Shop") : plugin.shopConfig().getString("categories." + category + ".title", category + " - shop"));
        final ConfigurationSection sec = this.section();
        this.itemCount = ((sec == null) ? 0 : Math.min(sec.getKeys(false).size(), 28));
        final int rows = Math.max(1, (this.itemCount + 7 - 1) / 7);
        this.slots = new int[this.itemCount];
        for (int i = 0; i < this.itemCount; ++i) {
            final int row = i / 7;
            final int inRow = Math.min(7, this.itemCount - row * 7);
            final int offset = (7 - inRow) / 2;
            this.slots[i] = (row + 1) * 9 + 1 + offset + i % 7;
        }
        final int bottom = (rows + 1) * 9;
        this.backSlot = bottom;
        this.infoSlot = bottom + 8;
        this.inventory = Bukkit.createInventory((InventoryHolder)this, (rows + 2) * 9, (Component)Component.text(title));
        this.build();
    }
    
    public int backSlot() {
        return this.backSlot;
    }
    
    public boolean isMain() {
        return this.category == null && !this.shardShop;
    }
    
    public boolean isShardShop() {
        return this.shardShop;
    }
    
    public String category() {
        return this.category;
    }
    
    public ConfigurationSection section() {
        if (this.shardShop) {
            return this.plugin.shopConfig().getConfigurationSection("shardshop.items");
        }
        return this.isMain() ? this.plugin.shopConfig().getConfigurationSection("categories") : this.plugin.shopConfig().getConfigurationSection("categories." + this.category + ".items");
    }
    
    public String keyAt(final int slot) {
        final ConfigurationSection section = this.section();
        if (section == null) {
            return null;
        }
        for (int i = 0; i < this.itemCount; ++i) {
            if (this.slots[i] == slot) {
                final List<String> keys = new ArrayList<String>(section.getKeys(false));
                return (i < keys.size()) ? keys.get(i) : null;
            }
        }
        return null;
    }
    
    private void build() {
        final ConfigurationSection section = this.section();
        if (section != null) {
            int i = 0;
            for (final String key : section.getKeys(false)) {
                if (i >= this.itemCount) {
                    break;
                }
                final ItemStack icon = this.isMain() ? this.categoryIcon(key) : this.productIcon(section, key);
                this.inventory.setItem(this.slots[i++], icon);
            }
        }
        final ItemStack back = new ItemStack(Material.RED_STAINED_GLASS_PANE);
        final ItemMeta bm = back.getItemMeta();
        bm.displayName(plain((this.isMain() || this.shardShop) ? "<red>Close" : "<red>Back"));
        back.setItemMeta(bm);
        this.inventory.setItem(this.backSlot, back);
    }
    
    private ItemStack categoryIcon(final String key) {
        final String path = "categories." + key;
        Material mat = Material.matchMaterial(this.plugin.shopConfig().getString(path + ".icon", "CHEST"));
        if (mat == null) {
            mat = Material.CHEST;
        }
        final ItemStack item = new ItemStack(mat);
        final ItemMeta meta = item.getItemMeta();
        meta.displayName(plain(this.plugin.shopConfig().getString(path + ".name", key)));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack productIcon(final ConfigurationSection items, final String key) {
        final ShopItem product = ShopItem.parse(items, key);
        if (product == null) {
            this.plugin.getLogger().warning("Invalid shop entry: " + items.getCurrentPath() + "." + key);
            final ItemStack barrier = new ItemStack(Material.BARRIER);
            final ItemMeta m = barrier.getItemMeta();
            m.displayName(plain("<red>Invalid entry: " + key));
            barrier.setItemMeta(m);
            return barrier;
        }
        final Economy eco = this.plugin.economy();
        final ItemStack item = product.create(1);
        final ItemMeta meta = item.getItemMeta();
        if (product.givesShards()) {
            meta.displayName(ShopMenu.MM.deserialize(product.displayName()).decoration(TextDecoration.ITALIC, false));
        }
        final List<Component> lore = (meta.lore() == null) ? new ArrayList<Component>() : new ArrayList<Component>(meta.lore());
        if (!lore.isEmpty()) {
            lore.add((Component)Component.empty());
        }
        if (product.givesShards()) {
            lore.add(plain("<gray>Gives: <light_purple>" + eco.format("shards", product.giveShards)));
        }
        if (product.either()) {
            lore.add(plain("<gray>Left click: <green>" + eco.format("money", product.money)));
            lore.add(plain("<gray>Right click: <light_purple>" + eco.format("shards", product.shards)));
            lore.add(plain("<dark_gray>(pay with one of them)"));
        }
        else {
            if (product.money > 0.0) {
                lore.add(plain("<gray>Price: <green>" + eco.format("money", product.money)));
            }
            if (product.shards > 0.0) {
                lore.add(plain("<gray>Price: <light_purple>" + eco.format("shards", product.shards)));
            }
        }
        meta.lore((List)lore);
        item.setItemMeta(meta);
        return item;
    }
    
    public void open(final Player player) {
        final Economy eco = this.plugin.economy();
        final ItemStack book = new ItemStack(Material.BOOK);
        final ItemMeta km = book.getItemMeta();
        km.displayName(plain("<gold>Info"));
        final List<Component> lore = new ArrayList<Component>();
        lore.add(plain("<gray>Money: <green>" + eco.format("money", eco.get(player.getUniqueId(), "money"))));
        lore.add(plain("<gray>Shards: <light_purple>" + eco.format("shards", eco.get(player.getUniqueId(), "shards"))));
        lore.add((Component)Component.empty());
        if (this.shardShop) {
            lore.add(plain("<gray>Click an item to buy it with shards"));
        }
        else {
            lore.add(plain("<gray>Left click: <white>buy 1"));
            lore.add(plain("<gray>Right click: <white>buy 16"));
            lore.add(plain("<gray>Shift click: <white>buy 64"));
            lore.add((Component)Component.empty());
            lore.add(plain("<gray>Spawners: <green>left = money<gray>, <light_purple>right = shards"));
        }
        km.lore((List)lore);
        book.setItemMeta(km);
        this.inventory.setItem(this.infoSlot, book);
        player.openInventory(this.inventory);
    }
    
    private static Component plain(final String mini) {
        return ShopMenu.MM.deserialize(mini).decoration(TextDecoration.ITALIC, false);
    }
    
    public Inventory getInventory() {
        return this.inventory;
    }
    
    static {
        MM = MiniMessage.miniMessage();
    }
}
