// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Material;
import org.bukkit.Bukkit;
import net.kyori.adventure.text.Component;
import java.util.Collection;
import java.util.ArrayList;
import org.bukkit.inventory.Inventory;
import java.util.List;
import org.bukkit.entity.Player;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.inventory.InventoryHolder;

public class OrdersMenu implements InventoryHolder
{
    public static final int PER_PAGE = 45;
    public static final int PREV_SLOT = 45;
    public static final int TOGGLE_SLOT = 46;
    public static final int NEW_SLOT = 47;
    public static final int INFO_SLOT = 49;
    public static final int CLOSE_SLOT = 52;
    public static final int NEXT_SLOT = 53;
    private static final MiniMessage MM;
    private final ShopPlugin plugin;
    private final Player viewer;
    private final Mode mode;
    private final int page;
    private final int pages;
    private final List<OrderBook.Order> shown;
    private final Inventory inventory;
    
    public OrdersMenu(final ShopPlugin plugin, final Player viewer, final Mode mode, final int page) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.mode = mode;
        final List<OrderBook.Order> all = (mode == Mode.BROWSE) ? plugin.orders().open() : plugin.orders().byPlayer(viewer.getUniqueId());
        this.pages = Math.max(1, (int)Math.ceil(all.size() / 45.0));
        this.page = Math.max(0, Math.min(page, this.pages - 1));
        final int from = this.page * 45;
        this.shown = new ArrayList<OrderBook.Order>(all.subList(from, Math.min(all.size(), from + 45)));
        final String title = ((mode == Mode.BROWSE) ? "Orders" : "Your orders") + " (" + (this.page + 1) + "/" + this.pages + ")";
        this.inventory = Bukkit.createInventory((InventoryHolder)this, 54, (Component)Component.text(title));
        this.build();
    }
    
    public Mode mode() {
        return this.mode;
    }
    
    public int page() {
        return this.page;
    }
    
    public int pages() {
        return this.pages;
    }
    
    public OrderBook.Order orderAt(final int slot) {
        return (slot >= 0 && slot < this.shown.size()) ? this.shown.get(slot) : null;
    }
    
    private void build() {
        final Economy eco = this.plugin.economy();
        for (int i = 0; i < this.shown.size(); ++i) {
            this.inventory.setItem(i, this.icon(this.shown.get(i)));
        }
        if (this.page > 0) {
            this.inventory.setItem(45, this.named(Material.ARROW, "<yellow>Previous page"));
        }
        if (this.page < this.pages - 1) {
            this.inventory.setItem(53, this.named(Material.ARROW, "<yellow>Next page"));
        }
        this.inventory.setItem(52, this.named(Material.RED_STAINED_GLASS_PANE, "<red>Close"));
        this.inventory.setItem(46, this.named((this.mode == Mode.BROWSE) ? Material.CHEST : Material.ENDER_CHEST, (this.mode == Mode.BROWSE) ? "<gold>Your orders" : "<gold>Browse orders"));
        final ItemStack create = this.named(Material.LIME_STAINED_GLASS_PANE, "<green>New order");
        final ItemMeta cm = create.getItemMeta();
        cm.lore((List)List.of(plain("<gray>Hold the item you want to buy and click,"), plain("<gray>or use <white>/orders create <item>")));
        create.setItemMeta(cm);
        this.inventory.setItem(47, create);
        final ItemStack book = new ItemStack(Material.BOOK);
        final ItemMeta m = book.getItemMeta();
        m.displayName(plain("<gold>Info"));
        final List<Component> lore = new ArrayList<Component>();
        lore.add(plain("<gray>Money: <green>" + eco.format("money", eco.get(this.viewer.getUniqueId(), "money"))));
        lore.add((Component)Component.empty());
        if (this.mode == Mode.BROWSE) {
            lore.add(plain("<gray>Click an order to sell it"));
            lore.add(plain("<gray>the items from your inventory."));
        }
        else {
            lore.add(plain("<gray>Left click: <white>claim delivered items"));
            lore.add(plain("<gray>Right click: <white>cancel + refund"));
        }
        m.lore((List)lore);
        book.setItemMeta(m);
        this.inventory.setItem(49, book);
    }
    
    private ItemStack icon(final OrderBook.Order o) {
        final Economy eco = this.plugin.economy();
        final ItemStack icon = new ItemStack(o.material, Math.max(1, Math.min(o.remaining, o.material.getMaxStackSize())));
        final ItemMeta meta = icon.getItemMeta();
        final List<Component> lore = new ArrayList<Component>();
        lore.add((Component)Component.empty());
        lore.add(plain("<gray>Buyer: <white>" + o.ownerName));
        lore.add(plain("<gray>Pays: <green>" + eco.format(o.price) + "<gray> each"));
        lore.add(plain("<gray>Wants: <white>" + o.remaining + "<gray> / " + o.total));
        lore.add(plain("<gray>Total left: <green>" + eco.format(o.price * o.remaining)));
        if (this.mode == Mode.MINE) {
            lore.add(plain("<gray>Delivered: <aqua>" + o.stored));
            lore.add((Component)Component.empty());
            if (o.stored > 0) {
                lore.add(plain("<yellow>Left click: claim " + o.stored + " item(s)"));
            }
            if (o.remaining > 0) {
                lore.add(plain("<yellow>Right click: cancel and refund"));
            }
        }
        else {
            lore.add((Component)Component.empty());
            lore.add(plain(o.owner.equals(this.viewer.getUniqueId()) ? "<red>This is your order" : "<yellow>Click to sell"));
        }
        meta.lore((List)lore);
        icon.setItemMeta(meta);
        return icon;
    }
    
    private ItemStack named(final Material mat, final String mini) {
        final ItemStack item = new ItemStack(mat);
        final ItemMeta m = item.getItemMeta();
        m.displayName(plain(mini));
        item.setItemMeta(m);
        return item;
    }
    
    private static Component plain(final String mini) {
        return OrdersMenu.MM.deserialize(mini).decoration(TextDecoration.ITALIC, false);
    }
    
    public void open() {
        this.viewer.openInventory(this.inventory);
    }
    
    public Inventory getInventory() {
        return this.inventory;
    }
    
    static {
        MM = MiniMessage.miniMessage();
    }
    
    public enum Mode
    {
        BROWSE, 
        MINE;
    }
}
