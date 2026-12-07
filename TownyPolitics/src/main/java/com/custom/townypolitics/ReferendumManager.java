package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class ReferendumManager {

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    public ReferendumManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    public String startReferendum(Nation nation, Resident proposer, String type, String question, long durationHours) {
        if (!proposer.isKing()) return "§cOnly the Nation Leader can call a referendum.";
        if (dataManager.getReferendumIds(nation.getUUID()).stream()
                .anyMatch(id -> "ACTIVE".equalsIgnoreCase(dataManager.getReferendum(nation.getUUID(), id, "status")))) {
            return "§cYour nation already has an active referendum.";
        }
        if (question == null || question.trim().isEmpty()) return "§cReferendum question cannot be empty.";
        if (durationHours < 1 || durationHours > 168) return "§cDuration must be between 1 and 168 hours.";

        double passThreshold = 50.0;
        SubIdeology sub = dataManager.getSubIdeology(nation.getUUID());
        passThreshold += sub.getReferendumPassThresholdDelta();
        passThreshold = Math.max(10.0, Math.min(90.0, passThreshold));

        String referendumId = UUID.randomUUID().toString().substring(0, 8);
        long endTime = System.currentTimeMillis() + durationHours * 60 * 60 * 1000L;

        dataManager.startReferendum(nation.getUUID(), referendumId, question, type, proposer.getUUID(),
                endTime, passThreshold);
        chronicleManager.logEvent("Politics", nation.getName() + " referendum (§e" + type + "§a): " + question);

        Bukkit.broadcastMessage(Component.text("§6[Referendum] §e" + nation.getName()
                + " §ahas called a referendum: §f" + question + " §7(ends in " + durationHours + "h)").toString());
        return "§aReferendum started (§e" + referendumId + "§a). Vote with §e/referendum vote " + referendumId + " <yes|no>§a.";
    }

    public String voteReferendum(Player voter, Nation nation, String referendumId, boolean support) {
        if (!dataManager.referendumExists(nation.getUUID(), referendumId)) {
            return "§cReferendum not found.";
        }
        String status = dataManager.getReferendum(nation.getUUID(), referendumId, "status");
        if (!"ACTIVE".equalsIgnoreCase(status)) {
            return "§cThis referendum is no longer active.";
        }
        long endTime = Long.parseLong(dataManager.getReferendum(nation.getUUID(), referendumId, "end-time"));
        if (System.currentTimeMillis() > endTime) {
            dataManager.concludeReferendum(nation.getUUID(), referendumId, false);
            return "§cThis referendum has expired.";
        }

        dataManager.castReferendumVote(nation.getUUID(), referendumId, voter.getUniqueId(), support);
        return support ? "§aYou voted YES on referendum §e" + referendumId + "§a."
                : "§cYou voted NO on referendum §e" + referendumId + "§a.";
    }

    public String concludeReferendum(Nation nation, Resident actor, String referendumId) {
        if (!actor.isKing()) return "§cOnly the Nation Leader can conclude a referendum.";
        if (!dataManager.referendumExists(nation.getUUID(), referendumId)) {
            return "§cReferendum not found.";
        }
        String status = dataManager.getReferendum(nation.getUUID(), referendumId, "status");
        if (!"ACTIVE".equalsIgnoreCase(status)) {
            return "§cThis referendum is already concluded.";
        }

        Map<UUID, Boolean> votes = dataManager.getReferendumVotes(nation.getUUID(), referendumId);
        int yes = 0, no = 0;
        for (boolean v : votes.values()) {
            if (v) yes++; else no++;
        }
        int total = yes + no;
        double passThreshold = Double.parseDouble(dataManager.getReferendum(nation.getUUID(), referendumId, "pass-threshold"));

        boolean passed = total > 0 && (double) yes / total * 100.0 >= passThreshold;
        dataManager.concludeReferendum(nation.getUUID(), referendumId, passed);

        String result = passed ? "PASSED" : "FAILED";
        chronicleManager.logEvent("Politics", nation.getName() + " referendum §e" + referendumId + " §a" + result
                + " (§a" + yes + " §7yes §c" + no + " §7no, threshold §e" + passThreshold + "%§a).");

        Bukkit.broadcastMessage(Component.text("§6[Referendum] §e" + referendumId + " §a" + result
                + " in " + nation.getName() + " (§a" + yes + " §7| §c" + no + "§a).").toString());

        return "§aReferendum §e" + referendumId + " §a" + result.toLowerCase(Locale.ROOT) + "! (§a" + yes + " yes §7| §c" + no + " no)";
    }

    public String referendumStatus(Nation nation, String referendumId) {
        if (!dataManager.referendumExists(nation.getUUID(), referendumId)) {
            return "§cReferendum not found.";
        }
        String question = dataManager.getReferendum(nation.getUUID(), referendumId, "question");
        String type = dataManager.getReferendum(nation.getUUID(), referendumId, "type");
        String status = dataManager.getReferendum(nation.getUUID(), referendumId, "status");
        String proposerId = dataManager.getReferendum(nation.getUUID(), referendumId, "proposer");
        long endTime = Long.parseLong(dataManager.getReferendum(nation.getUUID(), referendumId, "end-time"));
        double threshold = Double.parseDouble(dataManager.getReferendum(nation.getUUID(), referendumId, "pass-threshold"));

        Resident proposer = proposerId != null ? TownyAPI.getInstance().getResident(UUID.fromString(proposerId)) : null;
        Map<UUID, Boolean> votes = dataManager.getReferendumVotes(nation.getUUID(), referendumId);
        int yes = 0, no = 0;
        for (boolean v : votes.values()) {
            if (v) yes++; else no++;
        }

        List<String> lines = new ArrayList<>();
        lines.add("§6=== Referendum §e" + referendumId + " §6===");
        lines.add("§2Type: §f" + type);
        lines.add("§2Question: §f" + question);
        lines.add("§2Status: §f" + status);
        lines.add("§2Proposer: §f" + (proposer != null ? proposer.getName() : "Unknown"));
        lines.add("§2Pass threshold: §e" + String.format(java.util.Locale.ROOT, "%.0f", threshold) + "%");
        lines.add("§2Votes: §a" + yes + " yes §7| §c" + no + " no");
        long remaining = endTime - System.currentTimeMillis();
        lines.add("§2Time remaining: §f" + (remaining > 0 ? remaining / (60 * 60 * 1000) + "h" : "Expired"));
        return String.join("\n", lines);
    }

    public List<String> listActiveReferendums(Nation nation) {
        List<String> active = new ArrayList<>();
        for (String id : dataManager.getReferendumIds(nation.getUUID())) {
            if ("ACTIVE".equalsIgnoreCase(dataManager.getReferendum(nation.getUUID(), id, "status"))) {
                active.add(id + ": " + dataManager.getReferendum(nation.getUUID(), id, "question"));
            }
        }
        return active;
    }

    public void tickReferendums() {
        long now = System.currentTimeMillis();
        for (Nation nation : TownyAPI.getInstance().getNations()) {
            for (String id : dataManager.getReferendumIds(nation.getUUID())) {
                if (!"ACTIVE".equalsIgnoreCase(dataManager.getReferendum(nation.getUUID(), id, "status"))) continue;
                long endTime = Long.parseLong(dataManager.getReferendum(nation.getUUID(), id, "end-time"));
                if (now > endTime) {
                    dataManager.concludeReferendum(nation.getUUID(), id, false);
                    chronicleManager.logEvent("Politics", nation.getName() + " referendum §e" + id + " §aexpired without resolution.");
                }
            }
        }
    }
}
