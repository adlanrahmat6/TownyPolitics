package com.custom.townypolitics;

import org.bukkit.Material;

public enum Ideology {
    // --- LEFT WING ---
    COMMUNISM(
            "Communism", Wing.LEFT, Material.WHEAT,
            10.0, 15.0, 0.0, 1.10, 0.0, false, true,
            "§aPros: §f+15% crop growth rate",
            "§cCons: §f10% deposit tax, +10% upkeep, no elections"
    ),
    SOCIALISM(
            "Socialism", Wing.LEFT, Material.GOLDEN_APPLE,
            5.0, 10.0, 0.0, 1.15, 5.0, false, true,
            "§aPros: §f+10% crop growth, +5% stability bonus",
            "§cCons: §f5% deposit tax, +15% daily upkeep"
    ),
    ANARCHISM(
            "Anarchism", Wing.LEFT, Material.TNT,
            0.0, 0.0, 5.0, 0.90, -10.0, false, false,
            "§aPros: §f0% deposit tax, -10% upkeep, +5% PvP damage",
            "§cCons: §f-10% stability, cannot form nation alliances"
    ),

    // --- RIGHT WING ---
    ULTRANATIONALISM(
            "Ultranationalism", Wing.RIGHT, Material.NETHERITE_SWORD,
            10.0, 0.0, 15.0, 1.10, -5.0, false, false,
            "§aPros: §f+15% military damage in combat",
            "§cCons: §f10% deposit tax, +10% upkeep, -5% stability, no alliances"
    ),
    FASCISM(
            "Fascism", Wing.RIGHT, Material.IRON_SWORD,
            10.0, 0.0, 10.0, 1.05, -5.0, false, true,
            "§aPros: §f+10% military damage for ranked officers",
            "§cCons: §f10% deposit tax, +5% upkeep, -5% stability, no elections"
    ),
    CONSERVATISM(
            "Conservatism", Wing.RIGHT, Material.SHIELD,
            5.0, 0.0, 0.0, 0.85, 5.0, false, true,
            "§aPros: §f-15% daily upkeep, +5% stability bonus",
            "§cCons: §f5% deposit tax, no crop/combat buffs"
    ),

    // --- CENTRAL WING ---
    DEMOCRACY(
            "Democracy", Wing.CENTER, Material.LECTERN,
            5.0, 0.0, 0.0, 1.00, 10.0, true, true,
            "§aPros: §fScheduled elections, +10% stability bonus",
            "§cCons: §f5% deposit tax"
    ),
    LIBERALISM(
            "Liberalism", Wing.CENTER, Material.EMERALD,
            0.0, 5.0, -5.0, 1.10, 5.0, true, true,
            "§aPros: §f0% deposit tax, +5% crop growth, +5% stability",
            "§cCons: §f+10% daily upkeep, -5% military damage"
    ),
    REPUBLIC(
            "Republic", Wing.CENTER, Material.BELL,
            5.0, 0.0, 5.0, 0.95, 5.0, true, true,
            "§aPros: §fElections, -5% upkeep, +5% military damage, +5% stability",
            "§cCons: §f5% deposit tax"
    ),

    NONE(
            "None", Wing.CENTER, Material.BARRIER,
            0.0, 0.0, 0.0, 1.00, 0.0, false, true,
            "§7No active ideology.",
            "§7Select an ideology to gain national buffs."
    );

    public enum Wing {
        LEFT("§cLeft Wing"),
        CENTER("§bCentral Wing"),
        RIGHT("§6Right Wing");

        private final String displayName;
        Wing(String displayName) { this.displayName = displayName; }
        public String getDisplayName() { return displayName; }
    }

    private final String displayName;
    private final Wing wing;
    private final Material icon;
    private final double baseDepositTax;
    private final double cropGrowthBonus;
    private final double militaryDamageBonus;
    private final double upkeepMultiplier;
    private final double stabilityModifier;
    private final boolean hasElections;
    private final boolean canAlly;
    private final String pros;
    private final String cons;

    Ideology(String displayName, Wing wing, Material icon, double baseDepositTax,
             double cropGrowthBonus, double militaryDamageBonus, double upkeepMultiplier,
             double stabilityModifier, boolean hasElections, boolean canAlly,
             String pros, String cons) {
        this.displayName = displayName;
        this.wing = wing;
        this.icon = icon;
        this.baseDepositTax = baseDepositTax;
        this.cropGrowthBonus = cropGrowthBonus;
        this.militaryDamageBonus = militaryDamageBonus;
        this.upkeepMultiplier = upkeepMultiplier;
        this.stabilityModifier = stabilityModifier;
        this.hasElections = hasElections;
        this.canAlly = canAlly;
        this.pros = pros;
        this.cons = cons;
    }

    public String getDisplayName() { return displayName; }
    public Wing getWing() { return wing; }
    public Material getIcon() { return icon; }
    public double getBaseDepositTax() { return baseDepositTax; }
    public double getCropGrowthBonus() { return cropGrowthBonus; }
    public double getMilitaryDamageBonus() { return militaryDamageBonus; }
    public double getUpkeepMultiplier() { return upkeepMultiplier; }
    public double getStabilityModifier() { return stabilityModifier; }
    public boolean hasElections() { return hasElections; }
    public boolean canAlly() { return canAlly; }
    public String getPros() { return pros; }
    public String getCons() { return cons; }

    public static Ideology fromString(String raw) {
        if (raw == null) return NONE;
        try {
            return Ideology.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException e) {
            return NONE;
        }
    }
}

