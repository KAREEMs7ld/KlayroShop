// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import com.github.retrooper.packetevents.util.adventure.AdventureSerializer;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.Component;
import java.util.ArrayList;
import java.util.function.Function;
import com.github.retrooper.packetevents.protocol.component.builtin.item.ItemLore;
import com.github.retrooper.packetevents.protocol.component.ComponentTypes;
import java.util.Collection;
import org.bukkit.entity.Player;
import java.util.Optional;
import com.github.retrooper.packetevents.protocol.packettype.PacketTypeCommon;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetPlayerInventory;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetCursorItem;
import java.util.List;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerWindowItems;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetSlot;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.event.inventory.InventoryOpenEvent;
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.PacketEvents;
import org.bukkit.plugin.Plugin;
import java.util.concurrent.ConcurrentHashMap;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import org.bukkit.Material;
import java.util.UUID;
import java.util.Map;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.event.Listener;
import com.github.retrooper.packetevents.event.PacketListenerAbstract;

public class PriceTooltip extends PacketListenerAbstract implements Listener
{
    private static final MiniMessage MM;
    private final ShopPlugin plugin;
    private final boolean showStack;
    private final String lineFormat;
    private final String stackFormat;
    private final Map<UUID, Integer> protectedTop;
    private final Map<String, Material> materials;
    
    public PriceTooltip(final ShopPlugin plugin) {
        super(PacketListenerPriority.NORMAL);
        this.protectedTop = new ConcurrentHashMap<UUID, Integer>();
        this.materials = new ConcurrentHashMap<String, Material>();
        this.plugin = plugin;
        this.showStack = plugin.getConfig().getBoolean("sell-tooltip.show-stack-total", true);
        this.lineFormat = plugin.getConfig().getString("sell-tooltip.line", "<gray>Sell price: <green>%price%");
        this.stackFormat = plugin.getConfig().getString("sell-tooltip.stack-line", "<gray>Stack of %amount%: <green>%total%");
    }
    
    public void register() {
        this.plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)this.plugin);
        PacketEvents.getAPI().getEventManager().registerListener((PacketListenerCommon)this);
    }
    
    @EventHandler
    public void onOpen(final InventoryOpenEvent e) {
        final InventoryHolder holder = e.getInventory().getHolder();
        if (holder instanceof ShopMenu || holder instanceof AuctionMenu) {
            this.protectedTop.put(e.getPlayer().getUniqueId(), e.getInventory().getSize());
        }
        else {
            this.protectedTop.remove(e.getPlayer().getUniqueId());
        }
    }
    
    @EventHandler
    public void onClose(final InventoryCloseEvent e) {
        this.protectedTop.remove(e.getPlayer().getUniqueId());
    }
    
    @EventHandler
    public void onQuit(final PlayerQuitEvent e) {
        this.protectedTop.remove(e.getPlayer().getUniqueId());
    }
    
    public void onPacketSend(final PacketSendEvent event) {
        final PacketTypeCommon type = event.getPacketType();
        if (type == PacketType.Play.Server.SET_SLOT) {
            final WrapperPlayServerSetSlot packet = new WrapperPlayServerSetSlot(event);
            if (this.skipSlot(event, packet.getWindowId(), packet.getSlot())) {
                return;
            }
            if (this.addLine(packet.getItem())) {
                event.markForReEncode(true);
            }
        }
        else if (type == PacketType.Play.Server.WINDOW_ITEMS) {
            final WrapperPlayServerWindowItems packet2 = new WrapperPlayServerWindowItems(event);
            final int top = this.skippedTop(event, packet2.getWindowId());
            boolean changed = false;
            final List<ItemStack> items = packet2.getItems();
            for (int i = top; i < items.size(); ++i) {
                changed |= this.addLine(items.get(i));
            }
            final Optional<ItemStack> carried = packet2.getCarriedItem();
            if (carried.isPresent()) {
                changed |= this.addLine(carried.get());
            }
            if (changed) {
                packet2.setItems((List)items);
                event.markForReEncode(true);
            }
        }
        else if (type == PacketType.Play.Server.SET_CURSOR_ITEM) {
            final WrapperPlayServerSetCursorItem packet3 = new WrapperPlayServerSetCursorItem(event);
            if (this.addLine(packet3.getStack())) {
                event.markForReEncode(true);
            }
        }
        else if (type == PacketType.Play.Server.SET_PLAYER_INVENTORY) {
            final WrapperPlayServerSetPlayerInventory packet4 = new WrapperPlayServerSetPlayerInventory(event);
            if (this.addLine(packet4.getStack())) {
                event.markForReEncode(true);
            }
        }
    }
    
    private int skippedTop(final PacketSendEvent event, final int windowId) {
        if (windowId <= 0) {
            return 0;
        }
        final Object player = event.getPlayer();
        if (player instanceof final Player p) {
            return this.protectedTop.getOrDefault(p.getUniqueId(), 0);
        }
        return 0;
    }
    
    private boolean skipSlot(final PacketSendEvent event, final int windowId, final int slot) {
        return windowId > 0 && slot >= 0 && slot < this.skippedTop(event, windowId);
    }
    
    private boolean addLine(final ItemStack item) {
        if (item == null || item.isEmpty()) {
            return false;
        }
        final Material mat = this.material(item);
        if (mat == null) {
            return false;
        }
        final double each = this.plugin.sellPrices().price(mat);
        if (each <= 0.0) {
            return false;
        }
        final Economy eco = this.plugin.economy();
        final int amount = Math.max(1, item.getAmount());
        final List<Component> lines = new ArrayList<Component>((Collection<? extends Component>)item.getComponent(ComponentTypes.LORE).map(ItemLore::getLines).orElse(List.of()));
        lines.add(toPacketComponent(this.lineFormat.replace("%price%", eco.format(each))));
        if (this.showStack && amount > 1) {
            lines.add(toPacketComponent(this.stackFormat.replace("%amount%", String.valueOf(amount)).replace("%total%", eco.format(each * amount))));
        }
        item.setComponent(ComponentTypes.LORE, (Object)new ItemLore((List)lines));
        return true;
    }
    
    private Material material(final ItemStack item) {
        final String key = item.getType().getName().getKey();
        Material cached = this.materials.get(key);
        if (cached == null) {
            final Material m = Material.matchMaterial(key);
            cached = ((m == null) ? Material.AIR : m);
            this.materials.put(key, cached);
        }
        return (cached == Material.AIR) ? null : cached;
    }
    
    private static Component toPacketComponent(final String mini) {
        final Component c = PriceTooltip.MM.deserialize(mini).decoration(TextDecoration.ITALIC, false);
        return AdventureSerializer.serializer().fromJson((String)GsonComponentSerializer.gson().serialize(c));
    }
    
    static {
        MM = MiniMessage.miniMessage();
    }
}
