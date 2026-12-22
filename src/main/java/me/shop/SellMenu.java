// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import org.bukkit.Bukkit;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class SellMenu implements InventoryHolder
{
    private final Inventory inventory;
    
    public SellMenu() {
        this.inventory = Bukkit.createInventory((InventoryHolder)this, 54, (Component)Component.text("sell"));
    }
    
    public Inventory getInventory() {
        return this.inventory;
    }
}
