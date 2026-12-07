package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;

import java.util.*;
import java.util.stream.Collectors;

public class TradeBlocManager {

    public static final double TRADE_BLOC_CREATE_COST = 50000.0;
    public static final int MAX_BLOC_MEMBERS = 15;
    public static final double BLOC_TRADE_BONUS = 0.15; // 15% trade volume bonus between members

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    public TradeBlocManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    public String createTradeBloc(Nation founderNation, String blocName) {
        if (founderNation.getAccount() == null || founderNation.getAccount().getHoldingBalance() < TRADE_BLOC_CREATE_COST) {
            return "§cNation treasury cannot afford §e$" + String.format("%.2f", TRADE_BLOC_CREATE_COST) + "§c.";
        }
        List<String> existing = dataManager.getTradeBlocsForNation(founderNation.getUUID().toString());
        if (!existing.isEmpty()) {
            return "§cYour nation is already in a trade bloc: §e" + existing.get(0) + "§c.";
        }

        String blocId = "bloc_" + UUID.randomUUID().toString().substring(0, 8);
        List<String> members = new ArrayList<>();
        members.add(founderNation.getUUID().toString());

        dataManager.saveTradeBloc(blocId, blocName, founderNation.getUUID().toString(),
                members, "ACTIVE", System.currentTimeMillis());
        founderNation.getAccount().withdraw(TRADE_BLOC_CREATE_COST, "Create trade bloc: " + blocName);

        chronicleManager.logEvent("TradeBloc", founderNation.getName() + " founded the trade bloc §e"
                + blocName + "§a.");
        Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[Trade Bloc] §a" + founderNation.getName()
                + " §ahas founded the trade bloc §e" + blocName + "§a!")));

        return "§aTrade bloc §e" + blocName + " §afounded! Your nation is the founder. ID: §e" + blocId + "§a.";
    }

    public String inviteToTradeBloc(String blocId, Nation invitingNation, Nation targetNation) {
        if (!dataManager.tradeBlocExists(blocId)) {
            return "§cTrade bloc not found.";
        }
        String founderUuid = dataManager.getTradeBloc(blocId, "founder");
        if (!invitingNation.getUUID().toString().equals(founderUuid)) {
            return "§cOnly the trade bloc founder can invite nations.";
        }
        List<String> members = dataManager.getTradeBlocStringList(blocId, "members");
        if (members.contains(targetNation.getUUID().toString())) {
            return "§c" + targetNation.getName() + " is already a member.";
        }
        if (members.size() >= MAX_BLOC_MEMBERS) {
            return "§cTrade bloc is full (max " + MAX_BLOC_MEMBERS + " members).";
        }
        List<String> targetBlocs = dataManager.getTradeBlocsForNation(targetNation.getUUID().toString());
        if (!targetBlocs.isEmpty()) {
            return "§c" + targetNation.getName() + " is already in a trade bloc.";
        }

        dataManager.setTradeBloc(blocId, "pending-invite-" + targetNation.getUUID(), invitingNation.getUUID().toString());

        chronicleManager.logEvent("TradeBloc", invitingNation.getName() + " invited " + targetNation.getName()
                + " to trade bloc §e" + dataManager.getTradeBloc(blocId, "name") + "§a.");
        return "§aInvited §e" + targetNation.getName() + " §ato join trade bloc §f"
                + dataManager.getTradeBloc(blocId, "name") + "§a. They must use §e/tradebloc accept "
                + blocId + "§a.";
    }

    public String joinTradeBloc(String blocId, Nation nation) {
        if (!dataManager.tradeBlocExists(blocId)) {
            return "§cTrade bloc not found.";
        }
        String status = dataManager.getTradeBloc(blocId, "status");
        if (!"ACTIVE".equalsIgnoreCase(status)) {
            return "§cThis trade bloc is not active.";
        }
        List<String> members = dataManager.getTradeBlocStringList(blocId, "members");
        if (members.contains(nation.getUUID().toString())) {
            return "§cYour nation is already a member.";
        }
        if (members.size() >= MAX_BLOC_MEMBERS) {
            return "§cTrade bloc is full (max " + MAX_BLOC_MEMBERS + " members).";
        }
        List<String> nationBlocs = dataManager.getTradeBlocsForNation(nation.getUUID().toString());
        if (!nationBlocs.isEmpty()) {
            return "§cYour nation is already in a trade bloc: §e" + nationBlocs.get(0) + "§c.";
        }
        String pendingInviter = dataManager.getTradeBloc(blocId, "pending-invite-" + nation.getUUID());
        if (pendingInviter == null) {
            return "§cYou have not been invited to this trade bloc.";
        }

        members.add(nation.getUUID().toString());
        dataManager.setTradeBlocStringList(blocId, "members", members);
        dataManager.setTradeBloc(blocId, "pending-invite-" + nation.getUUID(), null);

        chronicleManager.logEvent("TradeBloc", nation.getName() + " joined trade bloc §e"
                + dataManager.getTradeBloc(blocId, "name") + "§a.");
        Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[Trade Bloc] §a" + nation.getName()
                + " §ahas joined trade bloc §e" + dataManager.getTradeBloc(blocId, "name") + "§a!")));

        return "§aYour nation joined trade bloc §e" + dataManager.getTradeBloc(blocId, "name") + "§a.";
    }

    public String leaveTradeBloc(String blocId, Nation nation) {
        if (!dataManager.tradeBlocExists(blocId)) {
            return "§cTrade bloc not found.";
        }
        String founderUuid = dataManager.getTradeBloc(blocId, "founder");
        if (nation.getUUID().toString().equals(founderUuid)) {
            return "§cThe founder cannot leave. Use §e/tradebloc dissolve " + blocId + " §cinstead.";
        }
        List<String> members = dataManager.getTradeBlocStringList(blocId, "members");
        if (!members.contains(nation.getUUID().toString())) {
            return "§cYour nation is not a member of this trade bloc.";
        }
        members.remove(nation.getUUID().toString());
        dataManager.setTradeBlocStringList(blocId, "members", members);

        if (members.isEmpty()) {
            dataManager.setTradeBloc(blocId, "status", "DISSOLVED");
            chronicleManager.logEvent("TradeBloc", "Trade bloc §e" + dataManager.getTradeBloc(blocId, "name")
                    + " §ahas dissolved (no members remain).");
            return "§aYou left the trade bloc. It has dissolved as no members remain.";
        }

        chronicleManager.logEvent("TradeBloc", nation.getName() + " left trade bloc §e"
                + dataManager.getTradeBloc(blocId, "name") + "§a.");
        return "§aYou left trade bloc §e" + dataManager.getTradeBloc(blocId, "name") + "§a.";
    }

    public String dissolveTradeBloc(String blocId, Nation nation) {
        if (!dataManager.tradeBlocExists(blocId)) {
            return "§cTrade bloc not found.";
        }
        String founderUuid = dataManager.getTradeBloc(blocId, "founder");
        if (!nation.getUUID().toString().equals(founderUuid)) {
            return "§cOnly the trade bloc founder can dissolve it.";
        }
        dataManager.setTradeBloc(blocId, "status", "DISSOLVED");

        chronicleManager.logEvent("TradeBloc", nation.getName() + " dissolved trade bloc §e"
                + dataManager.getTradeBloc(blocId, "name") + "§a.");
        Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(Component.text("§6[Trade Bloc] §cTrade bloc §e"
                + dataManager.getTradeBloc(blocId, "name") + " §chas been dissolved by §c"
                + nation.getName() + "§c!")));

        return "§aTrade bloc §e" + dataManager.getTradeBloc(blocId, "name") + " §ahas been dissolved.";
    }

    public String kickFromTradeBloc(String blocId, Nation nation, String targetNationName) {
        if (!dataManager.tradeBlocExists(blocId)) {
            return "§cTrade bloc not found.";
        }
        String founderUuid = dataManager.getTradeBloc(blocId, "founder");
        if (!nation.getUUID().toString().equals(founderUuid)) {
            return "§cOnly the trade bloc founder can kick nations.";
        }
        Nation target = TownyAPI.getInstance().getNation(targetNationName);
        if (target == null) {
            return "§cNation not found: §e" + targetNationName + "§c.";
        }
        List<String> members = dataManager.getTradeBlocStringList(blocId, "members");
        if (!members.contains(target.getUUID().toString())) {
            return "§c" + targetNationName + " is not a member.";
        }
        if (target.getUUID().toString().equals(founderUuid)) {
            return "§cCannot kick the founder.";
        }
        members.remove(target.getUUID().toString());
        dataManager.setTradeBlocStringList(blocId, "members", members);

        chronicleManager.logEvent("TradeBloc", nation.getName() + " kicked " + targetNationName
                + " from trade bloc §e" + dataManager.getTradeBloc(blocId, "name") + "§a.");
        return "§aKicked §e" + targetNationName + " §afrom the trade bloc.";
    }

    public String listTradeBlocs() {
        List<String> ids = dataManager.getTradeBlocIds();
        if (ids.isEmpty()) {
            return "§7No trade blocs exist yet.";
        }
        List<String> lines = new ArrayList<>();
        lines.add("§6=== Trade Blocs ===");
        for (String id : ids) {
            String name = dataManager.getTradeBloc(id, "name");
            String status = dataManager.getTradeBloc(id, "status");
            List<String> members = dataManager.getTradeBlocStringList(id, "members");
            lines.add("§e" + id + " §7| §f" + name + " §7| §"
                    + ("ACTIVE".equalsIgnoreCase(status) ? "a" : "c") + status
                    + " §7| §e" + members.size() + " §7members");
        }
        return String.join("\n", lines);
    }

    public String tradeBlocStatus(String blocId) {
        if (!dataManager.tradeBlocExists(blocId)) {
            return "§cTrade bloc not found.";
        }
        String name = dataManager.getTradeBloc(blocId, "name");
        String founderUuid = dataManager.getTradeBloc(blocId, "founder");
        String status = dataManager.getTradeBloc(blocId, "status");
        long created = dataManager.getTradeBlocLong(blocId, "created-at");
        List<String> members = dataManager.getTradeBlocStringList(blocId, "members");

        Nation founder = TownyAPI.getInstance().getNation(java.util.UUID.fromString(founderUuid));

        List<String> lines = new ArrayList<>();
        lines.add("§6=== Trade Bloc: §e" + name + " §6===");
        lines.add("§2ID: §f" + blocId);
        lines.add("§2Status: §" + ("ACTIVE".equalsIgnoreCase(status) ? "a" : "c") + status);
        lines.add("§2Founder: §f" + (founder != null ? founder.getName() : founderUuid));
        lines.add("§2Members: §e" + members.size() + "/" + MAX_BLOC_MEMBERS);
        lines.add("§2Trade Bonus: §a+" + String.format("%.0f%%", BLOC_TRADE_BONUS * 100) + " §abetween members");
        for (String m : members) {
            Nation n = TownyAPI.getInstance().getNation(java.util.UUID.fromString(m));
            lines.add("  §7- §f" + (n != null ? n.getName() : m));
        }
        lines.add("§2Created: §f" + new java.text.SimpleDateFormat("yyyy-MM-dd")
                .format(new java.util.Date(created)));
        return String.join("\n", lines);
    }

    public String myTradeBloc(Nation nation) {
        List<String> blocs = dataManager.getTradeBlocsForNation(nation.getUUID().toString());
        if (blocs.isEmpty()) {
            return "§7Your nation is not in a trade bloc.";
        }
        return tradeBlocStatus(blocs.get(0));
    }

    public boolean areBlocMembers(String nationUuidA, String nationUuidB) {
        List<String> blocsA = dataManager.getTradeBlocsForNation(nationUuidA);
        if (blocsA.isEmpty()) return false;
        List<String> blocsB = dataManager.getTradeBlocsForNation(nationUuidB);
        if (blocsB.isEmpty()) return false;
        return blocsA.contains(blocsB.get(0));
    }

    public double getTradeVolumeBonus(String nationUuid) {
        List<String> blocs = dataManager.getTradeBlocsForNation(nationUuid);
        if (blocs.isEmpty()) return 0.0;
        return BLOC_TRADE_BONUS;
    }

    public List<String> getBlocMembers(String blocId) {
        if (!dataManager.tradeBlocExists(blocId)) return new ArrayList<>();
        return dataManager.getTradeBlocStringList(blocId, "members");
    }
}
