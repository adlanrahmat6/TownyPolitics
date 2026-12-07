package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;

import java.util.*;
import java.util.stream.Collectors;

public class EmbassyManager {

    public static final double EMBASSY_BUILD_COST = 10000.0;
    public static final List<String> EMBASSY_STATUSES = List.of("ACTIVE", "CLOSED");

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    public EmbassyManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    public String buildEmbassy(Nation hostNation, Nation guestNation, String name) {
        if (hostNation.equals(guestNation)) {
            return "§cCannot build an embassy in your own nation.";
        }
        String key = hostNation.getUUID() + "_" + guestNation.getUUID();
        String reverseKey = guestNation.getUUID() + "_" + hostNation.getUUID();

        for (String id : dataManager.getEmbassyIds()) {
            String host = dataManager.getEmbassy(id, "host-nation");
            String guest = dataManager.getEmbassy(id, "guest-nation");
            if ((key.equals(host + "_" + guest) || reverseKey.equals(host + "_" + guest))
                    && "ACTIVE".equalsIgnoreCase(dataManager.getEmbassy(id, "status"))) {
                return "§cAn active embassy already exists between " + hostNation.getName()
                        + " and " + guestNation.getName() + ".";
            }
        }

        if (guestNation.getAccount() == null || guestNation.getAccount().getHoldingBalance() < EMBASSY_BUILD_COST) {
            return "§cYour nation treasury cannot afford §e$" + String.format("%.2f", EMBASSY_BUILD_COST) + "§c.";
        }

        String embassyId = "embassy_" + UUID.randomUUID().toString().substring(0, 8);
        dataManager.saveEmbassy(embassyId, hostNation.getUUID().toString(), guestNation.getUUID().toString(),
                name, "ACTIVE", System.currentTimeMillis());
        guestNation.getAccount().withdraw(EMBASSY_BUILD_COST, "Build embassy: " + name);

        chronicleManager.logEvent("Diplomacy", guestNation.getName() + " built an embassy (" + name
                + ") in " + hostNation.getName() + ".");
        Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[Embassy] §a" + guestNation.getName()
                + " §aestablished an embassy in §e" + hostNation.getName() + "§a: §f" + name + "§a.")));

        return "§aEmbassy §e" + name + " §abuilt in " + hostNation.getName() + " §a(cost §e$"
                + String.format("%.2f", EMBASSY_BUILD_COST) + "§a).";
    }

    public String closeEmbassy(String embassyId, Nation nation) {
        if (!dataManager.embassyExists(embassyId)) {
            return "§cEmbassy not found.";
        }
        String host = dataManager.getEmbassy(embassyId, "host-nation");
        String guest = dataManager.getEmbassy(embassyId, "guest-nation");
        if (!nation.getUUID().toString().equals(host) && !nation.getUUID().toString().equals(guest)) {
            return "§cOnly the host or guest nation can close this embassy.";
        }
        dataManager.setEmbassy(embassyId, "status", "CLOSED");

        chronicleManager.logEvent("Diplomacy", "Embassy §e" + embassyId + " §aclosed between "
                + TownyAPI.getInstance().getNation(java.util.UUID.fromString(host)).getName() + " and "
                + TownyAPI.getInstance().getNation(java.util.UUID.fromString(guest)).getName() + ".");
        return "§aEmbassy §e" + embassyId + " §ahas been closed.";
    }

    public String listEmbassies(Nation nation) {
        List<String> embassies = dataManager.getEmbassiesForNation(nation.getUUID().toString());
        if (embassies.isEmpty()) {
            return "§7No embassies found for " + nation.getName() + ".";
        }
        List<String> lines = new ArrayList<>();
        lines.add("§6=== Embassies for §e" + nation.getName() + " §6===");
        for (String id : embassies) {
            String name = dataManager.getEmbassy(id, "name");
            String host = dataManager.getEmbassy(id, "host-nation");
            String guest = dataManager.getEmbassy(id, "guest-nation");
            String status = dataManager.getEmbassy(id, "status");
            Nation hostN = TownyAPI.getInstance().getNation(java.util.UUID.fromString(host));
            Nation guestN = TownyAPI.getInstance().getNation(java.util.UUID.fromString(guest));
            String other = nation.getUUID().toString().equals(host)
                    ? (guestN != null ? guestN.getName() : guest)
                    : (hostN != null ? hostN.getName() : host);
            lines.add("§e" + id + " §7| §f" + name + " §7| §"
                    + ("ACTIVE".equalsIgnoreCase(status) ? "a" : "c") + status
                    + " §7| §b" + other);
        }
        return String.join("\n", lines);
    }

    public String embassyStatus(String embassyId) {
        if (!dataManager.embassyExists(embassyId)) {
            return "§cEmbassy not found.";
        }
        String name = dataManager.getEmbassy(embassyId, "name");
        String host = dataManager.getEmbassy(embassyId, "host-nation");
        String guest = dataManager.getEmbassy(embassyId, "guest-nation");
        String status = dataManager.getEmbassy(embassyId, "status");
        long established = Long.parseLong(dataManager.getEmbassy(embassyId, "established-at"));

        Nation hostN = TownyAPI.getInstance().getNation(java.util.UUID.fromString(host));
        Nation guestN = TownyAPI.getInstance().getNation(java.util.UUID.fromString(guest));

        List<String> lines = new ArrayList<>();
        lines.add("§6=== Embassy: §e" + name + " §6===");
        lines.add("§2Status: §" + ("ACTIVE".equalsIgnoreCase(status) ? "a" : "c") + status);
        lines.add("§2Host: §f" + (hostN != null ? hostN.getName() : host));
        lines.add("§2Guest: §f" + (guestN != null ? guestN.getName() : guest));
        lines.add("§2Established: §f" + new java.text.SimpleDateFormat("yyyy-MM-dd")
                .format(new java.util.Date(established)));
        return String.join("\n", lines);
    }
}
