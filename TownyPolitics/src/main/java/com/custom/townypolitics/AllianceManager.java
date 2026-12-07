package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;

import java.util.*;
import java.util.stream.Collectors;

public class AllianceManager {

    public static final double ALLIANCE_CREATE_COST = 25000.0;
    public static final int MAX_ALLIANCE_MEMBERS = 10;

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    public AllianceManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    public String createAlliance(Nation founderNation, String allianceName) {
        if (founderNation.getAccount() == null || founderNation.getAccount().getHoldingBalance() < ALLIANCE_CREATE_COST) {
            return "§cNation treasury cannot afford §e$" + String.format("%.2f", ALLIANCE_CREATE_COST) + "§c.";
        }
        List<String> existing = dataManager.getAlliancesForNation(founderNation.getUUID().toString());
        if (!existing.isEmpty()) {
            return "§cYour nation is already in an alliance: §e" + existing.get(0) + "§c.";
        }

        String allianceId = "alliance_" + UUID.randomUUID().toString().substring(0, 8);
        List<String> members = new ArrayList<>();
        members.add(founderNation.getUUID().toString());

        dataManager.saveAlliance(allianceId, allianceName, founderNation.getUUID().toString(),
                members, "ACTIVE", System.currentTimeMillis());
        founderNation.getAccount().withdraw(ALLIANCE_CREATE_COST, "Create alliance: " + allianceName);

        chronicleManager.logEvent("Alliance", founderNation.getName() + " founded the alliance §e"
                + allianceName + "§a.");
        Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[Alliance] §a" + founderNation.getName()
                + " §ahas founded the alliance §e" + allianceName + "§a!")));

        return "§aAlliance §e" + allianceName + " §afounded! Your nation is the founder. ID: §e" + allianceId + "§a.";
    }

    public String inviteToAlliance(String allianceId, Nation invitingNation, Nation targetNation) {
        if (!dataManager.allianceExists(allianceId)) {
            return "§cAlliance not found.";
        }
        String founderUuid = dataManager.getAlliance(allianceId, "founder");
        if (!invitingNation.getUUID().toString().equals(founderUuid)) {
            return "§cOnly the alliance founder can invite nations.";
        }
        List<String> members = dataManager.getAllianceStringList(allianceId, "members");
        if (members.contains(targetNation.getUUID().toString())) {
            return "§c" + targetNation.getName() + " is already a member.";
        }
        if (members.size() >= MAX_ALLIANCE_MEMBERS) {
            return "§cAlliance is full (max " + MAX_ALLIANCE_MEMBERS + " members).";
        }
        List<String> targetAlliances = dataManager.getAlliancesForNation(targetNation.getUUID().toString());
        if (!targetAlliances.isEmpty()) {
            return "§c" + targetNation.getName() + " is already in an alliance.";
        }

        // Store pending invite
        dataManager.setAlliance(allianceId, "pending-invite-" + targetNation.getUUID(), invitingNation.getUUID().toString());

        chronicleManager.logEvent("Alliance", invitingNation.getName() + " invited " + targetNation.getName()
                + " to alliance §e" + dataManager.getAlliance(allianceId, "name") + "§a.");
        return "§aInvited §e" + targetNation.getName() + " §ato join alliance §f"
                + dataManager.getAlliance(allianceId, "name") + "§a. They must use §e/alliance accept "
                + allianceId + "§a.";
    }

    public String joinAlliance(String allianceId, Nation nation) {
        if (!dataManager.allianceExists(allianceId)) {
            return "§cAlliance not found.";
        }
        String status = dataManager.getAlliance(allianceId, "status");
        if (!"ACTIVE".equalsIgnoreCase(status)) {
            return "§cThis alliance is not active.";
        }
        List<String> members = dataManager.getAllianceStringList(allianceId, "members");
        if (members.contains(nation.getUUID().toString())) {
            return "§cYour nation is already a member.";
        }
        if (members.size() >= MAX_ALLIANCE_MEMBERS) {
            return "§cAlliance is full (max " + MAX_ALLIANCE_MEMBERS + " members).";
        }
        List<String> nationAlliances = dataManager.getAlliancesForNation(nation.getUUID().toString());
        if (!nationAlliances.isEmpty()) {
            return "§cYour nation is already in an alliance: §e" + nationAlliances.get(0) + "§c.";
        }
        String pendingInviter = dataManager.getAlliance(allianceId, "pending-invite-" + nation.getUUID());
        if (pendingInviter == null) {
            return "§cYou have not been invited to this alliance.";
        }

        members.add(nation.getUUID().toString());
        dataManager.setAllianceStringList(allianceId, "members", members);
        dataManager.setAlliance(allianceId, "pending-invite-" + nation.getUUID(), null);

        chronicleManager.logEvent("Alliance", nation.getName() + " joined alliance §e"
                + dataManager.getAlliance(allianceId, "name") + "§a.");
        Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[Alliance] §a" + nation.getName()
                + " §ahas joined alliance §e" + dataManager.getAlliance(allianceId, "name") + "§a!")));

        return "§aYour nation joined alliance §e" + dataManager.getAlliance(allianceId, "name") + "§a.";
    }

    public String leaveAlliance(String allianceId, Nation nation) {
        if (!dataManager.allianceExists(allianceId)) {
            return "§cAlliance not found.";
        }
        String founderUuid = dataManager.getAlliance(allianceId, "founder");
        if (nation.getUUID().toString().equals(founderUuid)) {
            return "§cThe founder cannot leave. Use §e/alliance dissolve " + allianceId + " §cinstead.";
        }
        List<String> members = dataManager.getAllianceStringList(allianceId, "members");
        if (!members.contains(nation.getUUID().toString())) {
            return "§cYour nation is not a member of this alliance.";
        }
        members.remove(nation.getUUID().toString());
        dataManager.setAllianceStringList(allianceId, "members", members);

        if (members.isEmpty()) {
            dataManager.setAlliance(allianceId, "status", "DISSOLVED");
            chronicleManager.logEvent("Alliance", "Alliance §e" + dataManager.getAlliance(allianceId, "name")
                    + " §ahas dissolved (no members remain).");
            return "§aYou left the alliance. It has dissolved as no members remain.";
        }

        chronicleManager.logEvent("Alliance", nation.getName() + " left alliance §e"
                + dataManager.getAlliance(allianceId, "name") + "§a.");
        return "§aYou left alliance §e" + dataManager.getAlliance(allianceId, "name") + "§a.";
    }

    public String dissolveAlliance(String allianceId, Nation nation) {
        if (!dataManager.allianceExists(allianceId)) {
            return "§cAlliance not found.";
        }
        String founderUuid = dataManager.getAlliance(allianceId, "founder");
        if (!nation.getUUID().toString().equals(founderUuid)) {
            return "§cOnly the alliance founder can dissolve it.";
        }
        dataManager.setAlliance(allianceId, "status", "DISSOLVED");

        chronicleManager.logEvent("Alliance", nation.getName() + " dissolved alliance §e"
                + dataManager.getAlliance(allianceId, "name") + "§a.");
        Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[Alliance] §cAlliance §e"
                + dataManager.getAlliance(allianceId, "name") + " §chas been dissolved by §c"
                + nation.getName() + "§c!")));

        return "§aAlliance §e" + dataManager.getAlliance(allianceId, "name") + " §ahas been dissolved.";
    }

    public String kickFromAlliance(String allianceId, Nation nation, String targetNationName) {
        if (!dataManager.allianceExists(allianceId)) {
            return "§cAlliance not found.";
        }
        String founderUuid = dataManager.getAlliance(allianceId, "founder");
        if (!nation.getUUID().toString().equals(founderUuid)) {
            return "§cOnly the alliance founder can kick nations.";
        }
        Nation target = TownyAPI.getInstance().getNation(targetNationName);
        if (target == null) {
            return "§cNation not found: §e" + targetNationName + "§c.";
        }
        List<String> members = dataManager.getAllianceStringList(allianceId, "members");
        if (!members.contains(target.getUUID().toString())) {
            return "§c" + targetNationName + " is not a member.";
        }
        if (target.getUUID().toString().equals(founderUuid)) {
            return "§cCannot kick the founder.";
        }
        members.remove(target.getUUID().toString());
        dataManager.setAllianceStringList(allianceId, "members", members);

        chronicleManager.logEvent("Alliance", nation.getName() + " kicked " + targetNationName
                + " from alliance §e" + dataManager.getAlliance(allianceId, "name") + "§a.");
        return "§aKicked §e" + targetNationName + " §afrom the alliance.";
    }

    public String listAlliances() {
        List<String> ids = dataManager.getAllianceIds();
        if (ids.isEmpty()) {
            return "§7No alliances exist yet.";
        }
        List<String> lines = new ArrayList<>();
        lines.add("§6=== Alliances ===");
        for (String id : ids) {
            String name = dataManager.getAlliance(id, "name");
            String status = dataManager.getAlliance(id, "status");
            List<String> members = dataManager.getAllianceStringList(id, "members");
            lines.add("§e" + id + " §7| §f" + name + " §7| §"
                    + ("ACTIVE".equalsIgnoreCase(status) ? "a" : "c") + status
                    + " §7| §e" + members.size() + " §7members");
        }
        return String.join("\n", lines);
    }

    public String allianceStatus(String allianceId) {
        if (!dataManager.allianceExists(allianceId)) {
            return "§cAlliance not found.";
        }
        String name = dataManager.getAlliance(allianceId, "name");
        String founderUuid = dataManager.getAlliance(allianceId, "founder");
        String status = dataManager.getAlliance(allianceId, "status");
        long created = dataManager.getAllianceLong(allianceId, "created-at");
        List<String> members = dataManager.getAllianceStringList(allianceId, "members");

        Nation founder = TownyAPI.getInstance().getNation(java.util.UUID.fromString(founderUuid));

        List<String> lines = new ArrayList<>();
        lines.add("§6=== Alliance: §e" + name + " §6===");
        lines.add("§2ID: §f" + allianceId);
        lines.add("§2Status: §" + ("ACTIVE".equalsIgnoreCase(status) ? "a" : "c") + status);
        lines.add("§2Founder: §f" + (founder != null ? founder.getName() : founderUuid));
        lines.add("§2Members: §e" + members.size() + "/" + MAX_ALLIANCE_MEMBERS);
        for (String m : members) {
            Nation n = TownyAPI.getInstance().getNation(java.util.UUID.fromString(m));
            lines.add("  §7- §f" + (n != null ? n.getName() : m));
        }
        lines.add("§2Created: §f" + new java.text.SimpleDateFormat("yyyy-MM-dd")
                .format(new java.util.Date(created)));
        return String.join("\n", lines);
    }

    public String myAlliance(Nation nation) {
        List<String> alliances = dataManager.getAlliancesForNation(nation.getUUID().toString());
        if (alliances.isEmpty()) {
            return "§7Your nation is not in an alliance.";
        }
        return allianceStatus(alliances.get(0));
    }

    public boolean areAllies(String nationUuidA, String nationUuidB) {
        List<String> alliancesA = dataManager.getAlliancesForNation(nationUuidA);
        if (alliancesA.isEmpty()) return false;
        List<String> alliancesB = dataManager.getAlliancesForNation(nationUuidB);
        if (alliancesB.isEmpty()) return false;
        return alliancesA.contains(alliancesB.get(0));
    }

    public List<String> getAllianceMembers(String allianceId) {
        if (!dataManager.allianceExists(allianceId)) return new ArrayList<>();
        return dataManager.getAllianceStringList(allianceId, "members");
    }
}
