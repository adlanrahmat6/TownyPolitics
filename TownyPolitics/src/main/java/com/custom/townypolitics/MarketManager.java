package com.custom.townypolitics;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.stream.Collectors;

public class MarketManager {

    public static final double MARKET_FEE_PERCENT = 5.0; // 5% server fee on sales
    public static final int MAX_LISTINGS_PER_PLAYER = 10;

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    public MarketManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    public String listItem(Player seller, String itemName, int amount, double price) {
        if (amount < 1) return "§cAmount must be at least 1.";
        if (price < 0) return "§cPrice cannot be negative.";
        List<String> listings = dataManager.getMarketListingIds();
        long sellerCount = listings.stream()
                .filter(id -> seller.getUniqueId().toString().equals(dataManager.getMarketListing(id, "seller-uuid"))
                        && "false".equalsIgnoreCase(dataManager.getMarketListing(id, "sold")))
                .count();
        if (sellerCount >= MAX_LISTINGS_PER_PLAYER) {
            return "§cYou have reached the maximum number of active listings (" + MAX_LISTINGS_PER_PLAYER + ").";
        }

        String listingId = "market_" + UUID.randomUUID().toString().substring(0, 8);
        dataManager.saveMarketListing(listingId, seller.getUniqueId().toString(), seller.getName(),
                itemName, amount, price, System.currentTimeMillis());

        chronicleManager.logEvent("Market", seller.getName() + " listed §e" + amount + "x " + itemName
                + " §afor §e$" + String.format("%.2f", price) + " §aon the market.");
        return "§aListed §e" + amount + "x " + itemName + " §afor §e$" + String.format("%.2f", price)
                + " §aon the market. ID: §e" + listingId + "§a.";
    }

    public String buyItem(Player buyer, String listingId) {
        if (!dataManager.marketListingExists(listingId)) {
            return "§cListing not found.";
        }
        if ("true".equalsIgnoreCase(dataManager.getMarketListing(listingId, "sold"))) {
            return "§cThis item has already been sold.";
        }
        String sellerUuid = dataManager.getMarketListing(listingId, "seller-uuid");
        if (buyer.getUniqueId().toString().equals(sellerUuid)) {
            return "§cYou cannot buy your own listing.";
        }
        double price = dataManager.getMarketListingDouble(listingId, "price");
        if (buyer.getInventory().containsAtLeast(new org.bukkit.inventory.ItemStack(org.bukkit.Material.EMERALD, 1), 1)) {
            // placeholder: use Vault/Economy instead
        }
        // Use nation account or player balance via Vault - simplified: check player has item currency
        // For now, use a simple balance check via the player's nation account if available
        com.palmergames.bukkit.towny.TownyAPI api = com.palmergames.bukkit.towny.TownyAPI.getInstance();
        var resident = api.getResident(buyer);
        double balance = resident != null && resident.getAccount() != null
                ? resident.getAccount().getHoldingBalance() : 0.0;
        if (balance < price) {
            return "§cYou cannot afford §e$" + String.format("%.2f", price) + "§c.";
        }

        String sellerName = dataManager.getMarketListing(listingId, "sellerName");
        if (sellerName == null) sellerName = "Unknown";
        int amount = dataManager.getMarketListingInt(listingId, "amount");
        String itemName = dataManager.getMarketListing(listingId, "item");

        double fee = price * (MARKET_FEE_PERCENT / 100.0);
        double sellerPayout = price - fee;

        resident.getAccount().withdraw(price, "Market purchase: " + listingId);

        // Pay seller (via their nation account if they have one)
        var sellerResident = api.getResident(java.util.UUID.fromString(sellerUuid));
        if (sellerResident != null && sellerResident.getAccount() != null) {
            sellerResident.getAccount().deposit(sellerPayout, "Market sale: " + listingId);
        }

        dataManager.setMarketListing(listingId, "sold", true);
        dataManager.setMarketListing(listingId, "buyer-uuid", buyer.getUniqueId().toString());
        dataManager.setMarketListing(listingId, "buyer-name", buyer.getName());
        dataManager.setMarketListing(listingId, "sold-at", System.currentTimeMillis());

        chronicleManager.logEvent("Market", buyer.getName() + " bought §e" + amount + "x " + itemName
                + " §afrom §e" + sellerName + " §afor §e$" + String.format("%.2f", price) + "§a.");
        return "§aPurchased §e" + amount + "x " + itemName + " §afor §e$" + String.format("%.2f", price)
                + " §a(§e$" + String.format("%.2f", fee) + " §amarket fee).";
    }

    public String cancelListing(Player player, String listingId) {
        if (!dataManager.marketListingExists(listingId)) {
            return "§cListing not found.";
        }
        if ("true".equalsIgnoreCase(dataManager.getMarketListing(listingId, "sold"))) {
            return "§cCannot cancel a sold listing.";
        }
        if (!player.getUniqueId().toString().equals(dataManager.getMarketListing(listingId, "seller-uuid"))) {
            return "§cYou can only cancel your own listings.";
        }
        dataManager.removeMarketListing(listingId);
        return "§aListing §e" + listingId + " §ahas been cancelled.";
    }

    public String listMarket(Player player) {
        List<String> listings = dataManager.getMarketListingIds();
        if (listings.isEmpty()) {
            return "§7The market is currently empty.";
        }
        List<String> lines = new ArrayList<>();
        lines.add("§6=== Server Market ===");
        int count = 0;
        for (String id : listings) {
            if ("true".equalsIgnoreCase(dataManager.getMarketListing(id, "sold"))) continue;
            String item = dataManager.getMarketListing(id, "item");
            int amount = dataManager.getMarketListingInt(id, "amount");
            double price = dataManager.getMarketListingDouble(id, "price");
            String seller = dataManager.getMarketListing(id, "seller-name");
            long listedAt = Long.parseLong(dataManager.getMarketListing(id, "listed-at"));
            long hoursAgo = (System.currentTimeMillis() - listedAt) / (60 * 60 * 1000);
            lines.add("§e" + id + " §7| §f" + amount + "x " + item + " §7| §e$"
                    + String.format("%.2f", price) + " §7| §f" + seller + " §7| §e" + hoursAgo + "h ago");
            count++;
            if (count >= 20) break;
        }
        if (count == 0) {
            lines.add("§7No active listings.");
        }
        return String.join("\n", lines);
    }

    public String myListings(Player player) {
        List<String> listings = dataManager.getMarketListingIds();
        List<String> mine = new ArrayList<>();
        for (String id : listings) {
            if (player.getUniqueId().toString().equals(dataManager.getMarketListing(id, "seller-uuid"))) {
                mine.add(id);
            }
        }
        if (mine.isEmpty()) {
            return "§7You have no active listings.";
        }
        List<String> lines = new ArrayList<>();
        lines.add("§6=== Your Market Listings ===");
        for (String id : mine) {
            String item = dataManager.getMarketListing(id, "item");
            int amount = dataManager.getMarketListingInt(id, "amount");
            double price = dataManager.getMarketListingDouble(id, "price");
            boolean sold = "true".equalsIgnoreCase(dataManager.getMarketListing(id, "sold"));
            lines.add("§e" + id + " §7| §f" + amount + "x " + item + " §7| §e$"
                    + String.format("%.2f", price) + " §7| §" + (sold ? "c" : "a")
                    + (sold ? "SOLD" : "ACTIVE"));
        }
        return String.join("\n", lines);
    }
}
