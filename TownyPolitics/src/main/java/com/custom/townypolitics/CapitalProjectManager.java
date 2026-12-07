package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;

import java.util.*;
import java.util.stream.Collectors;

public class CapitalProjectManager {

    public static final Map<String, CapitalProjectDefinition> PROJECTS = new LinkedHashMap<>();
    static {
        PROJECTS.put("NATIONAL_BANK", new CapitalProjectDefinition(
                "National Bank", 75000.0,
                "§aNation treasury gains passive daily interest."));
        PROJECTS.put("WAR_ACADEMY", new CapitalProjectDefinition(
                "War Academy", 100000.0,
                "§cAll towns gain +5% SiegeWar/PvP military damage."));
        PROJECTS.put("GRAND_BAZAAR", new CapitalProjectDefinition(
                "Grand Bazaar", 125000.0,
                "§eTrade route volume increased by 20% for all towns."));
        PROJECTS.put("MONUMENT", new CapitalProjectDefinition(
                "Monument", 50000.0,
                "§fStability decay reduced by 25% for the nation."));
        PROJECTS.put("INTELLIGENCE_BUREAU", new CapitalProjectDefinition(
                "Intelligence Bureau", 90000.0,
                "§bSpy cooldown reduced by 30% for the nation."));
    }

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    public CapitalProjectManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    public String contributeToProject(Nation nation, String projectId, double amount) {
        projectId = projectId.toUpperCase(java.util.Locale.ROOT);
        if (!PROJECTS.containsKey(projectId)) {
            return "§cUnknown project. Use: §e" + String.join(", ", PROJECTS.keySet());
        }
        CapitalProjectDefinition def = PROJECTS.get(projectId);
        String nationUuid = nation.getUUID().toString();

        if (!dataManager.capitalProjectExists(nationUuid, projectId)) {
            dataManager.saveCapitalProject(nationUuid, projectId, def.name,
                    def.targetContribution, 0.0, "PLANNED", null);
        }

        String status = dataManager.getCapitalProject(nationUuid, projectId, "status");
        if ("COMPLETE".equalsIgnoreCase(status)) {
            return "§cThe " + def.name + " has already been completed.";
        }
        if (amount <= 0) return "§cContribution amount must be positive.";
        if (nation.getAccount() == null || nation.getAccount().getHoldingBalance() < amount) {
            return "§cNation treasury cannot afford §e$" + String.format("%.2f", amount) + "§c.";
        }

        double current = dataManager.getCapitalProjectDouble(nationUuid, projectId, "current-contribution");
        double newContribution = current + amount;
        dataManager.setCapitalProjectDouble(nationUuid, projectId, "current-contribution", newContribution);
        dataManager.addCapitalProjectContribution(nationUuid, projectId, nation.getUUID().toString(), amount);
        nation.getAccount().withdraw(amount, "Contribution to " + def.name);

        chronicleManager.logEvent("Capital", nation.getName() + " contributed §e$"
                + String.format("%.2f", amount) + " §ato " + def.name + ".");

        if (newContribution >= def.targetContribution) {
            completeProject(nationUuid, projectId, nation);
            return "§aContribution accepted! The " + def.name + " §ais now COMPLETE! "
                    + "§e" + nation.getName() + " §ais the builder!";
        }

        double remaining = def.targetContribution - newContribution;
        return "§aContributed §e$" + String.format("%.2f", amount) + " §ato " + def.name
                + " §a(§e$" + String.format("%.2f", remaining) + " §aremaining).";
    }

    private void completeProject(String nationUuid, String projectId, Nation nation) {
        CapitalProjectDefinition def = PROJECTS.get(projectId);
        dataManager.setCapitalProject(nationUuid, projectId, "status", "COMPLETE");
        dataManager.setCapitalProject(nationUuid, projectId, "builder", nation.getUUID().toString());
        dataManager.setCapitalProject(nationUuid, projectId, "completed-at", System.currentTimeMillis());

        chronicleManager.logEvent("Capital", "The " + def.name + " has been completed by "
                + nation.getName() + "! " + def.bonusDescription);
        Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[Capital] §aThe " + def.name
                + " §ahas been completed by §e" + nation.getName() + "§a! " + def.bonusDescription)));
    }

    public String projectStatus(String nationUuid, String projectId) {
        projectId = projectId.toUpperCase(java.util.Locale.ROOT);
        if (!PROJECTS.containsKey(projectId)) {
            return "§cUnknown project: §e" + projectId + "§c.";
        }
        CapitalProjectDefinition def = PROJECTS.get(projectId);
        if (!dataManager.capitalProjectExists(nationUuid, projectId)) {
            return "§cThe " + def.name + " has not been started yet.";
        }
        double current = dataManager.getCapitalProjectDouble(nationUuid, projectId, "current-contribution");
        String status = dataManager.getCapitalProject(nationUuid, projectId, "status");
        String builderUuid = dataManager.getCapitalProject(nationUuid, projectId, "builder");
        Nation builder = builderUuid != null ? TownyAPI.getInstance().getNation(java.util.UUID.fromString(builderUuid)) : null;

        List<String> lines = new ArrayList<>();
        lines.add("§6=== Capital Project: §e" + def.name + " §6===");
        lines.add("§2Status: §" + ("COMPLETE".equalsIgnoreCase(status) ? "a" : "e") + status);
        lines.add("§2Contribution: §e$" + String.format("%.2f", current) + " §7/ §e$"
                + String.format("%.2f", def.targetContribution));
        lines.add("§2Bonus: " + def.bonusDescription);
        if (builder != null) {
            lines.add("§2Builder: §f" + builder.getName());
        }
        return String.join("\n", lines);
    }

    public String listProjects(Nation nation) {
        String nationUuid = nation.getUUID().toString();
        List<String> lines = new ArrayList<>();
        lines.add("§6=== Capital Projects for §e" + nation.getName() + " §6===");
        for (Map.Entry<String, CapitalProjectDefinition> entry : PROJECTS.entrySet()) {
            String id = entry.getKey();
            CapitalProjectDefinition def = entry.getValue();
            if (!dataManager.capitalProjectExists(nationUuid, id)) {
                lines.add("§e" + id + " §7| §f" + def.name + " §7| §cNot started");
                continue;
            }
            double current = dataManager.getCapitalProjectDouble(nationUuid, id, "current-contribution");
            String status = dataManager.getCapitalProject(nationUuid, id, "status");
            lines.add("§e" + id + " §7| §f" + def.name + " §7| §"
                    + ("COMPLETE".equalsIgnoreCase(status) ? "a" : "e") + status
                    + " §7| §e$" + String.format("%.2f", current) + " / §e$"
                    + String.format("%.2f", def.targetContribution));
        }
        return String.join("\n", lines);
    }

    public double getTreasuryInterestBonus(String nationUuid) {
        if (!hasCompletedProject(nationUuid, "NATIONAL_BANK")) return 0.0;
        return 0.02; // 2% daily interest
    }

    public double getMilitaryDamageBonus(String nationUuid) {
        if (!hasCompletedProject(nationUuid, "WAR_ACADEMY")) return 0.0;
        return 0.05; // 5%
    }

    public double getTradeVolumeBonus(String nationUuid) {
        if (!hasCompletedProject(nationUuid, "GRAND_BAZAAR")) return 0.0;
        return 0.20; // 20%
    }

    public double getStabilityDecayReduction(String nationUuid) {
        if (!hasCompletedProject(nationUuid, "MONUMENT")) return 0.0;
        return 0.25; // 25%
    }

    public double getSpyCooldownReduction(String nationUuid) {
        if (!hasCompletedProject(nationUuid, "INTELLIGENCE_BUREAU")) return 0.0;
        return 0.30; // 30%
    }

    private boolean hasCompletedProject(String nationUuid, String projectId) {
        if (!dataManager.capitalProjectExists(nationUuid, projectId)) return false;
        return "COMPLETE".equalsIgnoreCase(dataManager.getCapitalProject(nationUuid, projectId, "status"));
    }

    public static class CapitalProjectDefinition {
        final String name;
        final double targetContribution;
        final String bonusDescription;

        CapitalProjectDefinition(String name, double targetContribution, String bonusDescription) {
            this.name = name;
            this.targetContribution = targetContribution;
            this.bonusDescription = bonusDescription;
        }
    }
}
