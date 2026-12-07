package com.custom.townypolitics;

import org.bukkit.Material;

public enum NationalLaw {
    MARTIAL_LAW(
            "Martial Law",
            Material.IRON_BARS,
            true,
            true,
            5.0,
            0.0,
            0.0,
            1.00,
            0.0,
            false,
            "§aPros: §fSuspends elections during siege, +5% stability",
            "§cCons: §fCentral-Wing only; requires an active siege on your nation"
    ),
    DESPERATE_MEASURES(
            "Desperate Measures",
            Material.BLAZE_POWDER,
            false,
            false,
            -15.0,
            20.0,
            0.0,
            1.00,
            0.0,
            false,
            "§aPros: §f+20% SiegeWar & PvP military damage",
            "§cCons: §f-15% Nation Stability"
    ),
    WAR_ECONOMY(
            "War Economy",
            Material.GOLD_INGOT,
            false,
            false,
            -5.0,
            0.0,
            15.0,
            0.80,
            0.0,
            false,
            "§aPros: §f-20% daily town & nation upkeep",
            "§cCons: §f+15% deposit tax on all deposits, -5% stability"
    ),
    FORCED_CONSCRIPTION(
            "Forced Conscription",
            Material.IRON_CHESTPLATE,
            false,
            false,
            -10.0,
            10.0,
            0.0,
            1.05,
            0.0,
            false,
            "§aPros: §f+10% military damage for all citizens (even unranked)",
            "§cCons: §f-10% Nation Stability, +5% daily upkeep"
    ),
    AGRICULTURAL_SUBSIDIES(
            "Agricultural Subsidies",
            Material.GOLDEN_CARROT,
            false,
            false,
            5.0,
            0.0,
            0.0,
            1.15,
            20.0,
            false,
            "§aPros: §f+20% crop growth rate across all towns, +5% stability",
            "§cCons: §f+15% daily town & nation upkeep"
    ),
    CENSORSHIP(
            "State Censorship",
            Material.WRITABLE_BOOK,
            false,
            false,
            0.0,
            0.0,
            5.0,
            1.10,
            0.0,
            true,
            "§aPros: §fBlocks citizens from voting Disapprove while active",
            "§cCons: §f+10% daily upkeep, +5% deposit tax"
    );

    private final String displayName;
    private final Material icon;
    private final boolean centralWingOnly;
    private final boolean requiresActiveSiege;
    private final double stabilityModifier;
    private final double militaryDamageBonus;
    private final double extraDepositTax;
    private final double upkeepMultiplier;
    private final double cropGrowthBonus;
    private final boolean blocksDissidentVoting;
    private final String pros;
    private final String cons;

    NationalLaw(String displayName, Material icon, boolean centralWingOnly, boolean requiresActiveSiege,
                double stabilityModifier, double militaryDamageBonus, double extraDepositTax,
                double upkeepMultiplier, double cropGrowthBonus, boolean blocksDissidentVoting,
                String pros, String cons) {
        this.displayName = displayName;
        this.icon = icon;
        this.centralWingOnly = centralWingOnly;
        this.requiresActiveSiege = requiresActiveSiege;
        this.stabilityModifier = stabilityModifier;
        this.militaryDamageBonus = militaryDamageBonus;
        this.extraDepositTax = extraDepositTax;
        this.upkeepMultiplier = upkeepMultiplier;
        this.cropGrowthBonus = cropGrowthBonus;
        this.blocksDissidentVoting = blocksDissidentVoting;
        this.pros = pros;
        this.cons = cons;
    }

    public String getDisplayName() { return displayName; }
    public Material getIcon() { return icon; }
    public boolean isCentralWingOnly() { return centralWingOnly; }
    public boolean requiresActiveSiege() { return requiresActiveSiege; }
    public double getStabilityModifier() { return stabilityModifier; }
    public double getMilitaryDamageBonus() { return militaryDamageBonus; }
    public double getExtraDepositTax() { return extraDepositTax; }
    public double getUpkeepMultiplier() { return upkeepMultiplier; }
    public double getCropGrowthBonus() { return cropGrowthBonus; }
    public boolean blocksDissidentVoting() { return blocksDissidentVoting; }
    public String getPros() { return pros; }
    public String getCons() { return cons; }

    public static NationalLaw fromString(String raw) {
        if (raw == null) return null;
        try {
            return NationalLaw.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
