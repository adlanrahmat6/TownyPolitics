package com.custom.townypolitics;

public enum SubIdeology {
    NONE("None", Ideology.NONE, "No sub-ideology.", 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0),

    STALINISM("Stalinism", Ideology.COMMUNISM, "Centralized command economics and rapid militarization.", -5.0, 5.0, 10.0, 1.15, -10.0, 0.0, 0.0),
    MARXISM("Marxism", Ideology.COMMUNISM, "Worker ownership and international class solidarity.", -5.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0),
    MAOISM("Maoism", Ideology.COMMUNISM, "Mass mobilization and agrarian reform.", -10.0, 15.0, 0.0, 1.10, -5.0, 0.0, 0.0),

    DEMOCRATIC_SOCIALISM("Democratic Socialism", Ideology.SOCIALISM, "Social ownership combined with democratic institutions.", -5.0, 5.0, 0.0, 1.10, 5.0, 0.0, 0.0),
    SOCIAL_DEMOCRACY("Social Democracy", Ideology.SOCIALISM, "A strong welfare state within a mixed economy.", 0.0, 0.0, 0.0, 1.05, 10.0, 0.0, 0.0),
    MARKET_SOCIALISM("Market Socialism", Ideology.SOCIALISM, "Worker cooperatives operating through markets.", 0.0, 5.0, 0.0, 0.95, 0.0, 0.0, 0.0),

    MUTUALISM("Mutualism", Ideology.ANARCHISM, "Voluntary exchange through mutual-credit associations.", -10.0, 0.0, 0.0, 0.85, -15.0, 0.0, 0.0),
    ANARCHO_COMMUNISM("Anarcho-Communism", Ideology.ANARCHISM, "Stateless communes based on common ownership.", -15.0, 10.0, 0.0, 0.90, -15.0, 0.0, 0.0),
    ANARCHO_SYNDICALISM("Anarcho-Syndicalism", Ideology.ANARCHISM, "Worker federations and trade unions as public institutions.", -15.0, 0.0, 5.0, 0.80, -20.0, 0.0, 0.0),

    CHRISTIAN_DEMOCRACY("Christian Democracy", Ideology.CONSERVATISM, "Conservative government shaped by Christian social principles.", 0.0, 0.0, 0.0, 0.80, 10.0, 0.0, 0.0),
    TRADITIONALISM("Traditionalism", Ideology.CONSERVATISM, "Preserving inherited institutions and social traditions.", 0.0, 0.0, 0.0, 0.80, 5.0, 0.0, 0.0),
    PALINGENESIS("Palingenesis", Ideology.CONSERVATISM, "Renewal of the nation through discipline and restoration.", -5.0, 0.0, 5.0, 0.90, 0.0, 0.0, 0.0),

    CORPORATISM("Corporatism", Ideology.FASCISM, "State coordination of guilds, industry, and labor.", 5.0, 0.0, 5.0, 1.05, -5.0, 0.0, 0.0),
    NATIONAL_SYNDICALISM("National Syndicalism", Ideology.FASCISM, "A nationalist worker movement organized through syndicates.", 0.0, 0.0, 10.0, 1.10, -5.0, 0.0, 0.0),
    THIRD_POSITION("Third Position", Ideology.FASCISM, "A third path between capitalism and socialism.", 0.0, 0.0, 5.0, 1.00, 0.0, 0.0, 0.0),

    NATIONALISM("Nationalism", Ideology.ULTRANATIONALISM, "Absolute priority for the sovereign nation.", 5.0, 0.0, 10.0, 1.10, -10.0, 0.0, 0.0),
    IRREDENTISM("Irredentism", Ideology.ULTRANATIONALISM, "Reuniting territories considered historically national.", 5.0, 0.0, 15.0, 1.15, -10.0, 0.0, 0.0),
    MILITARISM("Militarism", Ideology.ULTRANATIONALISM, "Military strength and readiness as primary state goals.", 5.0, 0.0, 20.0, 1.20, -15.0, 0.0, 0.0),

    SOCIAL_LIBERALISM("Social Liberalism", Ideology.LIBERALISM, "Individual freedom supported by a social safety net.", 0.0, 5.0, 0.0, 1.10, 5.0, 0.0, 0.0),
    CLASSICAL_LIBERALISM("Classical Liberalism", Ideology.LIBERALISM, "Limited government and free-market civil liberties.", -5.0, 0.0, -5.0, 0.90, 0.0, 0.0, 0.0),
    PROGRESSIVISM("Progressivism", Ideology.LIBERALISM, "Reform, scientific administration, and social advancement.", 0.0, 10.0, 0.0, 1.05, 5.0, 0.0, 0.0),

    CONSTITUTIONAL_REPUBLIC("Constitutional Republic", Ideology.REPUBLIC, "Representative government constrained by a written constitution.", 0.0, 0.0, 0.0, 0.90, 5.0, 0.0, 0.0),
    PARLIAMENTARY_REPUBLIC("Parliamentary Republic", Ideology.REPUBLIC, "An elected legislature controls the executive.", 0.0, 0.0, 0.0, 0.95, 5.0, 0.0, 0.0),
    FEDERAL_REPUBLIC("Federal Republic", Ideology.REPUBLIC, "Shared sovereignty between national and regional governments.", 0.0, 0.0, 0.0, 0.95, 0.0, 5.0, 0.0),

    LIBERAL_DEMOCRACY("Liberal Democracy", Ideology.DEMOCRACY, "Civil rights, competitive elections, and constitutional limits.", 0.0, 0.0, 0.0, 1.00, 10.0, 0.0, 0.0),
    DIRECT_DEMOCRACY("Direct Democracy", Ideology.DEMOCRACY, "Citizens vote directly on major state decisions.", 0.0, 0.0, 0.0, 1.00, 10.0, 0.0, 5.0),
    CONSTITUTIONAL_MONARCHY("Constitutional Monarchy", Ideology.DEMOCRACY, "A ceremonial crown constrained by democratic law.", 0.0, 0.0, 0.0, 1.00, 5.0, 0.0, 0.0);

    private final String displayName;
    private final Ideology parent;
    private final String description;
    private final double depositTaxDelta;
    private final double cropGrowthDelta;
    private final double militaryDamageDelta;
    private final double upkeepMultiplierDelta;
    private final double stabilityModifierDelta;
    private final double recallThresholdDelta;
    private final double referendumPassThresholdDelta;

    SubIdeology(String displayName, Ideology parent, String description,
                double depositTaxDelta, double cropGrowthDelta, double militaryDamageDelta,
                double upkeepMultiplierDelta, double stabilityModifierDelta,
                double recallThresholdDelta, double referendumPassThresholdDelta) {
        this.displayName = displayName;
        this.parent = parent;
        this.description = description;
        this.depositTaxDelta = depositTaxDelta;
        this.cropGrowthDelta = cropGrowthDelta;
        this.militaryDamageDelta = militaryDamageDelta;
        this.upkeepMultiplierDelta = upkeepMultiplierDelta;
        this.stabilityModifierDelta = stabilityModifierDelta;
        this.recallThresholdDelta = recallThresholdDelta;
        this.referendumPassThresholdDelta = referendumPassThresholdDelta;
    }

    public String getDisplayName() { return displayName; }
    public Ideology getParent() { return parent; }
    public String getDescription() { return description; }

    public double getDepositTaxDelta() { return depositTaxDelta; }
    public double getCropGrowthDelta() { return cropGrowthDelta; }
    public double getMilitaryDamageDelta() { return militaryDamageDelta; }
    public double getUpkeepMultiplierDelta() { return upkeepMultiplierDelta; }
    public double getStabilityModifierDelta() { return stabilityModifierDelta; }
    public double getRecallThresholdDelta() { return recallThresholdDelta; }
    public double getReferendumPassThresholdDelta() { return referendumPassThresholdDelta; }

    public static SubIdeology fromString(String raw) {
        if (raw == null || raw.isEmpty()) return NONE;
        try {
            return valueOf(raw.toUpperCase().replace(' ', '_'));
        } catch (IllegalArgumentException e) {
            return NONE;
        }
    }

    public static java.util.List<SubIdeology> forParent(Ideology parent) {
        java.util.List<SubIdeology> result = new java.util.ArrayList<>();
        for (SubIdeology sub : values()) {
            if (sub.parent == parent) result.add(sub);
        }
        return result;
    }
}
