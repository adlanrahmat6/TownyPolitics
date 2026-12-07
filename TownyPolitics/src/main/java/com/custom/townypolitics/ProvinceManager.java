package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import com.palmergames.bukkit.towny.object.Town;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class ProvinceManager {

    public static final List<String> PROVINCE_ROLES = List.of("LIEUTENANT_GOVERNOR", "TREASURER", "JUDGE");
    public static final List<String> PROVINCE_SPECIALIZATIONS = List.of("NONE", "AGRICULTURE", "MINING", "TRADE", "MILITARY");

    private final TownyPolitics plugin;
    private final DataManager dataManager;

    public enum ConsentActionType {
        CREATE_PROVINCE,
        GOVERNOR_TAX_CHANGE,
        NATION_OVERRIDE_TAX_CHANGE,
        APPOINT_ROLE,
        TOWN_MIGRATION,
        PROJECT_PROPOSE,
        SPECIALIZATION_CHANGE,
        SECESSION_VOTE
    }

    public static class PendingProvinceConsent {
        public final String id;
        public final ConsentActionType actionType;
        public final UUID nationUuid;
        public final String provinceName;
        public final UUID governorUuid;
        public final List<UUID> townUuids;
        public final double proposedTax;
        public final String role;
        public final UUID targetResident;
        public final String projectId;
        public final String specialization;
        public final Set<UUID> requiredSigners = new HashSet<>();
        public final Set<UUID> approvedSigners = new HashSet<>();

        public PendingProvinceConsent(String id, ConsentActionType actionType, UUID nationUuid,
                                      String provinceName, UUID governorUuid, List<UUID> townUuids,
                                      double proposedTax, Set<UUID> requiredSigners) {
            this(id, actionType, nationUuid, provinceName, governorUuid, townUuids, proposedTax, null, null, null, null, requiredSigners);
        }

        public PendingProvinceConsent(String id, ConsentActionType actionType, UUID nationUuid,
                                      String provinceName, UUID governorUuid, List<UUID> townUuids,
                                      double proposedTax, String role, UUID targetResident,
                                      String projectId, String specialization, Set<UUID> requiredSigners) {
            this.id = id;
            this.actionType = actionType;
            this.nationUuid = nationUuid;
            this.provinceName = provinceName;
            this.governorUuid = governorUuid;
            this.townUuids = townUuids;
            this.proposedTax = proposedTax;
            this.role = role;
            this.targetResident = targetResident;
            this.projectId = projectId;
            this.specialization = specialization;
            this.requiredSigners.addAll(requiredSigners);
        }

        public boolean isComplete() {
            return approvedSigners.containsAll(requiredSigners);
        }
    }

    public final Map<String, PendingProvinceConsent> pendingConsents = new LinkedHashMap<>();

    public ProvinceManager(TownyPolitics plugin, DataManager dataManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
    }

    public boolean isCentralWing(Nation nation) {
        return dataManager.getIdeology(nation.getUUID()).getWing() == Ideology.Wing.CENTER;
    }

    /**
     * Creates a province immediately (Non-Central) or requests Mayor consent (Central-Wing).
     */
    public String requestCreateProvince(Nation nation, String provinceName, Resident governor, List<Town> towns) {
        String cleanName = provinceName.replaceAll("[^a-zA-Z0-9_-]", "");
        if (cleanName.isEmpty()) return "§cInvalid province name.";
        if (dataManager.provinceExists(nation.getUUID(), cleanName)) {
            return "§cA province named §e" + cleanName + " §calready exists in your nation.";
        }
        if (towns.isEmpty()) return "§cYou must specify at least one town.";

        List<UUID> townUuids = new ArrayList<>();
        Set<UUID> requiredMayors = new HashSet<>();
        for (Town t : towns) {
            if (!t.hasNation() || !nation.equals(t.getNationOrNull())) {
                return "§cTown §e" + t.getName() + " §cdoes not belong to your nation.";
            }
            if (dataManager.getTownProvince(nation.getUUID(), t.getUUID()) != null) {
                return "§cTown §e" + t.getName() + " §cis already part of a province.";
            }
            townUuids.add(t.getUUID());
            if (t.hasMayor()) {
                requiredMayors.add(t.getMayor().getUUID());
            }
        }

        if (!isCentralWing(nation) || requiredMayors.isEmpty()) {
            dataManager.saveProvince(nation.getUUID(), cleanName, governor.getUUID(),
                    townUuids.stream().map(UUID::toString).toList());
            broadcastNation(nation, "§6[Province] §eProvince §b" + cleanName + " §ehas been established under Governor §a" + governor.getName() + "§e!");
            return "§aProvince §b" + cleanName + " §acreated immediately!";
        }

        String consentId = cleanName.toLowerCase();
        PendingProvinceConsent consent = new PendingProvinceConsent(
                consentId, ConsentActionType.CREATE_PROVINCE, nation.getUUID(),
                cleanName, governor.getUUID(), townUuids, 0.0, requiredMayors
        );
        pendingConsents.put(consentId, consent);

        notifySigners(requiredMayors, "§6[Province Consent] §eNation Leader proposes creating province §b" + cleanName
                + " §eunder Governor §a" + governor.getName() + "§e. Mayors must run §a/province consent " + consentId + " §eto approve!");
        return "§e[Central-Wing Rule] Creation of §b" + cleanName + " §erequires consent from all included town mayors (§a/province consent " + consentId + "§e).";
    }

    /**
     * Governor sets their provincial tax (max 50%). Blocked if Nation Leader set an override tax.
     */
    public String requestGovernorTaxChange(Nation nation, Resident actor, String provinceName, double taxPercent) {
        if (!dataManager.provinceExists(nation.getUUID(), provinceName)) {
            return "§cProvince not found.";
        }
        UUID govUuid = dataManager.getProvinceGovernor(nation.getUUID(), provinceName);
        if (govUuid == null || !govUuid.equals(actor.getUUID())) {
            return "§cOnly the Governor of " + provinceName + " can change the Governor provincial tax.";
        }
        double overrideTax = dataManager.getProvinceNationOverrideTax(nation.getUUID(), provinceName);
        if (overrideTax >= 0.0) {
            return "§cThe Nation Leader has locked a Nation Override Tax (§e" + overrideTax + "%§c) on this province. You cannot modify it.";
        }
        if (taxPercent < 0.0 || taxPercent > 50.0) {
            return "§cProvincial tax must be between 0% and 50%.";
        }

        List<UUID> townUuids = getProvinceTownUuids(nation.getUUID(), provinceName);
        Set<UUID> requiredMayors = new HashSet<>();
        for (UUID tId : townUuids) {
            Town t = TownyAPI.getInstance().getTown(tId);
            if (t != null && t.hasMayor()) requiredMayors.add(t.getMayor().getUUID());
        }

        if (!isCentralWing(nation) || requiredMayors.isEmpty()) {
            dataManager.setProvinceGovTax(nation.getUUID(), provinceName, taxPercent);
            return "§aGovernor provincial tax for §b" + provinceName + " §aset to §e" + taxPercent + "%§a.";
        }

        String consentId = provinceName.toLowerCase() + "_govtax";
        PendingProvinceConsent consent = new PendingProvinceConsent(
                consentId, ConsentActionType.GOVERNOR_TAX_CHANGE, nation.getUUID(),
                provinceName, govUuid, townUuids, taxPercent, requiredMayors
        );
        pendingConsents.put(consentId, consent);

        notifySigners(requiredMayors, "§6[Province Consent] §eGovernor §a" + actor.getName()
                + " §eproposes setting §b" + provinceName + " §etax to §e" + taxPercent
                + "%§e. Mayors must approve via §a/province consent " + consentId);
        return "§e[Central-Wing Rule] Changing tax in §b" + provinceName + " §erequires Mayor consent (§a/province consent " + consentId + "§e).";
    }

    /**
     * Nation Leader sets an unchangeable override tax (max 50%, or -1 to clear lock).
     * Central-Wing requires consent of BOTH the Governor and all Mayors in the province.
     */
    public String requestNationOverrideTax(Nation nation, Resident actor, String provinceName, double taxPercent) {
        if (!actor.isKing()) {
            return "§cOnly the Nation Leader can set a Nation Override Tax.";
        }
        if (!dataManager.provinceExists(nation.getUUID(), provinceName)) {
            return "§cProvince not found.";
        }
        if (taxPercent > 50.0 || (taxPercent < 0.0 && taxPercent != -1.0)) {
            return "§cOverride tax must be between 0% and 50% (or -1 to unlock).";
        }

        UUID govUuid = dataManager.getProvinceGovernor(nation.getUUID(), provinceName);
        List<UUID> townUuids = getProvinceTownUuids(nation.getUUID(), provinceName);

        Set<UUID> requiredSigners = new HashSet<>();
        if (govUuid != null) requiredSigners.add(govUuid);
        for (UUID tId : townUuids) {
            Town t = TownyAPI.getInstance().getTown(tId);
            if (t != null && t.hasMayor()) requiredSigners.add(t.getMayor().getUUID());
        }

        if (!isCentralWing(nation) || requiredSigners.isEmpty()) {
            dataManager.setProvinceNationOverrideTax(nation.getUUID(), provinceName, taxPercent);
            if (taxPercent < 0) {
                return "§aUnlocked Nation Override Tax on §b" + provinceName + "§a.";
            }
            return "§aSet locked Nation Override Tax on §b" + provinceName + " §ato §e" + taxPercent + "%§a (Governor cannot edit).";
        }

        String consentId = provinceName.toLowerCase() + "_natlock";
        PendingProvinceConsent consent = new PendingProvinceConsent(
                consentId, ConsentActionType.NATION_OVERRIDE_TAX_CHANGE, nation.getUUID(),
                provinceName, govUuid, townUuids, taxPercent, requiredSigners
        );
        pendingConsents.put(consentId, consent);

        notifySigners(requiredSigners, "§6[Province Consent] §eNation Leader proposes a locked provincial tax of §e"
                + (taxPercent < 0 ? "UNLOCKED" : taxPercent + "%") + " §eon §b" + provinceName
                + "§e. Governor & Mayors must run §a/province consent " + consentId);
        return "§e[Central-Wing Rule] Setting a Nation Override Tax on §b" + provinceName
                + " §erequires consent of the Governor and all Mayors (§a/province consent " + consentId + "§e).";
    }

    /**
     * Governor appoints a resident to a province role (Lieutenant Governor, Treasurer, Judge).
     * Central-Wing requires consent of all mayors.
     */
    public String requestAppointRole(Nation nation, Resident actor, String provinceName, String role, UUID targetUuid) {
        if (!actor.isKing() && !dataManager.getProvinceGovernor(nation.getUUID(), provinceName).equals(actor.getUUID())) {
            return "§cOnly the Nation Leader or Governor can appoint province roles.";
        }
        if (!PROVINCE_ROLES.contains(role)) {
            return "§cInvalid province role: §e" + role + "§c.";
        }
        if (!dataManager.provinceExists(nation.getUUID(), provinceName)) {
            return "§cProvince not found.";
        }
        Resident target = TownyAPI.getInstance().getResident(targetUuid);
        if (target == null) return "§cResident not found.";
        if (!getProvinceTownUuids(nation.getUUID(), provinceName).stream()
                .anyMatch(t -> {
                    Town town = TownyAPI.getInstance().getTown(t);
                    return town != null && town.hasResident(targetUuid);
                })) {
            return "§cThat resident is not a member of any town in " + provinceName + ".";
        }

        List<UUID> townUuids = getProvinceTownUuids(nation.getUUID(), provinceName);
        Set<UUID> requiredMayors = new HashSet<>();
        for (UUID tId : townUuids) {
            Town t = TownyAPI.getInstance().getTown(tId);
            if (t != null && t.hasMayor()) requiredMayors.add(t.getMayor().getUUID());
        }

        if (!isCentralWing(nation) || requiredMayors.isEmpty()) {
            dataManager.setProvinceRole(nation.getUUID(), provinceName, role, targetUuid);
            chronicleLog("Province", nation.getName() + " appointed §e" + target.getName() + "§a as §b" + role
                    + "§a of province §e" + provinceName + "§a.");
            return "§aAppointed §e" + target.getName() + " §aas §b" + role + "§a of §e" + provinceName + "§a.";
        }

        String consentId = provinceName.toLowerCase() + "_role_" + role.toLowerCase();
        PendingProvinceConsent consent = new PendingProvinceConsent(
                consentId, ConsentActionType.APPOINT_ROLE, nation.getUUID(),
                provinceName, actor.getUUID(), townUuids, 0.0, role, targetUuid, null, null, requiredMayors
        );
        pendingConsents.put(consentId, consent);

        notifySigners(requiredMayors, "§6[Province Consent] §eGovernor proposes appointing §a" + target.getName()
                + " §eas §b" + role + " §ein §e" + provinceName + "§e. Mayors approve via §a/province consent " + consentId);
        return "§e[Central-Wing Rule] Appointing a role in §b" + provinceName + " §erequires Mayor consent (§a/province consent " + consentId + "§e).";
    }

    /**
     * Governor proposes a provincial project funded from the province treasury.
     */
    public String requestProjectPropose(Nation nation, Resident actor, String provinceName,
                                        String projectId, String title, String description, double cost) {
        if (!actor.getUUID().equals(dataManager.getProvinceGovernor(nation.getUUID(), provinceName))
                && !actor.isKing()) {
            return "§cOnly the Governor or Nation Leader can propose provincial projects.";
        }
        if (!dataManager.provinceExists(nation.getUUID(), provinceName)) {
            return "§cProvince not found.";
        }
        if (projectId == null || projectId.isBlank()) return "§cInvalid project ID.";
        if (dataManager.provinceProjectExists(nation.getUUID(), provinceName, projectId)) {
            return "§cA project with ID §e" + projectId + " §calready exists.";
        }
        if (cost < 0) return "§cProject cost cannot be negative.";
        if (dataManager.getProvinceTreasury(nation.getUUID(), provinceName) < cost) {
            return "§cProvince treasury cannot afford §e$" + String.format("%.2f", cost) + "§c.";
        }

        List<UUID> townUuids = getProvinceTownUuids(nation.getUUID(), provinceName);
        Set<UUID> requiredMayors = new HashSet<>();
        for (UUID tId : townUuids) {
            Town t = TownyAPI.getInstance().getTown(tId);
            if (t != null && t.hasMayor()) requiredMayors.add(t.getMayor().getUUID());
        }

        dataManager.saveProvinceProject(nation.getUUID(), provinceName, projectId, title, description,
                cost, actor.getUUID(), "PROPOSED");

        if (!isCentralWing(nation) || requiredMayors.isEmpty()) {
            dataManager.setProvinceProject(nation.getUUID(), provinceName, projectId, "status", "APPROVED");
            dataManager.withdrawProvinceTreasury(nation.getUUID(), provinceName, cost);
            chronicleLog("Province", "Project §e" + title + "§a approved in province §e" + provinceName + "§a, costing §e$"
                    + String.format("%.2f", cost) + "§a from the treasury.");
            return "§aProvincial project §e" + title + " §aapproved and funded.";
        }

        String consentId = provinceName.toLowerCase() + "_proj_" + projectId;
        PendingProvinceConsent consent = new PendingProvinceConsent(
                consentId, ConsentActionType.PROJECT_PROPOSE, nation.getUUID(),
                provinceName, actor.getUUID(), townUuids, cost, null, null, projectId, null, requiredMayors
        );
        pendingConsents.put(consentId, consent);

        notifySigners(requiredMayors, "§6[Province Consent] §eGovernor proposes project §a" + title
                + " §e(cost §e$" + String.format("%.2f", cost) + "§e) in §e" + provinceName
                + "§e. Mayors approve via §a/province consent " + consentId);
        return "§e[Central-Wing Rule] Project §e" + title + " §erequires Mayor consent and treasury funds (§a/province consent " + consentId + "§e).";
    }

    /**
     * Governor changes province specialization (once per election term).
     */
    public String requestSpecializationChange(Nation nation, Resident actor, String provinceName, String specialization) {
        if (!actor.getUUID().equals(dataManager.getProvinceGovernor(nation.getUUID(), provinceName))
                && !actor.isKing()) {
            return "§cOnly the Governor or Nation Leader can change province specialization.";
        }
        if (!dataManager.provinceExists(nation.getUUID(), provinceName)) {
            return "§cProvince not found.";
        }
        if (!PROVINCE_SPECIALIZATIONS.contains(specialization)) {
            return "§cInvalid specialization: §e" + specialization + "§c.";
        }
        long now = System.currentTimeMillis();
        long lastChanged = dataManager.getProvinceSpecializationLastChanged(nation.getUUID(), provinceName);
        long termMs = 30L * 24 * 60 * 60 * 1000; // 30 days default term
        if (now - lastChanged < termMs && !specialization.equals("NONE")) {
            return "§cProvince specialization can only change once per election term.";
        }

        dataManager.setProvinceSpecialization(nation.getUUID(), provinceName, specialization);
        dataManager.setProvinceSpecializationLastChanged(nation.getUUID(), provinceName, now);
        chronicleLog("Province", "Province §e" + provinceName + " §anow specializes in §b" + specialization + "§a.");
        return "§aProvince §e" + provinceName + " §aspecialization set to §b" + specialization + "§a.";
    }

    /**
     * Mayor requests to move their town to another province in the same nation.
     */
    public String requestTownMigration(Nation nation, Resident actor, UUID townUuid, String targetProvince) {
        if (!dataManager.provinceExists(nation.getUUID(), targetProvince)) {
            return "§cTarget province §e" + targetProvince + " §cnot found.";
        }
        String currentProvince = dataManager.getTownProvince(nation.getUUID(), townUuid);
        if (currentProvince != null && currentProvince.equals(targetProvince)) {
            return "§cTown is already in that province.";
        }
        Town town = TownyAPI.getInstance().getTown(townUuid);
        if (town == null || !actor.getUUID().equals(town.getMayor().getUUID())) {
            return "§cOnly the town mayor can request a province move.";
        }

        UUID oldGov = currentProvince != null ? dataManager.getProvinceGovernor(nation.getUUID(), currentProvince) : null;
        UUID newGov = dataManager.getProvinceGovernor(nation.getUUID(), targetProvince);

        Set<UUID> requiredSigners = new HashSet<>();
        if (oldGov != null) requiredSigners.add(oldGov);
        if (newGov != null) requiredSigners.add(newGov);

        String consentId = townUuid.toString() + "_migrate_" + targetProvince;
        PendingProvinceConsent consent = new PendingProvinceConsent(
                consentId, ConsentActionType.TOWN_MIGRATION, nation.getUUID(),
                targetProvince, newGov, List.of(townUuid), 0.0, requiredSigners
        );
        pendingConsents.put(consentId, consent);

        dataManager.setTownPendingProvinceMove(townUuid, targetProvince);

        notifySigners(requiredSigners, "§6[Province Consent] §eMayor §a" + actor.getName()
                + " §eproposes moving town §e" + town.getName() + " §eto province §e" + targetProvince
                + "§e. Governors approve via §a/province consent " + consentId);
        return "§eTown migration requested. Both governors must consent (§a/province consent " + consentId + "§e).";
    }

    /**
     * Province secession vote — province attempts to break away and form a new nation.
     */
    public String requestSecessionVote(Nation nation, Resident actor, String provinceName) {
        if (!actor.isKing() && !dataManager.getProvinceGovernor(nation.getUUID(), provinceName).equals(actor.getUUID())) {
            return "§cOnly the Nation Leader or Governor can call a secession vote.";
        }
        if (!dataManager.provinceExists(nation.getUUID(), provinceName)) {
            return "§cProvince not found.";
        }
        if (dataManager.isProvinceSeceding(nation.getUUID(), provinceName)) {
            return "§cProvince §e" + provinceName + " §cis already attempting secession.";
        }

        List<UUID> townUuids = getProvinceTownUuids(nation.getUUID(), provinceName);
        Set<UUID> requiredMayors = new HashSet<>();
        for (UUID tId : townUuids) {
            Town t = TownyAPI.getInstance().getTown(tId);
            if (t != null && t.hasMayor()) requiredMayors.add(t.getMayor().getUUID());
        }

        dataManager.setProvinceSeceding(nation.getUUID(), provinceName, true);
        dataManager.setProvinceSecessionStart(nation.getUUID(), provinceName, System.currentTimeMillis());

        String consentId = provinceName.toLowerCase() + "_secession";
        PendingProvinceConsent consent = new PendingProvinceConsent(
                consentId, ConsentActionType.SECESSION_VOTE, nation.getUUID(),
                provinceName, actor.getUUID(), townUuids, 0.0, requiredMayors
        );
        pendingConsents.put(consentId, consent);

        notifySigners(requiredMayors, "§6[Province Consent] §eSecession vote called for province §e" + provinceName
                + "§e. Mayors must consent via §a/province consent " + consentId);
        chronicleLog("Province", "Secession vote called for province §e" + provinceName + "§a in §e" + nation.getName() + "§a.");
        return "§eSecession vote called for §b" + provinceName + "§e. All mayors must consent (§a/province consent " + consentId + "§e).";
    }

    public String signConsent(Player player, String consentId) {
        PendingProvinceConsent consent = pendingConsents.get(consentId.toLowerCase());
        if (consent == null) {
            return "§cNo pending provincial consent found with ID: §e" + consentId;
        }
        if (!consent.requiredSigners.contains(player.getUniqueId())) {
            return "§cYour signature is not required for this provincial action.";
        }
        if (!consent.approvedSigners.add(player.getUniqueId())) {
            return "§eYou have already signed this consent request.";
        }

        if (!consent.isComplete()) {
            int remaining = consent.requiredSigners.size() - consent.approvedSigners.size();
            return "§aSignature recorded! Waiting on §e" + remaining + " §amore official(s) to approve.";
        }

        pendingConsents.remove(consentId.toLowerCase());
        Nation nation = TownyAPI.getInstance().getNation(consent.nationUuid);
        if (nation == null) return "§cNation no longer exists.";

        switch (consent.actionType) {
            case CREATE_PROVINCE -> {
                dataManager.saveProvince(consent.nationUuid, consent.provinceName, consent.governorUuid,
                        consent.townUuids.stream().map(UUID::toString).toList());
                broadcastNation(nation, "§6[Province] §aAll mayors consented! Province §b" + consent.provinceName + " §ahas been established!");
            }
            case GOVERNOR_TAX_CHANGE -> {
                dataManager.setProvinceGovTax(consent.nationUuid, consent.provinceName, consent.proposedTax);
                broadcastNation(nation, "§6[Province] §aAll mayors consented! Governor tax in §b" + consent.provinceName + " §ais now §e" + consent.proposedTax + "%§a.");
            }
            case NATION_OVERRIDE_TAX_CHANGE -> {
                dataManager.setProvinceNationOverrideTax(consent.nationUuid, consent.provinceName, consent.proposedTax);
                broadcastNation(nation, "§6[Province] §aGovernor & Mayors consented! Nation Override Tax in §b" + consent.provinceName + " §ais now §e"
                        + (consent.proposedTax < 0 ? "Unlocked" : consent.proposedTax + "%") + "§a.");
            }
            case APPOINT_ROLE -> {
                if (consent.role != null && consent.targetResident != null) {
                    dataManager.setProvinceRole(consent.nationUuid, consent.provinceName, consent.role, consent.targetResident);
                    Resident target = TownyAPI.getInstance().getResident(consent.targetResident);
                    broadcastNation(nation, "§6[Province] §aAll mayors consented! §e" + (target != null ? target.getName() : "resident")
                            + " §ais now §b" + consent.role + "§a of province §e" + consent.provinceName + "§a.");
                    chronicleLog("Province", nation.getName() + " appointed §e" + (target != null ? target.getName() : "resident")
                            + "§a as §b" + consent.role + "§a of province §e" + consent.provinceName + "§a.");
                }
            }
            case PROJECT_PROPOSE -> {
                if (consent.projectId != null) {
                    dataManager.setProvinceProject(consent.nationUuid, consent.provinceName, consent.projectId, "status", "APPROVED");
                    dataManager.withdrawProvinceTreasury(consent.nationUuid, consent.provinceName, consent.proposedTax);
                    broadcastNation(nation, "§6[Province] §aProject §e" + consent.projectId + " §aapproved and funded from treasury.");
                }
            }
            case TOWN_MIGRATION -> {
                if (!consent.townUuids.isEmpty()) {
                    UUID townUuid = consent.townUuids.get(0);
                    String oldProvince = dataManager.getTownProvince(consent.nationUuid, townUuid);
                    if (oldProvince != null) {
                        List<String> oldTownIds = dataManager.getProvinceTownIds(consent.nationUuid, oldProvince);
                        oldTownIds.remove(townUuid.toString());
                        dataManager.setProvinceTownIds(consent.nationUuid, oldProvince, oldTownIds);
                    }
                    List<String> newTownIds = dataManager.getProvinceTownIds(consent.nationUuid, consent.provinceName);
                    if (!newTownIds.contains(townUuid.toString())) {
                        newTownIds.add(townUuid.toString());
                    }
                    dataManager.setProvinceTownIds(consent.nationUuid, consent.provinceName, newTownIds);
                    dataManager.clearTownPendingProvinceMove(townUuid);
                    Town town = TownyAPI.getInstance().getTown(townUuid);
                    broadcastNation(nation, "§6[Province] §aTown §e" + (town != null ? town.getName() : townUuid) + " §amoved to province §e" + consent.provinceName + "§a.");
                }
            }
            case SPECIALIZATION_CHANGE -> {
                if (consent.specialization != null) {
                    dataManager.setProvinceSpecialization(consent.nationUuid, consent.provinceName, consent.specialization);
                    dataManager.setProvinceSpecializationLastChanged(consent.nationUuid, consent.provinceName, System.currentTimeMillis());
                    broadcastNation(nation, "§6[Province] §aProvince §e" + consent.provinceName + " §aspecialization changed to §b" + consent.specialization + "§a.");
                }
            }
            case SECESSION_VOTE -> {
                dataManager.setProvinceSeceding(consent.nationUuid, consent.provinceName, false);
                broadcastNation(nation, "§6[Province] §aAll mayors consented to secession of §e" + consent.provinceName + "§a! Civil war may follow.");
                chronicleLog("Province", "Province §e" + consent.provinceName + " §ahas voted to secede from §e" + nation.getName() + "§a.");
            }
        }
        return "§aConsent complete! Action has been enacted.";
    }

    public void cancelConsent(String consentId) {
        pendingConsents.remove(consentId.toLowerCase());
    }

    /**
     * Collects provincial taxes from member towns into the Governor's personal account every 24h.
     * A 10% share is also diverted to the province treasury.
     */
    public void tickProvinceTaxes() {
        long now = System.currentTimeMillis();
        long dayMs = 86400000L;

        for (Nation nation : TownyAPI.getInstance().getNations()) {
            for (String provName : dataManager.getProvinceNames(nation.getUUID())) {
                long lastTax = dataManager.getProvinceLastTaxTime(nation.getUUID(), provName);
                if (now - lastTax < dayMs) continue;

                dataManager.setProvinceLastTaxTime(nation.getUUID(), provName, now);

                double overrideTax = dataManager.getProvinceNationOverrideTax(nation.getUUID(), provName);
                double govTax = dataManager.getProvinceGovTax(nation.getUUID(), provName);
                double effectiveRate = (overrideTax >= 0.0) ? overrideTax : govTax;
                if (effectiveRate <= 0.0) continue;

                UUID govUuid = dataManager.getProvinceGovernor(nation.getUUID(), provName);
                if (govUuid == null) continue;
                Resident governor = TownyAPI.getInstance().getResident(govUuid);
                if (governor == null) continue;

                double totalCollected = 0.0;
                for (UUID townUuid : getProvinceTownUuids(nation.getUUID(), provName)) {
                    Town town = TownyAPI.getInstance().getTown(townUuid);
                    if (town == null) continue;
                    double balance = town.getAccount().getHoldingBalance();
                    if (balance <= 0) continue;

                    double cut = balance * (effectiveRate / 100.0);
                    town.getAccount().withdraw(cut, "Provincial tax to " + provName);
                    totalCollected += cut;
                }

                if (totalCollected > 0) {
                    double treasuryShare = totalCollected * 0.10;
                    double governorShare = totalCollected - treasuryShare;
                    dataManager.depositProvinceTreasury(nation.getUUID(), provName, treasuryShare);
                    governor.getAccount().deposit(governorShare, "Provincial tax revenue from " + provName);
                    Player govPlayer = Bukkit.getPlayer(govUuid);
                    if (govPlayer != null && govPlayer.isOnline()) {
                        govPlayer.sendMessage(String.format("§6[Province] §aCollected §e$%.2f §ain provincial taxes from §b%s§a. "
                                        + "§e$%.2f §awent to the province treasury.",
                                totalCollected, provName, treasuryShare));
                    }
                }
            }
        }
    }

    /**
     * Applies province specialization buffs to member towns.
     */
    public double getSpecializationTaxReduction(String specialization) {
        return switch (specialization) {
            case "AGRICULTURE" -> 0.05;
            case "MINING" -> 0.05;
            case "TRADE" -> 0.10;
            case "MILITARY" -> 0.0;
            default -> 0.0;
        };
    }

    public double getSpecializationUpkeepReduction(String specialization) {
        return switch (specialization) {
            case "MINING" -> 0.10;
            case "MILITARY" -> 0.05;
            default -> 0.0;
        };
    }

    /**
     * Renders a /town & /nation style status screen for /province <name>.
     */
    public void sendProvinceStatusScreen(Player viewer, Nation nation, String provinceName) {
        UUID govUuid = dataManager.getProvinceGovernor(nation.getUUID(), provinceName);
        Resident gov = (govUuid != null) ? TownyAPI.getInstance().getResident(govUuid) : null;
        double govTax = dataManager.getProvinceGovTax(nation.getUUID(), provinceName);
        double overrideTax = dataManager.getProvinceNationOverrideTax(nation.getUUID(), provinceName);
        List<UUID> townIds = getProvinceTownUuids(nation.getUUID(), provinceName);
        String specialization = dataManager.getProvinceSpecialization(nation.getUUID(), provinceName);
        double treasury = dataManager.getProvinceTreasury(nation.getUUID(), provinceName);

        List<String> townNames = new ArrayList<>();
        for (UUID id : townIds) {
            Town t = TownyAPI.getInstance().getTown(id);
            if (t != null) townNames.add(t.getName());
        }

        viewer.sendMessage("§6.oOo.___________.[ §eProvince: " + provinceName + " §6].___________.oOo.");
        viewer.sendMessage("§2Nation: §a" + nation.getName() + " §8| §2Ideology Wing: §b" + dataManager.getIdeology(nation.getUUID()).getWing().getDisplayName());
        viewer.sendMessage("§2Governor: §a" + (gov != null ? gov.getName() : "None"));
        viewer.sendMessage("§2Province Roles:");
        for (String role : PROVINCE_ROLES) {
            UUID roleUuid = dataManager.getProvinceRole(nation.getUUID(), provinceName, role);
            Resident roleResident = roleUuid != null ? TownyAPI.getInstance().getResident(roleUuid) : null;
            viewer.sendMessage("  §7" + role.replace("_", " ") + ": §a" + (roleResident != null ? roleResident.getName() : "None"));
        }
        if (overrideTax >= 0.0) {
            viewer.sendMessage("§2Provincial Tax: §c" + overrideTax + "% §7(Locked by Nation Leader)");
        } else {
            viewer.sendMessage("§2Provincial Tax: §e" + govTax + "% §7(Set by Governor, Max 50%)");
        }
        viewer.sendMessage("§2Specialization: §b" + specialization);
        viewer.sendMessage("§2Province Treasury: §e$" + String.format("%.2f", treasury));
        viewer.sendMessage("§2Member Towns (" + townNames.size() + "): §f" + (townNames.isEmpty() ? "None" : String.join(", ", townNames)));
    }

    private void notifySigners(Set<UUID> signers, String msg) {
        for (UUID id : signers) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && p.isOnline()) {
                p.sendMessage(Component.text(msg));
            }
        }
    }

    private List<UUID> getProvinceTownUuids(UUID nationUuid, String provinceName) {
        return dataManager.getProvinceTownIds(nationUuid, provinceName).stream().map(UUID::fromString).toList();
    }

    private void broadcastNation(Nation nation, String msg) {
        for (Resident res : nation.getResidents()) {
            Player p = Bukkit.getPlayer(res.getUUID());
            if (p != null && p.isOnline()) {
                p.sendMessage(Component.text(msg));
            }
        }
    }

    private void chronicleLog(String type, String message) {
        plugin.getChronicleManager().logEvent(type, message);
    }
}
