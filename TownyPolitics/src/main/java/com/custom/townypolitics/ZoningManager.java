package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Town;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;

import java.util.*;
import java.util.stream.Collectors;

public class ZoningManager {

    public static final List<String> ZONE_TYPES = List.of(
            "RESIDENTIAL", "COMMERCIAL", "INDUSTRIAL", "AGRICULTURAL", "GOVERNMENT"
    );
    public static final List<String> RESTRICTION_TYPES = List.of(
            "BUILD_MATERIAL", "PLOT_USAGE", "MAX_HEIGHT", "MIN_LOT_SIZE"
    );

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    public ZoningManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    public String setZoningLaw(String townUuid, String zoneType, String restriction, String value) {
        zoneType = zoneType.toUpperCase(java.util.Locale.ROOT);
        restriction = restriction.toUpperCase(java.util.Locale.ROOT);
        if (!ZONE_TYPES.contains(zoneType)) {
            return "§cInvalid zone type. Use: §e" + String.join(", ", ZONE_TYPES);
        }
        if (!RESTRICTION_TYPES.contains(restriction)) {
            return "§cInvalid restriction. Use: §e" + String.join(", ", RESTRICTION_TYPES);
        }

        Town town = TownyAPI.getInstance().getTown(java.util.UUID.fromString(townUuid));
        if (town == null) {
            return "§cTown not found.";
        }

        dataManager.saveZoningLaw(townUuid, zoneType, restriction, value, town.getName(), System.currentTimeMillis());

        chronicleManager.logEvent("Zoning", town.getName() + " set zoning law: §e" + zoneType + " §7" + restriction
                + " = §f" + value + "§a.");
        return "§aSet zoning law for §e" + zoneType + " §ain town §f" + town.getName()
                + "§a: §e" + restriction + " = §f" + value + "§a.";
    }

    public String removeZoningLaw(String townUuid, String zoneType) {
        zoneType = zoneType.toUpperCase(java.util.Locale.ROOT);
        if (!ZONE_TYPES.contains(zoneType)) {
            return "§cInvalid zone type. Use: §e" + String.join(", ", ZONE_TYPES);
        }
        if (!dataManager.zoningLawExists(townUuid, zoneType)) {
            return "§cNo zoning law exists for §e" + zoneType + "§c in this town.";
        }

        Town town = TownyAPI.getInstance().getTown(java.util.UUID.fromString(townUuid));
        dataManager.removeZoningLaw(townUuid, zoneType);

        chronicleManager.logEvent("Zoning", (town != null ? town.getName() : townUuid)
                + " removed zoning law for §e" + zoneType + "§a.");
        return "§aRemoved zoning law for §e" + zoneType + "§a.";
    }

    public String listZoningLaws(String townUuid) {
        List<String> zoneTypes = dataManager.getZoningLawZoneTypes(townUuid);
        Town town = TownyAPI.getInstance().getTown(java.util.UUID.fromString(townUuid));
        String townName = town != null ? town.getName() : townUuid;

        if (zoneTypes.isEmpty()) {
            return "§7No zoning laws set for §e" + townName + "§7.";
        }

        List<String> lines = new ArrayList<>();
        lines.add("§6=== Zoning Laws: §e" + townName + " §6===");
        for (String zoneType : zoneTypes) {
            List<String> restrictions = List.of("BUILD_MATERIAL", "PLOT_USAGE", "MAX_HEIGHT", "MIN_LOT_SIZE");
            for (String restriction : restrictions) {
                String value = dataManager.getZoningLaw(townUuid, zoneType, restriction);
                if (value != null && !value.isBlank()) {
                    lines.add("§e" + zoneType + " §7| §f" + restriction + " = §a" + value);
                }
            }
        }
        return String.join("\n", lines);
    }

    public String getZoningLaw(String townUuid, String zoneType, String restriction) {
        zoneType = zoneType.toUpperCase(java.util.Locale.ROOT);
        restriction = restriction.toUpperCase(java.util.Locale.ROOT);
        if (!dataManager.zoningLawExists(townUuid, zoneType)) {
            return "§cNo zoning law for §e" + zoneType + "§c.";
        }
        String value = dataManager.getZoningLaw(townUuid, zoneType, restriction);
        if (value == null || value.isBlank()) {
            return "§cNo §e" + restriction + " §cset for §e" + zoneType + "§c.";
        }
        return "§6Zoning: §e" + zoneType + " §7" + restriction + " = §f" + value + "§6.";
    }

    public boolean hasZoningLaw(String townUuid, String zoneType) {
        return dataManager.zoningLawExists(townUuid, zoneType);
    }

    public String getZoningValue(String townUuid, String zoneType, String restriction) {
        zoneType = zoneType.toUpperCase(java.util.Locale.ROOT);
        restriction = restriction.toUpperCase(java.util.Locale.ROOT);
        return dataManager.getZoningLaw(townUuid, zoneType, restriction);
    }

    public List<String> getAllZoningLaws(String townUuid) {
        List<String> results = new ArrayList<>();
        List<String> zoneTypes = dataManager.getZoningLawZoneTypes(townUuid);
        List<String> restrictions = List.of("BUILD_MATERIAL", "PLOT_USAGE", "MAX_HEIGHT", "MIN_LOT_SIZE");
        for (String zoneType : zoneTypes) {
            for (String restriction : restrictions) {
                String value = dataManager.getZoningLaw(townUuid, zoneType, restriction);
                if (value != null && !value.isBlank()) {
                    results.add(zoneType + ":" + restriction + "=" + value);
                }
            }
        }
        return results;
    }
}
