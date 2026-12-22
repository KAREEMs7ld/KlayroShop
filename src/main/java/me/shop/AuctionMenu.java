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

public class AuctionMenu implements InventoryHolder
{
    public static final int PER_PAGE = 45;
    public static final int PREV_SLOT = 45;
    public static final int TOGGLE_SLOT = 46;
    public static final int INFO_SLOT = 49;
    public static final int CLOSE_SLOT = 52;
    public static final int NEXT_SLOT = 53;
    private static final MiniMessage MM;
    private final ShopPlugin plugin;
    private final Player viewer;
    private final Mode mode;
    private final int page;
    private final int pages;
    private final List<AuctionHouse.Listing> shown;
    private final Inventory inventory;
    
    public AuctionMenu(final ShopPlugin plugin, final Player viewer, final Mode mode, final int page) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.mode = mode;
        final List<AuctionHouse.Listing> all = (mode == Mode.BROWSE) ? plugin.auctionHouse().active() : plugin.auctionHouse().byPlayer(viewer.getUniqueId());
        this.pages = Math.max(1, (int)Math.ceil(all.size() / 45.0));
        this.page = Math.max(0, Math.min(page, this.pages - 1));
        final int from = this.page * 45;
        this.shown = new ArrayList<AuctionHouse.Listing>(all.subList(from, Math.min(all.size(), from + 45)));
        final String title = ((mode == Mode.BROWSE) ? "Auction House" : "Your listings") + " (" + (this.page + 1) + "/" + this.pages + ")";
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
    
    public AuctionHouse.Listing listingAt(final int slot) {
        return (slot >= 0 && slot < this.shown.size()) ? this.shown.get(slot) : null;
    }
    
    private void build() {
        final Economy eco = this.plugin.economy();
        for (int i = 0; i < this.shown.size(); ++i) {
            this.inventory.setItem(i, this.listingIcon(this.shown.get(i)));
        }
        if (this.page > 0) {
            this.inventory.setItem(45, this.named(Material.ARROW, "<yellow>Previous page"));
        }
        if (this.page < this.pages - 1) {
            this.inventory.setItem(53, this.named(Material.ARROW, "<yellow>Next page"));
        }
        this.inventory.setItem(52, this.named(Material.RED_STAINED_GLASS_PANE, "<red>Close"));
        this.inventory.setItem(46, this.named((this.mode == Mode.BROWSE) ? Material.CHEST : Material.ENDER_CHEST, (this.mode == Mode.BROWSE) ? "<gold>Your listings" : "<gold>Browse auctions"));
        final ItemStack book = new ItemStack(Material.BOOK);
        final ItemMeta m = book.getItemMeta();
        m.displayName(plain("<gold>Info"));
        final List<Component> lore = new ArrayList<Component>();
        lore.add(plain("<gray>Money: <green>" + eco.format("money", eco.get(this.viewer.getUniqueId(), "money"))));
        lore.add((Component)Component.empty());
        lore.add(plain("<gray>Sell the item in your hand:"));
        lore.add(plain("<white>/ah sell <price>"));
        m.lore((List)lore);
        book.setItemMeta(m);
        this.inventory.setItem(49, book);
    }
    
    private ItemStack listingIcon(final AuctionHouse.Listing l) {
        final Economy eco = this.plugin.economy();
        final ItemStack icon = l.item.clone();
        final ItemMeta meta = icon.getItemMeta();
        final List<Component> lore = (meta.lore() == null) ? new ArrayList<Component>() : new ArrayList<Component>(meta.lore());
        lore.add((Component)Component.empty());
        lore.add(plain("<gray>Price: <green>" + eco.format(l.price)));
        lore.add(plain("<gray>Seller: <white>" + l.sellerName));
        lore.add(l.expired() ? plain("<red>Expired") : plain("<gray>Expires in: <white>" + timeLeft(l.expires)));
        final boolean own = l.seller.equals(this.viewer.getUniqueId());
        lore.add(plain(own ? "<yellow>Click to take back" : "<yellow>Click to buy"));
        meta.lore((List)lore);
        icon.setItemMeta(meta);
        return icon;
    }
    
    private static String timeLeft(final long expires) {
        final long minutes = Math.max(0L, (expires - System.currentTimeMillis()) / 60000L);
        return minutes / 60L + "h " + minutes % 60L + "m";
    }
    
    private ItemStack named(final Material mat, final String mini) {
        final ItemStack item = new ItemStack(mat);
        final ItemMeta m = item.getItemMeta();
        m.displayName(plain(mini));
        item.setItemMeta(m);
        return item;
    }
    
    private static Component plain(final String mini) {
        return AuctionMenu.MM.deserialize(mini).decoration(TextDecoration.ITALIC, false);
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
