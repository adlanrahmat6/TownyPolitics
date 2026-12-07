package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;

import java.util.*;
import java.util.stream.Collectors;

public class CustomsManager {

    public static final double MAX_TARIFF_RATE = 50.0; // 50% max tariff

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    public CustomsManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    public String setTariff(Nation nation, String targetNationName, double rate) {
        targetNationName = targetNationName.toUpperCase(java.util.Locale.ROOT);
        if (rate < 0) return "§cTariff rate cannot be negative.";
        if (rate > MAX_TARIFF_RATE) return "§cMaximum tariff rate is " + MAX_TARIFF_RATE + "%.";

        Nation target = TownyAPI.getInstance().getNation(targetNationName);
        if (target == null) return "§cNation not found: §e" + targetNationName + "§c.";
        if (target.equals(nation)) return "§cCannot set tariffs on your own nation.";

        dataManager.setCustomsTariff(nation.getUUID().toString(), target.getUUID().toString(), rate);

        chronicleManager.logEvent("Customs", nation.getName() + " set a §e" + String.format("%.1f%%", rate)
                + " §atariff on imports from " + target.getName() + "§a.");
        return "§aSet §e" + String.format("%.1f%%", rate) + " §atariff on imports from §e" + target.getName()
                + "§a.";
    }

    public String removeTariff(Nation nation, String targetNationName) {
        targetNationName = targetNationName.toUpperCase(java.util.Locale.ROOT);
        Nation target = TownyAPI.getInstance().getNation(targetNationName);
        if (target == null) return "§cNation not found: §e" + targetNationName + "§c.";

        double current = dataManager.getCustomsTariff(nation.getUUID().toString(), target.getUUID().toString());
        if (current == 0.0) return "§cNo tariff exists on " + target.getName() + "§c.";

        dataManager.removeCustomsTariff(nation.getUUID().toString(), target.getUUID().toString());

        chronicleManager.logEvent("Customs", nation.getName() + " removed the tariff on imports from "
                + target.getName() + "§a.");
        return "§aRemoved tariff on imports from §e" + target.getName() + "§a.";
    }

    public String setGlobalTariff(Nation nation, double rate) {
        if (rate < 0) return "§cTariff rate cannot be negative.";
        if (rate > MAX_TARIFF_RATE) return "§cMaximum tariff rate is " + MAX_TARIFF_RATE + "%.";

        dataManager.setGlobalCustomsTariff(nation.getUUID().toString(), rate);

        chronicleManager.logEvent("Customs", nation.getName() + " set a global §e" + String.format("%.1f%%", rate)
                + " §atariff on all imports.");
        return "§aSet global §e" + String.format("%.1f%%", rate) + " §atariff on all imports.";
    }

    public String removeGlobalTariff(Nation nation) {
        double current = dataManager.getGlobalCustomsTariff(nation.getUUID().toString());
        if (current == 0.0) return "§cNo global tariff is set.";

        dataManager.setGlobalCustomsTariff(nation.getUUID().toString(), 0.0);

        chronicleManager.logEvent("Customs", nation.getName() + " removed the global tariff§a.");
        return "§aRemoved global tariff.";
    }

    public String listTariffs(Nation nation) {
        List<String> targets = dataManager.getCustomsTariffTargets(nation.getUUID().toString());
        double globalRate = dataManager.getGlobalCustomsTariff(nation.getUUID().toString());

        List<String> lines = new ArrayList<>();
        lines.add("§6=== Customs Tariffs: §e" + nation.getName() + " §6===");
        lines.add("§2Global Tariff: §e" + String.format("%.1f%%", globalRate));

        if (targets.isEmpty()) {
            lines.add("§7No nation-specific tariffs set.");
        } else {
            for (String targetUuid : targets) {
                double rate = dataManager.getCustomsTariff(nation.getUUID().toString(), targetUuid);
                Nation target = TownyAPI.getInstance().getNation(java.util.UUID.fromString(targetUuid));
                lines.add("§e" + (target != null ? target.getName() : targetUuid) + " §7| §e"
                        + String.format("%.1f%%", rate));
            }
        }
        return String.join("\n", lines);
    }

    public double getTariffRate(String nationUuid, String targetNationUuid) {
        double specific = dataManager.getCustomsTariff(nationUuid, targetNationUuid);
        double global = dataManager.getGlobalCustomsTariff(nationUuid);
        return Math.max(specific, global);
    }

    public boolean hasTariff(String nationUuid, String targetNationUuid) {
        return getTariffRate(nationUuid, targetNationUuid) > 0.0;
    }

    public String tariffStatus(Nation nation, String targetNationName) {
        Nation target = TownyAPI.getInstance().getNation(targetNationName);
        if (target == null) return "§cNation not found: §e" + targetNationName + "§c.";

        double rate = getTariffRate(nation.getUUID().toString(), target.getUUID().toString());
        if (rate == 0.0) {
            return "§7No tariff on imports from §e" + target.getName() + "§7.";
        }
        return "§6Tariff on §e" + target.getName() + " §6: §e" + String.format("%.1f%%", rate);
    }
}
