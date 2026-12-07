package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;

import java.util.*;
import java.util.stream.Collectors;

public class WarManager {

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    public WarManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    public String declareWar(Nation attacker, Nation defender, Resident declarer) {
        if (!declarer.isKing()) return "§cOnly the Nation Leader can declare war.";
        if (attacker.equals(defender)) return "§cCannot declare war on your own nation.";
        List<String> enemies = dataManager.getWarEnemies(attacker.getUUID());
        if (enemies.contains(defender.getUUID().toString())) {
            return "§c" + attacker.getName() + " is already at war with " + defender.getName() + ".";
        }
        enemies.add(defender.getUUID().toString());
        dataManager.setWarEnemies(attacker.getUUID(), enemies);
        dataManager.setWarDeclaredAt(attacker.getUUID(), System.currentTimeMillis());
        dataManager.setWarScore(attacker.getUUID(), 0.0);
        dataManager.setWarScore(defender.getUUID(), 0.0);

        chronicleManager.logEvent("War", attacker.getName() + " declared war on " + defender.getName() + ".");
        Bukkit.broadcastMessage(Component.text("§6[War] §c" + attacker.getName()
                + " §ahas declared war on §e" + defender.getName() + "§a!").toString());
        return "§aWar declared on §e" + defender.getName() + "§a! War score reset.";
    }

    public String endWar(Nation attacker, Nation defender, Resident actor) {
        if (!actor.isKing()) return "§cOnly the Nation Leader can end a war.";
        List<String> enemies = dataManager.getWarEnemies(attacker.getUUID());
        if (!enemies.contains(defender.getUUID().toString())) {
            return "§c" + attacker.getName() + " is not at war with " + defender.getName() + ".";
        }
        enemies.remove(defender.getUUID().toString());
        dataManager.setWarEnemies(attacker.getUUID(), enemies);
        dataManager.setWarScore(attacker.getUUID(), 0.0);
        dataManager.setWarScore(defender.getUUID(), 0.0);

        chronicleManager.logEvent("War", "War between " + attacker.getName() + " and " + defender.getName() + " has ended.");
        Bukkit.broadcastMessage(Component.text("§6[War] §aThe war between §e" + attacker.getName()
                + " §aand §e" + defender.getName() + " §ahas ended.").toString());
        return "§aWar with §e" + defender.getName() + " §ahas ended.";
    }

    public void addWarScore(Nation nation, double delta, String reason) {
        dataManager.addWarScore(nation.getUUID(), delta);
        chronicleManager.logEvent("War", nation.getName() + " war score changed by §e" + delta
                + "§a (§f" + reason + "§a). Total: §e" + dataManager.getWarScore(nation.getUUID()));
    }

    public boolean isAtWar(Nation nation) {
        return !dataManager.getWarEnemies(nation.getUUID()).isEmpty();
    }

    public String warStatus(Nation nation) {
        List<String> enemies = dataManager.getWarEnemies(nation.getUUID());
        double score = dataManager.getWarScore(nation.getUUID());
        long declaredAt = dataManager.getWarDeclaredAt(nation.getUUID());
        List<String> lines = new ArrayList<>();
        lines.add("§6=== War Status: §e" + nation.getName() + " §6===");
        lines.add("§2At War: §" + (enemies.isEmpty() ? "a" : "c") + (enemies.isEmpty() ? "No" : "Yes (" + enemies.size() + ")"));
        if (!enemies.isEmpty()) {
            lines.add("§2War Score: §e" + String.format("%.1f", score));
            lines.add("§2Enemies:");
            for (String enemyId : enemies) {
                Nation enemy = TownyAPI.getInstance().getNation(UUID.fromString(enemyId));
                lines.add("  §7- §f" + (enemy != null ? enemy.getName() : enemyId));
            }
            long declaredFor = declaredAt > 0 ? (System.currentTimeMillis() - declaredAt) / (60 * 60 * 1000) : 0;
            lines.add("§2Declared: §f" + declaredFor + "h ago");
        }
        return String.join("\n", lines);
    }

    public void tickWar() {
        // Passive war score decay / occupation bonuses could go here
    }
}
