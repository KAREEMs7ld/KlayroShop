// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import java.util.Map;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import java.util.UUID;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.event.inventory.InventoryDragEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.event.Listener;

public class OrdersListener implements Listener
{
    private static final MiniMessage MM;
    private final ShopPlugin plugin;
    
    public OrdersListener(final ShopPlugin plugin) {
        this.plugin = plugin;
    }
    
    @EventHandler
    public void onDrag(final InventoryDragEvent e) {
        final InventoryHolder holder = e.getInventory().getHolder();
        if (holder instanceof OrdersMenu || holder instanceof OrderCreateMenu) {
            e.setCancelled(true);
        }
    }
    
    @EventHandler
    public void onClick(final InventoryClickEvent e) {
        final InventoryHolder holder = e.getInventory().getHolder();
        if (!(holder instanceof OrdersMenu) && !(holder instanceof OrderCreateMenu)) {
            return;
        }
        e.setCancelled(true);
        if (e.getClickedInventory() != e.getInventory()) {
            return;
        }
        final HumanEntity whoClicked = e.getWhoClicked();
        if (whoClicked instanceof final Player player) {
            if (holder instanceof final OrderCreateMenu menu) {
                this.createClick(player, menu, e);
            }
            else if (holder instanceof final OrdersMenu menu2) {
                this.listClick(player, menu2, e);
            }
        }
    }
    
    private void createClick(final Player player, final OrderCreateMenu menu, final InventoryClickEvent e) {
        final int slot = e.getSlot();
        final int sign = e.isRightClick() ? -1 : 1;
        if (slot == 21) {
            this.plugin.sounds().play(player, "cancel");
            player.closeInventory();
            this.msg(player, "<red>Order cancelled.");
            return;
        }
        if (slot == 23) {
            this.confirm(player, menu);
            return;
        }
        for (int i = 0; i < OrderCreateMenu.AMOUNT_SLOTS.length; ++i) {
            if (slot == OrderCreateMenu.AMOUNT_SLOTS[i]) {
                menu.changeAmount(OrderCreateMenu.AMOUNT_STEPS[i], sign);
            }
        }
        for (int i = 0; i < OrderCreateMenu.PRICE_SLOTS.length; ++i) {
            if (slot == OrderCreateMenu.PRICE_SLOTS[i]) {
                menu.changePrice(OrderCreateMenu.PRICE_STEPS[i], sign);
            }
        }
    }
    
    private void confirm(final Player player, final OrderCreateMenu menu) {
        final Economy eco = this.plugin.economy();
        final UUID id = player.getUniqueId();
        final int max = this.plugin.getConfig().getInt("orders.max-per-player", 10);
        if (this.plugin.orders().countBy(id) >= max) {
            this.msg(player, "<red>You already have " + max + " orders. Cancel or claim one first.");
            this.plugin.sounds().play(player, "error");
            return;
        }
        final double total = menu.total();
        if (!eco.withdraw(id, "money", total)) {
            this.msg(player, "<red>You need <white>" + eco.format(total) + "<red> for this order.");
            this.plugin.sounds().play(player, "error");
            return;
        }
        this.plugin.orders().add(new OrderBook.Order(UUID.randomUUID().toString(), id, player.getName(), menu.material(), menu.price(), menu.amount(), menu.amount(), 0, System.currentTimeMillis()));
        this.plugin.sounds().play(player, "buy");
        player.closeInventory();
        this.msg(player, "<green>Order placed: <white>" + menu.amount() + "x " + ShopItem.pretty(menu.material().name()) + "<green> at <white>" + eco.format(menu.price()) + "<green> each. <gray>(" + eco.format(total) + " reserved)");
    }
    
    private void listClick(final Player player, final OrdersMenu menu, final InventoryClickEvent e) {
        final int slot = e.getSlot();
        switch (slot) {
            case 52: {
                this.plugin.sounds().play(player, "cancel");
                player.closeInventory();
                return;
            }
            case 45: {
                if (menu.page() > 0) {
                    new OrdersMenu(this.plugin, player, menu.mode(), menu.page() - 1).open();
                }
                return;
            }
            case 53: {
                if (menu.page() < menu.pages() - 1) {
                    new OrdersMenu(this.plugin, player, menu.mode(), menu.page() + 1).open();
                }
                return;
            }
            case 46: {
                final OrdersMenu.Mode other = (menu.mode() == OrdersMenu.Mode.BROWSE) ? OrdersMenu.Mode.MINE : OrdersMenu.Mode.BROWSE;
                new OrdersMenu(this.plugin, player, other, 0).open();
                return;
            }
            case 47: {
                final Material held = player.getInventory().getItemInMainHand().getType();
                if (held.isAir()) {
                    this.msg(player, "<gray>Hold the item you want to buy, or use <white>/orders create <item>");
                    this.plugin.sounds().play(player, "error");
                }
                else {
                    new OrderCreateMenu(this.plugin, player, held).open();
                }
                return;
            }
            default: {
                final OrderBook.Order o = menu.orderAt(slot);
                if (o == null) {
                    return;
                }
                if (this.plugin.orders().get(o.id) == null) {
                    this.msg(player, "<red>That order is no longer available.");
                    this.plugin.sounds().play(player, "error");
                }
                else if (menu.mode() == OrdersMenu.Mode.BROWSE) {
                    this.fill(player, o);
                }
                else if (e.isRightClick()) {
                    this.cancel(player, o);
                }
                else {
                    this.claim(player, o);
                }
                new OrdersMenu(this.plugin, player, menu.mode(), menu.page()).open();
            }
        }
    }
    
    private void fill(final Player player, final OrderBook.Order o) {
        final Economy eco = this.plugin.economy();
        if (o.owner.equals(player.getUniqueId())) {
            this.msg(player, "<red>You can't fill your own order.");
            this.plugin.sounds().play(player, "error");
            return;
        }
        if (o.remaining <= 0) {
            this.msg(player, "<red>That order is already full.");
            this.plugin.sounds().play(player, "error");
            return;
        }
        final int n = this.take(player, o.material, o.remaining);
        if (n <= 0) {
            this.msg(player, "<red>You don't have any plain <white>" + ShopItem.pretty(o.material.name()) + "<red> to sell.");
            this.plugin.sounds().play(player, "error");
            return;
        }
        final double pay = o.price * n;
        eco.add(player.getUniqueId(), "money", pay);
        o.remaining -= n;
        o.stored += n;
        this.plugin.orders().save();
        this.plugin.sounds().play(player, "buy");
        this.msg(player, "<green>Sold <white>" + n + "x " + ShopItem.pretty(o.material.name()) + "<green> for <white>" + eco.format(pay));
        final Player owner = Bukkit.getPlayer(o.owner);
        if (owner != null) {
            this.msg(owner, "<green>" + player.getName() + " delivered <white>" + n + "x " + ShopItem.pretty(o.material.name()) + "<green> to your order. Use <white>/orders<green> to claim.");
            this.plugin.sounds().play(owner, "buy");
        }
    }
    
    private void claim(final Player player, final OrderBook.Order o) {
        if (o.stored <= 0) {
            this.msg(player, "<gray>Nothing to claim yet.");
            this.plugin.sounds().play(player, "error");
            return;
        }
        if (!InvUtil.canFit(player, new ItemStack(o.material), o.stored)) {
            this.msg(player, "<red>Your inventory is full! Free some space first.");
            this.plugin.sounds().play(player, "error");
            return;
        }
        final int amount = o.stored;
        o.stored = 0;
        this.giveItems(player, o.material, amount);
        this.plugin.orders().cleanup(o);
        this.plugin.sounds().play(player, "buy");
        this.msg(player, "<green>Claimed <white>" + amount + "x " + ShopItem.pretty(o.material.name()));
    }
    
    private void cancel(final Player player, final OrderBook.Order o) {
        if (o.remaining <= 0) {
            this.msg(player, "<gray>This order is already complete.");
            this.plugin.sounds().play(player, "error");
            return;
        }
        final Economy eco = this.plugin.economy();
        final double refund = o.price * o.remaining;
        o.remaining = 0;
        eco.add(player.getUniqueId(), "money", refund);
        this.plugin.orders().cleanup(o);
        this.plugin.sounds().play(player, "cancel");
        this.msg(player, "<yellow>Order cancelled. Refunded <white>" + eco.format(refund) + ((o.stored > 0) ? "<yellow>. Claim the delivered items from your orders." : ""));
    }
    
    private static boolean plainStack(final ItemStack s, final Material m) {
        return s != null && s.getType() == m && !s.hasItemMeta();
    }
    
    private int take(final Player player, final Material m, final int max) {
        final PlayerInventory inv = player.getInventory();
        final ItemStack[] contents = inv.getStorageContents();
        int taken = 0;
        for (int i = 0; i < contents.length && taken < max; ++i) {
            final ItemStack s = contents[i];
            if (plainStack(s, m)) {
                final int n = Math.min(s.getAmount(), max - taken);
                taken += n;
                if (n >= s.getAmount()) {
                    inv.setItem(i, (ItemStack)null);
                }
                else {
                    s.setAmount(s.getAmount() - n);
                    inv.setItem(i, s);
                }
            }
        }
        return taken;
    }
    
    private void giveItems(final Player player, final Material m, final int amount) {
        final int stack = m.getMaxStackSize();
        int n;
        for (int left = amount; left > 0; left -= n) {
            n = Math.min(left, stack);
            final Map<Integer, ItemStack> overflow = player.getInventory().addItem(new ItemStack[] { new ItemStack(m, n) });
            overflow.values().forEach(i -> player.getWorld().dropItem(player.getLocation(), i));
        }
    }
    
    private void msg(final Player to, final String mini) {
        to.sendMessage(OrdersListener.MM.deserialize(mini));
    }
    
    static {
        MM = MiniMessage.miniMessage();
    }
}
