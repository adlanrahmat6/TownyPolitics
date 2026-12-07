package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;

import java.util.*;
import java.util.stream.Collectors;

public class WorldWonderManager {

    public static final Map<String, WonderDefinition> WONDERS = new LinkedHashMap<>();
    static {
        WONDERS.put("GREAT_LIBRARY", new WonderDefinition(
                "Great Library", 50000.0,
                "§aAll nations gain +5 stability bonus."));
        WONDERS.put("COLOSSUS", new WonderDefinition(
                "Colossus", 75000.0,
                "§cAll nations gain +10% military damage bonus."));
        WONDERS.put("INTERNET", new WonderDefinition(
                "Internet", 100000.0,
                "§eAll nations gain +25% trade route volume bonus."));
        WONDERS.put("SPACE_ELEVATOR", new WonderDefinition(
                "Space Elevator", 150000.0,
                "§bAll nations gain 25% faster election cycles."));
    }

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    public WorldWonderManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    public void initializeWonders() {
        for (Map.Entry<String, WonderDefinition> entry : WONDERS.entrySet()) {
            String id = entry.getKey();
            if (!dataManager.worldWonderExists(id)) {
                dataManager.saveWorldWonder(id, entry.getValue().name,
                        entry.getValue().targetContribution, 0.0, "PLANNED", null);
            }
        }
    }

    public String contributeToWonder(Nation nation, String wonderId, double amount) {
        wonderId = wonderId.toUpperCase(java.util.Locale.ROOT);
        if (!WONDERS.containsKey(wonderId)) {
            return "§cUnknown wonder: §e" + wonderId + "§c.";
        }
        WonderDefinition def = WONDERS.get(wonderId);
        if (!dataManager.worldWonderExists(wonderId)) {
            dataManager.saveWorldWonder(wonderId, def.name, def.targetContribution, 0.0, "PLANNED", null);
        }
        String status = dataManager.getWorldWonder(wonderId, "status");
        if ("COMPLETE".equalsIgnoreCase(status)) {
            return "§cThe " + def.name + " has already been completed.";
        }
        if (amount <= 0) return "§cContribution amount must be positive.";
        if (nation.getAccount() == null || nation.getAccount().getHoldingBalance() < amount) {
            return "§cNation treasury cannot afford §e$" + String.format("%.2f", amount) + "§c.";
        }

        double current = Double.parseDouble(dataManager.getWorldWonder(wonderId, "current-contribution"));
        double newContribution = current + amount;
        dataManager.setWorldWonder(wonderId, "current-contribution", newContribution);
        dataManager.addWorldWonderContribution(wonderId, nation.getUUID(), amount);
        nation.getAccount().withdraw(amount, "Contribution to " + def.name);

        chronicleManager.logEvent("Wonder", nation.getName() + " contributed §e$"
                + String.format("%.2f", amount) + " §ato " + def.name + ".");

        if (newContribution >= def.targetContribution) {
            completeWonder(wonderId, nation);
            return "§aContribution accepted! The " + def.name + " §ais now COMPLETE! "
                    + "§e" + nation.getName() + " §ais the builder!";
        }

        double remaining = def.targetContribution - newContribution;
        return "§aContributed §e$" + String.format("%.2f", amount) + " §ato " + def.name
                + " §a(§e$" + String.format("%.2f", remaining) + " §aremaining).";
    }

    private void completeWonder(String wonderId, Nation builderNation) {
        WonderDefinition def = WONDERS.get(wonderId);
        dataManager.setWorldWonder(wonderId, "status", "COMPLETE");
        dataManager.setWorldWonder(wonderId, "builder-nation", builderNation.getUUID().toString());
        dataManager.setWorldWonder(wonderId, "completed-at", System.currentTimeMillis());

        chronicleManager.logEvent("Wonder", "The " + def.name + " has been completed by "
                + builderNation.getName() + "! " + def.bonusDescription);
        Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[Wonder] §aThe " + def.name + " §ahas been completed by "
                + "§e" + builderNation.getName() + "§a! " + def.bonusDescription)));
    }

    public String wonderStatus(String wonderId) {
        wonderId = wonderId.toUpperCase(java.util.Locale.ROOT);
        if (!WONDERS.containsKey(wonderId)) {
            return "§cUnknown wonder: §e" + wonderId + "§c.";
        }
        WonderDefinition def = WONDERS.get(wonderId);
        if (!dataManager.worldWonderExists(wonderId)) {
            return "§cThe " + def.name + " has not been started yet.";
        }
        double current = Double.parseDouble(dataManager.getWorldWonder(wonderId, "current-contribution"));
        String status = dataManager.getWorldWonder(wonderId, "status");
        String builderId = dataManager.getWorldWonder(wonderId, "builder-nation");
        Nation builder = builderId != null ? TownyAPI.getInstance().getNation(UUID.fromString(builderId)) : null;

        List<String> lines = new ArrayList<>();
        lines.add("§6=== Wonder: §e" + def.name + " §6===");
        lines.add("§2Status: §" + ("COMPLETE".equalsIgnoreCase(status) ? "a" : "e") + status);
        lines.add("§2Contribution: §e$" + String.format("%.2f", current) + " §7/ §e$"
                + String.format("%.2f", def.targetContribution));
        lines.add("§2Bonus: " + def.bonusDescription);
        if (builder != null) {
            lines.add("§2Builder: §f" + builder.getName());
        }
        return String.join("\n", lines);
    }

    public String listWonders() {
        List<String> lines = new ArrayList<>();
        lines.add("§6=== World Wonders ===");
        for (Map.Entry<String, WonderDefinition> entry : WONDERS.entrySet()) {
            String id = entry.getKey();
            WonderDefinition def = entry.getValue();
            if (!dataManager.worldWonderExists(id)) {
                lines.add("§e" + id + " §7| §f" + def.name + " §7| §cNot started");
                continue;
            }
            double current = Double.parseDouble(dataManager.getWorldWonder(id, "current-contribution"));
            String status = dataManager.getWorldWonder(id, "status");
            lines.add("§e" + id + " §7| §f" + def.name + " §7| §"
                    + ("COMPLETE".equalsIgnoreCase(status) ? "a" : "e") + status
                    + " §7| §e$" + String.format("%.2f", current) + " / §e$"
                    + String.format("%.2f", def.targetContribution));
        }
        return String.join("\n", lines);
    }

    public double getStabilityBonus() {
        double bonus = 0.0;
        if (isWonderComplete("GREAT_LIBRARY")) bonus += 5.0;
        return bonus;
    }

    public double getMilitaryDamageBonus() {
        double bonus = 0.0;
        if (isWonderComplete("COLOSSUS")) bonus += 0.10; // 10%
        return bonus;
    }

    public double getTradeVolumeBonus() {
        double bonus = 0.0;
        if (isWonderComplete("INTERNET")) bonus += 0.25; // 25%
        return bonus;
    }

    public double getElectionIntervalReduction() {
        double reduction = 0.0;
        if (isWonderComplete("SPACE_ELEVATOR")) reduction += 0.25; // 25% faster
        return reduction;
    }

    private boolean isWonderComplete(String wonderId) {
        if (!dataManager.worldWonderExists(wonderId)) return false;
        return "COMPLETE".equalsIgnoreCase(dataManager.getWorldWonder(wonderId, "status"));
    }

    public static class WonderDefinition {
        final String name;
        final double targetContribution;
        final String bonusDescription;

        WonderDefinition(String name, double targetContribution, String bonusDescription) {
            this.name = name;
            this.targetContribution = targetContribution;
            this.bonusDescription = bonusDescription;
        }
    }
}
