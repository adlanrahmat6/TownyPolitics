package com.custom.townypolitics;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;

import java.util.*;
import java.util.stream.Collectors;

public class SeasonManager {

    public static final List<String> SEASONS = List.of("SPRING", "SUMMER", "AUTUMN", "WINTER");

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    public SeasonManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    public String getCurrentSeason() {
        return dataManager.getCurrentSeason();
    }

    public String getSeasonDisplayName(String season) {
        return switch (season) {
            case "SPRING" -> "§aSpring";
            case "SUMMER" -> "§eSummer";
            case "AUTUMN" -> "§6Autumn";
            case "WINTER" -> "§fWinter";
            default -> "§7" + season;
        };
    }

    public double getCropGrowthModifier(String season) {
        return switch (season) {
            case "SPRING" -> 1.15;
            case "SUMMER" -> 1.10;
            case "AUTUMN" -> 1.05;
            case "WINTER" -> 0.70;
            default -> 1.0;
        };
    }

    public double getUpkeepModifier(String season) {
        return switch (season) {
            case "SPRING" -> 1.00;
            case "SUMMER" -> 1.05;
            case "AUTUMN" -> 1.00;
            case "WINTER" -> 1.20;
            default -> 1.0;
        };
    }

    public double getMobSpawnModifier(String season) {
        return switch (season) {
            case "SPRING" -> 1.00;
            case "SUMMER" -> 1.20;
            case "AUTUMN" -> 0.90;
            case "WINTER" -> 1.10;
            default -> 1.0;
        };
    }

    public long getSeasonDurationMs() {
        return 30L * 24 * 60 * 60 * 1000; // 30 days per season
    }

    public String getSeasonTimeRemaining() {
        long start = dataManager.getSeasonStartTime();
        long elapsed = System.currentTimeMillis() - start;
        long duration = getSeasonDurationMs();
        long remaining = duration - elapsed;
        if (remaining < 0) remaining = 0;
        long days = remaining / (24 * 60 * 60 * 1000);
        long hours = (remaining % (24 * 60 * 60 * 1000)) / (60 * 60 * 1000);
        return days + "d " + hours + "h";
    }

    public void advanceSeason() {
        String current = dataManager.getCurrentSeason();
        int idx = SEASONS.indexOf(current);
        int nextIdx = (idx + 1) % SEASONS.size();
        String nextSeason = SEASONS.get(nextIdx);

        dataManager.setCurrentSeason(nextSeason);
        dataManager.setSeasonStartTime(System.currentTimeMillis());

        chronicleManager.logEvent("Server", "Season changed to " + nextSeason + ".");
        Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[Season] §aThe world enters " + getSeasonDisplayName(nextSeason)
                + " §a(" + getSeasonTimeRemaining() + " remaining)§a!")));

        // Season effects
        String effect = switch (nextSeason) {
            case "SPRING" -> "§aCrop growth increased by 15%!";
            case "SUMMER" -> "§eMob spawns increased by 20%, upkeep +5%!";
            case "AUTUMN" -> "§6Crop growth increased by 5%, mob spawns reduced!";
            case "WINTER" -> "§fCrop growth reduced by 30%, upkeep +20%!";
            default -> "";
        };
        if (!effect.isEmpty()) {
            Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§7" + effect)));
        }
    }

    public String seasonStatus() {
        String current = dataManager.getCurrentSeason();
        long start = dataManager.getSeasonStartTime();
        long elapsed = System.currentTimeMillis() - start;
        long duration = getSeasonDurationMs();
        long remaining = Math.max(0, duration - elapsed);
        long days = remaining / (24 * 60 * 60 * 1000);

        List<String> lines = new ArrayList<>();
        lines.add("§6=== Server Season ===");
        lines.add("§2Current: " + getSeasonDisplayName(current));
        lines.add("§2Crop Growth: §e" + String.format("%.0f%%", getCropGrowthModifier(current) * 100));
        lines.add("§2Upkeep: §e" + String.format("%.0f%%", getUpkeepModifier(current) * 100));
        lines.add("§2Mob Spawns: §e" + String.format("%.0f%%", getMobSpawnModifier(current) * 100));
        lines.add("§2Time Remaining: §f" + days + " days");
        return String.join("\n", lines);
    }

    public void tickSeason() {
        long start = dataManager.getSeasonStartTime();
        long elapsed = System.currentTimeMillis() - start;
        if (elapsed >= getSeasonDurationMs()) {
            advanceSeason();
        }
    }
}
