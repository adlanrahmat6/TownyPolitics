package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;

import java.util.UUID;

public class ConquestManager {

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;
    private final CivilWarManager civilWarManager;

    public ConquestManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager,
                           CivilWarManager civilWarManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
        this.civilWarManager = civilWarManager;
    }

    public String occupyNation(Nation occupier, Nation target, Resident actor) {
        if (!actor.isKing()) return "§cOnly the Nation Leader can order an occupation.";
        if (occupier.equals(target)) return "§cCannot occupy your own nation.";
        if (dataManager.isTerritoryOccupied(target.getUUID())) {
            return "§c" + target.getName() + " is already occupied.";
        }

        dataManager.setTerritoryOccupied(target.getUUID(), true);
        dataManager.setOccupyingNation(target.getUUID(), occupier.getUUID());
        dataManager.setOccupationStart(target.getUUID(), System.currentTimeMillis());
        dataManager.setOccupationTax(target.getUUID(), 25.0);

        chronicleManager.logEvent("War", nationName(occupier) + " occupied " + nationName(target) + ".");
        Bukkit.broadcastMessage(Component.text("§6[Conquest] §c" + nationName(target)
                + " §ahas been occupied by §e" + nationName(occupier) + "§a!").toString());

        return "§aOccupied §e" + target.getName() + "§a! Occupation tax set to 25%.";
    }

    public String liberateNation(Nation occupier, Nation target, Resident actor) {
        if (!actor.isKing()) return "§cOnly the Nation Leader can order a liberation.";
        if (!dataManager.isTerritoryOccupied(target.getUUID())) {
            return "§c" + target.getName() + " is not occupied.";
        }
        UUID occupierId = dataManager.getOccupyingNation(target.getUUID());
        if (occupierId == null || !occupierId.equals(occupier.getUUID())) {
            return "§c" + target.getName() + " is not occupied by your nation.";
        }

        dataManager.setTerritoryOccupied(target.getUUID(), false);
        dataManager.setOccupyingNation(target.getUUID(), null);
        dataManager.setOccupationStart(target.getUUID(), 0L);
        dataManager.setOccupationTax(target.getUUID(), 0.0);

        chronicleManager.logEvent("War", nationName(target) + " was liberated from " + nationName(occupier) + ".");
        Bukkit.broadcastMessage(Component.text("§6[Conquest] §a" + nationName(target) + " §ahas been liberated!").toString());

        return "§aLiberated §e" + target.getName() + "§a!";
    }

    public String occupationStatus(Nation nation) {
        if (!dataManager.isTerritoryOccupied(nation.getUUID())) {
            return "§7" + nation.getName() + " §7is not occupied.";
        }
        UUID occupierId = dataManager.getOccupyingNation(nation.getUUID());
        Nation occupier = occupierId != null ? TownyAPI.getInstance().getNation(occupierId) : null;
        long start = dataManager.getOccupationStart(nation.getUUID());
        double tax = dataManager.getOccupationTax(nation.getUUID());
        long occupiedFor = (System.currentTimeMillis() - start) / (60 * 60 * 1000);
        return "§6Occupation Status for §e" + nation.getName() + "§6:\n"
                + "§2Occupied by: §f" + (occupier != null ? occupier.getName() : "Unknown") + "\n"
                + "§2Occupation tax: §e" + tax + "%\n"
                + "§2Occupied for: §f" + occupiedFor + "h";
    }

    public void tickOccupation() {
        long now = System.currentTimeMillis();
        long dayMs = 86400000L;

        for (Nation nation : TownyAPI.getInstance().getNations()) {
            if (!dataManager.isTerritoryOccupied(nation.getUUID())) continue;
            long start = dataManager.getOccupationStart(nation.getUUID());
            if (now - start < dayMs) continue;

            dataManager.setOccupationStart(nation.getUUID(), now);
            double tax = dataManager.getOccupationTax(nation.getUUID());
            UUID occupierId = dataManager.getOccupyingNation(nation.getUUID());
            if (tax > 0 && occupierId != null) {
                Nation occupier = TownyAPI.getInstance().getNation(occupierId);
                Resident occupierKing = occupier != null ? TownyAPI.getInstance().getResident(occupier.getKing().getUUID()) : null;
                if (occupierKing != null && occupierKing.getAccount() != null) {
                    // Simplified: collect from towns; here we just credit the occupier leader symbolically
                    occupierKing.getAccount().deposit(100.0, "Occupation tribute from " + nation.getName());
                }
            }
        }
    }

    private String nationName(Nation n) { return n == null ? "Unknown" : n.getName(); }
}
