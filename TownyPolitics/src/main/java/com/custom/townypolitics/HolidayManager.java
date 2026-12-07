package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;

import java.util.*;
import java.util.stream.Collectors;

public class HolidayManager {

    public static final List<String> HOLIDAY_TYPES = List.of(
            "STABILITY_BOOST", "UPKEEP_REDUCTION", "CELEBRATION"
    );
    public static final double HOLIDAY_COST_STABILITY = 30000.0;
    public static final double HOLIDAY_COST_UPKEEP = 40000.0;
    public static final double HOLIDAY_COST_CELEBRATION = 20000.0;
    public static final long HOLIDAY_DURATION_MS = 24 * 60 * 60 * 1000; // 1 day
    public static final int MAX_HOLIDAYS_PER_TERM = 3;

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    public HolidayManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    public String declareHoliday(Nation nation, String type) {
        String typeUpper = type.toUpperCase(java.util.Locale.ROOT);
        if (!HOLIDAY_TYPES.contains(typeUpper)) {
            return "§cInvalid holiday type. Use: §e" + String.join(", ", HOLIDAY_TYPES);
        }

        double cost = switch (typeUpper) {
            case "STABILITY_BOOST" -> HOLIDAY_COST_STABILITY;
            case "UPKEEP_REDUCTION" -> HOLIDAY_COST_UPKEEP;
            case "CELEBRATION" -> HOLIDAY_COST_CELEBRATION;
            default -> 0.0;
        };

        // Check if already has an active holiday
        List<String> activeHolidays = getActiveHolidays(nation.getUUID().toString());
        if (!activeHolidays.isEmpty()) {
            return "§cYour nation already has an active holiday (§e" + activeHolidays.get(0) + "§c).";
        }

        // Check term limit
        int holidaysThisTerm = getHolidaysThisTerm(nation.getUUID().toString());
        if (holidaysThisTerm >= MAX_HOLIDAYS_PER_TERM) {
            return "§cYour nation has reached the holiday limit for this term (§e" + MAX_HOLIDAYS_PER_TERM + "§c).";
        }

        if (nation.getAccount() == null || nation.getAccount().getHoldingBalance() < cost) {
            return "§cNation treasury cannot afford §e$" + String.format("%.2f", cost) + "§c.";
        }

        String holidayId = "hol_" + UUID.randomUUID().toString().substring(0, 8);
        long now = System.currentTimeMillis();
        long expiresAt = now + HOLIDAY_DURATION_MS;

        dataManager.saveHoliday(holidayId, nation.getUUID().toString(), typeUpper,
                typeUpper, now, expiresAt);
        nation.getAccount().withdraw(cost, "Holiday: " + typeUpper);

        String effect = switch (typeUpper) {
            case "STABILITY_BOOST" -> "§aStability +10 for all towns!";
            case "UPKEEP_REDUCTION" -> "§aUpkeep -25% for all towns!";
            case "CELEBRATION" -> "§aFestive atmosphere across the nation!";
            default -> "";
        };

        chronicleManager.logEvent("Holiday", nation.getName() + " declared a §e" + typeUpper
                + " §aholiday! " + effect);
        Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[Holiday] §a" + nation.getName()
                + " §adeclared a §e" + typeUpper + " §aholiday! " + effect)));

        return "§aDeclared §e" + typeUpper + " §aholiday! (cost §e$" + String.format("%.2f", cost)
                + "§a, duration 1 day). Holidays this term: §e" + (holidaysThisTerm + 1) + "/" + MAX_HOLIDAYS_PER_TERM + "§a.";
    }

    public String endHoliday(Nation nation) {
        List<String> activeHolidays = getActiveHolidays(nation.getUUID().toString());
        if (activeHolidays.isEmpty()) {
            return "§cYour nation has no active holiday.";
        }
        String holidayId = activeHolidays.get(0);
        dataManager.setHoliday(holidayId, "status", "ENDED");

        chronicleManager.logEvent("Holiday", nation.getName() + "'s holiday has ended§a.");
        return "§aYour nation's holiday has ended.";
    }

    public String holidayStatus(Nation nation) {
        List<String> activeHolidays = getActiveHolidays(nation.getUUID().toString());
        if (activeHolidays.isEmpty()) {
            return "§7" + nation.getName() + " has no active holiday.";
        }
        String holidayId = activeHolidays.get(0);
        String type = dataManager.getHoliday(holidayId, "type");
        long expires = dataManager.getHolidayLong(holidayId, "expires-at");
        long now = System.currentTimeMillis();
        long remainingMs = expires - now;
        long hoursRemaining = remainingMs / (60 * 60 * 1000);

        int holidaysThisTerm = getHolidaysThisTerm(nation.getUUID().toString());

        List<String> lines = new ArrayList<>();
        lines.add("§6=== Holiday Status: §e" + nation.getName() + " §6===");
        lines.add("§2Type: §f" + type);
        lines.add("§2Time Remaining: §e" + hoursRemaining + "h");
        lines.add("§2Holidays This Term: §e" + holidaysThisTerm + "/" + MAX_HOLIDAYS_PER_TERM);
        return String.join("\n", lines);
    }

    public String listHolidays(Nation nation) {
        List<String> ids = dataManager.getHolidaysForNation(nation.getUUID().toString());
        if (ids.isEmpty()) {
            return "§7Your nation has not declared any holidays.";
        }
        List<String> lines = new ArrayList<>();
        lines.add("§6=== Holiday History: §e" + nation.getName() + " §6===");
        for (String id : ids) {
            String type = dataManager.getHoliday(id, "type");
            String status = dataManager.getHoliday(id, "status");
            long started = dataManager.getHolidayLong(id, "started-at");
            lines.add("§e" + id + " §7| §f" + type + " §7| §"
                    + ("ACTIVE".equalsIgnoreCase(status) ? "a" : "c") + status
                    + " §7| §f" + new java.text.SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date(started)));
        }
        return String.join("\n", lines);
    }

    public double getStabilityBoost(String nationUuid) {
        List<String> activeHolidays = getActiveHolidays(nationUuid);
        if (activeHolidays.isEmpty()) return 0.0;
        String type = dataManager.getHoliday(activeHolidays.get(0), "type");
        if ("STABILITY_BOOST".equals(type)) return 10.0;
        return 0.0;
    }

    public double getUpkeepReduction(String nationUuid) {
        List<String> activeHolidays = getActiveHolidays(nationUuid);
        if (activeHolidays.isEmpty()) return 0.0;
        String type = dataManager.getHoliday(activeHolidays.get(0), "type");
        if ("UPKEEP_REDUCTION".equals(type)) return 0.25; // 25%
        return 0.0;
    }

    private List<String> getActiveHolidays(String nationUuid) {
        List<String> result = new ArrayList<>();
        long now = System.currentTimeMillis();
        for (String id : dataManager.getHolidaysForNation(nationUuid)) {
            String status = dataManager.getHoliday(id, "status");
            long expires = dataManager.getHolidayLong(id, "expires-at");
            if ("ACTIVE".equalsIgnoreCase(status) && now < expires) {
                result.add(id);
            }
        }
        return result;
    }

    private int getHolidaysThisTerm(String nationUuid) {
        // Simplified: count all holidays for this nation (would need election tracking for true term limits)
        return dataManager.getHolidaysForNation(nationUuid).size();
    }
}
