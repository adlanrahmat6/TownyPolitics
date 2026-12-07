package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.event.*;
import com.palmergames.bukkit.towny.event.statusscreen.NationStatusScreenEvent;
import com.palmergames.bukkit.towny.event.statusscreen.TownStatusScreenEvent;
import com.palmergames.bukkit.towny.event.nation.NationPreAddAllyEvent;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import com.palmergames.bukkit.towny.object.Town;
import com.palmergames.bukkit.towny.object.TownBlock;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.block.Sign;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class PoliticsListener implements Listener {

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final GuiManager guiManager;
    private final StabilityManager stabilityManager;
    private final LawManager lawManager;
    private final ProvinceManager provinceManager;
    private final TreatyManager treatyManager;
    private final SubPlotManager subPlotManager;
    private final ChronicleManager chronicleManager;
    private final CongressManager congressManager;

    public PoliticsListener(TownyPolitics plugin, DataManager dataManager, GuiManager guiManager,
                            StabilityManager stabilityManager, LawManager lawManager, ProvinceManager provinceManager,
                            TreatyManager treatyManager,
                            SubPlotManager subPlotManager, ChronicleManager chronicleManager,
                            CongressManager congressManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.guiManager = guiManager;
        this.stabilityManager = stabilityManager;
        this.lawManager = lawManager;
        this.provinceManager = provinceManager;
        this.treatyManager = treatyManager;
        this.subPlotManager = subPlotManager;
        this.chronicleManager = chronicleManager;
        this.congressManager = congressManager;
    }

    // --- 1. Physical United Nations HQ Protection (Staff-Only Build/Destroy, No PvP) ---
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onUNBlockBreak(BlockBreakEvent event) {
        if (congressManager.isInsideAssembly(event.getBlock().getLocation())
                && !event.getPlayer().hasPermission("townypolitics.admin")) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("§c[World Congress] The United Nations Assembly Building is protected server territory!");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onUNBlockPlace(BlockPlaceEvent event) {
        if (congressManager.isInsideAssembly(event.getBlock().getLocation())
                && !event.getPlayer().hasPermission("townypolitics.admin")) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("§c[World Congress] The United Nations Assembly Building is protected server territory!");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onUNEntityExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(b -> congressManager.isInsideAssembly(b.getLocation()));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onUNBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(b -> congressManager.isInsideAssembly(b.getLocation()));
    }

    // --- 2. Status Screen Hooks (/town & /nation) ---
    @EventHandler
    public void onTownStatus(TownStatusScreenEvent event) {
        Town town = event.getTown();
        Component extra = Component.empty();

        if (town.hasNation()) {
            Nation nat = town.getNationOrNull();
            if (nat != null) {
                String prov = dataManager.getTownProvince(nat.getUUID(), town.getUUID());
                if (prov != null) {
                    extra = extra.append(Component.text("\nProvince: ", NamedTextColor.DARK_GREEN))
                            .append(Component.text(prov, NamedTextColor.GREEN)
                                    .clickEvent(ClickEvent.runCommand("/province " + prov)));
                }
            }
        }

        Component rulesBtn = Component.text(" [Rules]", NamedTextColor.GOLD)
                .hoverEvent(HoverEvent.showText(Component.text("Click to view " + town.getName() + "'s rules")))
                .clickEvent(ClickEvent.runCommand("/townrules " + town.getName()));

        event.getStatusScreen().addComponentOf("town_politics", extra.append(rulesBtn));
    }

    @EventHandler
    public void onNationStatus(NationStatusScreenEvent event) {
        Nation nation = event.getNation();
        Ideology ideology = dataManager.getIdeology(nation.getUUID());
        SubIdeology subIdeology = dataManager.getSubIdeology(nation.getUUID());
        double stability = stabilityManager.getNationStability(nation);
        int provCount = dataManager.getProvinceNames(nation.getUUID()).size();

        Component info = Component.text("\nIdeology: ", NamedTextColor.DARK_GREEN)
                .append(Component.text(ideology.getDisplayName(), NamedTextColor.GREEN))
                .append(Component.text(subIdeology == SubIdeology.NONE ? "" : " / " + subIdeology.getDisplayName(),
                        NamedTextColor.GOLD))
                .append(Component.text(" | Stability: ", NamedTextColor.DARK_AQUA))
                .append(Component.text(String.format("%.1f%%", stability),
                        stability >= 50 ? NamedTextColor.GREEN : (stability >= 25 ? NamedTextColor.YELLOW : NamedTextColor.RED)))
                .append(Component.text(" | Provinces: ", NamedTextColor.DARK_GREEN))
                .append(Component.text(String.valueOf(provCount), NamedTextColor.WHITE));

        Component lawsBtn = Component.text(" [Laws]", NamedTextColor.LIGHT_PURPLE)
                .hoverEvent(HoverEvent.showText(Component.text("Click to view or enact National Laws")))
                .clickEvent(ClickEvent.runCommand("/laws"));

        Component stabBtn = Component.text(" [Stability Vote]", NamedTextColor.AQUA)
                .hoverEvent(HoverEvent.showText(Component.text("Click to vote Approve or Disapprove")))
                .clickEvent(ClickEvent.runCommand("/stability"));

        Component congressBtn = Component.text(" [UN Congress]", NamedTextColor.BLUE)
                .hoverEvent(HoverEvent.showText(Component.text("Click to open the World Congress GUI")))
                .clickEvent(ClickEvent.runCommand("/congress"));

        Component rulesBtn = Component.text(" [Rules]", NamedTextColor.GOLD)
                .hoverEvent(HoverEvent.showText(Component.text("Click to view " + nation.getName() + "'s rules")))
                .clickEvent(ClickEvent.runCommand("/nationrules " + nation.getName()));

        event.getStatusScreen().addComponentOf("nation_politics", info.append(lawsBtn).append(stabBtn).append(congressBtn).append(rulesBtn));
    }

    // --- 3. Chronicle Automated History Listeners ---
    @EventHandler
    public void onNewTown(NewTownEvent event) {
        chronicleManager.logEvent("Founding", "The town of " + event.getTown().getName() + " was founded!");
    }

    @EventHandler
    public void onDeleteTown(DeleteTownEvent event) {
        chronicleManager.logEvent("Fall", "The town of " + event.getTownName() + " has fallen into ruins.");
    }

    @EventHandler
    public void onNewNation(NewNationEvent event) {
        chronicleManager.logEvent("Empire", "The nation of " + event.getNation().getName() + " was proclaimed!");
    }

    @EventHandler
    public void onDeleteNation(DeleteNationEvent event) {
        chronicleManager.logEvent("Collapse", "The nation of " + event.getNationName() + " was dissolved.");
    }

    // --- 4. GUI Interactions ---
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        // Handle Admin Dashboard clicks first
        if (event.getView().getTitle().contains("Admin Dashboard")) {
            plugin.getAdminDashboard().handleClick(event);
            return;
        }

        GuiManager.GuiContext ctx = guiManager.openGuis.get(player.getUniqueId());
        if (ctx == null || event.getView().getTopInventory() != ctx.inventory()) return;

        event.setCancelled(true);
        if (event.getCurrentItem() == null) return;
        int slot = event.getRawSlot();

        switch (ctx.guiType()) {
            case "RULES" -> {
                if (slot == 31 && ctx.canEdit()) {
                    int max = plugin.getConfig().getInt("rules.max-rules-per-region", 27);
                    if (dataManager.getRules(ctx.regionType(), ctx.targetUuid()).size() >= max) {
                        player.sendMessage("§cMaximum number of rules reached!"); return;
                    }
                    player.closeInventory();
                    guiManager.pendingRuleInputs.put(player.getUniqueId(),
                            new GuiManager.PendingRuleInput(ctx.regionType(), ctx.targetUuid(), ctx.targetName()));
                    player.sendMessage("§aType the new rule in chat (or type 'cancel' to abort):");
                } else if (slot >= 0 && slot < 27 && ctx.canEdit() && event.getClick() == ClickType.RIGHT) {
                    dataManager.removeRule(ctx.regionType(), ctx.targetUuid(), slot);
                    player.sendMessage("§cRule #" + (slot + 1) + " deleted.");
                    guiManager.openRulesGui(player, ctx.regionType(), ctx.targetUuid(), ctx.targetName(), true);
                }
            }
            case "IDEOLOGY" -> {
                if (!ctx.canEdit()) return;
                Ideology chosen = switch (slot) {
                    case 0 -> Ideology.COMMUNISM;
                    case 9 -> Ideology.SOCIALISM;
                    case 18 -> Ideology.ANARCHISM;
                    case 4 -> Ideology.DEMOCRACY;
                    case 13 -> Ideology.LIBERALISM;
                    case 22 -> Ideology.REPUBLIC;
                    case 8 -> Ideology.ULTRANATIONALISM;
                    case 17 -> Ideology.FASCISM;
                    case 26 -> Ideology.CONSERVATISM;
                    default -> null;
                };
                if (chosen != null) {
                    dataManager.setIdeology(ctx.targetUuid(), chosen);
                    Nation nation = TownyAPI.getInstance().getNation(ctx.targetUuid());
                    if (nation != null) {
                        chronicleManager.logEvent("Ideology", nation.getName() + " adopted " + chosen.getDisplayName() + ".");
                        guiManager.openSubIdeologyGui(player, nation, true);
                    }
                    player.sendMessage("§aNation ideology updated to §e" + chosen.getDisplayName() + "§a!");
                }
            }
            case "SUBIDEOLOGY" -> {
                if (!ctx.canEdit()) return;
                Ideology parent = dataManager.getIdeology(ctx.targetUuid());
                List<SubIdeology> choices = SubIdeology.forParent(parent);
                int choiceIndex = slot / 9;
                if (choiceIndex >= 0 && choiceIndex < choices.size()) {
                    SubIdeology chosen = choices.get(choiceIndex);
                    dataManager.setSubIdeology(ctx.targetUuid(), chosen);
                    Nation nation = TownyAPI.getInstance().getNation(ctx.targetUuid());
                    if (nation != null) {
                        chronicleManager.logEvent("Ideology", nation.getName() + " adopted the "
                                + chosen.getDisplayName() + " sub-ideology.");
                    }
                    player.sendMessage("§aNation sub-ideology updated to §e" + chosen.getDisplayName() + "§a.");
                    player.closeInventory();
                }
            }
            case "VOTE" -> {
                boolean rankedVoting = plugin.getConfig().getBoolean("elections.ranked-voting", false);
                if (rankedVoting && slot == 45) {
                    dataManager.withdrawVote(ctx.targetUuid(), player.getUniqueId());
                    guiManager.clearPendingRankedBallot(player.getUniqueId());
                    player.closeInventory();
                    player.sendMessage("§aYour election ballot has been withdrawn.");
                } else if (rankedVoting && slot == 46) {
                    guiManager.resetPendingRankedBallot(player.getUniqueId());
                    player.sendMessage("§eYour current ballot ranking has been cleared.");
                    Nation nation = TownyAPI.getInstance().getNation(ctx.targetUuid());
                    if (nation != null) guiManager.openVoteGui(player, nation);
                } else if (rankedVoting && slot == 49) {
                    List<UUID> ballot = guiManager.getPendingRankedBallot(player.getUniqueId());
                    if (ballot.isEmpty()) {
                        player.sendMessage("§cSelect at least one candidate preference first.");
                        return;
                    }
                    dataManager.castRankedVote(ctx.targetUuid(), player.getUniqueId(), ballot);
                    guiManager.clearPendingRankedBallot(player.getUniqueId());
                    player.closeInventory();
                    player.sendMessage("§aYour ranked ballot has been submitted with §e" + ballot.size() + " §apreference(s).");
                } else if (event.getCurrentItem().getItemMeta() instanceof SkullMeta skullMeta) {
                    OfflinePlayer target = skullMeta.getOwningPlayer();
                    if (target != null) {
                        if (rankedVoting) {
                            boolean added = guiManager.toggleRankedPreference(player.getUniqueId(), target.getUniqueId());
                            player.sendMessage(added ? "§aAdded §e" + target.getName() + " §aas a preference."
                                    : "§eRemoved §6" + target.getName() + " §efrom your preferences.");
                            Nation nation = TownyAPI.getInstance().getNation(ctx.targetUuid());
                            if (nation != null) guiManager.openVoteGui(player, nation);
                        } else {
                            dataManager.castVote(ctx.targetUuid(), player.getUniqueId(), target.getUniqueId());
                            player.sendMessage("§aYou voted for §e" + target.getName() + "§a!");
                            player.closeInventory();
                        }
                    }
                }
            }
            case "STABILITY" -> {
                Nation nation = TownyAPI.getInstance().getNation(ctx.targetUuid());
                if (nation == null) return;
                if (slot == 11) {
                    dataManager.setCitizenVote(nation.getUUID(), player.getUniqueId(), true);
                    player.sendMessage("§aYou voted to §lAPPROVE §a(Loyalist) of " + nation.getName() + ".");
                    guiManager.openStabilityGui(player, nation, stabilityManager.getNationStability(nation),
                            stabilityManager.getEffectiveDepositTax(nation), "APPROVE");
                } else if (slot == 15) {
                    if (dataManager.getActiveLawNames(nation.getUUID()).contains(NationalLaw.CENSORSHIP.name())) {
                        player.sendMessage("§c[State Censorship] Active national censorship prevents registering dissident votes!");
                        return;
                    }
                    dataManager.setCitizenVote(nation.getUUID(), player.getUniqueId(), false);
                    player.sendMessage("§cYou voted to §lDISAPPROVE §c(Dissident) of " + nation.getName() + ".");
                    guiManager.openStabilityGui(player, nation, stabilityManager.getNationStability(nation),
                            stabilityManager.getEffectiveDepositTax(nation), "DISAPPROVE");
                }
            }
            case "LAWS" -> {
                if (!ctx.canEdit()) return;
                Nation nation = TownyAPI.getInstance().getNation(ctx.targetUuid());
                if (nation == null) return;
                NationalLaw clickedLaw = switch (slot) {
                    case 10 -> NationalLaw.MARTIAL_LAW;
                    case 11 -> NationalLaw.DESPERATE_MEASURES;
                    case 12 -> NationalLaw.WAR_ECONOMY;
                    case 14 -> NationalLaw.FORCED_CONSCRIPTION;
                    case 15 -> NationalLaw.AGRICULTURAL_SUBSIDIES;
                    case 16 -> NationalLaw.CENSORSHIP;
                    default -> null;
                };
                if (clickedLaw != null) {
                    player.sendMessage(lawManager.toggleLaw(nation, clickedLaw));
                    boolean atWar = lawManager.isNationAtWar(nation);
                    int max = atWar ? plugin.getConfig().getInt("laws.max-active-war", 2)
                            : plugin.getConfig().getInt("laws.max-active-peace", 1);
                    guiManager.openLawsGui(player, nation, true, atWar, max);
                }
            }
            case "CHRONICLE" -> {
                if (slot >= 45 && slot <= 50) {
                    String filter = switch (slot) {
                        case 45 -> "all";
                        case 46 -> "nation";
                        case 47 -> "election";
                        case 48 -> "war";
                        case 49 -> "law";
                        case 50 -> "treaty";
                        default -> "all";
                    };
                    guiManager.openChronicleGui(player, filter);
                } else if (slot == 51) {
                    player.closeInventory();
                    chronicleManager.giveNewspaperBook(player, null);
                } else if (slot >= 0 && slot < 45 && event.getCurrentItem().getItemMeta().lore() != null
                        && !event.getCurrentItem().getItemMeta().lore().isEmpty()) {
                    String entry = PlainTextComponentSerializer.plainText()
                            .serialize(event.getCurrentItem().getItemMeta().lore().getFirst());
                    player.sendMessage(Component.text(entry)
                            .clickEvent(ClickEvent.runCommand("/chronicle filter "
                                    + ChronicleManager.filterForEntry(entry))));
                }
            }
            case "PROVINCES" -> {
                Nation nation = TownyAPI.getInstance().getNation(ctx.targetUuid());
                if (nation == null) return;
                int page = Integer.parseInt(ctx.regionType());
                if (slot == 45 && page > 0) {
                    guiManager.openProvinceGui(player, nation, page - 1);
                } else if (slot == 53) {
                    guiManager.openProvinceGui(player, nation, page + 1);
                } else if (slot >= 0 && slot < 45) {
                    List<String> provinces = dataManager.getProvinceNames(nation.getUUID());
                    int index = page * 45 + slot;
                    if (index < provinces.size()) {
                        provinceManager.sendProvinceStatusScreen(player, nation, provinces.get(index));
                    }
                }
            }
            case "CONGRESS" -> {
                Resident res = TownyAPI.getInstance().getResident(player);
                Nation nation = res != null ? res.getNationOrNull() : null;
                if (slot == 22) {
                    player.closeInventory();
                    Location warp = congressManager.getCongressWarp();
                    if (warp == null) player.sendMessage("§cServer staff have not set the UN Assembly warp yet!");
                    else {
                        player.teleport(warp);
                        player.sendMessage("§b[World Congress] §aWelcome to the United Nations Assembly Building!");
                    }
                } else if (slot == 11 || slot == 15) {
                    if (nation == null || !ctx.canEdit()) {
                        player.sendMessage("§cOnly a Nation Leader can vote in the World Congress.");
                        return;
                    }
                    player.sendMessage(congressManager.castVote(player, nation, slot == 11));
                    guiManager.openCongressGui(player, nation, true, congressManager);
                }
            }
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        GuiManager.GuiContext ctx = guiManager.openGuis.get(event.getPlayer().getUniqueId());
        if (ctx != null && event.getInventory() == ctx.inventory()) {
            guiManager.openGuis.remove(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChatRuleInput(AsyncChatEvent event) {
        Player player = event.getPlayer();
        GuiManager.PendingRuleInput pending = guiManager.pendingRuleInputs.remove(player.getUniqueId());
        if (pending == null) return;

        event.setCancelled(true);
        String text = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        if (text.equalsIgnoreCase("cancel")) {
            player.sendMessage("§cRule creation cancelled.");
            return;
        }
        int maxLen = plugin.getConfig().getInt("rules.max-rule-length", 120);
        if (text.length() > maxLen) text = text.substring(0, maxLen);

        dataManager.addRule(pending.type(), pending.targetUuid(), text);
        player.sendMessage("§aAdded rule to " + pending.targetName() + ": §f" + text);
    }

    // --- 5. Deposit Tax & War/Siege Command Interception ---
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        String[] parts = event.getMessage().trim().split("\s+");
        if (parts.length < 2) return;

        String root = parts[0].toLowerCase();
        String sub = parts[1].toLowerCase();
        Player player = event.getPlayer();
        Resident resident = TownyAPI.getInstance().getResident(player);
        if (resident == null || !resident.hasNation()) return;
        Nation nation = resident.getNationOrNull();
        if (nation == null) return;

        if ((root.equals("/sw") || root.equals("/siegewar") || root.equals("/n") || root.equals("/nation"))
                && (sub.equals("siege") || sub.equals("war") || sub.equals("enemy"))) {
            if (plugin.getConfig().getBoolean("vassalage.block-independent-wars", true)
                    && dataManager.getOverlord(nation.getUUID()) != null
                    && !"AUTONOMOUS".equalsIgnoreCase(dataManager.getVassalAutonomy(nation.getUUID()))) {
                event.setCancelled(true);
                player.sendMessage("§c[Vassalage] Vassal states cannot declare independent wars or sieges!");
                return;
            }
            if (parts.length >= 3) {
                Nation target = TownyAPI.getInstance().getNation(parts[2]);
                if (target != null) {
                    for (TreatyManager.TreatyType type : List.of(TreatyManager.TreatyType.NAP,
                            TreatyManager.TreatyType.CEASEFIRE, TreatyManager.TreatyType.PEACE)) {
                        if (treatyManager.hasActiveTreaty(nation.getUUID(), target.getUUID(), type)) {
                            event.setCancelled(true);
                            treatyManager.reportBreach(nation, target, type);
                            player.sendMessage("§c[Treaty] Hostile action blocked by active "
                                    + type.getDisplayName() + " with " + target.getName() + ".");
                            return;
                        }
                    }
                }
            }
        }

        boolean isNationDeposit = (root.equals("/n") || root.equals("/nation") || root.equals("/towny:n") || root.equals("/towny:nation")) && sub.equals("deposit");
        boolean isTownDeposit = (root.equals("/t") || root.equals("/town") || root.equals("/towny:t") || root.equals("/towny:town")) && sub.equals("deposit");

        if (parts.length >= 3 && (isNationDeposit || isTownDeposit)) {
            double stability = stabilityManager.getNationStability(nation);
            double taxPercent = isNationDeposit
                    ? stabilityManager.getEffectiveDepositTax(nation)
                    : (stability < 50.0 ? stabilityManager.getEffectiveDepositTax(nation) : 0.0);

            if (taxPercent <= 0.0) return;

            double amount;
            try { amount = Double.parseDouble(parts[2]); } catch (NumberFormatException e) { return; }
            if (amount <= 0) return;

            event.setCancelled(true);
            if (!resident.getAccount().canPayFromHoldings(amount)) {
                player.sendMessage("§cYou do not have enough money to deposit $" + amount);
                return;
            }

            double taxAmount = amount * (taxPercent / 100.0);
            double netDeposit = amount - taxAmount;

            resident.getAccount().withdraw(amount, "Deposit with political/stability tax");
            if (isNationDeposit) {
                nation.getAccount().deposit(netDeposit, "Nation deposit after tax");
                player.sendMessage(String.format("§aDeposited §e$%.2f §ainto §b%s §7(§c%.0f%% Tax: $%.2f removed§7).",
                        netDeposit, nation.getName(), taxPercent, taxAmount));
            } else if (resident.hasTown()) {
                Town town = resident.getTownOrNull();
                if (town != null) {
                    town.getAccount().deposit(netDeposit, "Town deposit after instability tax");
                    player.sendMessage(String.format("§aDeposited §e$%.2f §ainto §b%s §7(§c%.0f%% Instability Tax: $%.2f removed§7).",
                            netDeposit, town.getName(), taxPercent, taxAmount));
                }
            }
        }
    }

    // --- 6. Treaty Enforcement, Embargoes & 3D Sub-Plot Protection ---
    @EventHandler(ignoreCancelled = true)
    public void onNationEnemy(NationPreAddEnemyEvent event) {
        Nation attacker = event.getNation();
        Nation defender = event.getEnemy();
        for (TreatyManager.TreatyType type : List.of(TreatyManager.TreatyType.NAP,
                TreatyManager.TreatyType.CEASEFIRE, TreatyManager.TreatyType.PEACE)) {
            if (treatyManager.hasActiveTreaty(attacker.getUUID(), defender.getUUID(), type)) {
                event.setCancelled(true);
                event.setCancelMessage("Active " + type.getDisplayName()
                        + " forbids declaring war on " + defender.getName() + "!");
                treatyManager.reportBreach(attacker, defender, type);
                return;
            }
        }
        chronicleManager.logEvent("War", attacker.getName() + " declared war on " + defender.getName() + "!");
        treatyManager.triggerMutualDefense(defender, attacker);
    }

    @EventHandler(ignoreCancelled = true)
    public void onNationAlly(NationPreAddAllyEvent event) {
        if (!dataManager.getIdeology(event.getNation().getUUID()).canAlly()
                || !dataManager.getIdeology(event.getAlly().getUUID()).canAlly()) {
            event.setCancelled(true);
            event.setCancelMessage("One of the nations follows an ideology that forbids alliances!");
        }
    }

    private boolean isLocationEmbargoedFor(Player player, Location loc) {
        if (loc == null) return false;
        Resident playerRes = TownyAPI.getInstance().getResident(player);
        if (playerRes == null || !playerRes.hasNation()) return false;
        Nation playerNation = playerRes.getNationOrNull();
        if (playerNation == null) return false;

        TownBlock tb = TownyAPI.getInstance().getTownBlock(loc);
        if (tb == null || !tb.hasTown()) return false;
        Town landTown = tb.getTownOrNull();
        if (landTown == null || !landTown.hasNation()) return false;
        Nation landNation = landTown.getNationOrNull();
        if (landNation == null || landNation.equals(playerNation)) return false;

        if (dataManager.hasActiveTreaty(playerNation.getUUID(), landNation.getUUID(), "OPEN_BORDERS")) return false;
        if (dataManager.isEmbargoedBy(landNation.getUUID(), playerNation.getUUID())) return true;

        if (plugin.getConfig().getBoolean("embargoes.enforce-in-allied-territory", true)) {
            for (Nation ally : landNation.getAllies()) {
                if (dataManager.isEmbargoedBy(ally.getUUID(), playerNation.getUUID())) return true;
            }
        }
        return false;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (block == null) return;

        TownBlock tb = TownyAPI.getInstance().getTownBlock(block.getLocation());
        if (tb != null && tb.hasTown() && tb.getTownOrNull() != null) {
            if (!subPlotManager.canAccessLocation(event.getPlayer(), tb.getTownOrNull(), block.getLocation())) {
                event.setCancelled(true);
                event.getPlayer().sendMessage("§c[3D Sub-Plot] You do not hold the lease/ownership for this sub-plot!");
                return;
            }
        }

        if (!plugin.getConfig().getBoolean("embargoes.block-chest-shops", true)) return;
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK && event.getAction() != Action.LEFT_CLICK_BLOCK) return;
        if (block.getState() instanceof Sign || block.getState() instanceof Container) {
            if (isLocationEmbargoedFor(event.getPlayer(), block.getLocation())) {
                event.setCancelled(true);
                event.getPlayer().sendMessage("§c[Embargo] Trade sanctions block your nation from using shops or containers here!");
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSubPlotBreak(BlockBreakEvent event) {
        TownBlock tb = TownyAPI.getInstance().getTownBlock(event.getBlock().getLocation());
        if (tb != null && tb.hasTown() && tb.getTownOrNull() != null) {
            if (!subPlotManager.canAccessLocation(event.getPlayer(), tb.getTownOrNull(), event.getBlock().getLocation())) {
                event.setCancelled(true);
                event.getPlayer().sendMessage("§c[3D Sub-Plot] You cannot break blocks inside someone else's 3D sub-plot!");
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSubPlotPlace(BlockPlaceEvent event) {
        TownBlock tb = TownyAPI.getInstance().getTownBlock(event.getBlock().getLocation());
        if (tb != null && tb.hasTown() && tb.getTownOrNull() != null) {
            if (!subPlotManager.canAccessLocation(event.getPlayer(), tb.getTownOrNull(), event.getBlock().getLocation())) {
                event.setCancelled(true);
                event.getPlayer().sendMessage("§c[3D Sub-Plot] You cannot place blocks inside someone else's 3D sub-plot!");
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEmbargoTeleport(PlayerTeleportEvent event) {
        if (!plugin.getConfig().getBoolean("embargoes.block-spawns-and-teleports", true)) return;
        if (isLocationEmbargoedFor(event.getPlayer(), event.getTo())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("§c[Embargo] Trade sanctions prevent you from teleporting into embargoed territory!");
        }
    }

    // --- 7. Crop Growth, Combat Damage & Upkeep Multipliers ---
    @EventHandler(ignoreCancelled = true)
    public void onCropGrow(BlockGrowEvent event) {
        if (!(event.getNewState().getBlockData() instanceof Ageable ageable)) return;
        TownBlock tb = TownyAPI.getInstance().getTownBlock(event.getBlock().getLocation());
        if (tb == null || !tb.hasTown()) return;
        Town town = tb.getTownOrNull();
        if (town == null) return;

        double bonus = 0.0;

        if (town.hasNation() && town.getNationOrNull() != null) {
            Nation nation = town.getNationOrNull();
            bonus += dataManager.getIdeology(nation.getUUID()).getCropGrowthBonus();
            for (String lawName : dataManager.getActiveLawNames(nation.getUUID())) {
                NationalLaw law = NationalLaw.fromString(lawName);
                if (law != null) bonus += law.getCropGrowthBonus();
            }
        }

        if (congressManager.getActiveResolution() == CongressManager.ResolutionEffect.AGRICULTURAL_RELIEF) {
            bonus += 15.0;
        }

        if (bonus > 0 && ThreadLocalRandom.current().nextDouble() < (bonus / 100.0)) {
            ageable.setAge(Math.min(ageable.getAge() + 1, ageable.getMaximumAge()));
            event.getNewState().setBlockData(ageable);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onMilitaryDamage(EntityDamageByEntityEvent event) {
        // Block PvP inside the protected United Nations HQ
        if (congressManager.isInsideAssembly(event.getEntity().getLocation())) {
            event.setCancelled(true);
            return;
        }

        Player attacker = null;
        if (event.getDamager() instanceof Player p) attacker = p;
        else if (event.getDamager() instanceof Projectile proj && proj.getShooter() instanceof Player p) attacker = p;
        if (attacker == null) return;

        Resident resident = TownyAPI.getInstance().getResident(attacker);
        if (resident == null) return;

        double bonusPercent = 0.0;

        Nation nation = resident.getNationOrNull();
        if (nation != null) {
            Ideology ideology = dataManager.getIdeology(nation.getUUID());
            double idBonus = ideology.getMilitaryDamageBonus();
            if (ideology == Ideology.FASCISM) {
                List<String> validRanks = plugin.getConfig().getStringList("ideologies.fascism.eligible-ranks");
                if (validRanks.stream().anyMatch(resident::hasNationRank)) bonusPercent += idBonus;
            } else {
                bonusPercent += idBonus;
            }

            for (String lawName : dataManager.getActiveLawNames(nation.getUUID())) {
                NationalLaw law = NationalLaw.fromString(lawName);
                if (law != null) bonusPercent += law.getMilitaryDamageBonus();
            }
        }

        if (congressManager.getActiveResolution() == CongressManager.ResolutionEffect.ARMS_CONTROL) {
            bonusPercent -= 10.0;
        }

        if (bonusPercent != 0.0) {
            event.setDamage(Math.max(0.5, event.getDamage() * (1.0 + (bonusPercent / 100.0))));
        }
    }

    @EventHandler
    public void onTownUpkeep(TownUpkeepCalculationEvent event) {
        Town town = event.getTown();
        double mult = 1.0;

        if (town.hasNation() && town.getNationOrNull() != null) {
            Nation nation = town.getNationOrNull();
            mult *= dataManager.getIdeology(nation.getUUID()).getUpkeepMultiplier();
            for (String lawName : dataManager.getActiveLawNames(nation.getUUID())) {
                NationalLaw law = NationalLaw.fromString(lawName);
                if (law != null) mult += law.getUpkeepMultiplier() - 1.0;
            }
        }

        if (congressManager.getActiveResolution() == CongressManager.ResolutionEffect.UPKEEP_REFORM) {
            mult -= 0.15;
        }

        event.setUpkeep(Math.max(0.0, event.getUpkeep() * mult));
    }

    @EventHandler
    public void onNationUpkeep(NationUpkeepCalculationEvent event) {
        Nation nation = event.getNation();
        double mult = dataManager.getIdeology(nation.getUUID()).getUpkeepMultiplier();
        for (String lawName : dataManager.getActiveLawNames(nation.getUUID())) {
            NationalLaw law = NationalLaw.fromString(lawName);
            if (law != null) mult += law.getUpkeepMultiplier() - 1.0;
        }
        if (congressManager.getActiveResolution() == CongressManager.ResolutionEffect.UPKEEP_REFORM) {
            mult -= 0.15;
        }
        event.setUpkeep(Math.max(0.0, event.getUpkeep() * mult));
    }
}
