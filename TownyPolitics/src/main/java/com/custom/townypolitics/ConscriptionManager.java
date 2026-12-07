package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;

import java.util.*;
import java.util.stream.Collectors;

public class ConscriptionManager {

    public static final int MAX_CONSCRIPTS_PER_NATION = 50;
    public static final long DEFAULT_MOBILIZATION_DURATION_MS = 7L * 24 * 60 * 60 * 1000; // 7 days
    public static final int DAILY_UPKEEP_PER_CONSCRIPT = 50; // $50 per conscript per day
    public static final double COMBAT_DAMAGE_BONUS = 0.15; // 15% damage bonus

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    public ConscriptionManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    public String mobilize(Nation nation, int conscriptCount) {
        if (conscriptCount < 1) return "§cYou must conscript at least 1 soldier.";
        if (conscriptCount > MAX_CONSCRIPTS_PER_NATION) {
            return "§cMaximum conscripts is " + MAX_CONSCRIPTS_PER_NATION + ".";
        }
        if (dataManager.isConscriptionActive(nation.getUUID().toString())) {
            return "§cYour nation is already mobilized. Use §e/draft demobilize §cto end mobilization first.";
        }

        long dailyCost = (long) (conscriptCount * DAILY_UPKEEP_PER_CONSCRIPT);
        if (nation.getAccount() == null || nation.getAccount().getHoldingBalance() < dailyCost) {
            return "§cNation treasury cannot afford daily upkeep of §e$" + dailyCost + "§c.";
        }

        long now = System.currentTimeMillis();
        long expiresAt = now + DEFAULT_MOBILIZATION_DURATION_MS;

        dataManager.setConscription(nation.getUUID().toString(), true, conscriptCount, now, expiresAt);

        chronicleManager.logEvent("Conscription", nation.getName() + " mobilized §e" + conscriptCount
                + " §aconscripts for 7 days.");
        Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[Draft] §a" + nation.getName()
                + " §ahas mobilized §e" + conscriptCount + " §aconscripts! Combat damage +15% for 7 days.")));

        return "§aMobilized §e" + conscriptCount + " §aconscripts! Daily upkeep: §e$" + dailyCost
                + "§a. Combat damage: §c+15%§a. Duration: 7 days. Use §e/draft demobilize §ato end early.";
    }

    public String demobilize(Nation nation) {
        if (!dataManager.isConscriptionActive(nation.getUUID().toString())) {
            return "§cYour nation is not currently mobilized.";
        }
        int count = dataManager.getConscriptCount(nation.getUUID().toString());
        dataManager.setConscription(nation.getUUID().toString(), false, 0, 0, 0);

        chronicleManager.logEvent("Conscription", nation.getName() + " demobilized §e" + count + " §aconscripts.");
        return "§aDemobilized §e" + count + " §aconscripts. Combat damage bonus ended.";
    }

    public String conscriptionStatus(Nation nation) {
        if (!dataManager.isConscriptionActive(nation.getUUID().toString())) {
            return "§7" + nation.getName() + " is not currently mobilized.";
        }
        int count = dataManager.getConscriptCount(nation.getUUID().toString());
        long started = dataManager.getConscriptionStartedAt(nation.getUUID().toString());
        long expires = dataManager.getConscriptionExpiresAt(nation.getUUID().toString());
        long now = System.currentTimeMillis();
        long remainingMs = expires - now;
        long daysRemaining = remainingMs / (24 * 60 * 60 * 1000);
        long hoursRemaining = (remainingMs % (24 * 60 * 60 * 1000)) / (60 * 60 * 1000);
        long dailyUpkeep = (long) (count * DAILY_UPKEEP_PER_CONSCRIPT);

        List<String> lines = new ArrayList<>();
        lines.add("§6=== Conscription Status: §e" + nation.getName() + " §6===");
        lines.add("§2Status: §aMobilized");
        lines.add("§2Conscripts: §e" + count);
        lines.add("§2Combat Damage Bonus: §c+" + String.format("%.0f%%", COMBAT_DAMAGE_BONUS * 100));
        lines.add("§2Daily Upkeep: §e$" + dailyUpkeep);
        lines.add("§2Time Remaining: §f" + daysRemaining + "d " + hoursRemaining + "h");
        return String.join("\n", lines);
    }

    public double getCombatDamageBonus(String nationUuid) {
        if (!dataManager.isConscriptionActive(nationUuid)) return 0.0;
        return COMBAT_DAMAGE_BONUS;
    }

    public int getConscriptCount(String nationUuid) {
        if (!dataManager.isConscriptionActive(nationUuid)) return 0;
        return dataManager.getConscriptCount(nationUuid);
    }

    public long getDailyUpkeepCost(String nationUuid) {
        if (!dataManager.isConscriptionActive(nationUuid)) return 0;
        return (long) (dataManager.getConscriptCount(nationUuid) * DAILY_UPKEEP_PER_CONSCRIPT);
    }

    public boolean isMobilized(String nationUuid) {
        return dataManager.isConscriptionActive(nationUuid);
    }
}
