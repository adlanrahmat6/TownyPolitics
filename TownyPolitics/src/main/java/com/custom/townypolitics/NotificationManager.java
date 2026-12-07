package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import com.palmergames.bukkit.towny.object.Town;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.logging.Level;

public class NotificationManager {

    public enum NotificationType {
        ELECTION_STARTED, ELECTION_ENDED, ELECTION_CANDIDACY,
        SIEGE_STARTED, SIEGE_ENDED, WAR_DECLARED, WAR_ENDED,
        PROPAGANDA_LAUNCHED, PROPAGANDA_COUNTERED, PROPAGANDA_EXPIRED,
        SCANDAL_UNCOVERED, SCANDAL_EXPOSED, SCANDAL_SUPPRESSED, SCANDAL_EXPIRED,
        HOLIDAY_DECLARED, HOLIDAY_ENDED, HOLIDAY_EXPIRING,
        EXILE_ISSUED, EXILE_REMOVED, DEFECT_ATTEMPT, DEFECT_SUCCESS, DEFECT_FAILED,
        MONUMENT_BUILT, MONUMENT_DEMOLISHED,
        IDEOLOGY_EVENT,
        STABILITY_WARNING, STABILITY_CRITICAL, CIVIL_WAR_TRIGGERED,
        CHRONICLE_ENTRY,
        GLOBAL_EVENT_STARTED, GLOBAL_EVENT_ENDED,
        WONDER_CONTRIBUTION, WONDER_COMPLETED,
        CUSTOM
    }

    public enum DeliveryMethod {
        CHAT, TITLE, SUBTITLE, ACTION_BAR, BOSS_BAR
    }

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    private boolean enabled;
    private Map<NotificationType, Set<DeliveryMethod>> defaultMethods;
    private Map<String, Set<DeliveryMethod>> nationOverrides;
    private Map<UUID, Set<DeliveryMethod>> playerOverrides;
    private int queueProcessInterval;
    private final ConcurrentLinkedQueue<Notification> queue = new ConcurrentLinkedQueue<>();

    public NotificationManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
        loadConfig();
        if (enabled) {
            startQueueProcessor();
        }
    }

    private void loadConfig() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("notifications");
        if (section == null) {
            enabled = false;
            return;
        }
        enabled = section.getBoolean("enabled", false);
        if (!enabled) return;

        queueProcessInterval = section.getInt("queue-process-interval-ticks", 20);

        defaultMethods = new EnumMap<>(NotificationType.class);
        for (NotificationType type : NotificationType.values()) {
            String key = type.name().toLowerCase();
            if (section.isConfigurationSection(key + ".methods")) {
                List<String> methods = section.getStringList(key + ".methods");
                Set<DeliveryMethod> set = new HashSet<>();
                for (String m : methods) {
                    try { set.add(DeliveryMethod.valueOf(m.toUpperCase())); } catch (Exception ignored) {}
                }
                if (!set.isEmpty()) defaultMethods.put(type, set);
            }
        }

        // Default fallbacks
        if (defaultMethods.isEmpty()) {
            defaultMethods.put(NotificationType.ELECTION_STARTED, Set.of(DeliveryMethod.CHAT, DeliveryMethod.TITLE));
            defaultMethods.put(NotificationType.ELECTION_ENDED, Set.of(DeliveryMethod.CHAT, DeliveryMethod.TITLE));
            defaultMethods.put(NotificationType.SIEGE_STARTED, Set.of(DeliveryMethod.CHAT, DeliveryMethod.ACTION_BAR));
            defaultMethods.put(NotificationType.SIEGE_ENDED, Set.of(DeliveryMethod.CHAT, DeliveryMethod.TITLE));
            defaultMethods.put(NotificationType.WAR_DECLARED, Set.of(DeliveryMethod.CHAT, DeliveryMethod.TITLE));
            defaultMethods.put(NotificationType.WAR_ENDED, Set.of(DeliveryMethod.CHAT, DeliveryMethod.TITLE));
            defaultMethods.put(NotificationType.PROPAGANDA_LAUNCHED, Set.of(DeliveryMethod.CHAT, DeliveryMethod.ACTION_BAR));
            defaultMethods.put(NotificationType.SCANDAL_UNCOVERED, Set.of(DeliveryMethod.CHAT, DeliveryMethod.TITLE));
            defaultMethods.put(NotificationType.HOLIDAY_DECLARED, Set.of(DeliveryMethod.CHAT, DeliveryMethod.TITLE));
            defaultMethods.put(NotificationType.EXILE_ISSUED, Set.of(DeliveryMethod.CHAT, DeliveryMethod.TITLE));
            defaultMethods.put(NotificationType.DEFECT_ATTEMPT, Set.of(DeliveryMethod.CHAT));
            defaultMethods.put(NotificationType.MONUMENT_BUILT, Set.of(DeliveryMethod.CHAT, DeliveryMethod.TITLE));
            defaultMethods.put(NotificationType.IDEOLOGY_EVENT, Set.of(DeliveryMethod.CHAT, DeliveryMethod.TITLE));
            defaultMethods.put(NotificationType.STABILITY_WARNING, Set.of(DeliveryMethod.ACTION_BAR));
            defaultMethods.put(NotificationType.STABILITY_CRITICAL, Set.of(DeliveryMethod.TITLE, DeliveryMethod.ACTION_BAR));
            defaultMethods.put(NotificationType.CIVIL_WAR_TRIGGERED, Set.of(DeliveryMethod.CHAT, DeliveryMethod.TITLE, DeliveryMethod.BOSS_BAR));
            defaultMethods.put(NotificationType.GLOBAL_EVENT_STARTED, Set.of(DeliveryMethod.CHAT, DeliveryMethod.TITLE));
            defaultMethods.put(NotificationType.GLOBAL_EVENT_ENDED, Set.of(DeliveryMethod.CHAT, DeliveryMethod.TITLE));
            defaultMethods.put(NotificationType.WONDER_COMPLETED, Set.of(DeliveryMethod.CHAT, DeliveryMethod.TITLE));
        }

        nationOverrides = new ConcurrentHashMap<>();
        if (section.isConfigurationSection("nation-overrides")) {
            for (String nationName : section.getConfigurationSection("nation-overrides").getKeys(false)) {
                ConfigurationSection ns = section.getConfigurationSection("nation-overrides." + nationName);
                for (String typeStr : ns.getKeys(false)) {
                    try {
                        NotificationType type = NotificationType.valueOf(typeStr.toUpperCase());
                        List<String> methods = ns.getStringList(typeStr);
                        Set<DeliveryMethod> set = new HashSet<>();
                        for (String m : methods) {
                            try { set.add(DeliveryMethod.valueOf(m.toUpperCase())); } catch (Exception ignored) {}
                        }
                        if (!set.isEmpty()) nationOverrides.put(nationName + ":" + type.name(), set);
                    } catch (Exception ignored) {}
                }
            }
        }

        playerOverrides = new ConcurrentHashMap<>();
    }

    private void startQueueProcessor() {
        new BukkitRunnable() {
            @Override
            public void run() {
                processQueue();
            }
        }.runTaskTimer(plugin, queueProcessInterval, queueProcessInterval);
    }

    private void processQueue() {
        Notification notification;
        while ((notification = queue.poll()) != null) {
            deliver(notification);
        }
    }

    public void sendNotification(NotificationType type, String message) {
        sendNotification(type, message, null, null);
    }

    public void sendNotification(NotificationType type, String message, Nation targetNation) {
        sendNotification(type, message, targetNation, null);
    }

    public void sendNotification(NotificationType type, String message, Nation targetNation, Player specificPlayer) {
        queue.offer(new Notification(type, message, targetNation, specificPlayer, System.currentTimeMillis()));
    }

    public void sendToAll(NotificationType type, String message) {
        queue.offer(new Notification(type, message, null, null, System.currentTimeMillis()));
    }

    private void deliver(Notification notification) {
        Set<DeliveryMethod> methods = resolveMethods(notification);
        if (methods.isEmpty()) return;

        Set<Player> recipients = resolveRecipients(notification);
        
        for (Player player : recipients) {
            if (!player.isOnline()) continue;
            
            for (DeliveryMethod method : methods) {
                try {
                    switch (method) {
                        case CHAT -> player.sendMessage(notification.message());
                        case TITLE -> player.sendTitle("§6" + notification.type().name().replace('_', ' '), notification.message(), 10, 70, 20);
                        case SUBTITLE -> player.sendTitle("", notification.message(), 10, 70, 20);
                        case ACTION_BAR -> player.sendActionBar("§e" + notification.message());
                        case BOSS_BAR -> {
                            player.sendTitle("§c§l" + notification.type().name().replace('_', ' '), notification.message(), 10, 100, 20);
                        }
                    }
                } catch (Exception e) {
                    plugin.getLogger().log(Level.FINE, "Failed to deliver notification via " + method, e);
                }
            }
        }
    }

    private Set<DeliveryMethod> resolveMethods(Notification notification) {
        // Player override
        if (notification.specificPlayer() != null) {
            Set<DeliveryMethod> playerMethods = playerOverrides.get(notification.specificPlayer().getUniqueId());
            if (playerMethods != null) return playerMethods;
        }
        
        // Nation override
        if (notification.targetNation() != null) {
            String key = notification.targetNation().getName() + ":" + notification.type().name();
            Set<DeliveryMethod> nationMethods = nationOverrides.get(key);
            if (nationMethods != null) return nationMethods;
        }
        
        // Default
        return defaultMethods.getOrDefault(notification.type(), Set.of(DeliveryMethod.CHAT));
    }

    private Set<Player> resolveRecipients(Notification notification) {
        Set<Player> recipients = new HashSet<>();
        
        if (notification.specificPlayer() != null && notification.specificPlayer().isOnline()) {
            recipients.add(notification.specificPlayer());
            return recipients;
        }
        
        if (notification.targetNation() != null) {
            for (Resident r : notification.targetNation().getResidents()) {
                Player p = r.getPlayer();
                if (p != null && p.isOnline()) recipients.add(p);
            }
        } else {
            // Global - all online players
            recipients.addAll(Bukkit.getOnlinePlayers());
        }
        
        return recipients;
    }

    public void setPlayerOverride(UUID playerUuid, Set<DeliveryMethod> methods) {
        playerOverrides.put(playerUuid, methods);
    }

    public void clearPlayerOverride(UUID playerUuid) {
        playerOverrides.remove(playerUuid);
    }

    public void setNationOverride(String nationName, NotificationType type, Set<DeliveryMethod> methods) {
        nationOverrides.put(nationName + ":" + type.name(), methods);
    }

    public void clearNationOverride(String nationName, NotificationType type) {
        nationOverrides.remove(nationName + ":" + type.name());
    }

    public void reload() {
        loadConfig();
    }

    public boolean isEnabled() {
        return enabled;
    }

    // Convenience methods for common notifications
    public void notifyElectionStarted(Nation nation) {
        sendNotification(NotificationType.ELECTION_STARTED, 
            "Elections have begun in " + nation.getName() + "! Cast your vote with /nationvote", nation);
    }

    public void notifyElectionEnded(Nation nation, String winner) {
        sendNotification(NotificationType.ELECTION_ENDED,
            "Elections concluded in " + nation.getName() + ". Winner: " + winner, nation);
    }

    public void notifySiegeStarted(Nation attacker, Nation defender, String attackerTown, String defenderTown) {
        String msg = attacker.getName() + " (" + attackerTown + ") has laid siege to " + defender.getName() + " (" + defenderTown + ")!";
        sendNotification(NotificationType.SIEGE_STARTED, msg, defender);
        sendNotification(NotificationType.SIEGE_STARTED, msg, attacker);
    }

    public void notifySiegeEnded(Nation winner, Nation loser) {
        String msg = winner.getName() + " has won the siege against " + loser.getName() + "!";
        sendNotification(NotificationType.SIEGE_ENDED, msg, winner);
        sendNotification(NotificationType.SIEGE_ENDED, msg, loser);
    }

    public void notifyWarDeclared(Nation attacker, Nation defender) {
        String msg = attacker.getName() + " has declared war on " + defender.getName() + "!";
        sendNotification(NotificationType.WAR_DECLARED, msg, attacker);
        sendNotification(NotificationType.WAR_DECLARED, msg, defender);
    }

    public void notifyWarEnded(Nation nation, String reason) {
        String msg = nation.getName() + "'s war has ended: " + reason;
        sendNotification(NotificationType.WAR_ENDED, msg, nation);
    }

    public void notifyPropagandaLaunched(Nation source, Nation target, String type) {
        String msg = source.getName() + " launched " + type + " propaganda against " + target.getName() + "!";
        sendNotification(NotificationType.PROPAGANDA_LAUNCHED, msg, target);
        sendNotification(NotificationType.PROPAGANDA_LAUNCHED, msg, source);
    }

    public void notifyScandalUncovered(Nation investigator, Nation target, String type) {
        String msg = investigator.getName() + " uncovered " + type + " scandal in " + target.getName() + "!";
        sendNotification(NotificationType.SCANDAL_UNCOVERED, msg, target);
        sendNotification(NotificationType.SCANDAL_UNCOVERED, msg, investigator);
    }

    public void notifyHolidayDeclared(Nation nation, String type) {
        String msg = nation.getName() + " declared a " + type + " holiday!";
        sendNotification(NotificationType.HOLIDAY_DECLARED, msg, nation);
    }

    public void notifyExileIssued(Nation nation, String playerName, int days) {
        String msg = playerName + " has been exiled from " + nation.getName() + " for " + days + " days.";
        sendNotification(NotificationType.EXILE_ISSUED, msg, nation);
    }

    public void notifyDefectAttempt(Player player, Nation target, boolean success) {
        String msg = success 
            ? player.getName() + " successfully defected to " + target.getName() + "!"
            : player.getName() + " failed to defect to " + target.getName() + ".";
        sendNotification(NotificationType.DEFECT_ATTEMPT, msg, null, player);
    }

    public void notifyMonumentBuilt(Nation nation, String type) {
        String msg = nation.getName() + " constructed the " + type + "!";
        sendNotification(NotificationType.MONUMENT_BUILT, msg, nation);
    }

    public void notifyIdeologyEvent(String eventType, List<String> affected) {
        String msg = "Ideology Event: " + eventType + " affected " + affected.size() + " nations.";
        sendNotification(NotificationType.IDEOLOGY_EVENT, msg);
    }

    public void notifyStabilityWarning(Nation nation, double stability) {
        String msg = "⚠ " + nation.getName() + " stability is low: " + String.format("%.1f%%", stability);
        if (stability < 15) {
            sendNotification(NotificationType.STABILITY_CRITICAL, msg, nation);
        } else {
            sendNotification(NotificationType.STABILITY_WARNING, msg, nation);
        }
    }

    public void notifyCivilWarTriggered(Nation nation) {
        String msg = "🌪 CIVIL WAR TRIGGERED in " + nation.getName() + "! Rebel nation formed.";
        sendNotification(NotificationType.CIVIL_WAR_TRIGGERED, msg, nation);
    }

    public void notifyGlobalEventStarted(String eventType) {
        String msg = "Global Event started: " + eventType;
        sendNotification(NotificationType.GLOBAL_EVENT_STARTED, msg);
    }

    public void notifyGlobalEventEnded(String eventType) {
        String msg = "Global Event ended: " + eventType;
        sendNotification(NotificationType.GLOBAL_EVENT_ENDED, msg);
    }

    public void notifyWonderCompleted(Nation nation, String wonderName) {
        String msg = nation.getName() + " completed the " + wonderName + "!";
        sendNotification(NotificationType.WONDER_COMPLETED, msg);
    }

    // Record for queued notifications
    private record Notification(
        NotificationType type,
        String message,
        Nation targetNation,
        Player specificPlayer,
        long timestamp
    ) {}
}
