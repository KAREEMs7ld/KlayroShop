// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import org.bukkit.block.TileState;
import org.bukkit.event.EventPriority;
import org.bukkit.event.EventHandler;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.util.RayTraceResult;
import org.bukkit.entity.Player;
import org.bukkit.entity.LivingEntity;
import org.bukkit.Material;
import org.bukkit.GameMode;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.inventory.ItemStack;
import java.util.HashSet;
import java.util.UUID;
import java.util.Set;
import org.bukkit.event.Listener;

public class HammerListener implements Listener
{
    private final Set<UUID> working;
    
    public HammerListener() {
        this.working = new HashSet<UUID>();
    }
    
    private static boolean isHammer(final ItemStack item) {
        return item != null && item.hasItemMeta() && item.getItemMeta().getPersistentDataContainer().has(ShopItem.HAMMER, PersistentDataType.BYTE);
    }
    
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(final BlockBreakEvent e) {
        final Player p = e.getPlayer();
        if (this.working.contains(p.getUniqueId())) {
            return;
        }
        final ItemStack tool = p.getInventory().getItemInMainHand();
        if (!isHammer(tool) || ExpiryManager.expired(tool) || p.isSneaking()) {
            return;
        }
        final RayTraceResult ray = p.rayTraceBlocks(7.0);
        if (ray == null || ray.getHitBlockFace() == null) {
            return;
        }
        final BlockFace face = ray.getHitBlockFace();
        final Block center = e.getBlock();
        this.working.add(p.getUniqueId());
        try {
            for (int a = -1; a <= 1; ++a) {
                for (int b = -1; b <= 1; ++b) {
                    if (a != 0 || b != 0) {
                        final Block target = switch (face) {
                            case UP,  DOWN -> center.getRelative(a, 0, b);
                            case NORTH,  SOUTH -> center.getRelative(a, b, 0);
                            default -> center.getRelative(0, b, a);
                        };
                        if (this.canBreak(target, tool)) {
                            final BlockBreakEvent extra = new BlockBreakEvent(target, p);
                            if (extra.callEvent()) {
                                if (p.getGameMode() == GameMode.CREATIVE) {
                                    target.setType(Material.AIR);
                                }
                                else {
                                    target.breakNaturally(tool, true);
                                    tool.damage(1, (LivingEntity)p);
                                }
                                if (tool.getAmount() <= 0) {
                                    return;
                                }
                            }
                        }
                    }
                }
            }
        }
        finally {
            this.working.remove(p.getUniqueId());
        }
    }
    
    private boolean canBreak(final Block b, final ItemStack tool) {
        return !b.isEmpty() && !b.isLiquid() && b.getType().getHardness() >= 0.0f && !(b.getState() instanceof TileState) && b.isPreferredTool(tool);
    }
}
