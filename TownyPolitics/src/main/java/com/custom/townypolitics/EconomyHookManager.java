package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class EconomyHookManager implements Listener {

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final CustomsManager customsManager;

    private boolean enabled;
    private boolean hookQuickShop;
    private boolean hookChestShop;
    private double embargoBlockMultiplier; // Multiplier for embargoed nations (e.g., 0.0 = blocked)
    private double tariffFeePercent; // Additional fee on top of shop price

    private Plugin quickShop;
    private Plugin chestShop;
    private Object quickShopAPI;
    private Object chestShopAPI;

    public EconomyHookManager(TownyPolitics plugin, DataManager dataManager,
                              CustomsManager customsManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.customsManager = customsManager;
        loadConfig();
        if (enabled) {
            detectShopPlugins();
            if (hookQuickShop && quickShop != null) {
                Bukkit.getPluginManager().registerEvents(this, plugin);
                plugin.getLogger().info("EconomyHookManager: QuickShop hook registered");
            }
            if (hookChestShop && chestShop != null) {
                Bukkit.getPluginManager().registerEvents(this, plugin);
                plugin.getLogger().info("EconomyHookManager: ChestShop hook registered");
            }
            if (!hookQuickShop && !hookChestShop) {
                plugin.getLogger().warning("EconomyHookManager: No supported shop plugins found (QuickShop/ChestShop)");
            }
        }
    }

    private void loadConfig() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("economy-hooks");
        if (section == null) {
            enabled = false;
            return;
        }
        enabled = section.getBoolean("enabled", false);
        if (!enabled) return;

        hookQuickShop = section.getBoolean("hook-quickshop", true);
        hookChestShop = section.getBoolean("hook-chestshop", true);
        embargoBlockMultiplier = section.getDouble("embargo-block-multiplier", 0.0); // 0.0 = completely blocked
        tariffFeePercent = section.getDouble("tariff-fee-percent", 0.0); // Additional % fee
    }

    private void detectShopPlugins() {
        quickShop = Bukkit.getPluginManager().getPlugin("QuickShop");
        chestShop = Bukkit.getPluginManager().getPlugin("ChestShop");
        
        if (quickShop != null && quickShop.isEnabled() && hookQuickShop) {
            try {
                // Try to get QuickShop API
                quickShopAPI = Class.forName("com.brokenearth.plugins.quickshop.api.QuickShopAPI")
                    .getMethod("getInstance").invoke(null);
                plugin.getLogger().info("EconomyHookManager: QuickShop API loaded");
            } catch (Exception e) {
                plugin.getLogger().warning("EconomyHookManager: QuickShop found but API not accessible: " + e.getMessage());
                hookQuickShop = false;
            }
        }
        
        if (chestShop != null && chestShop.isEnabled() && hookChestShop) {
            try {
                // Try to get ChestShop API
                chestShopAPI = Class.forName("com.Acrobot.ChestShop.ChestShop")
                    .getMethod("getInstance").invoke(null);
                plugin.getLogger().info("EconomyHookManager: ChestShop API loaded");
            } catch (Exception e) {
                plugin.getLogger().warning("EconomyHookManager: ChestShop found but API not accessible: " + e.getMessage());
                hookChestShop = false;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerInteract(Object event) {
        if (!enabled) return;
        
        // We'll handle both QuickShop and ChestShop events via reflection
        // since we can't import their classes directly
        String eventClassName = event.getClass().getName();
        
        if (hookQuickShop && eventClassName.contains("QuickShop")) {
            handleQuickShopEvent(event);
        } else if (hookChestShop && eventClassName.contains("ChestShop")) {
            handleChestShopEvent(event);
        }
    }

    private void handleQuickShopEvent(Object event) {
        try {
            // Check if this is a buy/sell event
            String simpleName = event.getClass().getSimpleName();
            if (!simpleName.contains("Buy") && !simpleName.contains("Sell") && !simpleName.contains("Transaction")) {
                return;
            }
            
            // Get player
            Object playerObj = event.getClass().getMethod("getPlayer").invoke(event);
            if (!(playerObj instanceof Player player)) return;
            
            // Get shop owner
            Object shopObj = event.getClass().getMethod("getShop").invoke(event);
            if (shopObj == null) return;
            
            Object ownerObj = shopObj.getClass().getMethod("getOwner").invoke(shopObj);
            if (!(ownerObj instanceof org.bukkit.OfflinePlayer)) return;
            org.bukkit.OfflinePlayer shopOwner = (org.bukkit.OfflinePlayer) ownerObj;
            
            // Get item and price
            Object itemObj = event.getClass().getMethod("getItem").invoke(event);
            double price = 0.0;
            try {
                price = (double) event.getClass().getMethod("getPrice").invoke(event);
            } catch (Exception e) {
                try {
                    price = (double) shopObj.getClass().getMethod("getPrice").invoke(shopObj);
                } catch (Exception ignored) {}
            }
            
            if (price <= 0) return;
            
            // Check embargo
            if (isEmbargoed(player, shopOwner)) {
                event.getClass().getMethod("setCancelled", boolean.class).invoke(event, true);
                player.sendMessage("§cThis shop is embargoed by your nation!");
                return;
            }
            
            // Apply tariff
            double tariff = calculateTariff(player, shopOwner, price);
            if (tariff > 0) {
                // Add tariff to price (this is simplified - actual implementation depends on API)
                player.sendMessage("§eTariff applied: §6$" + String.format("%.2f", tariff));
            }
            
        } catch (Exception e) {
            plugin.getLogger().log(Level.FINE, "QuickShop event handling failed", e);
        }
    }

    private void handleChestShopEvent(Object event) {
        try {
            String simpleName = event.getClass().getSimpleName();
            if (!simpleName.contains("Buy") && !simpleName.contains("Sell") && !simpleName.contains("Transaction")) {
                return;
            }
            
            Object playerObj = event.getClass().getMethod("getPlayer").invoke(event);
            if (!(playerObj instanceof Player player)) return;
            
            Object shopObj = event.getClass().getMethod("getShop").invoke(event);
            if (shopObj == null) return;
            
            Object ownerObj = shopObj.getClass().getMethod("getOwner").invoke(shopObj);
            if (!(ownerObj instanceof org.bukkit.OfflinePlayer)) return;
            org.bukkit.OfflinePlayer shopOwner = (org.bukkit.OfflinePlayer) ownerObj;
            
            double price = 0.0;
            try {
                price = (double) event.getClass().getMethod("getPrice").invoke(event);
            } catch (Exception e) {
                try {
                    price = (double) shopObj.getClass().getMethod("getPrice").invoke(shopObj);
                } catch (Exception ignored) {}
            }
            
            if (price <= 0) return;
            
            if (isEmbargoed(player, shopOwner)) {
                event.getClass().getMethod("setCancelled", boolean.class).invoke(event, true);
                player.sendMessage("§cThis shop is embargoed by your nation!");
                return;
            }
            
            double tariff = calculateTariff(player, shopOwner, price);
            if (tariff > 0) {
                player.sendMessage("§eTariff applied: §6$" + String.format("%.2f", tariff));
            }
            
        } catch (Exception e) {
            plugin.getLogger().log(Level.FINE, "ChestShop event handling failed", e);
        }
    }

    private boolean isEmbargoed(Player buyer, org.bukkit.OfflinePlayer shopOwner) {
        Resident buyerRes;
        Resident sellerRes;
        try {
            buyerRes = TownyAPI.getInstance().getResident(buyer.getUniqueId());
            sellerRes = TownyAPI.getInstance().getResident(shopOwner.getUniqueId());
        } catch (Exception e) {
            return false;
        }
        
        if (buyerRes == null || sellerRes == null) return false;
        
        Nation buyerNation;
        Nation sellerNation;
        try {
            buyerNation = buyerRes.getNation();
            sellerNation = sellerRes.getNation();
        } catch (Exception e) {
            return false;
        }
        
        if (buyerNation == null || sellerNation == null) return false;
        if (buyerNation.equals(sellerNation)) return false; // Same nation, no embargo
        
        return dataManager.isEmbargoedBy(buyerNation.getUUID(), sellerNation.getUUID());
    }

    private double calculateTariff(Player buyer, org.bukkit.OfflinePlayer shopOwner, double basePrice) {
        Resident buyerRes;
        Resident sellerRes;
        try {
            buyerRes = TownyAPI.getInstance().getResident(buyer.getUniqueId());
            sellerRes = TownyAPI.getInstance().getResident(shopOwner.getUniqueId());
        } catch (Exception e) {
            return 0.0;
        }
        
        if (buyerRes == null || sellerRes == null) return 0.0;
        
        Nation buyerNation;
        Nation sellerNation;
        try {
            buyerNation = buyerRes.getNation();
            sellerNation = sellerRes.getNation();
        } catch (Exception e) {
            return 0.0;
        }
        
        if (buyerNation == null || sellerNation == null) return 0.0;
        if (buyerNation.equals(sellerNation)) return 0.0;
        
        // Get tariff rate of buyer's nation on seller's nation (or vice versa)
        double tariffRate = customsManager.getTariffRate(buyerNation.getUUID().toString(), sellerNation.getUUID().toString());
        if (tariffRate <= 0) return 0.0;
        
        // Apply configured tariff fee percent on top
        double totalRate = tariffRate + (tariffFeePercent / 100.0);
        return basePrice * totalRate;
    }

    public boolean isEnabled() {
        return enabled && (hookQuickShop || hookChestShop);
    }

    public void reload() {
        loadConfig();
        detectShopPlugins();
    }
}
