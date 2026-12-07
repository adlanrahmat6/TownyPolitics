package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

public class SpyManager {

    public static final List<String> SPY_RANKS = List.of("INITIATE", "AGENT", "MASTER");
    public static final List<String> SPY_STATUSES = List.of("ACTIVE", "ON_MISSION", "RETIRED", "CAUGHT");
    public static final List<String> MISSION_TYPES = List.of("INTEL", "SABOTAGE", "COUNTER_ESPIONAGE", "ASSASSINATION", "PROPAGANDA_PLANT", "SABOTAGE_WONDER");

    public static final int RECRUIT_COST_INITIATE = 5000;
    public static final int RECRUIT_COST_AGENT = 15000;
    public static final int RECRUIT_COST_MASTER = 50000;

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    public SpyManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    public String recruitSpy(Nation nation, String name, String rank) {
        rank = rank.toUpperCase(java.util.Locale.ROOT);
        if (!SPY_RANKS.contains(rank)) {
            return "§cInvalid rank. Use: §e" + String.join(", ", SPY_RANKS);
        }
        int cost = switch (rank) {
            case "INITIATE" -> RECRUIT_COST_INITIATE;
            case "AGENT" -> RECRUIT_COST_AGENT;
            case "MASTER" -> RECRUIT_COST_MASTER;
            default -> 0;
        };
        if (nation.getAccount() == null || nation.getAccount().getHoldingBalance() < cost) {
            return "§cNation treasury cannot afford §e$" + cost + "§c.";
        }

        List<String> spies = dataManager.getSpiesForNation(nation.getUUID().toString());
        if (spies.size() >= 5) {
            return "§cYour nation already has the maximum number of spies (5).";
        }

        String spyId = "spy_" + UUID.randomUUID().toString().substring(0, 8);
        dataManager.saveSpy(spyId, name, nation.getUUID().toString(), rank, "ACTIVE", 0, 0);
        nation.getAccount().withdraw(cost, "Recruit spy: " + name);

        chronicleManager.logEvent("Espionage", nation.getName() + " recruited a §e" + rank + " §aspy named "
                + name + "§a.");
        return "§aRecruited §e" + rank + " §aspy §f" + name + " §a(cost §e$" + cost + "§a). ID: §e" + spyId + "§a.";
    }

    public String sendMission(String spyId, Nation nation, Nation targetNation, String missionType) {
        missionType = missionType.toUpperCase(java.util.Locale.ROOT);
        if (!MISSION_TYPES.contains(missionType)) {
            return "§cInvalid mission type. Use: §e" + String.join(", ", MISSION_TYPES);
        }
        if (!dataManager.spyExists(spyId)) {
            return "§cSpy not found.";
        }
        String spyNation = dataManager.getSpy(spyId, "nation");
        if (!nation.getUUID().toString().equals(spyNation)) {
            return "§cThis spy does not belong to your nation.";
        }
        String status = dataManager.getSpy(spyId, "status");
        if (!"ACTIVE".equalsIgnoreCase(status)) {
            return "§cSpy is not available for mission (status: §e" + status + "§c).";
        }
        long lastAction = dataManager.getSpyLastAction(spyId);
        long cooldown = getCooldownMinutes(dataManager.getSpy(spyId, "rank")) * 60 * 1000L;
        if (System.currentTimeMillis() - lastAction < cooldown) {
            long remaining = (cooldown - (System.currentTimeMillis() - lastAction)) / (60 * 1000);
            return "§cSpy is on cooldown. §e" + remaining + " §cminutes remaining.";
        }

        String rank = dataManager.getSpy(spyId, "rank");
        double successChance = getSuccessChance(rank, missionType);
        boolean success = ThreadLocalRandom.current().nextDouble() < successChance;

        dataManager.setSpyLastAction(spyId, System.currentTimeMillis());
        dataManager.setSpy(spyId, "status", "ON_MISSION");

        if (success) {
            dataManager.setSpyInt(spyId, "success-count", dataManager.getSpyInt(spyId, "success-count") + 1);
            dataManager.setSpy(spyId, "status", "ACTIVE");

            String result = switch (missionType) {
                case "INTEL" -> "Gathered intel on " + targetNation.getName()
                        + ": stability estimate §e" + estimateStability(targetNation) + "%§a.";
                case "SABOTAGE" -> "Sabotaged " + targetNation.getName() + "'s infrastructure.";
                case "COUNTER_ESPIONAGE" -> "Thwarted an enemy spy operation in " + targetNation.getName() + ".";
                case "ASSASSINATION" -> "Assassinated a key figure in " + targetNation.getName() + ".";
                case "PROPAGANDA_PLANT" -> "Planted false propaganda in " + targetNation.getName() + ".";
                case "SABOTAGE_WONDER" -> "Sabotaged " + targetNation.getName() + "'s World Wonder construction.";
                default -> "Mission completed.";
            };
            chronicleManager.logEvent("Espionage", "Spy §e" + dataManager.getSpy(spyId, "name")
                    + " §asuccessfully completed §e" + missionType + " §amission against "
                    + targetNation.getName() + "§a. " + result);
            return "§aMission §esuccessful! §a" + result;
        } else {
            dataManager.setSpyInt(spyId, "failure-count", dataManager.getSpyInt(spyId, "failure-count") + 1);
            boolean caught = ThreadLocalRandom.current().nextDouble() < 0.3;
            if (caught) {
                dataManager.setSpy(spyId, "status", "CAUGHT");
                chronicleManager.logEvent("Espionage", "Spy §e" + dataManager.getSpy(spyId, "name")
                        + " §awas §ccaught §aduring §e" + missionType + " §amission against "
                        + targetNation.getName() + "§a!");
                return "§cMission failed! Spy §e" + dataManager.getSpy(spyId, "name") + " §cwas caught!";
            } else {
                dataManager.setSpy(spyId, "status", "ACTIVE");
                chronicleManager.logEvent("Espionage", "Spy §e" + dataManager.getSpy(spyId, "name")
                        + " §afailed §e" + missionType + " §amission against " + targetNation.getName() + "§a.");
                return "§cMission failed, but the spy escaped.";
            }
        }
    }

    public String retireSpy(String spyId, Nation nation) {
        if (!dataManager.spyExists(spyId)) {
            return "§cSpy not found.";
        }
        if (!nation.getUUID().toString().equals(dataManager.getSpy(spyId, "nation"))) {
            return "§cThis spy does not belong to your nation.";
        }
        dataManager.setSpy(spyId, "status", "RETIRED");
        chronicleManager.logEvent("Espionage", "Spy §e" + dataManager.getSpy(spyId, "name") + " §aretired.");
        return "§aSpy §e" + dataManager.getSpy(spyId, "name") + " §ahas been retired.";
    }

    public String listSpies(Nation nation) {
        List<String> spies = dataManager.getSpiesForNation(nation.getUUID().toString());
        if (spies.isEmpty()) {
            return "§7No spies recruited by " + nation.getName() + ".";
        }
        List<String> lines = new ArrayList<>();
        lines.add("§6=== Spies of §e" + nation.getName() + " §6===");
        for (String id : spies) {
            String name = dataManager.getSpy(id, "name");
            String rank = dataManager.getSpy(id, "rank");
            String status = dataManager.getSpy(id, "status");
            int success = dataManager.getSpyInt(id, "success-count");
            int failure = dataManager.getSpyInt(id, "failure-count");
            lines.add("§e" + id + " §7| §f" + name + " §7| §" + rankColor(rank) + rank
                    + " §7| §" + statusColor(status) + status
                    + " §7| §a✓" + success + " §c✗" + failure);
        }
        return String.join("\n", lines);
    }

    public String spyStatus(String spyId) {
        if (!dataManager.spyExists(spyId)) {
            return "§cSpy not found.";
        }
        String name = dataManager.getSpy(spyId, "name");
        String nationUuid = dataManager.getSpy(spyId, "nation");
        String rank = dataManager.getSpy(spyId, "rank");
        String status = dataManager.getSpy(spyId, "status");
        int success = dataManager.getSpyInt(spyId, "success-count");
        int failure = dataManager.getSpyInt(spyId, "failure-count");
        Nation nation = TownyAPI.getInstance().getNation(java.util.UUID.fromString(nationUuid));

        List<String> lines = new ArrayList<>();
        lines.add("§6=== Spy: §e" + name + " §6===");
        lines.add("§2Nation: §f" + (nation != null ? nation.getName() : nationUuid));
        lines.add("§2Rank: §" + rankColor(rank) + rank);
        lines.add("§2Status: §" + statusColor(status) + status);
        lines.add("§2Successes: §a" + success);
        lines.add("§2Failures: §c" + failure);
        return String.join("\n", lines);
    }

    private int getCooldownMinutes(String rank) {
        return switch (rank) {
            case "INITIATE" -> 60;
            case "AGENT" -> 30;
            case "MASTER" -> 10;
            default -> 60;
        };
    }

    private double getSuccessChance(String rank, String missionType) {
        double base = switch (rank) {
            case "INITIATE" -> 0.40;
            case "AGENT" -> 0.65;
            case "MASTER" -> 0.90;
            default -> 0.40;
        };
        return switch (missionType) {
            case "INTEL" -> base;
            case "SABOTAGE" -> base * 0.85;
            case "COUNTER_ESPIONAGE" -> base * 0.75;
            case "ASSASSINATION" -> base * 0.50; // High risk
            case "PROPAGANDA_PLANT" -> base * 0.70;
            case "SABOTAGE_WONDER" -> base * 0.60;
            default -> base;
        };
    }

    private double estimateStability(Nation nation) {
        return 50.0 + ThreadLocalRandom.current().nextDouble(-20, 20);
    }

    private String rankColor(String rank) {
        return switch (rank) {
            case "INITIATE" -> "7";
            case "AGENT" -> "e";
            case "MASTER" -> "6";
            default -> "7";
        };
    }

    private String statusColor(String status) {
        return switch (status) {
            case "ACTIVE" -> "a";
            case "ON_MISSION" -> "e";
            case "RETIRED" -> "7";
            case "CAUGHT" -> "c";
            default -> "7";
        };
    }
}
