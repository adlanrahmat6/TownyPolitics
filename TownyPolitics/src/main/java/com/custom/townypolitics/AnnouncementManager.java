package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;

import java.util.UUID;

public class AnnouncementManager {

    private static final long ANNOUNCEMENT_WINDOW_MS = 60L * 60L * 1000L;

    private final TownyPolitics plugin;
    private final DataManager dataManager;

    public AnnouncementManager(TownyPolitics plugin, DataManager dataManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
    }

    public void tickAnnouncements() {
        if (!plugin.getConfig().getBoolean("announcements.enabled", true)) return;
        long now = System.currentTimeMillis();
        announceElections(now);
        announceCongress(now);
        announceTreatyExpirations(now);
    }

    private void announceElections(long now) {
        for (Nation nation : TownyAPI.getInstance().getNations()) {
            long scheduled = dataManager.getScheduledElectionTime(nation.getUUID());
            if (isUpcoming(scheduled, now) && markOnce(nation.getUUID() + "_election", scheduled)) {
                Bukkit.broadcast(Component.text("[TownyPolitics] Leadership election for "
                        + nation.getName() + " begins within one hour."));
            }
        }
    }

    private void announceCongress(long now) {
        String effect = dataManager.getCongressScheduledEffect();
        long lastSession = dataManager.getCongressLastSession();
        if (effect.isBlank() || lastSession <= 0L) return;
        long nextSession = lastSession + dataManager.getCongressIntervalDays() * 86_400_000L;
        if (isUpcoming(nextSession, now) && markOnce("congress", nextSession)) {
            Bukkit.broadcast(Component.text("[TownyPolitics] World Congress session for "
                    + effect + " begins within one hour."));
        }
    }

    private void announceTreatyExpirations(long now) {
        var nations = TownyAPI.getInstance().getNations().stream().toList();
        for (int i = 0; i < nations.size(); i++) {
            Nation first = nations.get(i);
            for (int j = i + 1; j < nations.size(); j++) {
                Nation second = nations.get(j);
                for (TreatyManager.TreatyType type : TreatyManager.TreatyType.values()) {
                    long expiry = dataManager.getTreatyExpiry(first.getUUID(), second.getUUID(), type.name());
                    if (!isUpcoming(expiry, now)) continue;
                    String announcementId = first.getUUID() + "_" + second.getUUID() + "_" + type.name();
                    if (markOnce(announcementId, expiry)) {
                        Bukkit.broadcast(Component.text("[TownyPolitics] " + type.getDisplayName()
                                + " between " + first.getName() + " and " + second.getName()
                                + " expires within one hour."));
                    }
                }
            }
        }
    }

    private boolean markOnce(String id, long scheduledAt) {
        if (dataManager.wasAnnouncementSent(id, scheduledAt)) return false;
        dataManager.markAnnouncementSent(id, scheduledAt);
        return true;
    }

    private boolean isUpcoming(long timestamp, long now) {
        long remaining = timestamp - now;
        return timestamp > 0L && remaining > 0L && remaining <= ANNOUNCEMENT_WINDOW_MS;
    }
}
