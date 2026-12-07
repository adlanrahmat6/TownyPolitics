package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class ScandalManager {

    public static final List<String> SCANDAL_TYPES = List.of(
            "CORRUPTION", "ELECTION_FRAUD", "EMBEZZLEMENT", "ABUSE_OF_POWER"
    );
    public static final List<String> SCANDAL_STATUSES = List.of("ACTIVE", "EXPOSED", "SUPPRESSED");

    public static final int INVESTIGATE_COST = 10000;
    public static final int SUPPRESS_COST = 20000;
    public static final long SCANDAL_DURATION_MS = 7L * 24 * 60 * 60 * 1000; // 7 days

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;
    private final SpyManager spyManager;

    public ScandalManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager,
                          SpyManager spyManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
        this.spyManager = spyManager;
    }

    public String investigate(Nation nation, String targetNationName, String scandalType) {
        String typeUpper = scandalType.toUpperCase(java.util.Locale.ROOT);
        if (!SCANDAL_TYPES.contains(typeUpper)) {
            return "§cInvalid scandal type. Use: §e" + String.join(", ", SCANDAL_TYPES);
        }
        Nation target = TownyAPI.getInstance().getNation(targetNationName);
        if (target == null) {
            return "§cTarget nation not found: §e" + targetNationName + "§c.";
        }
        if (target.equals(nation)) {
            return "§cCannot investigate your own nation.";
        }
        if (nation.getAccount() == null || nation.getAccount().getHoldingBalance() < INVESTIGATE_COST) {
            return "§cNation treasury cannot afford §e$" + INVESTIGATE_COST + "§c investigation cost.";
        }

        // Success chance based on spy rank and target stability
        double baseChance = 0.40;
        boolean hasMasterSpy = false;
        List<String> spyIds = dataManager.getSpiesForNation(nation.getUUID().toString());
        for (String spyId : spyIds) {
            String rank = dataManager.getSpy(spyId, "rank");
            String status = dataManager.getSpy(spyId, "status");
            if ("MASTER".equalsIgnoreCase(rank) && "ACTIVE".equalsIgnoreCase(status)) {
                hasMasterSpy = true;
                break;
            }
        }
        if (hasMasterSpy) baseChance += 0.30;

        double targetStability = getTargetStability(target);
        if (targetStability < 50) baseChance += 0.20; // Unstable nations easier to investigate

        boolean success = ThreadLocalRandom.current().nextDouble() < baseChance;

        nation.getAccount().withdraw(INVESTIGATE_COST, "Investigation: " + typeUpper);

        if (success) {
            String scandalId = "scandal_" + UUID.randomUUID().toString().substring(0, 8);
            double stabilityImpact = switch (typeUpper) {
                case "CORRUPTION" -> -15.0;
                case "ELECTION_FRAUD" -> -20.0;
                case "EMBEZZLEMENT" -> -10.0;
                case "ABUSE_OF_POWER" -> -12.0;
                default -> -10.0;
            };
            long now = System.currentTimeMillis();
            long expiresAt = now + SCANDAL_DURATION_MS;

            dataManager.saveScandal(scandalId, nation.getUUID().toString(), target.getUUID().toString(),
                    typeUpper, "ACTIVE", now, expiresAt, stabilityImpact);

            chronicleManager.logEvent("Scandal", nation.getName() + " uncovered a §e" + typeUpper
                    + " §ascandal in " + target.getName() + "§a. Stability impact: §c"
                    + String.format("%.0f", stabilityImpact) + "§a.");
            Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[Scandal] §a" + nation.getName()
                    + " §auncovered a §e" + typeUpper + " §ascandal in " + target.getName() + "§a!")));

            return "§aInvestigation successful! Uncovered §e" + typeUpper + " §ainside " + target.getName()
                    + "§a. Stability impact: §c" + String.format("%.0f", stabilityImpact) + "§a. ID: §e" + scandalId + "§a.";
        } else {
            chronicleManager.logEvent("Scandal", nation.getName() + "'s investigation into " + target.getName()
                    + " §eyielded no evidence§a.");
            return "§cInvestigation failed. No evidence found in " + target.getName() + "§c.";
        }
    }

    public String exposeScandal(Nation nation, String scandalId) {
        if (!dataManager.scandalExists(scandalId)) {
            return "§cScandal not found.";
        }
        String nationUuid = dataManager.getScandal(scandalId, "nation");
        if (!nation.getUUID().toString().equals(nationUuid)) {
            return "§cYou can only expose scandals your nation uncovered.";
        }
        String status = dataManager.getScandal(scandalId, "status");
        if (!"ACTIVE".equalsIgnoreCase(status)) {
            return "§cThis scandal is not active.";
        }

        dataManager.setScandal(scandalId, "status", "EXPOSED");

        chronicleManager.logEvent("Scandal", nation.getName() + " publicly exposed scandal §e" + scandalId + "§a.");
        Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[Scandal] §a" + nation.getName()
                + " §ahas publicly exposed a scandal!")));

        return "§aScandal §e" + scandalId + " §ahas been exposed to the world.";
    }

    public String suppressScandal(Nation nation, String scandalId) {
        if (!dataManager.scandalExists(scandalId)) {
            return "§cScandal not found.";
        }
        String targetUuid = dataManager.getScandal(scandalId, "target-nation");
        if (targetUuid == null || !nation.getUUID().toString().equals(targetUuid)) {
            return "§cYou can only suppress scandals targeting your nation.";
        }
        if (nation.getAccount() == null || nation.getAccount().getHoldingBalance() < SUPPRESS_COST) {
            return "§cNation treasury cannot afford §e$" + SUPPRESS_COST + "§c suppression cost.";
        }
        String status = dataManager.getScandal(scandalId, "status");
        if (!"ACTIVE".equalsIgnoreCase(status)) {
            return "§cThis scandal is not active.";
        }

        dataManager.setScandal(scandalId, "status", "SUPPRESSED");
        nation.getAccount().withdraw(SUPPRESS_COST, "Scandal suppression: " + scandalId);

        chronicleManager.logEvent("Scandal", nation.getName() + " suppressed scandal §e" + scandalId + "§a.");
        return "§aScandal §e" + scandalId + " §ahas been suppressed.";
    }

    public String listScandals(Nation nation) {
        List<String> ids = dataManager.getScandalsForNation(nation.getUUID().toString());
        if (ids.isEmpty()) {
            return "§7Your nation has not uncovered any scandals.";
        }
        List<String> lines = new ArrayList<>();
        lines.add("§6=== Scandals Uncovered: §e" + nation.getName() + " §6===");
        for (String id : ids) {
            String type = dataManager.getScandal(id, "type");
            String status = dataManager.getScandal(id, "status");
            String targetUuid = dataManager.getScandal(id, "target-nation");
            Nation target = targetUuid != null ? TownyAPI.getInstance().getNation(java.util.UUID.fromString(targetUuid)) : null;
            double impact = dataManager.getScandalDouble(id, "stability-impact");
            lines.add("§e" + id + " §7| §f" + type + " §7| §"
                    + ("ACTIVE".equalsIgnoreCase(status) ? "a" : "c") + status
                    + " §7| §7Target: " + (target != null ? target.getName() : "Unknown")
                    + " §7| §c" + String.format("%.0f", impact) + " stability");
        }
        return String.join("\n", lines);
    }

    public String scandalStatus(String scandalId) {
        if (!dataManager.scandalExists(scandalId)) {
            return "§cScandal not found.";
        }
        String nationUuid = dataManager.getScandal(scandalId, "nation");
        String targetUuid = dataManager.getScandal(scandalId, "target-nation");
        String type = dataManager.getScandal(scandalId, "type");
        String status = dataManager.getScandal(scandalId, "status");
        double impact = dataManager.getScandalDouble(scandalId, "stability-impact");
        long started = dataManager.getScandalLong(scandalId, "started-at");
        Nation nation = TownyAPI.getInstance().getNation(java.util.UUID.fromString(nationUuid));
        Nation target = targetUuid != null ? TownyAPI.getInstance().getNation(java.util.UUID.fromString(targetUuid)) : null;

        List<String> lines = new ArrayList<>();
        lines.add("§6=== Scandal: §e" + type + " §6===");
        lines.add("§2ID: §f" + scandalId);
        lines.add("§2Uncovered by: §f" + (nation != null ? nation.getName() : nationUuid));
        lines.add("§2Target: §f" + (target != null ? target.getName() : "Unknown"));
        lines.add("§2Status: §" + ("ACTIVE".equalsIgnoreCase(status) ? "a" : "c") + status);
        lines.add("§2Stability Impact: §c" + String.format("%.0f", impact));
        lines.add("§2Started: §f" + new java.text.SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date(started)));
        return String.join("\n", lines);
    }

    public double getStabilityImpact(String nationUuid) {
        double impact = 0.0;
        long now = System.currentTimeMillis();
        for (String id : dataManager.getScandalIds()) {
            String targetUuid = dataManager.getScandal(id, "target-nation");
            String status = dataManager.getScandal(id, "status");
            long expires = dataManager.getScandalLong(id, "expires-at");
            if ("ACTIVE".equalsIgnoreCase(status) && nationUuid.equals(targetUuid) && now < expires) {
                impact += dataManager.getScandalDouble(id, "stability-impact");
            }
        }
        return impact;
    }

    private double getTargetStability(Nation nation) {
        // Try to get stability from StabilityManager if available
        return 50.0; // Default baseline
    }
}
