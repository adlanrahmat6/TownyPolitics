package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class PoliticalManager {
    public static final List<String> CABINET_ROLES = List.of(
            "FOREIGN_MINISTER", "TREASURY_MINISTER", "DEFENSE_MINISTER",
            "INTERIOR_MINISTER", "CHANCELLOR"
    );

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    public PoliticalManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    public String createParty(Nation nation, Resident leader, String name, String manifesto) {
        if (name.length() < 3 || name.length() > 32) return "§cParty names must be 3-32 characters.";
        if (dataManager.partyExists(nation.getUUID(), name)) return "§cThat party already exists.";
        if (dataManager.getPartyNames(nation.getUUID()).size()
                >= plugin.getConfig().getInt("politics.max-parties-per-nation", 8)) {
            return "§cYour nation has reached its party limit.";
        }
        if (dataManager.getPartyForMember(nation.getUUID(), leader.getUUID()) != null) {
            return "§cYou must leave your current party before creating another.";
        }
        dataManager.createParty(nation.getUUID(), name, leader.getUUID(),
                manifesto.isEmpty() ? "No manifesto published." : manifesto);
        chronicleManager.logEvent("Politics", nation.getName() + " formed the " + name + " party.");
        return "§aParty §e" + name + " §acreated.";
    }

    public String joinParty(Nation nation, Resident resident, String name) {
        if (!dataManager.partyExists(nation.getUUID(), name)) return "§cParty not found.";
        List<UUID> members = dataManager.getPartyMembers(nation.getUUID(), name);
        String currentParty = dataManager.getPartyForMember(nation.getUUID(), resident.getUUID());
        if (name.equalsIgnoreCase(currentParty)) return "§cYou are already in that party.";
        if (currentParty != null) return "§cYou must leave " + currentParty + " before joining another party.";
        members.add(resident.getUUID());
        dataManager.setPartyMembers(nation.getUUID(), name, members);
        chronicleManager.logEvent("Politics", resident.getName() + " joined " + name + ".");
        return "§aYou joined §e" + name + "§a.";
    }

    public String leaveParty(Nation nation, Resident resident, String name) {
        if (!dataManager.partyExists(nation.getUUID(), name)) return "§cParty not found.";
        if (resident.getUUID().equals(dataManager.getPartyLeader(nation.getUUID(), name))) {
            return "§cThe party leader must dissolve the party instead.";
        }
        List<UUID> members = dataManager.getPartyMembers(nation.getUUID(), name);
        if (!members.remove(resident.getUUID())) return "§cYou are not in that party.";
        dataManager.setPartyMembers(nation.getUUID(), name, members);
        return "§aYou left §e" + name + "§a.";
    }

    public String dissolveParty(Nation nation, Resident resident, String name) {
        if (!resident.isKing() && !resident.getUUID().equals(dataManager.getPartyLeader(nation.getUUID(), name))) {
            return "§cOnly the party leader or Nation Leader can dissolve this party.";
        }
        if (!dataManager.partyExists(nation.getUUID(), name)) return "§cParty not found.";
        dataManager.deleteParty(nation.getUUID(), name);
        chronicleManager.logEvent("Politics", name + " was dissolved in " + nation.getName() + ".");
        return "§aParty §e" + name + " §adissolved.";
    }

    public String setCabinetMember(Nation nation, Resident king, String role, Resident member) {
        if (!king.isKing()) return "§cOnly the Nation Leader can appoint cabinet members.";
        String normalized = role.toUpperCase(Locale.ROOT);
        if (!CABINET_ROLES.contains(normalized)) return "§cUnknown cabinet role.";
        if (!member.hasNation() || !nation.equals(member.getNationOrNull())) {
            return "§cCabinet members must belong to your nation.";
        }
        dataManager.setCabinetMember(nation.getUUID(), normalized, member.getUUID());
        chronicleManager.logEvent("Government", member.getName() + " was appointed " + normalized
                + " of " + nation.getName() + ".");
        return "§a" + member.getName() + " appointed as " + normalized.toLowerCase(Locale.ROOT).replace('_', ' ') + ".";
    }

    public String previewCabinetAppointment(Nation nation, String role, Resident member) {
        String normalized = role.toUpperCase(Locale.ROOT);
        if (!CABINET_ROLES.contains(normalized)) return "§cUnknown cabinet role.";
        if (!member.hasNation() || !nation.equals(member.getNationOrNull())) {
            return "§cCabinet members must belong to your nation.";
        }
        UUID current = dataManager.getCabinetMember(nation.getUUID(), normalized);
        Resident currentHolder = current == null ? null : TownyAPI.getInstance().getResident(current);
        String holder = currentHolder == null ? "None" : currentHolder.getName();
        return "§6Appointment preview: §e" + member.getName() + " §7would replace §f" + holder
                + " §7as §b" + normalized.toLowerCase(Locale.ROOT).replace('_', ' ')
                + "§7. This appointment does not grant Bukkit permissions.";
    }

    public String setLegislature(Nation nation, Resident king, int seats) {
        if (!king.isKing()) return "§cOnly the Nation Leader can configure the legislature.";
        if (seats < 1 || seats > 50) return "§cLegislature size must be between 1 and 50.";
        dataManager.setLegislatureSeats(nation.getUUID(), seats);
        chronicleManager.logEvent("Government", nation.getName() + " established a " + seats + "-seat legislature.");
        return "§aLegislature configured with §e" + seats + " §aseats.";
    }

    public String assignLegislator(Nation nation, Resident king, int seat, Resident member) {
        if (!king.isKing()) return "§cOnly the Nation Leader can assign legislators.";
        if (seat < 1 || seat > dataManager.getLegislatureSeats(nation.getUUID())) return "§cInvalid legislature seat.";
        dataManager.setLegislator(nation.getUUID(), seat, member.getUUID());
        chronicleManager.logEvent("Government", member.getName() + " was assigned seat " + seat
                + " in " + nation.getName() + ".");
        return "§a" + member.getName() + " assigned to legislature seat " + seat + ".";
    }

    public String proposeBill(Nation nation, Resident resident, String title, String text) {
        if (title.length() < 3 || title.length() > 32) return "§cBill titles must be 3-32 characters.";
        if (text.length() > 200) return "§cBill text is limited to 200 characters.";
        String billId = dataManager.proposeBill(nation.getUUID(), title, text, resident.getUUID());
        chronicleManager.logEvent("Legislature", nation.getName() + " proposed the bill \"" + title + "\".");
        return "§aBill §e" + title + " §aproposed with ID §b" + billId + "§a.";
    }

    public String castBillVote(Nation nation, Resident resident, String billId, boolean support) {
        ConfigurationSection bill = dataManager.getBill(nation.getUUID(), billId);
        if (bill == null) return "§cBill not found.";
        if (!"VOTING".equalsIgnoreCase(bill.getString("status", ""))) return "§cThis bill is no longer voting.";
        dataManager.castLegislativeVote(nation.getUUID(), billId, resident.getUUID(), support);
        return support ? "§aYou voted in favor." : "§cYou voted against.";
    }

    public String concludeBill(Nation nation, Resident king, String billId) {
        if (!king.isKing()) return "§cOnly the Nation Leader can conclude bills.";
        ConfigurationSection bill = dataManager.getBill(nation.getUUID(), billId);
        if (bill == null) return "§cBill not found.";
        ConfigurationSection votes = bill.getConfigurationSection("votes");
        int support = 0;
        int oppose = 0;
        if (votes != null) {
            for (String key : votes.getKeys(false)) {
                if (votes.getBoolean(key)) support++;
                else oppose++;
            }
        }
        String status = support > oppose ? "PASSED" : "FAILED";
        bill.set("status", status);
        dataManager.saveData();
        chronicleManager.logEvent("Legislature", nation.getName() + " bill \"" + bill.getString("title")
                + "\" " + status.toLowerCase(Locale.ROOT) + " (" + support + "-" + oppose + ").");
        return "§eBill " + bill.getString("title") + " §f" + status + " (" + support + "-" + oppose + ").";
    }

    public List<String> getBillHistory(Nation nation) {
        ConfigurationSection bills = dataManager.getBills(nation.getUUID());
        if (bills == null || bills.getKeys(false).isEmpty()) return List.of("§eNo legislative bill history.");
        List<String> history = new ArrayList<>();
        history.add("§6Legislative history for §e" + nation.getName() + "§6:");
        for (String id : bills.getKeys(false)) {
            ConfigurationSection bill = bills.getConfigurationSection(id);
            if (bill == null) continue;
            ConfigurationSection voteSection = bill.getConfigurationSection("votes");
            int ayes = 0;
            int nays = 0;
            if (voteSection != null) {
                for (String voter : voteSection.getKeys(false)) {
                    if (voteSection.getBoolean(voter)) ayes++;
                    else nays++;
                }
            }
            history.add("§e" + id + " §7[" + bill.getString("status", "UNKNOWN") + "] §f"
                    + bill.getString("title", id) + " §a" + ayes + " aye §c" + nays + " nay");
            if (voteSection != null) {
                for (String voterId : voteSection.getKeys(false)) {
                    Resident voter;
                    try {
                        voter = TownyAPI.getInstance().getResident(UUID.fromString(voterId));
                    } catch (IllegalArgumentException e) {
                        voter = null;
                    }
                    history.add("  §7" + (voter == null ? voterId : voter.getName())
                            + ": " + (voteSection.getBoolean(voterId) ? "§aAYE" : "§cNAY"));
                }
            }
        }
        return history;
    }

    public Map<String, Integer> allocatePartySeats(Nation nation, Map<UUID, Integer> candidateVotes) {
        Map<String, Integer> votesByParty = new LinkedHashMap<>();
        for (String party : dataManager.getPartyNames(nation.getUUID())) votesByParty.put(party, 0);
        votesByParty.put("__independent__", 0);
        for (Map.Entry<UUID, Integer> vote : candidateVotes.entrySet()) {
            String party = dataManager.getPartyForMember(nation.getUUID(), vote.getKey());
            votesByParty.merge(party == null ? "__independent__" : party, vote.getValue(), Integer::sum);
        }

        int totalVotes = votesByParty.values().stream().mapToInt(Integer::intValue).sum();
        int seats = dataManager.getLegislatureSeats(nation.getUUID());
        Map<String, Integer> allocations = new LinkedHashMap<>();
        Map<String, Double> remainders = new LinkedHashMap<>();
        int assigned = 0;
        for (Map.Entry<String, Integer> tally : votesByParty.entrySet()) {
            double quota = totalVotes == 0 ? 0.0 : (double) tally.getValue() * seats / totalVotes;
            int wholeSeats = (int) Math.floor(quota);
            allocations.put(tally.getKey(), wholeSeats);
            remainders.put(tally.getKey(), quota - wholeSeats);
            assigned += wholeSeats;
        }
        if (totalVotes == 0) {
            allocations.put("__independent__", seats);
        } else {
            List<String> remainderOrder = new ArrayList<>(allocations.keySet());
            remainderOrder.sort((left, right) -> {
                int remainderOrderResult = Double.compare(remainders.get(right), remainders.get(left));
                return remainderOrderResult != 0 ? remainderOrderResult : left.compareToIgnoreCase(right);
            });
            for (int i = 0; i < seats - assigned; i++) {
                String key = remainderOrder.get(i % remainderOrder.size());
                allocations.merge(key, 1, Integer::sum);
            }
        }

        for (String party : dataManager.getPartyNames(nation.getUUID())) {
            dataManager.setPartySeats(nation.getUUID(), party, allocations.getOrDefault(party, 0));
        }
        int independentSeats = allocations.getOrDefault("__independent__", 0);
        dataManager.setIndependentSeats(nation.getUUID(), independentSeats);
        chronicleManager.logEvent("Legislature", nation.getName()
                + " allocated " + seats + " legislative seats proportionally after its election.");
        return Map.copyOf(allocations);
    }

    public String formatPartySeats(Nation nation) {
        List<String> lines = new ArrayList<>();
        for (String party : dataManager.getPartyNames(nation.getUUID())) {
            lines.add(party + ": " + dataManager.getPartySeats(nation.getUUID(), party));
        }
        lines.add("Independents: " + dataManager.getIndependentSeats(nation.getUUID()));
        return String.join(", ", lines);
    }

    public String formCoalition(Nation nation, Resident leader, List<String> parties) {
        if (!leader.isKing()) return "§cOnly the Nation Leader can form a governing coalition.";
        List<String> uniqueParties = parties.stream().distinct().toList();
        if (uniqueParties.size() < 2) return "§cA coalition must include at least two parties.";
        for (String party : uniqueParties) {
            if (!dataManager.partyExists(nation.getUUID(), party)) return "§cParty not found: " + party;
        }
        dataManager.setCoalition(nation.getUUID(), uniqueParties);
        chronicleManager.logEvent("Government", nation.getName() + " formed a coalition government with "
                + String.join(", ", uniqueParties) + ".");
        return "§aCoalition government formed: §e" + String.join(", ", uniqueParties);
    }

    public String getCoalitionStatus(Nation nation) {
        List<String> parties = dataManager.getCoalition(nation.getUUID());
        return parties.isEmpty() ? "§7Government type: single-party."
                : "§6Coalition government: §e" + String.join(", ", parties);
    }

    public String startConfidenceMotion(Nation nation, Resident proposer) {
        if ("VOTING".equalsIgnoreCase(dataManager.getConfidenceStatus(nation.getUUID()))) {
            return "§cA confidence motion is already active.";
        }
        dataManager.startConfidenceMotion(nation.getUUID(), proposer.getUUID());
        chronicleManager.logEvent("Government", proposer.getName() + " opened a confidence motion in "
                + nation.getName() + ".");
        return "§aConfidence motion opened. Residents may vote with §e/politics confidence vote <support|oppose>§a.";
    }

    public String castConfidenceVote(Nation nation, Resident voter, boolean support) {
        if (!"VOTING".equalsIgnoreCase(dataManager.getConfidenceStatus(nation.getUUID()))) {
            return "§cThere is no active confidence motion.";
        }
        if (!voter.hasNation() || !nation.equals(voter.getNationOrNull())) {
            return "§cOnly residents of this nation can vote.";
        }
        dataManager.castConfidenceVote(nation.getUUID(), voter.getUUID(), support);
        return support ? "§aYou voted to support the government." : "§cYou voted against the government.";
    }

    public String concludeConfidenceMotion(Nation nation, Resident king) {
        if (!king.isKing()) return "§cOnly the Nation Leader can conclude a confidence motion.";
        if (!"VOTING".equalsIgnoreCase(dataManager.getConfidenceStatus(nation.getUUID()))) {
            return "§cThere is no active confidence motion.";
        }
        Map<UUID, Boolean> votes = dataManager.getConfidenceVotes(nation.getUUID());
        int support = 0;
        int oppose = 0;
        for (Map.Entry<UUID, Boolean> vote : votes.entrySet()) {
            Resident resident = TownyAPI.getInstance().getResident(vote.getKey());
            if (resident == null || !resident.hasNation() || !nation.equals(resident.getNationOrNull())) continue;
            if (vote.getValue()) support++;
            else oppose++;
        }
        boolean passed = support > oppose;
        dataManager.concludeConfidenceMotion(nation.getUUID(), passed);
        if (!passed && !dataManager.getCoalition(nation.getUUID()).isEmpty()) {
            dataManager.setCoalition(nation.getUUID(), List.of());
        }
        chronicleManager.logEvent("Government", nation.getName() + " confidence motion "
                + (passed ? "passed" : "failed") + " (" + support + "-" + oppose + ").");
        return "§eConfidence motion " + (passed ? "PASSED" : "FAILED")
                + " §7(" + support + " support, " + oppose + " oppose).";
    }

    public String getConfidenceSummary(Nation nation) {
        Map<UUID, Boolean> votes = dataManager.getConfidenceVotes(nation.getUUID());
        long support = votes.values().stream().filter(Boolean::booleanValue).count();
        return "§6Confidence motion: §e" + dataManager.getConfidenceStatus(nation.getUUID())
                + " §7(" + support + " support, " + (votes.size() - support) + " oppose)";
    }

    public List<String> previewParty(Nation nation, String partyName) {
        if (!dataManager.partyExists(nation.getUUID(), partyName)) {
            return List.of("§cParty not found.");
        }
        UUID leaderId = dataManager.getPartyLeader(nation.getUUID(), partyName);
        Resident leader = leaderId == null ? null : TownyAPI.getInstance().getResident(leaderId);
        List<String> preview = new ArrayList<>();
        preview.add("§6Party preview: §e" + partyName);
        preview.add("§7Leader: §f" + (leader == null ? "None" : leader.getName()));
        preview.add("§7Members: §b" + dataManager.getPartyMembers(nation.getUUID(), partyName).size()
                + " §7| Allocated seats: §b" + dataManager.getPartySeats(nation.getUUID(), partyName));
        preview.add("§7Manifesto: §f" + dataManager.getPartyManifesto(nation.getUUID(), partyName));
        preview.add("§7Permissions: party records grant no Bukkit permissions.");
        return preview;
    }

    public void sendPartyStatus(Nation nation) {
        for (String party : dataManager.getPartyNames(nation.getUUID())) {
            for (Resident member : nation.getResidents()) {
                if (Bukkit.getPlayer(member.getUUID()) != null) {
                    Bukkit.getPlayer(member.getUUID()).sendMessage("§6Party: §e" + party
                            + " §7- " + dataManager.getPartyMembers(nation.getUUID(), party).size()
                            + " members");
                }
            }
        }
    }

    /**
     * Switches a nation's sub-ideology with a cost and Central-Wing consent gate.
     */
    public String switchSubIdeology(Nation nation, Resident actor, SubIdeology selected) {
        UUID nationUuid = nation.getUUID();
        SubIdeology current = dataManager.getSubIdeology(nationUuid);

        if (current == selected) return "§cYour nation already follows §e" + selected.getDisplayName() + "§c.";
        if (!actor.isKing()) return "§cOnly the Nation Leader can change the sub-ideology.";
        if (selected.getParent() != dataManager.getIdeology(nationUuid)) {
            return "§cThat sub-ideology does not match your nation's current ideology.";
        }

        long now = System.currentTimeMillis();
        long lastSwitch = dataManager.getLastSubIdeologySwitch(nationUuid);
        long cooldownMs = 7L * 24 * 60 * 60 * 1000; // 7 days between switches
        if (now - lastSwitch < cooldownMs) {
            long remaining = cooldownMs - (now - lastSwitch);
            long days = remaining / (24 * 60 * 60 * 1000);
            return "§cYou must wait §e" + days + " §cmore day(s) before switching sub-ideology again.";
        }

        double switchCost = 500.0;
        boolean hasFunds = nation.getAccount() != null && nation.getAccount().getHoldingBalance() >= switchCost;
        if (!hasFunds) {
            return "§cSwitching sub-ideology costs §e$" + String.format("%.2f", switchCost)
                    + "§c from the nation treasury.";
        }

        if (isCentralWing(nation)) {
            String pending = dataManager.getPendingSubIdeologySwitch(nationUuid);
            if (pending == null) {
                dataManager.setPendingSubIdeologySwitch(nationUuid, selected.name());
                chronicleManager.logEvent("Politics", nation.getName() + " pending sub-ideology change to "
                        + selected.getDisplayName() + ".");
                return "§e[Central-Wing Rule] Sub-ideology change to §e" + selected.getDisplayName()
                        + " §erequires confirmation via §a/ideology sub " + selected.name() + "§e again.";
            }
            if (!pending.equalsIgnoreCase(selected.name())) {
                dataManager.setPendingSubIdeologySwitch(nationUuid, selected.name());
                return "§ePending sub-ideology changed to §e" + selected.getDisplayName() + "§e. Run again to confirm.";
            }
            dataManager.clearPendingSubIdeologySwitch(nationUuid);
        }

        nation.getAccount().withdraw(switchCost, "Sub-ideology switch to " + selected.getDisplayName());
        dataManager.setSubIdeology(nationUuid, selected);
        dataManager.setLastSubIdeologySwitch(nationUuid, now);
        chronicleManager.logEvent("Politics", nation.getName() + " adopted sub-ideology §e" + selected.getDisplayName()
                + "§a (" + selected.getDescription() + ").");
        return "§aNation sub-ideology changed to §e" + selected.getDisplayName() + "§a. " + selected.getDescription();
    }

    private boolean isCentralWing(Nation nation) {
        return dataManager.getIdeology(nation.getUUID()).getWing() == Ideology.Wing.CENTER;
    }
}
