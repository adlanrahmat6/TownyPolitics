package com.custom.townypolitics;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.List;

public final class ConfigurationValidator {

    private ConfigurationValidator() {}

    public static List<String> validate(ConfigurationSection config) {
        List<String> errors = new ArrayList<>();
        int electionMin = config.getInt("elections.min-allowed-days", -1);
        int electionMax = config.getInt("elections.max-allowed-days", -1);
        int electionDefault = config.getInt("elections.default-interval-days", -1);
        if (electionMin < 1 || electionMax < electionMin
                || electionDefault < electionMin || electionDefault > electionMax) {
            errors.add("elections interval values must satisfy 1 <= min <= default <= max.");
        }
        if (config.getLong("elections.voting-duration-hours", 0) <= 0) {
            errors.add("elections.voting-duration-hours must be positive.");
        }
        if (config.getInt("elections.minimum-residents", 0) < 1) {
            errors.add("elections.minimum-residents must be at least 1.");
        }
        double warning = config.getDouble("stability.warning-threshold", -1);
        double critical = config.getDouble("stability.critical-threshold", -1);
        double civilWar = config.getDouble("stability.civil-war-threshold", -1);
        if (!isPercent(warning) || !isPercent(critical) || !isPercent(civilWar)
                || warning < critical || critical < civilWar) {
            errors.add("stability thresholds must be ordered warning >= critical >= civil-war within 0..100.");
        }
        if (config.getInt("politics.max-candidates-per-election", 0) < 1) {
            errors.add("politics.max-candidates-per-election must be at least 1.");
        }
        if (config.getInt("politics.max-parties-per-nation", 0) < 1) {
            errors.add("politics.max-parties-per-nation must be at least 1.");
        }
        int maxSeats = config.getInt("politics.max-legislature-seats", 0);
        if (maxSeats < 1 || maxSeats > 50) errors.add("politics.max-legislature-seats must be between 1 and 50.");
        if (config.getInt("politics.max-manifesto-length", 0) < 1) {
            errors.add("politics.max-manifesto-length must be at least 1.");
        }
        if (config.getInt("backups.keep-count", 0) < 1) errors.add("backups.keep-count must be at least 1.");
        if (!isPercent(config.getDouble("provinces.max-tax-percent", -1))) {
            errors.add("provinces.max-tax-percent must be between 0 and 100.");
        }
        if (!isPercent(config.getDouble("vassalage.daily-tribute-percent", -1))) {
            errors.add("vassalage.daily-tribute-percent must be between 0 and 100.");
        }
        if (config.getInt("congress.default-interval-days", 0) < 1
                || config.getInt("congress.default-voting-duration-minutes", 0) < 1) {
            errors.add("congress default interval and voting duration must be positive.");
        }
        return errors;
    }

    private static boolean isPercent(double value) {
        return Double.isFinite(value) && value >= 0.0 && value <= 100.0;
    }
}
