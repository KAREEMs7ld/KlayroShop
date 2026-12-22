// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import java.util.Map;
import org.bukkit.inventory.ItemStack;
import org.bukkit.entity.HumanEntity;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.inventory.InventoryDragEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.event.Listener;

public class AuctionListener implements Listener
{
    private static final MiniMessage MM;
    private final ShopPlugin plugin;
    
    public AuctionListener(final ShopPlugin plugin) {
        this.plugin = plugin;
    }
    
    @EventHandler
    public void onDrag(final InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof AuctionMenu) {
            e.setCancelled(true);
        }
    }
    
    @EventHandler
    public void onClick(final InventoryClickEvent e) {
        final InventoryHolder holder = e.getInventory().getHolder();
        if (!(holder instanceof AuctionMenu)) {
            return;
        }
        final AuctionMenu menu = (AuctionMenu)holder;
        e.setCancelled(true);
        if (e.getClickedInventory() != e.getInventory()) {
            return;
        }
        final HumanEntity whoClicked = e.getWhoClicked();
        if (!(whoClicked instanceof Player)) {
            return;
        }
        final Player player = (Player)whoClicked;
        final int slot = e.getSlot();
        switch (slot) {
            case 52: {
                this.plugin.sounds().play(player, "cancel");
                player.closeInventory();
                return;
            }
            case 45: {
                if (menu.page() > 0) {
                    new AuctionMenu(this.plugin, player, menu.mode(), menu.page() - 1).open();
                }
                return;
            }
            case 53: {
                if (menu.page() < menu.pages() - 1) {
                    new AuctionMenu(this.plugin, player, menu.mode(), menu.page() + 1).open();
                }
                return;
            }
            case 46: {
                final AuctionMenu.Mode other = (menu.mode() == AuctionMenu.Mode.BROWSE) ? AuctionMenu.Mode.MINE : AuctionMenu.Mode.BROWSE;
                new AuctionMenu(this.plugin, player, other, 0).open();
                return;
            }
            default: {
                final AuctionHouse.Listing l = menu.listingAt(slot);
                if (l == null) {
                    return;
                }
                final AuctionHouse ah = this.plugin.auctionHouse();
                final Economy eco = this.plugin.economy();
                if (!ah.contains(l.id)) {
                    player.sendMessage(AuctionListener.MM.deserialize("<red>That listing is no longer available."));
                    new AuctionMenu(this.plugin, player, menu.mode(), menu.page()).open();
                    return;
                }
                if ((!l.expired() || l.seller.equals(player.getUniqueId())) && !InvUtil.canFit(player, l.item, l.item.getAmount())) {
                    player.sendMessage(AuctionListener.MM.deserialize("<red>Your inventory is full! Free some space first."));
                    this.plugin.sounds().play(player, "error");
                    return;
                }
                if (l.seller.equals(player.getUniqueId())) {
                    if (ah.remove(l.id)) {
                        this.give(player, l.item);
                        player.sendMessage(AuctionListener.MM.deserialize("<green>You took your item back."));
                    }
                }
                else if (l.expired()) {
                    player.sendMessage(AuctionListener.MM.deserialize("<red>That listing has expired."));
                }
                else if (!eco.has(player.getUniqueId(), "money", l.price)) {
                    player.sendMessage(AuctionListener.MM.deserialize(("<red>You need <white>" + eco.format(l.price) + "<red> to buy this.")));
                    this.plugin.sounds().play(player, "error");
                }
                else if (ah.remove(l.id)) {
                    eco.withdraw(player.getUniqueId(), "money", l.price);
                    final double tax = this.plugin.getConfig().getDouble("auction.tax", 0.05);
                    final double payout = l.price * (1.0 - tax);
                    eco.add(l.seller, "money", payout);
                    this.give(player, l.item);
                    player.sendMessage(AuctionListener.MM.deserialize(("<green>You bought the item for <white>" + eco.format(l.price))));
                    this.plugin.sounds().play(player, "buy");
                    final Player seller = Bukkit.getPlayer(l.seller);
                    if (seller != null) {
                        seller.sendMessage(AuctionListener.MM.deserialize(("<green>" + player.getName() + " bought your item. You received <white>" + eco.format(payout))));
                    }
                }
                new AuctionMenu(this.plugin, player, menu.mode(), menu.page()).open();
            }
        }
    }
    
    private void give(final Player player, final ItemStack item) {
        final Map<Integer, ItemStack> overflow = player.getInventory().addItem(new ItemStack[] { item.clone() });
        overflow.values().forEach(i -> player.getWorld().dropItem(player.getLocation(), i));
    }
    
    static {
        MM = MiniMessage.miniMessage();
    }
}
