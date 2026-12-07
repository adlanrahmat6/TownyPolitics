package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class GlobalEventManager {

    public static final List<String> GLOBAL_EVENTS = List.of(
            "PLAGUE", "FAMINE", "GOLDEN_AGE", "GREAT_DEPRESSION", "METEOR_STRIKE"
    );

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;
    private final SeasonManager seasonManager;

    public GlobalEventManager(TownyPolitics plugin, DataManager dataManager,
                              ChronicleManager chronicleManager, SeasonManager seasonManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
        this.seasonManager = seasonManager;
    }

    public String startEvent(String event, long durationHours) {
        event = event.toUpperCase(java.util.Locale.ROOT);
        if (!GLOBAL_EVENTS.contains(event)) {
            return "§cInvalid event. Use: §e" + String.join(", ", GLOBAL_EVENTS);
        }
        String current = dataManager.getActiveGlobalEvent();
        if (!"NONE".equalsIgnoreCase(current)) {
            return "§cA global event is already active: §e" + current + "§c.";
        }
        if (durationHours < 1 || durationHours > 720) {
            return "§cDuration must be between 1 and 720 hours.";
        }

        long start = System.currentTimeMillis();
        long durationMs = durationHours * 60 * 60 * 1000L;

        dataManager.setActiveGlobalEvent(event);
        dataManager.setGlobalEventStartTime(start);
        dataManager.setGlobalEventDurationMs(durationMs);

        chronicleManager.logEvent("Server", "Global event started: " + event + " for " + durationHours + "h.");
        String displayEvent = event;
        Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[Global Event] §e" + displayEvent
                + " §ahas begun! Duration: §f" + durationHours + " hours§a.")));

        String effect = switch (event) {
            case "PLAGUE" -> "§cStability and crop growth reduced across all nations!";
            case "FAMINE" -> "§cCrop growth severely reduced worldwide!";
            case "GOLDEN_AGE" -> "§aAll production and crop growth increased!";
            case "GREAT_DEPRESSION" -> "§cUpkeep doubled, trade volume halved!";
            case "METEOR_STRIKE" -> "§cA meteor will strike a random location soon!";
            default -> "";
        };
        if (!effect.isEmpty()) {
            Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§7" + effect)));
        }

        // Meteor strike happens immediately
        if ("METEOR_STRIKE".equalsIgnoreCase(event)) {
            strikeMeteor();
        }

        return "§aGlobal event §e" + event + " §astarted for §e" + durationHours + "h§a.";
    }

    public String endEvent() {
        String current = dataManager.getActiveGlobalEvent();
        if ("NONE".equalsIgnoreCase(current)) {
            return "§cNo global event is currently active.";
        }
        dataManager.setActiveGlobalEvent("NONE");
        dataManager.setGlobalEventStartTime(0L);
        dataManager.setGlobalEventDurationMs(0L);

        chronicleManager.logEvent("Server", "Global event ended: " + current + ".");
        Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[Global Event] §a" + current + " §ahas ended.")));
        return "§aGlobal event §e" + current + " §ahas ended.";
    }

    public String eventStatus() {
        String current = dataManager.getActiveGlobalEvent();
        if ("NONE".equalsIgnoreCase(current)) {
            return "§7No global event is currently active.";
        }
        long start = dataManager.getGlobalEventStartTime();
        long duration = dataManager.getGlobalEventDurationMs();
        long elapsed = System.currentTimeMillis() - start;
        long remaining = Math.max(0, duration - elapsed);
        long hours = remaining / (60 * 60 * 1000);

        List<String> lines = new ArrayList<>();
        lines.add("§6=== Global Event ===");
        lines.add("§2Event: §e" + current);
        lines.add("§2Time Remaining: §f" + hours + " hours");
        lines.add("§2Effect: " + getEventEffectDescription(current));
        return String.join("\n", lines);
    }

    public void tickEvents() {
        String current = dataManager.getActiveGlobalEvent();
        if ("NONE".equalsIgnoreCase(current)) return;

        long start = dataManager.getGlobalEventStartTime();
        long duration = dataManager.getGlobalEventDurationMs();
        if (System.currentTimeMillis() - start > duration) {
            endEvent();
        }
    }

    public double getStabilityModifier(String event) {
        return switch (event) {
            case "PLAGUE" -> -10.0;
            case "GOLDEN_AGE" -> +5.0;
            default -> 0.0;
        };
    }

    public double getCropGrowthModifier(String event) {
        return switch (event) {
            case "PLAGUE" -> 0.80;
            case "FAMINE" -> 0.50;
            case "GOLDEN_AGE" -> 1.25;
            default -> 1.0;
        };
    }

    public double getUpkeepModifier(String event) {
        return switch (event) {
            case "GREAT_DEPRESSION" -> 2.0;
            default -> 1.0;
        };
    }

    public double getTradeVolumeModifier(String event) {
        return switch (event) {
            case "GREAT_DEPRESSION" -> 0.50;
            case "GOLDEN_AGE" -> 1.50;
            default -> 1.0;
        };
    }

    private String getEventEffectDescription(String event) {
        return switch (event) {
            case "PLAGUE" -> "§cStability -10, Crop Growth ×0.8";
            case "FAMINE" -> "§cCrop Growth ×0.5";
            case "GOLDEN_AGE" -> "§aAll production ×1.25, Crop Growth ×1.25";
            case "GREAT_DEPRESSION" -> "§cUpkeep ×2, Trade Volume ×0.5";
            case "METEOR_STRIKE" -> "§cMeteor impact site active";
            default -> "§7None";
        };
    }

    private void strikeMeteor() {
        World world = Bukkit.getWorlds().get(0);
        if (world == null) return;

        int x = ThreadLocalRandom.current().nextInt(-5000, 5000);
        int z = ThreadLocalRandom.current().nextInt(-5000, 5000);
        int y = world.getHighestBlockYAt(x, z);
        Location center = new Location(world, x, y, z);

        // Create crater
        int radius = 15;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist <= radius) {
                    int by = y + (int) (dist * 0.3);
                    Block b = world.getBlockAt(x + dx, by, z + dz);
                    b.setType(org.bukkit.Material.AIR, false);
                }
            }
        }

        world.createExplosion(center, 6.0f, false, false);
        chronicleManager.logEvent("Server", "Meteor struck at " + x + ", " + z + " in " + world.getName() + ".");
        Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[Meteor] §cA meteor struck near " + x + ", " + z
                + " §c! §fCheck the crater!")));
    }
}
