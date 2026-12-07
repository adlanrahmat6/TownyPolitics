package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class IdeologyEventManager {

    public static final List<String> IDEOLOGY_EVENT_TYPES = List.of(
        "LEFT_REVOLUTION",        // Left-wing: massive stability swing, civil war chance
        "CENTRAL_REFORMS",        // Center: stability boost, election changes
        "RIGHT_MILITARIZATION",   // Right: military buffs, upkeep changes
        "GLOBAL_DEPRESSION",      // Affects all, worse for Right
        "TECHNOLOGICAL_BOOM",     // Affects all, better for Center
        "CULTURAL_RENAISSANCE"    // Affects all, better for Left
    );

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;
    private final GlobalEventManager globalEventManager;
    private final StabilityManager stabilityManager;

    private boolean enabled;
    private Map<String, Double> ideologyMultipliers;
    private Map<String, Boolean> enabledTypes;

    public IdeologyEventManager(TownyPolitics plugin, DataManager dataManager,
                                ChronicleManager chronicleManager, GlobalEventManager globalEventManager,
                                StabilityManager stabilityManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
        this.globalEventManager = globalEventManager;
        this.stabilityManager = stabilityManager;
        loadConfig();
    }

    private void loadConfig() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("ideology-events");
        if (section == null) {
            enabled = false;
            return;
        }
        enabled = section.getBoolean("enabled", false);
        if (!enabled) return;

        ideologyMultipliers = new HashMap<>();
        if (section.isConfigurationSection("multipliers")) {
            for (String key : section.getConfigurationSection("multipliers").getKeys(false)) {
                ideologyMultipliers.put(key, section.getDouble("multipliers." + key));
            }
        }

        enabledTypes = new HashMap<>();
        for (String type : IDEOLOGY_EVENT_TYPES) {
            enabledTypes.put(type, section.getBoolean("types." + type, true));
        }

        // Default multipliers by ideology wing
        if (ideologyMultipliers.isEmpty()) {
            // Left wing
            ideologyMultipliers.put("COMMUNISM_LEFT_REVOLUTION", 1.5);
            ideologyMultipliers.put("SOCIALISM_LEFT_REVOLUTION", 1.3);
            ideologyMultipliers.put("ANARCHISM_LEFT_REVOLUTION", 1.8);
            ideologyMultipliers.put("COMMUNISM_CENTRAL_REFORMS", 0.5);
            ideologyMultipliers.put("SOCIALISM_CENTRAL_REFORMS", 0.7);
            ideologyMultipliers.put("ANARCHISM_CENTRAL_REFORMS", 0.3);
            ideologyMultipliers.put("COMMUNISM_RIGHT_MILITARIZATION", 0.3);
            ideologyMultipliers.put("SOCIALISM_RIGHT_MILITARIZATION", 0.5);
            ideologyMultipliers.put("ANARCHISM_RIGHT_MILITARIZATION", 0.2);
            
            // Center wing
            ideologyMultipliers.put("DEMOCRACY_LEFT_REVOLUTION", 0.7);
            ideologyMultipliers.put("LIBERALISM_LEFT_REVOLUTION", 0.8);
            ideologyMultipliers.put("REPUBLIC_LEFT_REVOLUTION", 0.6);
            ideologyMultipliers.put("DEMOCRACY_CENTRAL_REFORMS", 1.5);
            ideologyMultipliers.put("LIBERALISM_CENTRAL_REFORMS", 1.4);
            ideologyMultipliers.put("REPUBLIC_CENTRAL_REFORMS", 1.6);
            ideologyMultipliers.put("DEMOCRACY_RIGHT_MILITARIZATION", 0.8);
            ideologyMultipliers.put("LIBERALISM_RIGHT_MILITARIZATION", 0.7);
            ideologyMultipliers.put("REPUBLIC_RIGHT_MILITARIZATION", 0.9);
            
            // Right wing
            ideologyMultipliers.put("ULTRASNATIONALISM_LEFT_REVOLUTION", 0.3);
            ideologyMultipliers.put("FASCISM_LEFT_REVOLUTION", 0.2);
            ideologyMultipliers.put("CONSERVATISM_LEFT_REVOLUTION", 0.4);
            ideologyMultipliers.put("ULTRASNATIONALISM_CENTRAL_REFORMS", 0.6);
            ideologyMultipliers.put("FASCISM_CENTRAL_REFORMS", 0.5);
            ideologyMultipliers.put("CONSERVATISM_CENTRAL_REFORMS", 0.7);
            ideologyMultipliers.put("ULTRASNATIONALISM_RIGHT_MILITARIZATION", 1.5);
            ideologyMultipliers.put("FASCISM_RIGHT_MILITARIZATION", 1.4);
            ideologyMultipliers.put("CONSERVATISM_RIGHT_MILITARIZATION", 1.6);
            
            // Global events
            ideologyMultipliers.put("COMMUNISM_GLOBAL_DEPRESSION", 1.4);
            ideologyMultipliers.put("SOCIALISM_GLOBAL_DEPRESSION", 1.2);
            ideologyMultipliers.put("ANARCHISM_GLOBAL_DEPRESSION", 1.6);
            ideologyMultipliers.put("DEMOCRACY_GLOBAL_DEPRESSION", 1.0);
            ideologyMultipliers.put("LIBERALISM_GLOBAL_DEPRESSION", 1.1);
            ideologyMultipliers.put("REPUBLIC_GLOBAL_DEPRESSION", 0.9);
            ideologyMultipliers.put("ULTRASNATIONALISM_GLOBAL_DEPRESSION", 0.8);
            ideologyMultipliers.put("FASCISM_GLOBAL_DEPRESSION", 0.7);
            ideologyMultipliers.put("CONSERVATISM_GLOBAL_DEPRESSION", 0.9);
            
            ideologyMultipliers.put("COMMUNISM_TECHNOLOGICAL_BOOM", 1.2);
            ideologyMultipliers.put("SOCIALISM_TECHNOLOGICAL_BOOM", 1.3);
            ideologyMultipliers.put("ANARCHISM_TECHNOLOGICAL_BOOM", 1.0);
            ideologyMultipliers.put("DEMOCRACY_TECHNOLOGICAL_BOOM", 1.5);
            ideologyMultipliers.put("LIBERALISM_TECHNOLOGICAL_BOOM", 1.6);
            ideologyMultipliers.put("REPUBLIC_TECHNOLOGICAL_BOOM", 1.4);
            ideologyMultipliers.put("ULTRASNATIONALISM_TECHNOLOGICAL_BOOM", 0.9);
            ideologyMultipliers.put("FASCISM_TECHNOLOGICAL_BOOM", 0.8);
            ideologyMultipliers.put("CONSERVATISM_TECHNOLOGICAL_BOOM", 1.0);
            
            ideologyMultipliers.put("COMMUNISM_CULTURAL_RENAISSANCE", 1.5);
            ideologyMultipliers.put("SOCIALISM_CULTURAL_RENAISSANCE", 1.4);
            ideologyMultipliers.put("ANARCHISM_CULTURAL_RENAISSANCE", 1.6);
            ideologyMultipliers.put("DEMOCRACY_CULTURAL_RENAISSANCE", 1.2);
            ideologyMultipliers.put("LIBERALISM_CULTURAL_RENAISSANCE", 1.3);
            ideologyMultipliers.put("REPUBLIC_CULTURAL_RENAISSANCE", 1.1);
            ideologyMultipliers.put("ULTRASNATIONALISM_CULTURAL_RENAISSANCE", 0.8);
            ideologyMultipliers.put("FASCISM_CULTURAL_RENAISSANCE", 0.7);
            ideologyMultipliers.put("CONSERVATISM_CULTURAL_RENAISSANCE", 0.9);
        }
    }

    public double getIdeologyMultiplier(Nation nation, String eventType) {
        if (!enabled) return 1.0;
        String ideology = dataManager.getIdeology(nation.getUUID()).name();
        String key = ideology + "_" + eventType;
        return ideologyMultipliers.getOrDefault(key, 1.0);
    }

    public String triggerIdeologyEvent(String eventType) {
        eventType = eventType.toUpperCase(java.util.Locale.ROOT);
        if (!IDEOLOGY_EVENT_TYPES.contains(eventType)) {
            return "§cInvalid event type. Use: §e" + String.join(", ", IDEOLOGY_EVENT_TYPES);
        }
        if (!enabledTypes.getOrDefault(eventType, false)) {
            return "§cThis event type is disabled in config.";
        }

        List<String> affectedNations = new ArrayList<>();
        
        for (Nation nation : TownyAPI.getInstance().getNations()) {
            double multiplier = getIdeologyMultiplier(nation, eventType);
            if (multiplier <= 0.1) continue; // Minimal effect
            
            applyEventEffect(nation, eventType, multiplier);
            affectedNations.add(nation.getName() + " (x" + String.format("%.1f", multiplier) + ")");
        }

        String message = "§6[Ideology Event] §e" + eventType + " §ahas occurred! Affected: " + String.join(", ", affectedNations);
        chronicleManager.logEvent("Ideology Event", message);
        Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text(message)));

        return "§aTriggered §e" + eventType + " §afor " + affectedNations.size() + " nations.";
    }

    private void applyEventEffect(Nation nation, String eventType, double multiplier) {
        String nationUuid = nation.getUUID().toString();
        String ideology = dataManager.getIdeology(nation.getUUID()).name();
        
        switch (eventType) {
            case "LEFT_REVOLUTION" -> {
                double swing = 15.0 * multiplier;
                if (isLeftWing(ideology)) {
                    dataManager.addNationStabilityModifier(nationUuid, swing);
                } else if (isRightWing(ideology)) {
                    dataManager.addNationStabilityModifier(nationUuid, -swing);
                }
                if (!isLeftWing(ideology) && stabilityManager.getNationStability(nation) < 20) {
                    plugin.getLogger().info("Left Revolution triggered civil war in " + nation.getName());
                }
            }
            case "CENTRAL_REFORMS" -> {
                double boost = 10.0 * multiplier;
                if (isCenterWing(ideology)) {
                    dataManager.addNationStabilityModifier(nationUuid, boost);
                } else {
                    dataManager.addNationStabilityModifier(nationUuid, boost * 0.3);
                }
            }
            case "RIGHT_MILITARIZATION" -> {
                // Military bonuses would integrate with WarManager
                if (isRightWing(ideology)) {
                    // Right wing gets full benefit - stability boost
                    dataManager.addNationStabilityModifier(nationUuid, 5.0 * multiplier);
                } else {
                    dataManager.addNationStabilityModifier(nationUuid, 2.0 * multiplier);
                }
            }
            case "GLOBAL_DEPRESSION" -> {
                double penalty = 15.0 * multiplier;
                dataManager.addNationStabilityModifier(nationUuid, -penalty);
            }
            case "TECHNOLOGICAL_BOOM" -> {
                double boost = 10.0 * multiplier;
                dataManager.addNationStabilityModifier(nationUuid, boost);
            }
            case "CULTURAL_RENAISSANCE" -> {
                double boost = 8.0 * multiplier;
                dataManager.addNationStabilityModifier(nationUuid, boost);
            }
        }
    }

    private boolean isLeftWing(String ideology) {
        return switch (ideology) {
            case "COMMUNISM", "SOCIALISM", "ANARCHISM" -> true;
            default -> false;
        };
    }

    private boolean isCenterWing(String ideology) {
        return switch (ideology) {
            case "DEMOCRACY", "LIBERALISM", "REPUBLIC" -> true;
            default -> false;
        };
    }

    private boolean isRightWing(String ideology) {
        return switch (ideology) {
            case "ULTRASNATIONALISM", "FASCISM", "CONSERVATISM" -> true;
            default -> false;
        };
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void reload() {
        loadConfig();
    }
}
