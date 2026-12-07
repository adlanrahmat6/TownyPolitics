package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Town;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class SiegeWarBridge implements Listener {

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final StabilityManager stabilityManager;
    private final ChronicleManager chronicleManager;
    private final Plugin siegeWar;

    private boolean enabled;
    private double attackerStabilityBonus;
    private double defenderStabilityPenalty;
    private double attackerStabilityPenalty;
    private double defenderStabilityBonus;
    private boolean logSiegeEvents;

    private final Map<String, SiegeInfo> activeSieges = new ConcurrentHashMap<>();

    public SiegeWarBridge(TownyPolitics plugin, DataManager dataManager,
                          StabilityManager stabilityManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.stabilityManager = stabilityManager;
        this.chronicleManager = chronicleManager;
        this.siegeWar = Bukkit.getPluginManager().getPlugin("SiegeWar");

        loadConfig();
        if (enabled && siegeWar != null && siegeWar.isEnabled()) {
            plugin.getServer().getPluginManager().registerEvents(this, plugin);
            plugin.getLogger().info("SiegeWar bridge initialized.");
        } else if (enabled && (siegeWar == null || !siegeWar.isEnabled())) {
            plugin.getLogger().warning("SiegeWar bridge enabled but SiegeWar not found or not enabled!");
        }
    }

    private void loadConfig() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("siewar");
        if (section == null) {
            enabled = false;
            return;
        }
        enabled = section.getBoolean("enabled", false);
        if (!enabled) return;

        attackerStabilityBonus = section.getDouble("attacker-win-bonus", 5.0);
        defenderStabilityPenalty = section.getDouble("defender-loss-penalty", -10.0);
        attackerStabilityPenalty = section.getDouble("attacker-loss-penalty", -5.0);
        defenderStabilityBonus = section.getDouble("defender-win-bonus", 5.0);
        logSiegeEvents = section.getBoolean("log-events", true);
    }

    @EventHandler
    public void onSiegeStart(Object event) {
        if (!enabled || siegeWar == null || !siegeWar.isEnabled()) return;
        
        try {
            // Try to extract siege info via reflection
            Class<?> siegeEventClass = Class.forName("com.gmail.goosius.siegewar.events.SiegeStartEvent");
            if (!siegeEventClass.isInstance(event)) return;
            
            Object siege = siegeEventClass.getMethod("getSiege").invoke(event);
            if (siege == null) return;
            
            Object attackerTown = siege.getClass().getMethod("getAttackerTown").invoke(siege);
            Object defenderTown = siege.getClass().getMethod("getDefenderTown").invoke(siege);
            
            if (attackerTown == null || defenderTown == null) return;
            
            String attackerName = (String) attackerTown.getClass().getMethod("getName").invoke(attackerTown);
            String defenderName = (String) defenderTown.getClass().getMethod("getName").invoke(defenderTown);
            
            Nation attackerNation = getNationFromTown(attackerName);
            Nation defenderNation = getNationFromTown(defenderName);
            
            String siegeId = attackerName + "_" + defenderName + "_" + System.currentTimeMillis();
            activeSieges.put(siegeId, new SiegeInfo(siegeId, attackerNation, defenderNation, System.currentTimeMillis()));
            
            if (logSiegeEvents && attackerNation != null && defenderNation != null) {
                String msg = "Siege started: " + attackerNation.getName() + " (" + attackerName + ") vs " 
                    + defenderNation.getName() + " (" + defenderName + ")";
                chronicleManager.logEvent("SiegeWar", msg);
                Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[SiegeWar] §c" + msg)));
            }
        } catch (Exception e) {
            plugin.getLogger().log(Level.FINE, "SiegeWar bridge: failed to process siege start", e);
        }
    }

    @EventHandler
    public void onSiegeEnd(Object event) {
        if (!enabled || siegeWar == null || !siegeWar.isEnabled()) return;
        
        try {
            Class<?> siegeEventClass = Class.forName("com.gmail.goosius.siegewar.events.SiegeEndEvent");
            if (!siegeEventClass.isInstance(event)) return;
            
            Object siege = siegeEventClass.getMethod("getSiege").invoke(event);
            if (siege == null) return;
            
            Object attackerTown = siege.getClass().getMethod("getAttackerTown").invoke(siege);
            Object defenderTown = siege.getClass().getMethod("getDefenderTown").invoke(siege);
            Object winner = siege.getClass().getMethod("getWinner").invoke(siege);
            
            if (attackerTown == null || defenderTown == null || winner == null) return;
            
            String attackerName = (String) attackerTown.getClass().getMethod("getName").invoke(attackerTown);
            String defenderName = (String) defenderTown.getClass().getMethod("getName").invoke(defenderTown);
            String winnerName = (String) winner.getClass().getMethod("getName").invoke(winner);
            
            Nation attackerNation = getNationFromTown(attackerName);
            Nation defenderNation = getNationFromTown(defenderName);
            
            if (attackerNation != null && defenderNation != null) {
                boolean attackerWon = winnerName.equals(attackerName);
                
                if (attackerWon) {
                    dataManager.addNationStabilityModifier(attackerNation.getUUID().toString(), attackerStabilityBonus);
                    dataManager.addNationStabilityModifier(defenderNation.getUUID().toString(), defenderStabilityPenalty);
                } else {
                    dataManager.addNationStabilityModifier(attackerNation.getUUID().toString(), attackerStabilityPenalty);
                    dataManager.addNationStabilityModifier(defenderNation.getUUID().toString(), defenderStabilityBonus);
                }
                
                if (logSiegeEvents) {
                    String winnerNation = attackerWon ? attackerNation.getName() : defenderNation.getName();
                    String loserNation = attackerWon ? defenderNation.getName() : attackerNation.getName();
                    String msg = "Siege ended: " + winnerNation + " defeated " + loserNation;
                    chronicleManager.logEvent("SiegeWar", msg);
                    Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[SiegeWar] §a" + msg)));
                }
            }
            
            // Clean up
            String key = attackerName + "_" + defenderName;
            activeSieges.entrySet().removeIf(e -> e.getKey().startsWith(key));
        } catch (Exception e) {
            plugin.getLogger().log(Level.FINE, "SiegeWar bridge: failed to process siege end", e);
        }
    }

    private Nation getNationFromTown(String townName) {
        Town town = TownyAPI.getInstance().getTown(townName);
        return town != null ? town.getNationOrNull() : null;
    }

    public boolean isEnabled() {
        return enabled && siegeWar != null && siegeWar.isEnabled();
    }

    public void reload() {
        loadConfig();
    }

    private static class SiegeInfo {
        final String id;
        final Nation attacker;
        final Nation defender;
        final long startTime;

        SiegeInfo(String id, Nation attacker, Nation defender, long startTime) {
            this.id = id;
            this.attacker = attacker;
            this.defender = defender;
            this.startTime = startTime;
        }
    }
}
