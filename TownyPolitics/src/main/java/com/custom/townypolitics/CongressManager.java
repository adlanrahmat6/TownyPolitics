package com.custom.townypolitics;

import com.palmergames.bukkit.towny.object.Nation;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.*;

public class CongressManager {

    public enum ResolutionEffect {
        FREE_TRADE("Global Free Trade", Material.EMERALD,
                "Cuts all political & stability deposit taxes by 50% globally."),
        ARMS_CONTROL("Global Arms Control", Material.SHIELD,
                "Reduces military & SiegeWar combat damage bonuses by 10% globally."),
        PEACEKEEPING("UN Peacekeeping Mandate", Material.WHITE_BANNER,
                "Grants +10% Nation Stability to every nation on the server."),
        AGRICULTURAL_RELIEF("Global Agricultural Relief", Material.WHEAT,
                "Boosts crop growth rate by +15% across all towns globally."),
        UPKEEP_REFORM("Global Upkeep Reform", Material.GOLD_INGOT,
                "Reduces daily town and nation upkeep costs by 15% globally."),
        NONE("None", Material.BARRIER, "No active global UN resolution.");

        private final String displayName;
        private final Material icon;
        private final String description;

        ResolutionEffect(String displayName, Material icon, String description) {
            this.displayName = displayName;
            this.icon = icon;
            this.description = description;
        }

        public String getDisplayName() { return displayName; }
        public Material getIcon() { return icon; }
        public String getDescription() { return description; }

        public static ResolutionEffect fromString(String raw) {
            if (raw == null || raw.isEmpty()) return null;
            try { return valueOf(raw.toUpperCase()); } catch (IllegalArgumentException e) { return null; }
        }
    }

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    private final Map<UUID, Location> staffPos1 = new HashMap<>();
    private final Map<UUID, Location> staffPos2 = new HashMap<>();

    public CongressManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    // --- Staff 3D UN HQ Region Setup ---
    public void setStaffPos1(Player player, Location loc) {
        staffPos1.put(player.getUniqueId(), loc.getBlock().getLocation());
        player.sendMessage("§a[UN HQ] Staff Position 1 set to §e(" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + ")§a.");
    }

    public void setStaffPos2(Player player, Location loc) {
        staffPos2.put(player.getUniqueId(), loc.getBlock().getLocation());
        player.sendMessage("§a[UN HQ] Staff Position 2 set to §e(" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + ")§a.");
    }

    public String saveAssemblyZone(Player player) {
        Location p1 = staffPos1.get(player.getUniqueId());
        Location p2 = staffPos2.get(player.getUniqueId());
        if (p1 == null || p2 == null || p1.getWorld() == null || !p1.getWorld().equals(p2.getWorld())) {
            return "§cSet both UN HQ corners in the same world first using §e/congress admin pos1 §cand §e/congress admin pos2§c!";
        }
        int minX = Math.min(p1.getBlockX(), p2.getBlockX());
        int minY = Math.min(p1.getBlockY(), p2.getBlockY());
        int minZ = Math.min(p1.getBlockZ(), p2.getBlockZ());
        int maxX = Math.max(p1.getBlockX(), p2.getBlockX());
        int maxY = Math.max(p1.getBlockY(), p2.getBlockY());
        int maxZ = Math.max(p1.getBlockZ(), p2.getBlockZ());

        dataManager.setCongressBounds(p1.getWorld().getName(), minX, minY, minZ, maxX, maxY, maxZ);
        return "§a§l[World Congress] §aProtected UN Assembly 3D zone saved! Players must stand inside this building to vote.";
    }

    public String setCongressWarp(Player player) {
        dataManager.setCongressWarp(player.getLocation());
        return "§a§l[World Congress] §aUN Assembly diplomatic warp location set to your current position!";
    }

    public Location getCongressWarp() {
        return dataManager.getCongressWarp();
    }

    public boolean hasAssemblyZone() {
        return dataManager.hasCongressBounds();
    }

    public boolean isInsideAssembly(Location loc) {
        if (loc == null || loc.getWorld() == null || !dataManager.hasCongressBounds()) return false;
        return dataManager.isInsideCongressBounds(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
    }

    // --- Staff Control: Cycle Interval (1 to 365 real-life days) ---
    public String setResolutionIntervalDays(int days) {
        if (days < 1 || days > 365) {
            return "§cResolution cycle interval must be between §e1 §cand §e365 §creal-life days!";
        }
        dataManager.setCongressIntervalDays(days);
        return "§a§l[World Congress] §aResolution cycle interval updated to §b" + days + " real-life day(s)§a!";
    }

    public int getResolutionIntervalDays() {
        return dataManager.getCongressIntervalDays();
    }

    // --- Staff Control: Voting Duration (5 minutes up to 5 days = 7200 minutes) ---
    public String setVotingDurationMinutes(int minutes) {
        if (minutes < 5 || minutes > 7200) {
            return "§cVoting duration must be between §e5 minutes §cand §e7200 minutes (5 days)§c!";
        }
        dataManager.setCongressVotingDurationMinutes(minutes);
        return "§a§l[World Congress] §aVoting window duration set to §b" + formatDuration(minutes) + "§a!";
    }

    public int getVotingDurationMinutes() {
        return dataManager.getCongressVotingDurationMinutes();
    }

    public static String formatDuration(int totalMinutes) {
        if (totalMinutes < 60) return totalMinutes + " minute(s)";
        if (totalMinutes % 1440 == 0) return (totalMinutes / 1440) + " day(s)";
        if (totalMinutes % 60 == 0) return (totalMinutes / 60) + " hour(s)";
        int hours = totalMinutes / 60;
        int mins = totalMinutes % 60;
        return hours + "h " + mins + "m";
    }

    /**
     * Parses duration strings like "5m", "30m", "2h", "1d", "5d", or raw minutes (e.g. "15").
     */
    public static int parseDurationToMinutes(String input) {
        if (input == null || input.isEmpty()) return -1;
        String clean = input.trim().toLowerCase();
        try {
            if (clean.endsWith("m")) {
                return Integer.parseInt(clean.substring(0, clean.length() - 1));
            } else if (clean.endsWith("h")) {
                return Integer.parseInt(clean.substring(0, clean.length() - 1)) * 60;
            } else if (clean.endsWith("d")) {
                return Integer.parseInt(clean.substring(0, clean.length() - 1)) * 1440;
            } else {
                return Integer.parseInt(clean);
            }
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // --- Staff Control: Pick & Launch Specific Resolution Effect ---
    public String startStaffSession(ResolutionEffect effect, Integer customDurationMinutes) {
        if (effect == null || effect == ResolutionEffect.NONE) {
            return "§cPlease pick a valid resolution effect (FREE_TRADE, ARMS_CONTROL, PEACEKEEPING, AGRICULTURAL_RELIEF, UPKEEP_REFORM).";
        }
        if (customDurationMinutes != null) {
            if (customDurationMinutes < 5 || customDurationMinutes > 7200) {
                return "§cVoting duration must be between 5m and 5d (7200m).";
            }
            dataManager.setCongressVotingDurationMinutes(customDurationMinutes);
        }

        int duration = getVotingDurationMinutes();
        dataManager.startCongressSession(effect.name());
        chronicleManager.logEvent("World Congress", "UN Session opened on Resolution: " + effect.getDisplayName() + ".");

        Bukkit.broadcast(Component.text("🌐 [WORLD CONGRESS] Staff has convened a UN Assembly session on Resolution: "
                + effect.getDisplayName() + " (" + effect.getDescription() + ")! Voting closes in "
                + formatDuration(duration) + ". Travel to the UN Building (/congress warp) to vote!",
                NamedTextColor.AQUA));
        return "§a§l[World Congress] §aOpened voting session for §e" + effect.getDisplayName()
                + " §a(Duration: §b" + formatDuration(duration) + "§a)!";
    }

    // Staff can also directly apply or clear an active effect immediately if desired
    public String setDirectActiveEffect(ResolutionEffect effect) {
        if (effect == null || effect == ResolutionEffect.NONE) {
            dataManager.concludeCongressSession("");
            return "§e[World Congress] Active global UN resolution cleared.";
        }
        dataManager.concludeCongressSession(effect.name());
        chronicleManager.logEvent("World Congress", "UN Enacted Global Effect: " + effect.getDisplayName() + ".");
        Bukkit.broadcast(Component.text("🌐 [WORLD CONGRESS] Global UN Effect Enacted: "
                + effect.getDisplayName() + " — " + effect.getDescription(), NamedTextColor.GREEN));
        return "§a§l[World Congress] §aDirectly activated global effect: §e" + effect.getDisplayName() + "§a!";
    }

    public ResolutionEffect getProposedResolution() {
        return ResolutionEffect.fromString(dataManager.getCongressProposedResolution());
    }

    public ResolutionEffect getActiveResolution() {
        return ResolutionEffect.fromString(dataManager.getCongressActiveResolution());
    }

    public boolean isSessionActive() {
        return getProposedResolution() != null;
    }

    public String castVote(Player player, Nation nation, boolean support) {
        if (!isSessionActive()) {
            return "§cThere is no active World Congress resolution on the floor right now.";
        }
        if (!hasAssemblyZone()) {
            return "§cServer staff have not configured the physical UN Assembly building yet!";
        }
        if (!isInsideAssembly(player.getLocation())) {
            return "§c[UN Protocol] You must physically travel to the §eUnited Nations Assembly Building §c(/congress warp) to cast your nation's vote!";
        }
        dataManager.setCongressVote(nation.getUUID(), support);
        return "§b[World Congress] §e" + nation.getName() + " §ahas officially voted §l"
                + (support ? "AYE (SUPPORT)" : "NAY (OPPOSE)") + " §afrom the UN Assembly floor!";
    }

    public void concludeSession() {
        ResolutionEffect proposed = getProposedResolution();
        if (proposed == null) return;

        Map<UUID, Boolean> votes = dataManager.getCongressVotes();
        int ayes = 0;
        int nays = 0;
        for (Boolean v : votes.values()) {
            if (Boolean.TRUE.equals(v)) ayes++;
            else nays++;
        }

        if (ayes > nays) {
            dataManager.concludeCongressSession(proposed.name());
            chronicleManager.logEvent("World Congress", "UN Passed Resolution: " + proposed.getDisplayName() + " (" + ayes + "-" + nays + ").");
            Bukkit.broadcast(Component.text("🌐 [WORLD CONGRESS] Resolution PASSED (" + ayes + " Aye vs " + nays + " Nay): "
                    + proposed.getDisplayName() + " — " + proposed.getDescription(), NamedTextColor.GREEN));
        } else {
            dataManager.concludeCongressSession("");
            chronicleManager.logEvent("World Congress", "UN Rejected Resolution: " + proposed.getDisplayName() + " (" + ayes + "-" + nays + ").");
            Bukkit.broadcast(Component.text("🌐 [WORLD CONGRESS] Resolution REJECTED (" + ayes + " Aye vs " + nays + " Nay): "
                    + proposed.getDisplayName() + ".", NamedTextColor.RED));
        }
    }

    public void tickCongress() {
        long now = System.currentTimeMillis();
        long intervalMs = getResolutionIntervalDays() * 86_400_000L;
        long votingWindowMs = getVotingDurationMinutes() * 60_000L;

        if (isSessionActive()) {
            long started = dataManager.getCongressSessionStart();
            if (now - started >= votingWindowMs) {
                concludeSession();
            }
        } else {
            // If staff configured a scheduled default effect, auto-open after intervalDays
            String scheduledEffect = dataManager.getCongressScheduledEffect();
            ResolutionEffect effect = ResolutionEffect.fromString(scheduledEffect);
            if (effect != null && effect != ResolutionEffect.NONE) {
                long lastSession = dataManager.getCongressLastSession();
                if (lastSession == 0L) {
                    dataManager.setCongressLastSession(now);
                } else if (now - lastSession >= intervalMs) {
                    startStaffSession(effect, null);
                }
            }
        }
    }
}
