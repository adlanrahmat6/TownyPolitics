package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class PropagandaManager {

    public static final List<String> PROPAGANDA_TYPES = List.of(
            "BOOST_STABILITY", "REDUCE_STABILITY", "INTERFERE_ELECTION"
    );
    public static final List<String> PROPAGANDA_STATUSES = List.of("ACTIVE", "EXPIRED", "COUNTERED");

    public static final double PROPAGANDA_COST_BOOST = 25000.0;
    public static final double PROPAGANDA_COST_REDUCE = 50000.0;
    public static final double PROPAGANDA_COST_INTERFERE = 75000.0;
    public static final long PROPAGANDA_DURATION_MS = 3L * 24 * 60 * 60 * 1000; // 3 days

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    public PropagandaManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    public String launchCampaign(Nation nation, String type, String targetNationName) {
        String typeUpper = type.toUpperCase(java.util.Locale.ROOT);
        if (!PROPAGANDA_TYPES.contains(typeUpper)) {
            return "§cInvalid type. Use: §e" + String.join(", ", PROPAGANDA_TYPES);
        }

        double cost = switch (typeUpper) {
            case "BOOST_STABILITY" -> PROPAGANDA_COST_BOOST;
            case "REDUCE_STABILITY" -> PROPAGANDA_COST_REDUCE;
            case "INTERFERE_ELECTION" -> PROPAGANDA_COST_INTERFERE;
            default -> 0.0;
        };

        if (nation.getAccount() == null || nation.getAccount().getHoldingBalance() < cost) {
            return "§cNation treasury cannot afford §e$" + String.format("%.2f", cost) + "§c.";
        }

        Nation targetNation = null;
        String targetUuid = null;
        if (!typeUpper.equals("BOOST_STABILITY")) {
            if (targetNationName == null || targetNationName.isBlank()) {
                return "§cUsage: /propaganda " + type.toLowerCase(java.util.Locale.ROOT) + " <target-nation>";
            }
            targetNation = TownyAPI.getInstance().getNation(targetNationName);
            if (targetNation == null) {
                return "§cTarget nation not found: §e" + targetNationName + "§c.";
            }
            if (targetNation.equals(nation)) {
                return "§cCannot target your own nation.";
            }
            targetUuid = targetNation.getUUID().toString();
        }

        String propagandaId = "prop_" + UUID.randomUUID().toString().substring(0, 8);
        long now = System.currentTimeMillis();
        long expiresAt = now + PROPAGANDA_DURATION_MS;

        dataManager.savePropaganda(propagandaId, nation.getUUID().toString(), targetUuid,
                typeUpper, "ACTIVE", now, expiresAt);
        nation.getAccount().withdraw(cost, "Propaganda campaign: " + typeUpper);

        final String effect = switch (typeUpper) {
            case "BOOST_STABILITY" -> "§aYour nation's stability is temporarily boosted.";
            case "REDUCE_STABILITY" -> "§c" + targetNation.getName() + "'s stability is under attack!";
            case "INTERFERE_ELECTION" -> "§cElections in " + targetNation.getName() + " may be disrupted!";
            default -> "";
        };

        chronicleManager.logEvent("Propaganda", nation.getName() + " launched a §e" + typeUpper
                + " §apropaganda campaign" + (targetNation != null ? " against " + targetNation.getName() : "")
                + "§a.");
        Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[Propaganda] §a" + nation.getName()
                + " §alaunched a §e" + typeUpper + " §acampaign! " + effect)));

        return "§aLaunched §e" + typeUpper + " §apropaganda campaign (cost §e$" + String.format("%.2f", cost)
                + "§a, duration 3 days). ID: §e" + propagandaId + "§a.";
    }

    public String counterPropaganda(Nation nation, String propagandaId) {
        if (!dataManager.propagandaExists(propagandaId)) {
            return "§cPropaganda campaign not found.";
        }
        String targetUuid = dataManager.getPropaganda(propagandaId, "target-nation");
        if (targetUuid == null || !nation.getUUID().toString().equals(targetUuid)) {
            return "§cYou can only counter propaganda targeting your nation.";
        }
        String status = dataManager.getPropaganda(propagandaId, "status");
        if (!"ACTIVE".equalsIgnoreCase(status)) {
            return "§cThis propaganda campaign is not active.";
        }

        dataManager.setPropaganda(propagandaId, "status", "COUNTERED");

        chronicleManager.logEvent("Propaganda", nation.getName() + " countered a propaganda campaign (§e"
                + propagandaId + "§a).");
        return "§aCountered propaganda campaign §e" + propagandaId + "§a.";
    }

    public String listPropaganda(Nation nation) {
        List<String> ids = dataManager.getPropagandaForNation(nation.getUUID().toString());
        if (ids.isEmpty()) {
            return "§7Your nation has not launched any propaganda campaigns.";
        }
        List<String> lines = new ArrayList<>();
        lines.add("§6=== Propaganda Campaigns: §e" + nation.getName() + " §6===");
        for (String id : ids) {
            String type = dataManager.getPropaganda(id, "type");
            String status = dataManager.getPropaganda(id, "status");
            String targetUuid = dataManager.getPropaganda(id, "target-nation");
            Nation target = targetUuid != null ? TownyAPI.getInstance().getNation(java.util.UUID.fromString(targetUuid)) : null;
            long expires = dataManager.getPropagandaLong(id, "expires-at");
            long remaining = Math.max(0, expires - System.currentTimeMillis());
            long days = remaining / (24 * 60 * 60 * 1000);
            lines.add("§e" + id + " §7| §f" + type + " §7| §"
                    + ("ACTIVE".equalsIgnoreCase(status) ? "a" : "c") + status
                    + " §7| §7Target: " + (target != null ? target.getName() : "Self")
                    + " §7| §e" + days + "d remaining");
        }
        return String.join("\n", lines);
    }

    public String propagandaStatus(String propagandaId) {
        if (!dataManager.propagandaExists(propagandaId)) {
            return "§cPropaganda campaign not found.";
        }
        String nationUuid = dataManager.getPropaganda(propagandaId, "nation");
        String type = dataManager.getPropaganda(propagandaId, "type");
        String status = dataManager.getPropaganda(propagandaId, "status");
        String targetUuid = dataManager.getPropaganda(propagandaId, "target-nation");
        long started = dataManager.getPropagandaLong(propagandaId, "started-at");
        long expires = dataManager.getPropagandaLong(propagandaId, "expires-at");
        Nation nation = TownyAPI.getInstance().getNation(java.util.UUID.fromString(nationUuid));
        Nation target = targetUuid != null ? TownyAPI.getInstance().getNation(java.util.UUID.fromString(targetUuid)) : null;

        List<String> lines = new ArrayList<>();
        lines.add("§6=== Propaganda: §e" + type + " §6===");
        lines.add("§2ID: §f" + propagandaId);
        lines.add("§2Nation: §f" + (nation != null ? nation.getName() : nationUuid));
        lines.add("§2Status: §" + ("ACTIVE".equalsIgnoreCase(status) ? "a" : "c") + status);
        lines.add("§2Target: §f" + (target != null ? target.getName() : "Self"));
        lines.add("§2Started: §f" + new java.text.SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date(started)));
        lines.add("§2Expires: §f" + new java.text.SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date(expires)));
        return String.join("\n", lines);
    }

    public double getStabilityImpact(String nationUuid) {
        double impact = 0.0;
        long now = System.currentTimeMillis();
        for (String id : dataManager.getPropagandaIds()) {
            String type = dataManager.getPropaganda(id, "type");
            String status = dataManager.getPropaganda(id, "status");
            String targetUuid = dataManager.getPropaganda(id, "target-nation");
            long expires = dataManager.getPropagandaLong(id, "expires-at");
            if (!"ACTIVE".equalsIgnoreCase(status) || now > expires) continue;
            if ("BOOST_STABILITY".equals(type) && nationUuid.equals(dataManager.getPropaganda(id, "nation"))) {
                impact += 5.0;
            } else if ("REDUCE_STABILITY".equals(type) && nationUuid.equals(targetUuid)) {
                impact -= 10.0;
            } else if ("INTERFERE_ELECTION".equals(type) && nationUuid.equals(targetUuid)) {
                impact -= 5.0;
            }
        }
        return impact;
    }

    public boolean isElectionInterfered(String nationUuid) {
        long now = System.currentTimeMillis();
        for (String id : dataManager.getPropagandaIds()) {
            String type = dataManager.getPropaganda(id, "type");
            String status = dataManager.getPropaganda(id, "status");
            String targetUuid = dataManager.getPropaganda(id, "target-nation");
            long expires = dataManager.getPropagandaLong(id, "expires-at");
            if ("INTERFERE_ELECTION".equals(type) && "ACTIVE".equalsIgnoreCase(status)
                    && nationUuid.equals(targetUuid) && now < expires) {
                return true;
            }
        }
        return false;
    }
}
