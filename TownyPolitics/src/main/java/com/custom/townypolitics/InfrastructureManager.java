package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;

import java.util.*;
import java.util.stream.Collectors;

public class InfrastructureManager {

    public static final List<String> INFRA_TYPES = List.of("RAILWAY", "ROAD", "BRIDGE");
    public static final Map<String, Double> INFRA_COSTS = Map.of(
            "RAILWAY", 50000.0,
            "ROAD", 10000.0,
            "BRIDGE", 25000.0
    );

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    public InfrastructureManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    public String buildInfrastructure(Nation nation, String type, String infraId, String name) {
        type = type.toUpperCase(java.util.Locale.ROOT);
        if (!INFRA_TYPES.contains(type)) {
            return "§cInvalid type. Use: §e" + String.join(", ", INFRA_TYPES);
        }
        if (infraId == null || infraId.isBlank() || !infraId.matches("^[a-z0-9_]+$")) {
            return "§cInvalid ID. Use lowercase letters, numbers, and underscores.";
        }
        if (dataManager.infrastructureExists(type, infraId)) {
            return "§cInfrastructure §e" + type + ":" + infraId + " §calready exists.";
        }
        double cost = INFRA_COSTS.get(type);
        if (nation.getAccount() == null || nation.getAccount().getHoldingBalance() < cost) {
            return "§cNation treasury cannot afford §e$" + String.format("%.2f", cost) + "§c.";
        }

        dataManager.saveInfrastructure(type, infraId, name, nation.getUUID().toString(), "ACTIVE", cost);
        nation.getAccount().withdraw(cost, "Build infrastructure: " + name);

        chronicleManager.logEvent("Infrastructure", nation.getName() + " built " + type.toLowerCase()
                + " §e" + name + "§a (" + infraId + ").");
        String displayType = type;
        String displayName = name;
        String displayNation = nation.getName();
        Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[Infrastructure] §a" + displayNation
                + " §abuilt " + displayType + " §e" + displayName + "§a!")));

        return "§aBuilt " + type + " §e" + name + " §a(ID: §e" + infraId + "§a, cost §e$"
                + String.format("%.2f", cost) + "§a).";
    }

    public String demolishInfrastructure(String type, String infraId, Nation nation) {
        type = type.toUpperCase(java.util.Locale.ROOT);
        if (!dataManager.infrastructureExists(type, infraId)) {
            return "§cInfrastructure not found.";
        }
        String builder = dataManager.getInfrastructure(type, infraId, "builder");
        if (!nation.getUUID().toString().equals(builder)) {
            return "§cOnly the building nation can demolish this infrastructure.";
        }
        dataManager.setInfrastructure(type, infraId, "status", "DEMOLISHED");
        chronicleManager.logEvent("Infrastructure", nation.getName() + " demolished " + type.toLowerCase()
                + " §e" + infraId + "§a.");
        return "§a" + type + " §e" + infraId + " §ahas been demolished.";
    }

    public String listInfrastructure(Nation nation) {
        List<String> lines = new ArrayList<>();
        lines.add("§6=== Infrastructure ===");
        boolean any = false;
        for (String type : INFRA_TYPES) {
            for (String id : dataManager.getInfrastructureIds(type)) {
                String builderUuid = dataManager.getInfrastructure(type, id, "builder");
                if (!nation.getUUID().toString().equals(builderUuid)) continue;
                String name = dataManager.getInfrastructure(type, id, "name");
                String status = dataManager.getInfrastructure(type, id, "status");
                double cost = dataManager.getInfrastructureDouble(type, id, "cost");
                lines.add("§e" + type + ":" + id + " §7| §f" + name + " §7| §"
                        + ("ACTIVE".equalsIgnoreCase(status) ? "a" : "c") + status
                        + " §7| §e$" + String.format("%.2f", cost));
                any = true;
            }
        }
        if (!any) {
            lines.add("§7No infrastructure built by " + nation.getName() + ".");
        }
        return String.join("\n", lines);
    }

    public String infrastructureStatus(String type, String infraId) {
        type = type.toUpperCase(java.util.Locale.ROOT);
        if (!dataManager.infrastructureExists(type, infraId)) {
            return "§cInfrastructure not found.";
        }
        String name = dataManager.getInfrastructure(type, infraId, "name");
        String builderUuid = dataManager.getInfrastructure(type, infraId, "builder");
        String status = dataManager.getInfrastructure(type, infraId, "status");
        double cost = dataManager.getInfrastructureDouble(type, infraId, "cost");
        Nation builder = TownyAPI.getInstance().getNation(java.util.UUID.fromString(builderUuid));

        List<String> lines = new ArrayList<>();
        lines.add("§6=== " + type + ": §e" + name + " §6===");
        lines.add("§2ID: §f" + infraId);
        lines.add("§2Status: §" + ("ACTIVE".equalsIgnoreCase(status) ? "a" : "c") + status);
        lines.add("§2Builder: §f" + (builder != null ? builder.getName() : builderUuid));
        lines.add("§2Cost: §e$" + String.format("%.2f", cost));
        return String.join("\n", lines);
    }

    public double getTradeRouteBonus(String type) {
        // Active infrastructure gives trade route bonuses
        return switch (type) {
            case "RAILWAY" -> 0.15;
            case "ROAD" -> 0.05;
            case "BRIDGE" -> 0.10;
            default -> 0.0;
        };
    }
}
