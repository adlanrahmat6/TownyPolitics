package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class VassalManager {

    private final TownyPolitics plugin;
    private final DataManager dataManager;

    // Key: Target Vassal Nation UUID, Value: Demanding Overlord Nation UUID
    public final Map<UUID, UUID> pendingSubjugations = new HashMap<>();

    public VassalManager(TownyPolitics plugin, DataManager dataManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
    }

    public void tickVassalTributes() {
        long dayMs = 86400000L;
        long now = System.currentTimeMillis();
        double configuredTributePercent = plugin.getConfig().getDouble("vassalage.daily-tribute-percent", 15.0);

        for (Nation vassal : TownyAPI.getInstance().getNations()) {
            UUID vassalId = vassal.getUUID();
            UUID overlordId = dataManager.getOverlord(vassalId);
            if (overlordId == null) continue;

            Nation overlord = TownyAPI.getInstance().getNation(overlordId);
            if (overlord == null) {
                dataManager.setOverlord(vassalId, null);
                continue;
            }

            if (now - dataManager.getLastTributeTime(vassalId) >= dayMs) {
                dataManager.setLastTributeTime(vassalId, now);
                double tributePercent = Math.min(configuredTributePercent,
                        dataManager.getVassalTributeCapPercent(vassalId));
                double balance = vassal.getAccount().getHoldingBalance();
                if (balance > 0 && tributePercent > 0) {
                    double tribute = balance * (tributePercent / 100.0);
                    vassal.getAccount().withdraw(tribute, "Daily vassal tribute to " + overlord.getName());
                    overlord.getAccount().deposit(tribute, "Daily vassal tribute from " + vassal.getName());

                    notifyNation(vassal, String.format("§6[Vassalage] §ePaid daily tribute of §c$%.2f §e(%.0f%%) to overlord §b%s§e.",
                            tribute, tributePercent, overlord.getName()));
                    notifyNation(overlord, String.format("§6[Vassalage] §aReceived daily tribute of §e$%.2f §afrom vassal §b%s§a.",
                            tribute, vassal.getName()));
                }
            }
        }
    }

    public void notifyNation(Nation nation, String msg) {
        for (Resident res : nation.getResidents()) {
            Player p = Bukkit.getPlayer(res.getUUID());
            if (p != null && p.isOnline()) {
                p.sendMessage(Component.text(msg));
            }
        }
    }
}
