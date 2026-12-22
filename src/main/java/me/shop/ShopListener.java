// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import java.util.Map;
import java.util.UUID;
import org.bukkit.inventory.ItemStack;
import org.bukkit.entity.HumanEntity;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.inventory.InventoryDragEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.event.Listener;

public class ShopListener implements Listener
{
    private static final MiniMessage MM;
    private final ShopPlugin plugin;
    
    public ShopListener(final ShopPlugin plugin) {
        this.plugin = plugin;
    }
    
    @EventHandler
    public void onDrag(final InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof ShopMenu) {
            e.setCancelled(true);
        }
    }
    
    @EventHandler
    public void onClick(final InventoryClickEvent e) {
        final InventoryHolder holder = e.getInventory().getHolder();
        if (!(holder instanceof ShopMenu)) {
            return;
        }
        final ShopMenu menu = (ShopMenu)holder;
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
        if (slot == menu.backSlot()) {
            this.plugin.sounds().play(player, "cancel");
            if (menu.isMain() || menu.isShardShop()) {
                player.closeInventory();
            }
            else {
                new ShopMenu(this.plugin, null).open(player);
            }
            return;
        }
        final String key = menu.keyAt(slot);
        if (key == null) {
            return;
        }
        if (menu.isMain()) {
            new ShopMenu(this.plugin, key).open(player);
            return;
        }
        final ShopItem product = ShopItem.parse(menu.section(), key);
        if (product == null) {
            return;
        }
        if (product.single) {
            this.buy(player, product, 1, false);
        }
        else if (product.either()) {
            this.buy(player, product, 1, e.isRightClick());
        }
        else {
            final int amount = e.isShiftClick() ? 64 : (e.isRightClick() ? 16 : 1);
            this.buy(player, product, amount, false);
        }
        menu.open(player);
    }
    
    private void buy(final Player player, final ShopItem product, final int amount, final boolean payWithShards) {
        if (this.plugin.combat().isTagged(player)) {
            player.sendMessage(ShopListener.MM.deserialize(("<red>You can't buy from the shop while in combat! <white>(" + this.plugin.combat().remaining(player) + "s)")));
            this.plugin.sounds().play(player, "error");
            return;
        }
        if (!product.givesShards() && !InvUtil.canFit(player, product.create(1), amount)) {
            player.sendMessage(ShopListener.MM.deserialize("<red>Your inventory is full! Free some space first."));
            this.plugin.sounds().play(player, "error");
            return;
        }
        final Economy eco = this.plugin.economy();
        final UUID id = player.getUniqueId();
        double money = product.money * amount;
        double shards = product.shards * amount;
        if (product.either()) {
            if (payWithShards) {
                money = 0.0;
            }
            else {
                shards = 0.0;
            }
        }
        if (!eco.has(id, "money", money) || !eco.has(id, "shards", shards)) {
            player.sendMessage(ShopListener.MM.deserialize(("<red>You can't afford that. Cost: <white>" + this.costText(eco, money, shards))));
            this.plugin.sounds().play(player, "error");
            return;
        }
        eco.withdraw(id, "money", money);
        eco.withdraw(id, "shards", shards);
        if (product.givesShards()) {
            final double gained = product.giveShards * amount;
            eco.add(id, "shards", gained);
            player.sendMessage(ShopListener.MM.deserialize(("<green>Bought <light_purple>" + eco.format("shards", gained) + "<green> for <white>" + this.costText(eco, money, shards))));
            this.plugin.sounds().play(player, "buy");
            return;
        }
        final int max = product.material.getMaxStackSize();
        int n;
        for (int left = amount; left > 0; left -= n) {
            n = Math.min(left, max);
            final Map<Integer, ItemStack> overflow = player.getInventory().addItem(new ItemStack[] { product.create(n) });
            overflow.values().forEach(i -> player.getWorld().dropItem(player.getLocation(), i));
        }
        player.sendMessage(ShopListener.MM.deserialize(("<green>Bought <white>" + amount + "x " + this.stripTags(product.displayName()) + "<green> for <white>" + this.costText(eco, money, shards))));
        this.plugin.sounds().play(player, "buy");
    }
    
    private String costText(final Economy eco, final double money, final double shards) {
        final StringBuilder sb = new StringBuilder();
        if (money > 0.0) {
            sb.append(eco.format("money", money));
        }
        if (money > 0.0 && shards > 0.0) {
            sb.append(" + ");
        }
        if (shards > 0.0) {
            sb.append(eco.format("shards", shards));
        }
        if (sb.length() == 0) {
            sb.append("free");
        }
        return sb.toString();
    }
    
    private String stripTags(final String mini) {
        return ShopListener.MM.stripTags(mini);
    }
    
    static {
        MM = MiniMessage.miniMessage();
    }
}
