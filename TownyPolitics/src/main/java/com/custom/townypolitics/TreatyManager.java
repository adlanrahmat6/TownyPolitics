package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;

public class TreatyManager {

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    public enum TreatyType {
        NAP("Non-Aggression Pact"),
        CEASEFIRE("Formal Ceasefire"),
        PEACE("Peace Treaty"),
        OPEN_BORDERS("Open-Border Agreement"),
        MDT("Mutual Defense Treaty"),
        ALLIANCE("Alliance");

        private final String displayName;
        TreatyType(String displayName) { this.displayName = displayName; }
        public String getDisplayName() { return displayName; }

        public static TreatyType fromString(String raw) {
            if (raw == null) return null;
            return switch (raw.toUpperCase()) {
                case "NAP", "NONAGGRESSION", "NON-AGGRESSION" -> NAP;
                case "CEASEFIRE", "CEASE_FIRE" -> CEASEFIRE;
                case "PEACE", "PEACE_TREATY", "PEACE_PROPOSAL" -> PEACE;
                case "OPEN_BORDERS", "OPENBORDERS", "BORDERS" -> OPEN_BORDERS;
                case "MDT", "MUTUALDEFENSE", "DEFENSE" -> MDT;
                case "ALLIANCE", "ALLY" -> ALLIANCE;
                default -> null;
            };
        }
    }

    public record PendingTreatyProposal(UUID senderNation, UUID targetNation, TreatyType type, int durationDays) {}

    // Key: targetNationUuid -> PendingTreatyProposal
    public final Map<UUID, PendingTreatyProposal> pendingProposals = new HashMap<>();
    private final Map<UUID, Map<UUID, Boolean>> pendingAllianceVotes = new HashMap<>();

    public TreatyManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    public String proposeTreaty(Nation sender, Nation target, TreatyType type, int days) {
        if (sender.equals(target)) return "§cYou cannot sign a treaty with yourself.";
        if (days < 1 || days > 90) return "§cTreaty duration must be between 1 and 90 days.";

        pendingProposals.put(target.getUUID(), new PendingTreatyProposal(sender.getUUID(), target.getUUID(), type, days));
        if (type == TreatyType.ALLIANCE) pendingAllianceVotes.remove(target.getUUID());
        broadcastNation(target, "§b[Treaty] §eNation §a" + sender.getName() + " §eproposes a §b"
                + type.getDisplayName() + " §efor §e" + days + " days§e! "
                + (type == TreatyType.ALLIANCE ? "Vote with §a/treaty vote <yes|no>§e, then the King may accept."
                : "King may run §a/treaty accept§e."));
        return "§aSent §b" + type.getDisplayName() + " §aproposal (" + days + " days) to §e" + target.getName() + "§a.";
    }

    public String acceptTreaty(Nation target) {
        PendingTreatyProposal prop = pendingProposals.get(target.getUUID());
        if (prop == null) return "§cYou have no pending treaty proposals.";

        Nation sender = TownyAPI.getInstance().getNation(prop.senderNation());
        if (sender == null) return "§cThe proposing nation no longer exists.";
        if (prop.type() == TreatyType.ALLIANCE) {
            long support = pendingAllianceVotes.getOrDefault(target.getUUID(), Map.of())
                    .entrySet().stream()
                    .filter(entry -> entry.getValue() && target.getResidents().stream()
                            .anyMatch(resident -> resident.getUUID().equals(entry.getKey())))
                    .count();
            if (support <= target.getResidents().size() / 2) {
                return "§cThe alliance proposal needs support from a majority of your nation's residents.";
            }
        }
        pendingProposals.remove(target.getUUID());
        pendingAllianceVotes.remove(target.getUUID());

        long expiresAt = System.currentTimeMillis() + (prop.durationDays() * 86400000L);
        dataManager.saveTreaty(sender.getUUID(), target.getUUID(), prop.type().name(), expiresAt);

        if (prop.type() == TreatyType.NAP || prop.type() == TreatyType.CEASEFIRE
                || prop.type() == TreatyType.PEACE) {
            sender.removeEnemy(target);
            target.removeEnemy(sender);
            TownyAPI.getInstance().getDataSource().saveNation(sender);
            TownyAPI.getInstance().getDataSource().saveNation(target);
        } else if (prop.type() == TreatyType.ALLIANCE) {
            sender.addAlly(target);
            target.addAlly(sender);
            TownyAPI.getInstance().getDataSource().saveNation(sender);
            TownyAPI.getInstance().getDataSource().saveNation(target);
        }

        String announcement = "§b[Treaty Signed] §a" + sender.getName() + " §eand §a" + target.getName()
                + " §ehave signed a binding §b" + prop.type().getDisplayName() + " §efor §e" + prop.durationDays() + " days§e!";
        chronicleManager.logEvent("Treaty", sender.getName() + " and " + target.getName()
                + " signed a " + prop.type().getDisplayName() + " for " + prop.durationDays() + " days.");
        broadcastNation(sender, announcement);
        broadcastNation(target, announcement);
        return "§aTreaty signed!";
    }

    public String castAllianceVote(Nation nation, Resident voter, boolean support) {
        PendingTreatyProposal proposal = pendingProposals.get(nation.getUUID());
        if (proposal == null || proposal.type() != TreatyType.ALLIANCE) {
            return "§cThere is no alliance proposal awaiting a vote.";
        }
        if (!voter.hasNation() || !nation.equals(voter.getNationOrNull())) {
            return "§cOnly residents of the receiving nation can vote.";
        }
        pendingAllianceVotes.computeIfAbsent(nation.getUUID(), ignored -> new HashMap<>())
                .put(voter.getUUID(), support);
        return support ? "§aYour vote supports the alliance proposal."
                : "§eYour vote opposes the alliance proposal.";
    }

    public void reportBreach(Nation actor, Nation other, TreatyType type) {
        String message = "§c[Treaty Breach] §e" + actor.getName() + " attempted hostile action against "
                + other.getName() + " despite an active " + type.getDisplayName() + ".";
        chronicleManager.logEvent("Treaty", actor.getName() + " attempted hostile action against "
                + other.getName() + " despite an active " + type.getDisplayName() + ".");
        broadcastNation(actor, message);
        broadcastNation(other, message);
    }

    public boolean hasActiveTreaty(UUID nationA, UUID nationB, TreatyType type) {
        long expiry = dataManager.getTreatyExpiry(nationA, nationB, type.name());
        if (expiry <= 0L) return false;
        if (System.currentTimeMillis() > expiry) {
            dataManager.removeTreaty(nationA, nationB, type.name());
            return false;
        }
        return true;
    }

    public List<UUID> getMutualDefensePartners(UUID nationUuid) {
        List<UUID> partners = new ArrayList<>();
        for (Nation other : TownyAPI.getInstance().getNations()) {
            if (!other.getUUID().equals(nationUuid) && hasActiveTreaty(nationUuid, other.getUUID(), TreatyType.MDT)) {
                partners.add(other.getUUID());
            }
        }
        return partners;
    }

    public void triggerMutualDefense(Nation defendingNation, Nation attacker) {
        for (UUID partnerUuid : getMutualDefensePartners(defendingNation.getUUID())) {
            Nation partner = TownyAPI.getInstance().getNation(partnerUuid);
            if (partner == null || partner.equals(attacker)) continue;
            partner.addEnemy(attacker);
            attacker.addEnemy(partner);
            TownyAPI.getInstance().getDataSource().saveNation(partner);
            TownyAPI.getInstance().getDataSource().saveNation(attacker);
            String message = "§b[Mutual Defense] §e" + partner.getName()
                    + " §ehas joined the war against §c" + attacker.getName()
                    + " §eto defend §a" + defendingNation.getName() + "§e.";
            broadcastNation(partner, message);
            broadcastNation(attacker, message);
        }
    }

    public void tickTreaties() {
        long now = System.currentTimeMillis();
        for (Nation n1 : TownyAPI.getInstance().getNations()) {
            for (Nation n2 : TownyAPI.getInstance().getNations()) {
                if (n1.getUUID().compareTo(n2.getUUID()) >= 0) continue;
                for (TreatyType type : TreatyType.values()) {
                    long expiry = dataManager.getTreatyExpiry(n1.getUUID(), n2.getUUID(), type.name());
                    if (expiry > 0L && now > expiry) {
                        dataManager.removeTreaty(n1.getUUID(), n2.getUUID(), type.name());
                        if (type == TreatyType.ALLIANCE) {
                            n1.removeAlly(n2);
                            n2.removeAlly(n1);
                            TownyAPI.getInstance().getDataSource().saveNation(n1);
                            TownyAPI.getInstance().getDataSource().saveNation(n2);
                        }
                        String msg = "§b[Treaty Expired] §eThe §b" + type.getDisplayName()
                                + " §ebetween §a" + n1.getName() + " §eand §a" + n2.getName() + " §ehas expired.";
                        chronicleManager.logEvent("Treaty", type.getDisplayName() + " between "
                                + n1.getName() + " and " + n2.getName() + " expired.");
                        broadcastNation(n1, msg);
                        broadcastNation(n2, msg);
                    }
                }
            }
        }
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
