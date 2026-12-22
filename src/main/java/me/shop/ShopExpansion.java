// 
// Decompiled by Procyon v0.6.0
// 

package me.shop;

import org.bukkit.OfflinePlayer;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;

public class ShopExpansion extends PlaceholderExpansion
{
    private final ShopPlugin plugin;
    
    public ShopExpansion(final ShopPlugin plugin) {
        this.plugin = plugin;
    }
    
    public String getIdentifier() {
        return "shop";
    }
    
    public String getAuthor() {
        return "ShopPlugin";
    }
    
    public String getVersion() {
        return this.plugin.getPluginMeta().getVersion();
    }
    
    public boolean persist() {
        return true;
    }
    
    public String onRequest(final OfflinePlayer player, final String params) {
        if (player == null) {
            return "";
        }
        final Economy eco = this.plugin.economy();
        final double money = eco.get(player.getUniqueId(), "money");
        final double shards = eco.get(player.getUniqueId(), "shards");
        final String lowerCase = params.toLowerCase();
        return switch (lowerCase) {
            case "money" -> eco.format("money", money);
            case "shards" -> eco.plain(shards);
            case "shards_full" -> eco.format("shards", shards);
            case "money_raw" -> String.valueOf((long)money);
            case "shards_raw" -> String.valueOf((long)shards);
            case "team" -> {
                final TeamManager.Team t = this.plugin.teams().teamOf(player.getUniqueId());
                yield (t == null) ? "" : t.name;
            }
            case "team_tag" -> {
                final TeamManager.Team t = this.plugin.teams().teamOf(player.getUniqueId());
                yield (t == null) ? "" : ("[" + t.name + "] ");
            }
            default -> null;
        };
    }
}
