// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import net.kyori.adventure.text.format.TextDecoration;
import java.util.function.Function;
import java.util.Arrays;
import org.bukkit.inventory.meta.ItemMeta;
import java.util.List;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Bukkit;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.Inventory;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.inventory.InventoryHolder;

public class OrderCreateMenu implements InventoryHolder
{
    public static final int ITEM_SLOT = 13;
    public static final int[] AMOUNT_SLOTS;
    public static final int[] AMOUNT_STEPS;
    public static final int[] PRICE_SLOTS;
    public static final int[] PRICE_STEPS;
    public static final int CANCEL_SLOT = 21;
    public static final int BUY_SLOT = 23;
    private static final MiniMessage MM;
    private final ShopPlugin plugin;
    private final Player viewer;
    private final Material material;
    private final Inventory inventory;
    private int amount;
    private double price;
    
    public OrderCreateMenu(final ShopPlugin plugin, final Player viewer, final Material material) {
        this.amount = 1;
        this.plugin = plugin;
        this.viewer = viewer;
        this.material = material;
        this.price = (double)Math.max(1L, Math.round(plugin.sellPrices().price(material)));
        this.inventory = Bukkit.createInventory((InventoryHolder)this, 27, (Component)Component.text("Buying " + ShopItem.pretty(material.name())));
        this.build();
    }
    
    public Material material() {
        return this.material;
    }
    
    public int amount() {
        return this.amount;
    }
    
    public double price() {
        return this.price;
    }
    
    public double total() {
        return this.price * this.amount;
    }
    
    public int maxAmount() {
        return Math.max(1, this.plugin.getConfig().getInt("orders.max-amount", 2304));
    }
    
    public double maxPrice() {
        return Math.max(1.0, this.plugin.getConfig().getDouble("orders.max-price", 1000000.0));
    }
    
    public void changeAmount(final int step, final int sign) {
        this.amount = Math.max(1, Math.min(this.maxAmount(), this.amount + sign * step));
        this.build();
    }
    
    public void changePrice(final int step, final int sign) {
        this.price = Math.max(1.0, Math.min(this.maxPrice(), this.price + sign * step));
        this.build();
    }
    
    private void build() {
        final Economy eco = this.plugin.economy();
        final ItemStack item = new ItemStack(this.material, Math.min(this.amount, this.material.getMaxStackSize()));
        final ItemMeta im = item.getItemMeta();
        im.displayName(plain("<white>" + ShopItem.pretty(this.material.name())));
        im.lore((List)List.of(Component.empty(), plain("<gray>Amount: <white>" + this.amount), plain("<gray>Price each: <green>" + eco.format(this.price)), plain("<gray>Total: <green>" + eco.format(this.total())), plain("<gray>Your money: <green>" + eco.format("money", eco.get(this.viewer.getUniqueId(), "money")))));
        item.setItemMeta(im);
        this.inventory.setItem(13, item);
        for (int i = 0; i < OrderCreateMenu.AMOUNT_SLOTS.length; ++i) {
            final ItemStack p = this.pane(Material.LIME_STAINED_GLASS_PANE, OrderCreateMenu.AMOUNT_STEPS[i], "<green>Amount: +" + OrderCreateMenu.AMOUNT_STEPS[i], "<gray>Left click: <white>+" + OrderCreateMenu.AMOUNT_STEPS[i], "<gray>Right click: <white>-" + OrderCreateMenu.AMOUNT_STEPS[i]);
            this.inventory.setItem(OrderCreateMenu.AMOUNT_SLOTS[i], p);
        }
        for (int i = 0; i < OrderCreateMenu.PRICE_SLOTS.length; ++i) {
            final ItemStack p = this.pane(Material.YELLOW_STAINED_GLASS_PANE, 1, "<gold>Price each: +" + OrderCreateMenu.PRICE_STEPS[i], "<gray>Left click: <white>+" + OrderCreateMenu.PRICE_STEPS[i], "<gray>Right click: <white>-" + OrderCreateMenu.PRICE_STEPS[i]);
            this.inventory.setItem(OrderCreateMenu.PRICE_SLOTS[i], p);
        }
        this.inventory.setItem(21, this.pane(Material.RED_STAINED_GLASS_PANE, 1, "<red>Cancel", new String[0]));
        this.inventory.setItem(23, this.pane(Material.LIME_STAINED_GLASS_PANE, 1, "<green>Buy", "<gray>Order: <white>" + this.amount + "x " + ShopItem.pretty(this.material.name()), "<gray>Cost now: <green>" + eco.format(this.total())));
    }
    
    private ItemStack pane(final Material mat, final int count, final String name, final String... lore) {
        final ItemStack item = new ItemStack(mat, count);
        final ItemMeta m = item.getItemMeta();
        m.displayName(plain(name));
        if (lore.length > 0) {
            m.lore((List)Arrays.stream(lore).map((Function<? super String, ?>)OrderCreateMenu::plain).toList());
        }
        item.setItemMeta(m);
        return item;
    }
    
    private static Component plain(final String mini) {
        return OrderCreateMenu.MM.deserialize(mini).decoration(TextDecoration.ITALIC, false);
    }
    
    public void open() {
        this.viewer.openInventory(this.inventory);
    }
    
    public Inventory getInventory() {
        return this.inventory;
    }
    
    static {
        AMOUNT_SLOTS = new int[] { 15, 16, 17 };
        AMOUNT_STEPS = new int[] { 1, 10, 16 };
        PRICE_SLOTS = new int[] { 11, 10, 9 };
        PRICE_STEPS = new int[] { 1, 10, 100 };
        MM = MiniMessage.miniMessage();
    }
}
