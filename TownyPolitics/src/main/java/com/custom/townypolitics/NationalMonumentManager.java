package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Town;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class NationalMonumentManager {

    public static final List<String> MONUMENT_TYPES = List.of(
        "STATUE_OF_LIBERTY",      // +10% immigration chance, +5 stability
        "WAR_MEMORIAL",           // +15% military damage, -5% upkeep
        "GRAND_UNIVERSITY",       // +20% election candidate quality, +10 stability
        "CENTRAL_BANK",           // +10% tax income, -5% deposit tax
        "SUPREME_COURT",          // +10% law effectiveness, -10% referendum cooldown
        "OLYMPIC_STADIUM",        // +15% mob drop rate, +5% crop growth
        "INTERNATIONAL_AIRPORT",  // +25% trade route volume, +10 stability
        "SPACE_PORT"              // +50% wonder contribution speed, +20 stability
    );

    public static final Map<String, Double> DEFAULT_COSTS = Map.of(
        "STATUE_OF_LIBERTY", 50000.0,
        "WAR_MEMORIAL", 75000.0,
        "GRAND_UNIVERSITY", 100000.0,
        "CENTRAL_BANK", 125000.0,
        "SUPREME_COURT", 75000.0,
        "OLYMPIC_STADIUM", 60000.0,
        "INTERNATIONAL_AIRPORT", 150000.0,
        "SPACE_PORT", 200000.0
    );

    public static final Map<String, String> MONUMENT_DESCRIPTIONS = Map.of(
        "STATUE_OF_LIBERTY", "Increases resident immigration chance by 10% and grants +5 stability.",
        "WAR_MEMORIAL", "Grants +15% military damage to all nation towns and reduces upkeep by 5%.",
        "GRAND_UNIVERSITY", "Improves election candidate quality by 20% and grants +10 stability.",
        "CENTRAL_BANK", "Increases tax income by 10% and reduces deposit tax by 5%.",
        "SUPREME_COURT", "Increases law effectiveness by 10% and reduces referendum cooldown by 10%.",
        "OLYMPIC_STADIUM", "Boosts mob drop rates by 15% and crop growth by 5%.",
        "INTERNATIONAL_AIRPORT", "Increases trade route volume by 25% and grants +10 stability.",
        "SPACE_PORT", "Accelerates World Wonder contributions by 50% and grants +20 stability."
    );

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    private boolean enabled;
    private Map<String, Double> costs;
    private Map<String, Boolean> enabledTypes;

    public NationalMonumentManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
        loadConfig();
    }

    private void loadConfig() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("national-monuments");
        if (section == null) {
            enabled = false;
            return;
        }
        enabled = section.getBoolean("enabled", false);
        if (!enabled) return;

        costs = new HashMap<>(DEFAULT_COSTS);
        if (section.isConfigurationSection("costs")) {
            for (String key : section.getConfigurationSection("costs").getKeys(false)) {
                costs.put(key, section.getDouble("costs." + key));
            }
        }

        enabledTypes = new HashMap<>();
        for (String type : MONUMENT_TYPES) {
            enabledTypes.put(type, section.getBoolean("types." + type, true));
        }
    }

    public String startMonument(Nation nation, String type, String location) {
        type = type.toUpperCase(java.util.Locale.ROOT);
        if (!MONUMENT_TYPES.contains(type)) {
            return "§cInvalid monument type. Use: §e" + String.join(", ", MONUMENT_TYPES);
        }
        if (!enabledTypes.getOrDefault(type, false)) {
            return "§cThis monument type is disabled in config.";
        }
        if (hasMonument(nation, type)) {
            return "§cYour nation already has a §e" + type + "§c.";
        }
        if (getMonumentCount(nation) >= 1) {
            return "§cYour nation can only have one national monument.";
        }

        Double cost = costs.get(type);
        if (cost == null) cost = 0.0;

        if (nation.getAccount() == null || nation.getAccount().getHoldingBalance() < cost) {
            return "§cNation treasury cannot afford §e$" + String.format("%.2f", cost) + "§c.";
        }

        String monumentId = "monument_" + nation.getName().toLowerCase() + "_" + type.toLowerCase();
        long now = System.currentTimeMillis();

        dataManager.saveNationalMonument(monumentId, nation.getUUID().toString(), type, location, now);
        nation.getAccount().withdraw(cost, "National Monument: " + type);

        chronicleManager.logEvent("Monument", nation.getName() + " constructed the §e" + type + "§a!");
        final String typeFinal = type;
        Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[Monument] §a" + nation.getName()
            + " §abuilt the §e" + typeFinal + "§a!")));

        return "§aStarted construction of §e" + type + " §a(cost §e$" + String.format("%.2f", cost) + "§a).";
    }

    public String removeMonument(Nation nation, String type) {
        type = type.toUpperCase(java.util.Locale.ROOT);
        String monumentId = "monument_" + nation.getName().toLowerCase() + "_" + type.toLowerCase();
        
        if (!dataManager.nationalMonumentExists(monumentId)) {
            return "§cMonument not found.";
        }
        
        String ownerUuid = dataManager.getNationalMonument(monumentId, "nation");
        if (!nation.getUUID().toString().equals(ownerUuid)) {
            return "§cYou can only remove your own nation's monuments.";
        }

        dataManager.removeNationalMonument(monumentId);

        chronicleManager.logEvent("Monument", nation.getName() + " demolished their §e" + type + "§a.");
        return "§aDemolished §e" + type + "§a.";
    }

    public String listMonuments(Nation nation) {
        List<String> ids = dataManager.getNationalMonumentsForNation(nation.getUUID().toString());
        if (ids.isEmpty()) {
            return "§7Your nation has no national monuments.";
        }

        List<String> lines = new ArrayList<>();
        lines.add("§6=== National Monuments: §e" + nation.getName() + " §6===");
        for (String id : ids) {
            String type = dataManager.getNationalMonument(id, "type");
            String location = dataManager.getNationalMonument(id, "location");
            long built = dataManager.getNationalMonumentLong(id, "built-at");
            lines.add("§e" + type + " §7| §f" + location + " §7| §fBuilt: §e" + new java.text.SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date(built)));
        }
        return String.join("\n", lines);
    }

    public String monumentInfo(Nation nation, String type) {
        type = type.toUpperCase(java.util.Locale.ROOT);
        String monumentId = "monument_" + nation.getName().toLowerCase() + "_" + type.toLowerCase();
        
        if (!dataManager.nationalMonumentExists(monumentId)) {
            return "§cYour nation does not have a §e" + type + "§c.";
        }
        
        String location = dataManager.getNationalMonument(monumentId, "location");
        long built = dataManager.getNationalMonumentLong(monumentId, "built-at");
        String desc = MONUMENT_DESCRIPTIONS.getOrDefault(type, "No description.");
        
        List<String> lines = new ArrayList<>();
        lines.add("§6=== Monument: §e" + type + " §6===");
        lines.add("§7Description: §f" + desc);
        lines.add("§7Location: §f" + location);
        lines.add("§7Built: §f" + new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm").format(new java.util.Date(built)));
        return String.join("\n", lines);
    }

    public boolean hasMonument(Nation nation, String type) {
        String monumentId = "monument_" + nation.getName().toLowerCase() + "_" + type.toLowerCase();
        return dataManager.nationalMonumentExists(monumentId);
    }

    public int getMonumentCount(Nation nation) {
        return dataManager.getNationalMonumentsForNation(nation.getUUID().toString()).size();
    }

    // Passive effect getters (used by other managers)
    public double getImmigrationBonus(Nation nation) {
        return hasMonument(nation, "STATUE_OF_LIBERTY") ? 0.10 : 0.0;
    }

    public double getMilitaryDamageBonus(Nation nation) {
        return hasMonument(nation, "WAR_MEMORIAL") ? 0.15 : 0.0;
    }

    public double getUpkeepReduction(Nation nation) {
        return hasMonument(nation, "WAR_MEMORIAL") ? 0.05 : 0.0;
    }

    public double getElectionQualityBonus(Nation nation) {
        return hasMonument(nation, "GRAND_UNIVERSITY") ? 0.20 : 0.0;
    }

    public double getStabilityBonus(Nation nation) {
        double bonus = 0.0;
        if (hasMonument(nation, "STATUE_OF_LIBERTY")) bonus += 5.0;
        if (hasMonument(nation, "GRAND_UNIVERSITY")) bonus += 10.0;
        if (hasMonument(nation, "INTERNATIONAL_AIRPORT")) bonus += 10.0;
        if (hasMonument(nation, "SPACE_PORT")) bonus += 20.0;
        return bonus;
    }

    public double getTaxIncomeBonus(Nation nation) {
        return hasMonument(nation, "CENTRAL_BANK") ? 0.10 : 0.0;
    }

    public double getDepositTaxReduction(Nation nation) {
        return hasMonument(nation, "CENTRAL_BANK") ? 0.05 : 0.0;
    }

    public double getLawEffectivenessBonus(Nation nation) {
        return hasMonument(nation, "SUPREME_COURT") ? 0.10 : 0.0;
    }

    public double getReferendumCooldownReduction(Nation nation) {
        return hasMonument(nation, "SUPREME_COURT") ? 0.10 : 0.0;
    }

    public double getMobDropBonus(Nation nation) {
        return hasMonument(nation, "OLYMPIC_STADIUM") ? 0.15 : 0.0;
    }

    public double getCropGrowthBonus(Nation nation) {
        return hasMonument(nation, "OLYMPIC_STADIUM") ? 0.05 : 0.0;
    }

    public double getTradeVolumeBonus(Nation nation) {
        return hasMonument(nation, "INTERNATIONAL_AIRPORT") ? 0.25 : 0.0;
    }

    public double getWonderContributionSpeedBonus(Nation nation) {
        return hasMonument(nation, "SPACE_PORT") ? 0.50 : 0.0;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void reload() {
        loadConfig();
    }
}
