package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.exceptions.TownyException;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;

public class ElectionManager {

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final LawManager lawManager;
    private ChronicleManager chronicleManager;
    private final PoliticalManager politicalManager;

    public ElectionManager(TownyPolitics plugin, DataManager dataManager, LawManager lawManager,
                           ChronicleManager chronicleManager, PoliticalManager politicalManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.lawManager = lawManager;
        this.chronicleManager = chronicleManager;
        this.politicalManager = politicalManager;
    }

    public String scheduleElection(Nation nation, int hours) {
        if (!dataManager.getIdeology(nation.getUUID()).hasElections()) {
            return "§cYour nation's current ideology does not use leadership elections.";
        }
        if (hours < 1 || hours > 720) return "§cElection scheduling must be between 1 and 720 hours.";
        if (dataManager.isElectionActive(nation.getUUID())) return "§cAn election is already active.";
        long startAt = System.currentTimeMillis() + hours * 3_600_000L;
        dataManager.setScheduledElectionTime(nation.getUUID(), startAt);
        chronicleManager.logEvent("Election", nation.getName() + " scheduled a leadership election in " + hours + " hour(s).");
        broadcastNation(nation, "§b[Elections] §eA leadership election has been scheduled to begin in §b"
                + hours + " hour(s)§e.");
        return "§aElection scheduled in §e" + hours + " hour(s)§a.";
    }

    public String cancelScheduledElection(Nation nation) {
        if (dataManager.getScheduledElectionTime(nation.getUUID()) == 0L) {
            return "§cThere is no scheduled election to cancel.";
        }
        dataManager.setScheduledElectionTime(nation.getUUID(), 0L);
        chronicleManager.logEvent("Election", nation.getName() + " cancelled its scheduled leadership election.");
        return "§aScheduled election cancelled.";
    }

    public void tickElections() {
        long durationMs = plugin.getConfig().getLong("elections.voting-duration-hours", 24) * 3600000L;
        int minResidents = plugin.getConfig().getInt("elections.minimum-residents", 2);
        long now = System.currentTimeMillis();

        for (Nation nation : TownyAPI.getInstance().getNations()) {
            UUID uuid = nation.getUUID();
            Ideology ideology = dataManager.getIdeology(uuid);

            if (!ideology.hasElections()) continue;

            // Suspend elections while Martial Law is active
            if (lawManager.isMartialLawActive(uuid)) continue;

            long intervalMs = dataManager.getElectionIntervalDays(uuid) * 86400000L;

            if (dataManager.isElectionActive(uuid)) {
                if (now - dataManager.getElectionStartTime(uuid) >= durationMs) {
                    concludeElection(nation);
                }
            } else {
                long scheduledElection = dataManager.getScheduledElectionTime(uuid);
                if (scheduledElection > 0L) {
                    if (now >= scheduledElection && nation.getNumResidents() >= minResidents) {
                        dataManager.setScheduledElectionTime(uuid, 0L);
                        dataManager.startElection(uuid);
                        broadcastNation(nation, "§b[" + ideology.getDisplayName()
                                + "] §eThe scheduled leadership election has begun! Use §a/nationvote §eto cast your ballot.");
                    }
                    continue;
                }
                if (nation.getNumResidents() >= minResidents &&
                        (now - dataManager.getLastElectionTime(uuid) >= intervalMs)) {
                    dataManager.startElection(uuid);
                    broadcastNation(nation, "§b[" + ideology.getDisplayName() + "] §eLeadership elections have begun! Use §a/nationvote §eto cast your ballot!");
                }
            }
        }
    }

    public void concludeElection(Nation nation) {
        UUID winnerUuid = null;
        int winningVotes = 0;
        List<UUID> tied = new ArrayList<>();
        Map<UUID, Integer> finalRoundVotes = Map.of();

        if (plugin.getConfig().getBoolean("elections.ranked-voting", false)) {
            List<UUID> candidates = new ArrayList<>();
            for (UUID candidate : dataManager.getCandidates(nation.getUUID()).keySet()) {
                Resident resident = TownyAPI.getInstance().getResident(candidate);
                if (resident != null && resident.hasNation() && nation.equals(resident.getNationOrNull())) {
                    candidates.add(candidate);
                }
            }
            if (candidates.isEmpty()) {
                nation.getResidents().forEach(resident -> candidates.add(resident.getUUID()));
            }
            List<List<UUID>> ballots = new ArrayList<>(dataManager.getRankedVotes(nation.getUUID()).values());
            RankedChoiceElection.Result result = RankedChoiceElection.count(candidates, ballots);
            int roundNumber = 1;
            for (RankedChoiceElection.Round round : result.rounds()) {
                StringBuilder summary = new StringBuilder("Round ").append(roundNumber++).append(": ");
                round.counts().forEach((candidate, votes) -> {
                    Resident resident = TownyAPI.getInstance().getResident(candidate);
                    summary.append(resident == null ? candidate : resident.getName())
                            .append(" ").append(votes).append(", ");
                });
                if (round.eliminated() != null) {
                    Resident eliminated = TownyAPI.getInstance().getResident(round.eliminated());
                    summary.append("eliminated ")
                            .append(eliminated == null ? round.eliminated() : eliminated.getName());
                }
                broadcastNation(nation, "§b[Ranked Election] §e" + summary);
            }
            winnerUuid = result.winner();
            if (result.tied()) {
                Map<UUID, Integer> lastRound = result.rounds().isEmpty()
                        ? Map.of() : result.rounds().get(result.rounds().size() - 1).counts();
                finalRoundVotes = lastRound;
                int highest = lastRound.values().stream().mapToInt(Integer::intValue).max().orElse(0);
                if (highest > 0) {
                    for (Map.Entry<UUID, Integer> entry : lastRound.entrySet()) {
                        if (entry.getValue() == highest) tied.add(entry.getKey());
                    }
                }
            }
            if (winnerUuid != null && !result.rounds().isEmpty()) {
                finalRoundVotes = result.rounds().get(result.rounds().size() - 1).counts();
                winningVotes = finalRoundVotes.getOrDefault(winnerUuid, 0);
            }
        } else {
            Map<UUID, Integer> counts = dataManager.getVoteCounts(nation.getUUID());
            finalRoundVotes = counts;
            int maxVotes = -1;
            for (Map.Entry<UUID, Integer> entry : counts.entrySet()) {
                if (entry.getValue() > maxVotes) {
                    maxVotes = entry.getValue();
                    winnerUuid = entry.getKey();
                    tied.clear();
                    tied.add(entry.getKey());
                } else if (entry.getValue() == maxVotes) {
                    tied.add(entry.getKey());
                }
            }
            if (winnerUuid != null) winningVotes = maxVotes;
        }

        if (tied.size() > 1) {
            java.util.Map<UUID, String> manifests = new java.util.LinkedHashMap<>();
            for (UUID tiedUuid : tied) {
                manifests.put(tiedUuid, dataManager.getCandidateManifesto(nation.getUUID(), tiedUuid));
            }
            dataManager.clearCandidates(nation.getUUID());
            for (Map.Entry<UUID, String> entry : manifests.entrySet()) {
                dataManager.registerCandidate(nation.getUUID(), entry.getKey(), entry.getValue());
            }
            dataManager.startElection(nation.getUUID());
            chronicleManager.logEvent("Election", nation.getName() + " produced a tie and entered a runoff.");
            broadcastNation(nation, "§b[Election] §eThe election tied. A runoff has begun for the tied candidates.");
            return;
        }

        if (winnerUuid != null) {
            politicalManager.allocatePartySeats(nation, finalRoundVotes);
            broadcastNation(nation, "§b[Legislature] §eElection seat allocation: §f"
                    + politicalManager.formatPartySeats(nation));
        }
        dataManager.endElection(nation.getUUID());

        if (winnerUuid != null) {
            Resident winner = TownyAPI.getInstance().getResident(winnerUuid);
            if (winner != null && winner.hasNation() && winner.getNationOrNull().equals(nation)) {
                try {
                    nation.setKing(winner);
                } catch (TownyException e) {
                    plugin.getLogger().severe("Could not apply election result for nation "
                            + nation.getName() + ": " + e.getMessage());
                    broadcastNation(nation, "§c[Election] The election winner could not be made Nation Leader. Check the server log.");
                    return;
                }
                String method = plugin.getConfig().getBoolean("elections.ranked-voting", false)
                        ? " final-round votes" : " votes";
                broadcastNation(nation, "§b[Election] §a" + winner.getName() + " §ehas won the election with §b"
                        + winningVotes + method + " and is now the Nation Leader!");
                chronicleManager.logEvent("Election", winner.getName() + " won the " + nation.getName()
                        + " leadership election with " + winningVotes + " final-round vote(s).");
                return;
            }
        }
        broadcastNation(nation, "§b[Election] §eThe election ended with no valid votes cast. Leadership remains unchanged.");
    }

    public void broadcastNation(Nation nation, String message) {
        for (Resident res : nation.getResidents()) {
            Player p = Bukkit.getPlayer(res.getUUID());
            if (p != null && p.isOnline()) {
                p.sendMessage(Component.text(message));
            }
        }
    }
}

