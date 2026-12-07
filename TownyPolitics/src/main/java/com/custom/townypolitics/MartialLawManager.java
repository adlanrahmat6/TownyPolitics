package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;

import java.util.UUID;

public class MartialLawManager {

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    public MartialLawManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    public String declareMartialLaw(Nation nation, Resident declarer, long durationHours) {
        if (!declarer.isKing()) return "§cOnly the Nation Leader can declare martial law.";
        if (dataManager.isMartialLawActive(nation.getUUID())) {
            return "§cMartial law is already active in " + nation.getName() + ".";
        }
        if (durationHours < 1 || durationHours > 720) return "§cDuration must be between 1 and 720 hours.";

        long start = System.currentTimeMillis();
        long expires = start + durationHours * 60 * 60 * 1000L;

        dataManager.setMartialLawActive(nation.getUUID(), true);
        dataManager.setMartialLawStart(nation.getUUID(), start);
        dataManager.setMartialLawDeclaredBy(nation.getUUID(), declarer.getUUID());
        dataManager.setMartialLawExpiresAt(nation.getUUID(), expires);

        chronicleManager.logEvent("Politics", nation.getName() + " declared martial law for " + durationHours + "h.");
        Bukkit.broadcastMessage(Component.text("§6[Martial Law] §c" + nation.getName()
                + " §ahas declared martial law (§e" + durationHours + "h§a)!").toString());

        return "§aMartial law declared in §e" + nation.getName() + " §afor §e" + durationHours + "h§a.";
    }

    public String liftMartialLaw(Nation nation, Resident actor) {
        if (!actor.isKing()) return "§cOnly the Nation Leader can lift martial law.";
        if (!dataManager.isMartialLawActive(nation.getUUID())) {
            return "§cMartial law is not active in " + nation.getName() + ".";
        }
        dataManager.setMartialLawActive(nation.getUUID(), false);
        chronicleManager.logEvent("Politics", nation.getName() + " lifted martial law.");
        Bukkit.broadcastMessage(Component.text("§6[Martial Law] §a" + nation.getName() + " §ahas lifted martial law.").toString());
        return "§aMartial law lifted in §e" + nation.getName() + "§a.";
    }

    public boolean isMartialLawActive(Nation nation) {
        return dataManager.isMartialLawActive(nation.getUUID());
    }

    public String martialLawStatus(Nation nation) {
        if (!dataManager.isMartialLawActive(nation.getUUID())) {
            return "§7Martial law is not active in §e" + nation.getName() + "§7.";
        }
        long expires = dataManager.getMartialLawExpiresAt(nation.getUUID());
        UUID declaredById = dataManager.getMartialLawDeclaredBy(nation.getUUID());
        Resident declaredBy = declaredById != null ? TownyAPI.getInstance().getResident(declaredById) : null;
        long remaining = expires - System.currentTimeMillis();
        String timeLeft = remaining > 0 ? remaining / (60 * 60 * 1000) + "h" : "Expired";
        return "§6Martial Law in §e" + nation.getName() + "§6:\n"
                + "§2Declared by: §f" + (declaredBy != null ? declaredBy.getName() : "Unknown") + "\n"
                + "§2Time remaining: §f" + timeLeft;
    }

    public void tickMartialLaw() {
        long now = System.currentTimeMillis();
        for (Nation nation : TownyAPI.getInstance().getNations()) {
            if (!dataManager.isMartialLawActive(nation.getUUID())) continue;
            long expires = dataManager.getMartialLawExpiresAt(nation.getUUID());
            if (now > expires) {
                dataManager.setMartialLawActive(nation.getUUID(), false);
                chronicleManager.logEvent("Politics", nation.getName() + " martial law expired.");
            }
        }
    }
}
