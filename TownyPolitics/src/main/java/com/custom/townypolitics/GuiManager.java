package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import com.palmergames.bukkit.towny.object.Town;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.*;

public class GuiManager {

    private final TownyPolitics plugin;
    private final DataManager dataManager;

    public final Map<UUID, PendingRuleInput> pendingRuleInputs = new HashMap<>();
    public final Map<UUID, GuiContext> openGuis = new HashMap<>();
    public final Map<UUID, List<UUID>> pendingRankedBallots = new HashMap<>();

    public record PendingRuleInput(String type, UUID targetUuid, String targetName) {}
    public record GuiContext(String guiType, String regionType, UUID targetUuid, String targetName,
                             boolean canEdit, Inventory inventory) {}

    public GuiManager(TownyPolitics plugin, DataManager dataManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
    }

    // --- 1. Rules GUI ---
    public void openRulesGui(Player player, String regionType, UUID targetUuid, String targetName, boolean canEdit) {
        Inventory inv = Bukkit.createInventory(null, 36, Component.text("§6" + targetName + " Rules"));
        List<String> rules = dataManager.getRules(regionType, targetUuid);

        for (int i = 0; i < Math.min(rules.size(), 27); i++) {
            ItemStack paper = new ItemStack(Material.PAPER);
            ItemMeta meta = paper.getItemMeta();
            meta.displayName(Component.text("§eRule #" + (i + 1)));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text("§f" + rules.get(i)));
            if (canEdit) {
                lore.add(Component.text(" "));
                lore.add(Component.text("§cRight-Click to delete this rule"));
            }
            meta.lore(lore);
            paper.setItemMeta(meta);
            inv.setItem(i, paper);
        }

        if (canEdit) {
            ItemStack addBtn = new ItemStack(Material.EMERALD);
            ItemMeta meta = addBtn.getItemMeta();
            meta.displayName(Component.text("§a+ Add New Rule"));
            meta.lore(List.of(Component.text("§7Click to type a new rule in chat.")));
            addBtn.setItemMeta(meta);
            inv.setItem(31, addBtn);
        }

        openGuis.put(player.getUniqueId(), new GuiContext("RULES", regionType, targetUuid, targetName, canEdit, inv));
        player.openInventory(inv);
    }

    // --- 2. 3-Wing Ideology GUI ---
    public void openIdeologyGui(Player player, Nation nation, boolean isKing) {
        Inventory inv = Bukkit.createInventory(null, 27, Component.text("§6Nation Ideology: " + nation.getName()));
        Ideology current = dataManager.getIdeology(nation.getUUID());
        int termDays = dataManager.getElectionIntervalDays(nation.getUUID());
        boolean locked = dataManager.hasChangedElectionInterval(nation.getUUID());

        int[] slots = {
                0, 9, 18,
                4, 13, 22,
                8, 17, 26
        };
        Ideology[] choices = {
                Ideology.COMMUNISM, Ideology.SOCIALISM, Ideology.ANARCHISM,
                Ideology.DEMOCRACY, Ideology.LIBERALISM, Ideology.REPUBLIC,
                Ideology.ULTRANATIONALISM, Ideology.FASCISM, Ideology.CONSERVATISM
        };

        for (int i = 0; i < choices.length; i++) {
            Ideology id = choices[i];
            ItemStack item = new ItemStack(id.getIcon());
            ItemMeta meta = item.getItemMeta();
            meta.displayName(Component.text((current == id ? "§a§l[ACTIVE] " : "§e") + id.getDisplayName()
                    + " §8(" + id.getWing().getDisplayName() + "§8)"));

            List<Component> lore = new ArrayList<>();
            lore.add(Component.text(id.getPros()));
            lore.add(Component.text(id.getCons()));
            if (id.hasElections()) {
                lore.add(Component.text("§7Election Term: §b" + termDays + " days "
                        + (locked ? "§8(Locked)" : "§a(Editable Once)")));
            }
            lore.add(Component.text(" "));
            if (isKing) {
                lore.add(Component.text(current == id ? "§aCurrently selected." : "§eClick to adopt this ideology!"));
            } else {
                lore.add(Component.text("§7Only the Nation Leader can change this."));
            }
            meta.lore(lore);
            item.setItemMeta(meta);
            inv.setItem(slots[i], item);
        }

        openGuis.put(player.getUniqueId(), new GuiContext("IDEOLOGY", "nation", nation.getUUID(), nation.getName(), isKing, inv));
        player.openInventory(inv);
    }

    public void openSubIdeologyGui(Player player, Nation nation, boolean isKing) {
        Ideology ideology = dataManager.getIdeology(nation.getUUID());
        List<SubIdeology> choices = SubIdeology.forParent(ideology);
        Inventory inv = Bukkit.createInventory(null, 27, Component.text("§6Sub-Ideology: " + ideology.getDisplayName()));

        SubIdeology current = dataManager.getSubIdeology(nation.getUUID());
        for (int i = 0; i < choices.size() && i < 27; i++) {
            SubIdeology sub = choices.get(i);
            ItemStack item = new ItemStack(sub == current ? Material.ENCHANTED_BOOK : Material.BOOK);
            ItemMeta meta = item.getItemMeta();
            meta.displayName(Component.text((sub == current ? "§a§l[ACTIVE] " : "§e") + sub.getDisplayName()));
            meta.lore(List.of(
                    Component.text("§7" + sub.getDescription()),
                    Component.text(" "),
                    Component.text(isKing ? "§eClick to adopt this sub-ideology." : "§7Only the Nation Leader can change this.")
            ));
            item.setItemMeta(meta);
            inv.setItem(i * 9, item);
        }
        openGuis.put(player.getUniqueId(), new GuiContext("SUBIDEOLOGY", "nation",
                nation.getUUID(), nation.getName(), isKing, inv));
        player.openInventory(inv);
    }

    // --- 3. Election Vote GUI ---
    public void openVoteGui(Player player, Nation nation) {
        Inventory inv = Bukkit.createInventory(null, 54, Component.text("§bElection Vote: " + nation.getName()));
        Map<UUID, Integer> votes = dataManager.getVoteCounts(nation.getUUID());
        Map<UUID, String> candidates = dataManager.getCandidates(nation.getUUID());
        boolean rankedVoting = plugin.getConfig().getBoolean("elections.ranked-voting", false);
        List<UUID> rankedBallot = rankedVoting
                ? pendingRankedBallots.computeIfAbsent(player.getUniqueId(), playerUuid ->
                new ArrayList<>(dataManager.getRankedVotes(nation.getUUID())
                        .getOrDefault(playerUuid, List.of())))
                : List.of();

        int slot = 0;
        List<Resident> ballot = new ArrayList<>();
        if (candidates.isEmpty()) {
            ballot.addAll(nation.getResidents());
        } else {
            for (UUID candidateUuid : candidates.keySet()) {
                Resident resident = TownyAPI.getInstance().getResident(candidateUuid);
                if (resident != null) ballot.add(resident);
            }
        }
        for (Resident res : ballot) {
            if (slot >= (rankedVoting ? 45 : 54)) break;
            ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) skull.getItemMeta();
            meta.setOwningPlayer(Bukkit.getOfflinePlayer(res.getUUID()));
            int rank = rankedBallot.indexOf(res.getUUID());
            meta.displayName(Component.text((rank >= 0 ? "§a#" + (rank + 1) + " " : "§e") + res.getName()));
            int count = votes.getOrDefault(res.getUUID(), 0);
            List<Component> lore = new ArrayList<>(List.of(
                    Component.text("§7Current first-preference votes: §b" + count),
                    Component.text("§7Manifesto: §f" + dataManager.getCandidateManifesto(nation.getUUID(), res.getUUID()))
            ));
            lore.add(Component.text(rankedVoting
                    ? rank < 0 ? "§aClick to add as the next preference" : "§eClick to remove this preference"
                    : "§aClick to vote for " + res.getName()));
            meta.lore(lore);
            skull.setItemMeta(meta);
            inv.setItem(slot++, skull);
        }

        if (rankedVoting) {
            ItemStack withdraw = new ItemStack(Material.BARRIER);
            ItemMeta withdrawMeta = withdraw.getItemMeta();
            withdrawMeta.displayName(Component.text("§cWithdraw ballot"));
            withdrawMeta.lore(List.of(Component.text("§7Remove your previously submitted vote.")));
            withdraw.setItemMeta(withdrawMeta);
            inv.setItem(45, withdraw);

            ItemStack clear = new ItemStack(Material.WATER_BUCKET);
            ItemMeta clearMeta = clear.getItemMeta();
            clearMeta.displayName(Component.text("§eClear current ranking"));
            clear.setItemMeta(clearMeta);
            inv.setItem(46, clear);

            ItemStack submit = new ItemStack(Material.EMERALD);
            ItemMeta submitMeta = submit.getItemMeta();
            submitMeta.displayName(Component.text("§aSubmit ranked ballot"));
            submitMeta.lore(List.of(Component.text("§7Preferences selected: §b" + rankedBallot.size())));
            submit.setItemMeta(submitMeta);
            inv.setItem(49, submit);
        }

        openGuis.put(player.getUniqueId(), new GuiContext("VOTE", "nation", nation.getUUID(), nation.getName(), true, inv));
        player.openInventory(inv);
    }

    public boolean toggleRankedPreference(UUID playerUuid, UUID candidateUuid) {
        List<UUID> ballot = pendingRankedBallots.computeIfAbsent(playerUuid, ignored -> new ArrayList<>());
        if (ballot.remove(candidateUuid)) return false;
        ballot.add(candidateUuid);
        return true;
    }

    public List<UUID> getPendingRankedBallot(UUID playerUuid) {
        return List.copyOf(pendingRankedBallots.getOrDefault(playerUuid, List.of()));
    }

    public void clearPendingRankedBallot(UUID playerUuid) {
        pendingRankedBallots.remove(playerUuid);
    }

    public void resetPendingRankedBallot(UUID playerUuid) {
        pendingRankedBallots.put(playerUuid, new ArrayList<>());
    }

    // --- 4. Stability & Loyalty GUI ---
    public void openStabilityGui(Player player, Nation nation, double stability, double effectiveTax, String currentVote) {
        Inventory inv = Bukkit.createInventory(null, 27, Component.text("§6Stability: " + nation.getName()));

        ItemStack status = new ItemStack(stability >= 50 ? Material.EMERALD_BLOCK : (stability >= 25 ? Material.GOLD_BLOCK : Material.REDSTONE_BLOCK));
        ItemMeta statusMeta = status.getItemMeta();
        statusMeta.displayName(Component.text(String.format("§eNation Stability: §b%.1f%%", stability)));
        List<Component> statusLore = new ArrayList<>();
        statusLore.add(Component.text(String.format("§7Active Deposit Tax: §c%.0f%%", effectiveTax)));
        statusLore.add(Component.text("§7Your Current Stance: §f" + currentVote));
        statusLore.add(Component.text(" "));
        statusLore.add(Component.text("§e< 50% Stability: §c20% deposit tax burned"));
        statusLore.add(Component.text("§e< 25% Stability: §c50% deposit tax burned"));
        statusLore.add(Component.text("§e< 10% Stability: §4Civil War at NewDay!"));
        statusMeta.lore(statusLore);
        status.setItemMeta(statusMeta);
        inv.setItem(13, status);

        ItemStack approve = new ItemStack(Material.LIME_WOOL);
        ItemMeta appMeta = approve.getItemMeta();
        appMeta.displayName(Component.text("§a§lAPPROVE (Loyalist)"));
        appMeta.lore(List.of(
                Component.text("§7Support the current government."),
                Component.text("§aIncreases Nation Stability.")
        ));
        approve.setItemMeta(appMeta);
        inv.setItem(11, approve);

        ItemStack disapprove = new ItemStack(Material.RED_WOOL);
        ItemMeta disMeta = disapprove.getItemMeta();
        disMeta.displayName(Component.text("§c§lDISAPPROVE (Dissident)"));
        disMeta.lore(List.of(
                Component.text("§7Oppose the current government."),
                Component.text("§cLowers Nation Stability."),
                Component.text("§4If stability < 10% at NewDay, your plots"),
                Component.text("§4will secede and trigger a SiegeWar Civil War!")
        ));
        disapprove.setItemMeta(disMeta);
        inv.setItem(15, disapprove);

        openGuis.put(player.getUniqueId(), new GuiContext("STABILITY", "nation", nation.getUUID(), nation.getName(), true, inv));
        player.openInventory(inv);
    }

    // --- 5. National Laws & Martial Law GUI ---
    public void openLawsGui(Player player, Nation nation, boolean isKing, boolean isAtWar, int maxLaws) {
        Inventory inv = Bukkit.createInventory(null, 27, Component.text("§6National Laws: " + nation.getName()));
        List<String> active = dataManager.getActiveLawNames(nation.getUUID());
        Ideology ideology = dataManager.getIdeology(nation.getUUID());

        ItemStack info = new ItemStack(Material.BOOK);
        ItemMeta infoMeta = info.getItemMeta();
        infoMeta.displayName(Component.text("§eActive Laws: §b" + active.size() + " / " + maxLaws));
        infoMeta.lore(List.of(
                Component.text("§7Status: " + (isAtWar ? "§cAT WAR (Max 2 Laws)" : "§aPEACETIME (Max 1 Law)")),
                Component.text("§7Ideology: §f" + ideology.getDisplayName())
        ));
        info.setItemMeta(infoMeta);
        inv.setItem(4, info);

        int[] slots = {10, 11, 12, 14, 15, 16};
        NationalLaw[] laws = NationalLaw.values();

        for (int i = 0; i < laws.length; i++) {
            NationalLaw law = laws[i];
            boolean enacted = active.contains(law.name());

            ItemStack item = new ItemStack(enacted ? Material.ENCHANTED_BOOK : law.getIcon());
            ItemMeta meta = item.getItemMeta();
            meta.displayName(Component.text((enacted ? "§a§l[ENACTED] " : "§e") + law.getDisplayName()));

            List<Component> lore = new ArrayList<>();
            lore.add(Component.text(law.getPros()));
            lore.add(Component.text(law.getCons()));
            if (law.isCentralWingOnly()) {
                lore.add(Component.text("§bRequires Central-Wing Ideology + Active Siege"));
            }
            lore.add(Component.text(" "));
            if (isKing) {
                lore.add(Component.text(enacted ? "§cClick to REPEAL this law" : "§aClick to ENACT this law"));
            } else {
                lore.add(Component.text("§7Only the Nation Leader can enact laws."));
            }
            meta.lore(lore);
            item.setItemMeta(meta);
            inv.setItem(slots[i], item);
        }

        openGuis.put(player.getUniqueId(), new GuiContext("LAWS", "nation", nation.getUUID(), nation.getName(), isKing, inv));
        player.openInventory(inv);
    }

    // --- 7. World Chronicle GUI ---
    public void openChronicleGui(Player player) {
        openChronicleGui(player, "all");
    }

    public void openChronicleGui(Player player, String filter) {
        String normalizedFilter = filter.toLowerCase(Locale.ROOT);
        Inventory inv = Bukkit.createInventory(null, 54,
                Component.text("§6The World Chronicle: " + normalizedFilter));
        List<String> entries = dataManager.getChronicleEntries().stream()
                .filter(entry -> ChronicleManager.matchesFilter(entry, normalizedFilter))
                .limit(45)
                .toList();

        for (int i = 0; i < Math.min(entries.size(), 45); i++) {
            ItemStack paper = new ItemStack(Material.PAPER);
            ItemMeta meta = paper.getItemMeta();
            meta.displayName(Component.text("§eChronicle Entry"));
            meta.lore(List.of(Component.text("§f" + entries.get(i))));
            paper.setItemMeta(meta);
            inv.setItem(i, paper);
        }

        String[] filters = {"all", "nation", "election", "war", "law", "treaty"};
        Material[] filterIcons = {Material.BOOK, Material.PLAYER_HEAD, Material.CLOCK,
                Material.IRON_SWORD, Material.WRITABLE_BOOK, Material.MAP};
        for (int i = 0; i < filters.length; i++) {
            ItemStack filterButton = new ItemStack(filterIcons[i]);
            ItemMeta filterMeta = filterButton.getItemMeta();
            filterMeta.displayName(Component.text((normalizedFilter.equals(filters[i]) ? "§a§l" : "§e")
                    + "Filter: " + filters[i]));
            filterButton.setItemMeta(filterMeta);
            inv.setItem(45 + i, filterButton);
        }

        ItemStack printBtn = new ItemStack(Material.WRITABLE_BOOK);
        ItemMeta pMeta = printBtn.getItemMeta();
        pMeta.displayName(Component.text("§aPrint Newspaper Book"));
        pMeta.lore(List.of(Component.text("§7Click to receive a physical Written Book of server history!")));
        printBtn.setItemMeta(pMeta);
        inv.setItem(51, printBtn);

        openGuis.put(player.getUniqueId(), new GuiContext("CHRONICLE", normalizedFilter,
                player.getUniqueId(), "World", false, inv));
        player.openInventory(inv);
    }

    public void openProvinceGui(Player player, Nation nation, int page) {
        List<String> provinces = dataManager.getProvinceNames(nation.getUUID());
        int maxPage = Math.max(0, (provinces.size() - 1) / 45);
        int currentPage = Math.max(0, Math.min(page, maxPage));
        Inventory inv = Bukkit.createInventory(null, 54,
                Component.text("§6Provinces: " + nation.getName() + " (" + (currentPage + 1) + "/" + (maxPage + 1) + ")"));

        int start = currentPage * 45;
        for (int i = start; i < Math.min(start + 45, provinces.size()); i++) {
            String province = provinces.get(i);
            ItemStack item = new ItemStack(Material.MAP);
            ItemMeta meta = item.getItemMeta();
            meta.displayName(Component.text("§e" + province));
            UUID governor = dataManager.getProvinceGovernor(nation.getUUID(), province);
            Resident governorResident = governor == null ? null : TownyAPI.getInstance().getResident(governor);
            meta.lore(List.of(
                    Component.text("§7Governor: §f" + (governorResident == null ? "None" : governorResident.getName())),
                    Component.text("§7Member towns: §b" + dataManager.getProvinceTownIds(nation.getUUID(), province).size()),
                    Component.text("§aClick to view province details")
            ));
            item.setItemMeta(meta);
            inv.setItem(i - start, item);
        }

        if (currentPage > 0) {
            ItemStack previous = new ItemStack(Material.ARROW);
            ItemMeta meta = previous.getItemMeta();
            meta.displayName(Component.text("§ePrevious page"));
            previous.setItemMeta(meta);
            inv.setItem(45, previous);
        }
        if (currentPage < maxPage) {
            ItemStack next = new ItemStack(Material.ARROW);
            ItemMeta meta = next.getItemMeta();
            meta.displayName(Component.text("§eNext page"));
            next.setItemMeta(meta);
            inv.setItem(53, next);
        }

        openGuis.put(player.getUniqueId(), new GuiContext("PROVINCES",
                Integer.toString(currentPage), nation.getUUID(), nation.getName(), false, inv));
        player.openInventory(inv);
    }

    // --- 8. World Congress / United Nations GUI ---
    public void openCongressGui(Player player, Nation nation, boolean isKing, CongressManager congressManager) {
        Inventory inv = Bukkit.createInventory(null, 27, Component.text("§bUnited Nations / World Congress"));

        CongressManager.ResolutionEffect active = congressManager.getActiveResolution();
        CongressManager.ResolutionEffect proposed = congressManager.getProposedResolution();
        Map<UUID, Boolean> votes = dataManager.getCongressVotes();
        long ayes = votes.values().stream().filter(Boolean::booleanValue).count();
        long nays = votes.size() - ayes;

        // Active Global Law (Slot 4)
        ItemStack activeItem = new ItemStack((active != null && active != CongressManager.ResolutionEffect.NONE)
                ? active.getIcon() : Material.BARRIER);
        ItemMeta aMeta = activeItem.getItemMeta();
        aMeta.displayName(Component.text("§aActive UN Resolution: §e"
                + ((active != null && active != CongressManager.ResolutionEffect.NONE) ? active.getDisplayName() : "None")));
        aMeta.lore(List.of(
                Component.text("§7" + ((active != null && active != CongressManager.ResolutionEffect.NONE)
                        ? active.getDescription() : "No global UN mandate is currently active.")),
                Component.text("§7Cycle Interval: §b" + congressManager.getResolutionIntervalDays() + " real-life day(s)"),
                Component.text("§7Voting Window: §b" + CongressManager.formatDuration(congressManager.getVotingDurationMinutes()))
        ));
        activeItem.setItemMeta(aMeta);
        inv.setItem(4, activeItem);

        // Current Resolution on the Floor (Slot 13)
        ItemStack floorItem = new ItemStack(proposed != null ? proposed.getIcon() : Material.PAPER);
        ItemMeta fMeta = floorItem.getItemMeta();
        fMeta.displayName(Component.text(proposed != null
                ? "§bOn The Floor: §e" + proposed.getDisplayName()
                : "§7No Resolution Currently on the Floor"));
        List<Component> fLore = new ArrayList<>();
        if (proposed != null) {
            fLore.add(Component.text("§f" + proposed.getDescription()));
            fLore.add(Component.text("§7Current Tally: §a" + ayes + " Aye §7| §c" + nays + " Nay"));
            boolean inside = congressManager.isInsideAssembly(player.getLocation());
            fLore.add(inside
                    ? Component.text("§a✔ You are inside the UN Assembly Building!")
                    : Component.text("§c✘ You must travel to the UN Building (/congress warp) to vote!"));
        } else {
            fLore.add(Component.text("§7Wait for server staff or the scheduled UN session."));
        }
        fMeta.lore(fLore);
        floorItem.setItemMeta(fMeta);
        inv.setItem(13, floorItem);

        // Vote AYE (Slot 11)
        ItemStack ayeBtn = new ItemStack(Material.LIME_WOOL);
        ItemMeta ayeMeta = ayeBtn.getItemMeta();
        ayeMeta.displayName(Component.text("§a§lVOTE AYE (Support)"));
        ayeMeta.lore(List.of(
                Component.text(isKing ? "§7Click to vote AYE for " + nation.getName() : "§cOnly Nation Leaders can vote."),
                Component.text("§eRequires standing inside the physical UN Building!")
        ));
        ayeBtn.setItemMeta(ayeMeta);
        inv.setItem(11, ayeBtn);

        // Vote NAY (Slot 15)
        ItemStack nayBtn = new ItemStack(Material.RED_WOOL);
        ItemMeta nayMeta = nayBtn.getItemMeta();
        nayMeta.displayName(Component.text("§c§lVOTE NAY (Oppose)"));
        nayMeta.lore(List.of(
                Component.text(isKing ? "§7Click to vote NAY for " + nation.getName() : "§cOnly Nation Leaders can vote."),
                Component.text("§eRequires standing inside the physical UN Building!")
        ));
        nayBtn.setItemMeta(nayMeta);
        inv.setItem(15, nayBtn);

        // Warp to UN HQ Button (Slot 22)
        ItemStack warpBtn = new ItemStack(Material.ENDER_PEARL);
        ItemMeta wMeta = warpBtn.getItemMeta();
        wMeta.displayName(Component.text("§bTravel to UN Assembly Building"));
        wMeta.lore(List.of(Component.text("§7Click to teleport to the United Nations HQ!")));
        warpBtn.setItemMeta(wMeta);
        inv.setItem(22, warpBtn);

        openGuis.put(player.getUniqueId(), new GuiContext("CONGRESS", "world",
                nation != null ? nation.getUUID() : player.getUniqueId(), "UN", isKing, inv));
        player.openInventory(inv);
    }
}
