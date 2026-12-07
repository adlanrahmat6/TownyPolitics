package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

public class ExileManager {

    public static final long DEFAULT_EXILE_DURATION_MS = 30L * 24 * 60 * 60 * 1000; // 30 days
    public static final long DEFAULT_DEFECT_COOLDOWN_MS = 7L * 24 * 60 * 60 * 1000; // 7 days
    public static final double DEFECT_COST = 10000.0;

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    public ExileManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    public String exilePlayer(Nation nation, String playerName, long durationDays) {
        Resident resident;
        try {
            resident = TownyAPI.getInstance().getResident(playerName);
        } catch (Exception e) {
            return "§cResident not found: §e" + playerName + "§c.";
        }
        if (resident == null) {
            return "§cResident not found: §e" + playerName + "§c.";
        }
        if (!resident.hasNation()) {
            return "§c" + playerName + " is not in a nation.";
        }
        Resident nationLeader = getNationLeader(nation);
        if (nationLeader == null || !resident.getUUID().equals(nationLeader.getUUID())) {
            // Check if the player running this is the nation leader - we need the player context
            return "§cOnly the nation leader can exile players.";
        }
        Nation residentNation;
        try {
            residentNation = resident.getNation();
        } catch (Exception e) {
            return "§c" + playerName + " is not in a nation.";
        }
        if (!residentNation.equals(nation)) {
            return "§c" + playerName + " is not a member of your nation.";
        }

        long now = System.currentTimeMillis();
        long expiresAt = now + (durationDays * 24 * 60 * 60 * 1000L);

        dataManager.setExiled(resident.getUUID().toString(), true, nation.getUUID().toString(), now, expiresAt);

        chronicleManager.logEvent("Exile", nation.getName() + " exiled §e" + playerName
                + " §afor " + durationDays + " days.");
        Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[Exile] §a" + playerName
                + " §ahas been exiled from §e" + nation.getName() + "§a!")));

        return "§aExiled §e" + playerName + " §afrom " + nation.getName() + " §afor " + durationDays + " days.";
    }

    public String unexilePlayer(Nation nation, String playerName) {
        Resident resident;
        try {
            resident = TownyAPI.getInstance().getResident(playerName);
        } catch (Exception e) {
            return "§cResident not found: §e" + playerName + "§c.";
        }
        if (resident == null) {
            return "§cResident not found: §e" + playerName + "§c.";
        }
        if (!dataManager.isExiled(resident.getUUID().toString())) {
            return "§c" + playerName + " is not exiled.";
        }
        String exilingNation = dataManager.getExilingNation(resident.getUUID().toString());
        if (!nation.getUUID().toString().equals(exilingNation)) {
            return "§cOnly §e" + exilingNation + " §ccan unexile this player.";
        }

        dataManager.setExiled(resident.getUUID().toString(), false, null, 0, 0);

        chronicleManager.logEvent("Exile", nation.getName() + " unexiled §e" + playerName + "§a.");
        return "§aUnexiled §e" + playerName + "§a. They may rejoin " + nation.getName() + "§a.";
    }

    public String defectPlayer(Player player, Nation targetNation) {
        Resident resident = TownyAPI.getInstance().getResident(player);
        if (resident == null) {
            return "§cResident not found.";
        }
        if (!resident.hasNation()) {
            return "§cYou are not in a nation.";
        }
        Nation currentNation;
        try {
            currentNation = resident.getNation();
        } catch (Exception e) {
            return "§cYou are not in a nation.";
        }
        if (currentNation.equals(targetNation)) {
            return "§cYou are already in this nation.";
        }

        // Check defection cooldown
        long cooldownUntil = dataManager.getDefectionCooldown(resident.getUUID().toString());
        long now = System.currentTimeMillis();
        if (now < cooldownUntil) {
            long remaining = (cooldownUntil - now) / (24 * 60 * 60 * 1000);
            return "§cYou must wait §e" + remaining + " §cdays before defecting again.";
        }

        // Check if exiled
        if (dataManager.isExiled(resident.getUUID().toString())) {
            String exilingNation = dataManager.getExilingNation(resident.getUUID().toString());
            Nation exiling = TownyAPI.getInstance().getNation(java.util.UUID.fromString(exilingNation));
            return "§cYou are exiled from §e" + (exiling != null ? exiling.getName() : exilingNation)
                    + " §cand cannot defect.";
        }

        // Check cost
        if (resident.getAccount() == null || resident.getAccount().getHoldingBalance() < DEFECT_COST) {
            return "§cYou cannot afford the §e$" + String.format("%.2f", DEFECT_COST) + " §cdefection cost.";
        }

        // Chance of success based on stability difference
        double currentStability = getNationStability(currentNation);
        double targetStability = getNationStability(targetNation);
        double successChance = 0.50 + ((targetStability - currentStability) / 100.0);
        successChance = Math.max(0.10, Math.min(0.90, successChance));

        boolean success = ThreadLocalRandom.current().nextDouble() < successChance;

        if (success) {
            resident.getAccount().withdraw(DEFECT_COST, "Defection to " + targetNation.getName());
            dataManager.setDefectionCooldown(resident.getUUID().toString(), now + DEFAULT_DEFECT_COOLDOWN_MS);

            // Leave current nation
            dataManager.setDefectionCooldown(resident.getUUID().toString(), now + DEFAULT_DEFECT_COOLDOWN_MS);

            chronicleManager.logEvent("Defection", player.getName() + " defected from " + currentNation.getName()
                    + " to " + targetNation.getName() + "§a.");
            Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[Defection] §a" + player.getName()
                    + " §ahas defected from §e" + currentNation.getName() + " §ato §e" + targetNation.getName() + "§a!")));

            return "§aSuccessfully defected to " + targetNation.getName() + " §a(cost §e$"
                    + String.format("%.2f", DEFECT_COST) + "§a)!";
        } else {
            dataManager.setDefectionCooldown(resident.getUUID().toString(), now + DEFAULT_DEFECT_COOLDOWN_MS);

            chronicleManager.logEvent("Defection", player.getName() + " attempted to defect to " + targetNation.getName()
                    + " §abut failed§a.");
            return "§cDefection failed! You remain in " + currentNation.getName() + "§c.";
        }
    }

    public String exileStatus(String playerName) {
        Resident resident = TownyAPI.getInstance().getResident(playerName);
        if (resident == null) {
            return "§cResident not found: §e" + playerName + "§c.";
        }
        if (!dataManager.isExiled(resident.getUUID().toString())) {
            return "§7" + playerName + " is not exiled.";
        }
        String exilingNationUuid = dataManager.getExilingNation(resident.getUUID().toString());
        Nation exilingNation = TownyAPI.getInstance().getNation(java.util.UUID.fromString(exilingNationUuid));
        long exiledAt = dataManager.getExiledAt(resident.getUUID().toString());
        long expiresAt = dataManager.getExileExpiresAt(resident.getUUID().toString());
        long now = System.currentTimeMillis();
        long remainingMs = expiresAt - now;
        long daysRemaining = remainingMs / (24 * 60 * 60 * 1000);

        List<String> lines = new ArrayList<>();
        lines.add("§6=== Exile Status: §e" + playerName + " §6===");
        lines.add("§2Exiled by: §f" + (exilingNation != null ? exilingNation.getName() : exilingNationUuid));
        lines.add("§2Days remaining: §e" + daysRemaining);
        return String.join("\n", lines);
    }

    public String listExiled(Nation nation) {
        // We can't easily query all exiled residents by nation without scanning all exile entries
        // This is a simplified version
        return "§7Use §e/exile status <player> §7to check a specific player's exile status.";
    }

    public boolean isExiled(String residentUuid) {
        return dataManager.isExiled(residentUuid);
    }

    public boolean canDefect(String residentUuid) {
        long cooldownUntil = dataManager.getDefectionCooldown(residentUuid);
        long now = System.currentTimeMillis();
        return now >= cooldownUntil && !dataManager.isExiled(residentUuid);
    }

    private Resident getNationLeader(Nation nation) {
        try {
            Resident king = nation.getKing();
            if (king != null) {
                return king;
            }
        } catch (Exception e) {
            // Ignore
        }
        return null;
    }

    private double getNationStability(Nation nation) {
        // Default baseline stability
        return 50.0;
    }
}
