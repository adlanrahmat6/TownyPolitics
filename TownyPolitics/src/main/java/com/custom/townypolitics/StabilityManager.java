package com.custom.townypolitics;

import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class StabilityManager {

    private final TownyPolitics plugin;
    private final DataManager dataManager;

    public StabilityManager(TownyPolitics plugin, DataManager dataManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
    }

    public double getNationStability(Nation nation) {
        List<Resident> residents = nation.getResidents();
        if (residents.isEmpty()) return 100.0;

        Map<UUID, String> votes = dataManager.getAllCitizenVotes(nation.getUUID());
        int totalCitizens = residents.size();
        int approveCount = 0;
        int disapproveCount = 0;

        for (Resident res : residents) {
            String vote = votes.getOrDefault(res.getUUID(), "UNDECIDED");
            if (vote.equals("APPROVE")) approveCount++;
            else if (vote.equals("DISAPPROVE")) disapproveCount++;
        }

        double base = plugin.getConfig().getDouble("stability.base-stability", 75.0);
        Ideology ideology = dataManager.getIdeology(nation.getUUID());
        SubIdeology subIdeology = dataManager.getSubIdeology(nation.getUUID());

        double lawShift = 0.0;
        for (String lawName : dataManager.getActiveLawNames(nation.getUUID())) {
            NationalLaw law = NationalLaw.fromString(lawName);
            if (law != null) lawShift += law.getStabilityModifier();
        }

        double unBonus = 0.0;
        CongressManager.ResolutionEffect activeUN = CongressManager.ResolutionEffect.fromString(dataManager.getCongressActiveResolution());
        if (activeUN == CongressManager.ResolutionEffect.PEACEKEEPING) {
            unBonus = 10.0;
        }

        // External stability modifiers (from events, monuments, etc.)
        double externalModifier = dataManager.getNationStabilityModifier(nation.getUUID().toString());

        return calculateNationStability(base, totalCitizens, approveCount, disapproveCount,
                ideology.getStabilityModifier() + subIdeology.getStabilityModifierDelta(), lawShift, unBonus + externalModifier);
    }

    public static double calculateNationStability(double base, int totalCitizens, int approveCount,
                                                   int disapproveCount, double ideologyModifier,
                                                   double lawShift, double unBonus) {
        if (totalCitizens <= 0) return 100.0;
        double approvalShift = ((double) approveCount / totalCitizens) * 25.0;
        double disapprovalPenalty = ((double) disapproveCount / totalCitizens) * 85.0;
        double stability = base + approvalShift - disapprovalPenalty + ideologyModifier + lawShift + unBonus;
        return Math.max(0.0, Math.min(100.0, stability));
    }

    public static boolean isCivilWarTriggered(double stability, double threshold) {
        return stability < threshold;
    }

    public List<String> getApprovalLeaderboard(Nation nation) {
        int citizens = nation.getResidents().size();
        if (citizens == 0) return List.of("§eThis nation has no residents.");
        double contribution = 25.0 / citizens;
        List<Resident> approvingResidents = nation.getResidents().stream()
                .filter(resident -> "APPROVE".equals(dataManager.getCitizenVote(nation.getUUID(), resident.getUUID())))
                .sorted(Comparator.comparing(Resident::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
        if (approvingResidents.isEmpty()) return List.of("§eNo residents have cast an approval vote.");
        List<String> lines = new ArrayList<>();
        lines.add("§6Approval contributions for §e" + nation.getName() + "§6:");
        for (int i = 0; i < approvingResidents.size(); i++) {
            Resident resident = approvingResidents.get(i);
            lines.add("§e" + (i + 1) + ". §f" + resident.getName()
                    + " §7(+" + String.format(java.util.Locale.ROOT, "%.2f", contribution) + " stability)");
        }
        return lines;
    }

    public double getEffectiveDepositTax(Nation nation) {
        double stability = getNationStability(nation);
        double tax;
        if (stability < plugin.getConfig().getDouble("stability.critical-threshold", 25.0)) {
            tax = plugin.getConfig().getDouble("stability.critical-deposit-tax-percent", 50.0);
        } else if (stability < plugin.getConfig().getDouble("stability.warning-threshold", 50.0)) {
            tax = plugin.getConfig().getDouble("stability.warning-deposit-tax-percent", 20.0);
        } else {
            tax = dataManager.getIdeology(nation.getUUID()).getBaseDepositTax();
        }

        for (String lawName : dataManager.getActiveLawNames(nation.getUUID())) {
            NationalLaw law = NationalLaw.fromString(lawName);
            if (law != null) tax += law.getExtraDepositTax();
        }

        double finalTax = Math.max(0.0, tax);

        SubIdeology subIdeology = dataManager.getSubIdeology(nation.getUUID());
        finalTax += subIdeology.getDepositTaxDelta();

        CongressManager.ResolutionEffect activeUN = CongressManager.ResolutionEffect.fromString(dataManager.getCongressActiveResolution());
        if (activeUN == CongressManager.ResolutionEffect.FREE_TRADE) {
            finalTax *= 0.5;
        }

        return finalTax;
    }

    public List<Resident> getNonLoyalists(Nation nation) {
        List<Resident> rebels = new ArrayList<>();
        Map<UUID, String> votes = dataManager.getAllCitizenVotes(nation.getUUID());
        for (Resident res : nation.getResidents()) {
            if ("DISAPPROVE".equals(votes.get(res.getUUID()))) rebels.add(res);
        }
        return rebels;
    }
}
