package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Resident;
import com.palmergames.bukkit.towny.object.Town;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class TownManager {

    public static final List<String> COUNCIL_ROLES = List.of("SHERIFF", "TREASURER", "CLERK", "BUILDER");

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    public TownManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    public String appointCouncilMember(Player player, Town town, String role, UUID targetUuid) {
        role = role.toUpperCase(java.util.Locale.ROOT);
        if (!COUNCIL_ROLES.contains(role)) {
            return "§cInvalid council role. Use: §e" + String.join(", ", COUNCIL_ROLES);
        }
        Resident actor = TownyAPI.getInstance().getResident(player);
        if (actor == null || !actor.isMayor()) {
            return "§cOnly the Mayor can appoint council members.";
        }
        Resident target = TownyAPI.getInstance().getResident(targetUuid);
        if (target == null) return "§cUnknown resident.";
        if (!town.equals(target.getTownOrNull())) {
            return "§cThat resident is not in your town.";
        }
        dataManager.setTownCouncilRole(town.getUUID(), role, targetUuid);
        chronicleManager.logEvent("Town", town.getName() + " appointed §e" + target.getName()
                + "§a as §b" + role + "§a of the town council.");
        return "§aAppointed §e" + target.getName() + " §aas §b" + role + "§a of the town council.";
    }

    public String removeCouncilMember(Player player, Town town, String role) {
        role = role.toUpperCase(java.util.Locale.ROOT);
        if (!COUNCIL_ROLES.contains(role)) {
            return "§cInvalid council role.";
        }
        Resident actor = TownyAPI.getInstance().getResident(player);
        if (actor == null || !actor.isMayor()) {
            return "§cOnly the Mayor can remove council members.";
        }
        dataManager.setTownCouncilRole(town.getUUID(), role, null);
        chronicleManager.logEvent("Town", town.getName() + " removed §b" + role + "§a from the town council.");
        return "§aRemoved §b" + role + " §afrom the town council.";
    }

    public String councilStatus(Player player, Town town) {
        Map<String, UUID> council = dataManager.getTownCouncil(town.getUUID());
        List<String> lines = new ArrayList<>();
        lines.add("§6=== Town Council: §e" + town.getName() + " §6===");
        for (String role : COUNCIL_ROLES) {
            UUID uuid = council.get(role);
            Resident res = uuid != null ? TownyAPI.getInstance().getResident(uuid) : null;
            lines.add("§2" + role.replace("_", " ") + ": §f" + (res != null ? res.getName() : "None"));
        }
        lines.add("§2Treasury: §e$" + String.format("%.2f", getTownTreasury(town)));
        player.sendMessage(String.join("\n", lines));
        return null;
    }

    public double getTownTreasury(Town town) {
        // Use Towny's native town account as the treasury source of truth
        if (town.getAccount() != null) {
            return town.getAccount().getHoldingBalance();
        }
        return 0.0;
    }

    public String setBudget(Player player, Town town, String category, double allocated) {
        if (allocated < 0) return "§cBudget cannot be negative.";
        Resident actor = TownyAPI.getInstance().getResident(player);
        if (actor == null || !actor.isMayor()) {
            return "§cOnly the Mayor can set the town budget.";
        }
        if (!isCouncilMember(town, actor.getUUID(), "TREASURER") && !actor.isMayor()) {
            return "§cOnly the Mayor or Treasurer can manage the budget.";
        }
        double treasury = getTownTreasury(town);
        double totalAllocated = 0.0;
        for (String cat : List.of("INFRASTRUCTURE", "DEFENSE", "PUBLIC_WORKS", "EMERGENCY")) {
            if (!cat.equals(category)) {
                totalAllocated += dataManager.getTownBudgetAllocated(town.getUUID(), cat);
            }
        }
        totalAllocated += allocated;
        if (totalAllocated > treasury) {
            return "§cBudget allocation (§e$" + String.format("%.2f", totalAllocated)
                    + "§c) exceeds town treasury (§e$" + String.format("%.2f", treasury) + "§c).";
        }
        dataManager.setTownBudgetAllocated(town.getUUID(), category, allocated);
        chronicleManager.logEvent("Town", town.getName() + " allocated §e$" + String.format("%.2f", allocated)
                + " §ato §b" + category + "§a budget.");
        return "§aAllocated §e$" + String.format("%.2f", allocated) + " §ato §b" + category + "§a budget.";
    }

    public String budgetStatus(Player player, Town town) {
        List<String> lines = new ArrayList<>();
        lines.add("§6=== Town Budget: §e" + town.getName() + " §6===");
        lines.add("§2Treasury: §e$" + String.format("%.2f", getTownTreasury(town)));
        double totalAllocated = 0.0;
        for (String cat : List.of("INFRASTRUCTURE", "DEFENSE", "PUBLIC_WORKS", "EMERGENCY")) {
            double alloc = dataManager.getTownBudgetAllocated(town.getUUID(), cat);
            double spent = dataManager.getTownBudgetSpent(town.getUUID(), cat);
            totalAllocated += alloc;
            lines.add("§2" + cat + ": §e$" + String.format("%.2f", alloc) + " §7(§c$" + String.format("%.2f", spent) + " spent§7)");
        }
        lines.add("§2Total Allocated: §e$" + String.format("%.2f", totalAllocated));
        lines.add("§2Unallocated: §e$" + String.format("%.2f", getTownTreasury(town) - totalAllocated));
        player.sendMessage(String.join("\n", lines));
        return null;
    }

    public boolean isCouncilMember(Town town, UUID residentUuid, String... roles) {
        Map<String, UUID> council = dataManager.getTownCouncil(town.getUUID());
        for (String role : roles) {
            UUID uuid = council.get(role);
            if (uuid != null && uuid.equals(residentUuid)) return true;
        }
        return false;
    }

    public boolean canSpendBudget(Town town, UUID residentUuid, String category, double amount) {
        if (amount <= 0) return false;
        if (!isCouncilMember(town, residentUuid, "MAYOR", "TREASURER")) return false;
        double allocated = dataManager.getTownBudgetAllocated(town.getUUID(), category);
        double spent = dataManager.getTownBudgetSpent(town.getUUID(), category);
        return (allocated - spent) >= amount;
    }

    public void spendBudget(Town town, UUID residentUuid, String category, double amount) {
        if (canSpendBudget(town, residentUuid, category, amount)) {
            dataManager.addTownBudgetSpent(town.getUUID(), category, amount);
        }
    }
}
