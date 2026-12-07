package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import com.palmergames.bukkit.towny.object.Town;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class CommandManager implements CommandExecutor {

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final GuiManager guiManager;
    private final ElectionManager electionManager;
    private final VassalManager vassalManager;
    private final StabilityManager stabilityManager;
    private final LawManager lawManager;
    private final ProvinceManager provinceManager;
    private final TreatyManager treatyManager;
    private final SubPlotManager subPlotManager;
    private final ChronicleManager chronicleManager;
    private final CongressManager congressManager;
    private final PoliticalManager politicalManager;
    private final ReferendumManager referendumManager;
    private final MartialLawManager martialLawManager;
    private final TradeRouteManager tradeRouteManager;
    private final ConquestManager conquestManager;
    private final PlotManager plotManager;
    private final TownManager townManager;
    private final WarManager warManager;
    private final SeasonManager seasonManager;
    private final GlobalEventManager globalEventManager;
    private final WorldWonderManager worldWonderManager;
    private final EmbassyManager embassyManager;
    private final SpyManager spyManager;
    private final MarketManager marketManager;
    private final InfrastructureManager infrastructureManager;
    private final TransportManager transportManager;
    private final CapitalProjectManager capitalProjectManager;
    private final AllianceManager allianceManager;
    private final ConscriptionManager conscriptionManager;
    private final CustomsManager customsManager;
    private final TradeBlocManager tradeBlocManager;
    private final PropagandaManager propagandaManager;
    private final ScandalManager scandalManager;
    private final ZoningManager zoningManager;
    private final ExileManager exileManager;
    private final HolidayManager holidayManager;
    private final MapBridge mapBridge;

    public CommandManager(TownyPolitics plugin, DataManager dataManager, GuiManager guiManager,
                          ElectionManager electionManager, VassalManager vassalManager,
                          StabilityManager stabilityManager, LawManager lawManager,
                          ProvinceManager provinceManager, TreatyManager treatyManager,
                          SubPlotManager subPlotManager, ChronicleManager chronicleManager,
                          CongressManager congressManager, PoliticalManager politicalManager,
                          ReferendumManager referendumManager, MartialLawManager martialLawManager,
                          TradeRouteManager tradeRouteManager, ConquestManager conquestManager,
                          PlotManager plotManager, TownManager townManager, WarManager warManager,
                          SeasonManager seasonManager, GlobalEventManager globalEventManager,
                          WorldWonderManager worldWonderManager,
                          EmbassyManager embassyManager, SpyManager spyManager,
                          MarketManager marketManager, InfrastructureManager infrastructureManager,
                          TransportManager transportManager,
                          CapitalProjectManager capitalProjectManager, AllianceManager allianceManager,
                          ConscriptionManager conscriptionManager, CustomsManager customsManager,
                          TradeBlocManager tradeBlocManager,
                          PropagandaManager propagandaManager, ScandalManager scandalManager,
                          ZoningManager zoningManager, ExileManager exileManager,
                          HolidayManager holidayManager, MapBridge mapBridge) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.guiManager = guiManager;
        this.electionManager = electionManager;
        this.vassalManager = vassalManager;
        this.stabilityManager = stabilityManager;
        this.lawManager = lawManager;
        this.provinceManager = provinceManager;
        this.treatyManager = treatyManager;
        this.subPlotManager = subPlotManager;
        this.chronicleManager = chronicleManager;
        this.congressManager = congressManager;
        this.politicalManager = politicalManager;
        this.referendumManager = referendumManager;
        this.martialLawManager = martialLawManager;
        this.tradeRouteManager = tradeRouteManager;
        this.conquestManager = conquestManager;
        this.plotManager = plotManager;
        this.townManager = townManager;
        this.warManager = warManager;
        this.seasonManager = seasonManager;
        this.globalEventManager = globalEventManager;
        this.worldWonderManager = worldWonderManager;
        this.embassyManager = embassyManager;
        this.spyManager = spyManager;
        this.marketManager = marketManager;
        this.infrastructureManager = infrastructureManager;
        this.transportManager = transportManager;
        this.capitalProjectManager = capitalProjectManager;
        this.allianceManager = allianceManager;
        this.conscriptionManager = conscriptionManager;
        this.customsManager = customsManager;
        this.tradeBlocManager = tradeBlocManager;
        this.propagandaManager = propagandaManager;
        this.scandalManager = scandalManager;
        this.zoningManager = zoningManager;
        this.exileManager = exileManager;
        this.holidayManager = holidayManager;
        this.mapBridge = mapBridge;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase();
        if (cmd.equals("townypolitics")) {
            handleTownyPoliticsCommand(sender, args);
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }

        Resident resident = TownyAPI.getInstance().getResident(player);
        if (resident == null) return true;

        switch (cmd) {
            case "townrules" -> {
                Town town = (args.length > 0) ? TownyAPI.getInstance().getTown(args[0]) : resident.getTownOrNull();
                if (town == null) { player.sendMessage("§cTown not found."); return true; }
                boolean isMayor = resident.isMayor() && town.equals(resident.getTownOrNull());
                guiManager.openRulesGui(player, "town", town.getUUID(), town.getName(), isMayor);
            }
            case "nationrules" -> {
                Nation nation = (args.length > 0) ? TownyAPI.getInstance().getNation(args[0]) : resident.getNationOrNull();
                if (nation == null) { player.sendMessage("§cNation not found."); return true; }
                boolean isKing = resident.isKing() && nation.equals(resident.getNationOrNull());
                guiManager.openRulesGui(player, "nation", nation.getUUID(), nation.getName(), isKing);
            }
            case "ideology" -> {
                Nation nation = resident.getNationOrNull();
                if (nation == null) { player.sendMessage("§cYou must belong to a nation."); return true; }
                if (args.length > 0 && args[0].equalsIgnoreCase("sub")) {
                    if (args.length < 2) {
                        SubIdeology current = dataManager.getSubIdeology(nation.getUUID());
                        player.sendMessage("§6Current sub-ideology: §e" + current.getDisplayName());
                        player.sendMessage("§7" + current.getDescription());
                        player.sendMessage("§eUsage: /ideology sub <sub-ideology>");
                        List<SubIdeology> options = SubIdeology.forParent(dataManager.getIdeology(nation.getUUID()));
                        player.sendMessage("§7Available for " + dataManager.getIdeology(nation.getUUID()).getDisplayName() + ":"
                                + options.stream().map(SubIdeology::getDisplayName).collect(java.util.stream.Collectors.joining(", ")));
                        return true;
                    }
                    SubIdeology selected = SubIdeology.fromString(args[1]);
                    if (selected == SubIdeology.NONE) { player.sendMessage("§cUnknown sub-ideology."); return true; }
                    if (selected.getParent() != dataManager.getIdeology(nation.getUUID())) {
                        player.sendMessage("§cThat sub-ideology does not match your nation's ideology.");
                        return true;
                    }
                    player.sendMessage(politicalManager.switchSubIdeology(nation, resident, selected));
                    return true;
                }
                guiManager.openIdeologyGui(player, nation, resident.isKing());
            }
            case "politics" -> handlePoliticsCommand(player, resident, args);
            case "nationvote" -> {
                Nation nation = resident.getNationOrNull();
                if (nation == null) { player.sendMessage("§cYou are not in a nation."); return true; }
                if (!dataManager.isElectionActive(nation.getUUID())) {
                    player.sendMessage("§cYour nation does not have an active election right now.");
                    return true;
                }
                if (args.length > 0 && args[0].equalsIgnoreCase("withdraw")) {
                    dataManager.withdrawVote(nation.getUUID(), player.getUniqueId());
                    guiManager.clearPendingRankedBallot(player.getUniqueId());
                    player.sendMessage("§aYour election ballot has been withdrawn.");
                    return true;
                }
                guiManager.openVoteGui(player, nation);
            }
            case "electionterm" -> {
                Nation nation = resident.getNationOrNull();
                if (nation == null || !resident.isKing()) { player.sendMessage("§cOnly a Nation Leader can change the election term."); return true; }
                if (dataManager.hasChangedElectionInterval(nation.getUUID())) {
                    player.sendMessage("§cThis nation already used its one-time election duration change!");
                    return true;
                }

                if (args.length < 1) { player.sendMessage("§eUsage: /electionterm <days>"); return true; }
                try {
                    int days = Integer.parseInt(args[0]);
                    int min = plugin.getConfig().getInt("elections.min-allowed-days", 7);
                    int max = plugin.getConfig().getInt("elections.max-allowed-days", 90);
                    if (days < min || days > max) { player.sendMessage("§cMust be between " + min + " and " + max + " days."); return true; }
                    dataManager.setElectionIntervalDaysOnce(nation.getUUID(), days);
                    electionManager.broadcastNation(nation, "§b[Elections] §eNation Leader §a" + player.getName()
                            + " §eset the election interval to §b" + days + " days§e!");
                } catch (NumberFormatException e) { player.sendMessage("§cInvalid number."); }
            }
            case "stability" -> {
                Nation nation = resident.getNationOrNull();
                if (nation == null) { player.sendMessage("§cYou must belong to a nation."); return true; }
                if (args.length > 0 && args[0].equalsIgnoreCase("leaderboard")) {
                    stabilityManager.getApprovalLeaderboard(nation).forEach(player::sendMessage);
                    return true;
                }
                guiManager.openStabilityGui(player, nation, stabilityManager.getNationStability(nation),
                        stabilityManager.getEffectiveDepositTax(nation),
                        dataManager.getCitizenVote(nation.getUUID(), player.getUniqueId()));
            }
            case "laws" -> {
                Nation nation = resident.getNationOrNull();
                if (nation == null) { player.sendMessage("§cYou must belong to a nation."); return true; }
                boolean atWar = lawManager.isNationAtWar(nation);
                int max = atWar ? plugin.getConfig().getInt("laws.max-active-war", 2)
                        : plugin.getConfig().getInt("laws.max-active-peace", 1);
                guiManager.openLawsGui(player, nation, resident.isKing(), atWar, max);
            }
            case "chronicle" -> {
                if (args.length > 0 && args[0].equalsIgnoreCase("book")) {
                    if (args.length > 1) {
                        try {
                            int page = Integer.parseInt(args[1]);
                            chronicleManager.giveNewspaperBook(player, page);
                        } catch (NumberFormatException e) {
                            player.sendMessage("§cInvalid page number.");
                        }
                    } else {
                        chronicleManager.giveNewspaperBook(player, null);
                    }
                } else if (args.length > 0 && args[0].equalsIgnoreCase("filter")) {
                    if (args.length < 2) {
                        player.sendMessage("§eUsage: /chronicle filter <all|nation|election|war|law|treaty>");
                        return true;
                    }
                    String filter = args[1].toLowerCase(java.util.Locale.ROOT);
                    if (!List.of("all", "nation", "election", "war", "law", "treaty").contains(filter)) {
                        player.sendMessage("§cUnknown chronicle filter.");
                        return true;
                    }
                    guiManager.openChronicleGui(player, filter);
                } else {
                    guiManager.openChronicleGui(player);
                }
            }
            case "congress" -> handleCongressCommand(player, resident, args);
            case "subplot" -> handleSubPlotCommand(player, resident, args);
            case "province" -> handleProvinceCommand(player, resident, args);
            case "treaty" -> handleTreatyCommand(player, resident, args);
            case "vassal" -> handleVassalCommand(player, resident, args);
            case "embargo" -> handleEmbargoCommand(player, resident, args);
            case "referendum" -> handleReferendumCommand(player, resident, args);
            case "martiallaw" -> handleMartialLawCommand(player, resident, args);
            case "trade" -> handleTradeCommand(player, resident, args);
            case "conquest" -> handleConquestCommand(player, resident, args);
            case "townblock" -> handleTownblockCommand(player, resident, args);
            case "war" -> handleWarCommand(player, resident, args);
            case "season" -> handleSeasonCommand(player, resident, args);
            case "event" -> handleEventCommand(player, resident, args);
            case "wonder" -> handleWonderCommand(player, resident, args);
            case "embassy" -> handleEmbassyCommand(player, resident, args);
            case "spy" -> handleSpyCommand(player, resident, args);
            case "market" -> handleMarketCommand(player, resident, args);
            case "infrastructure" -> handleInfrastructureCommand(player, resident, args);
            case "transport" -> handleTransportCommand(player, resident, args);
            case "capital" -> handleCapitalCommand(player, resident, args);
            case "alliance" -> handleAllianceCommand(player, resident, args);
            case "draft" -> handleDraftCommand(player, resident, args);
            case "customs" -> handleCustomsCommand(player, resident, args);
            case "tradebloc" -> handleTradeBlocCommand(player, resident, args);
            case "propaganda" -> handlePropagandaCommand(player, resident, args);
            case "investigate" -> handleInvestigateCommand(player, resident, args);
            case "zonelaws" -> handleZoningCommand(player, resident, args);
            case "exile" -> handleExileCommand(player, resident, args);
            case "holiday" -> handleHolidayCommand(player, resident, args);
            case "monument" -> handleMonumentCommand(player, resident, args);
            case "ideologyevent", "ievent" -> handleIdeologyEventCommand(player, resident, args);
        }
        return true;
    }

    private void handleTownyPoliticsCommand(CommandSender sender, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("admin")) {
            if (!sender.hasPermission("townypolitics.admin")) {
                sender.sendMessage("§cYou lack permission (townypolitics.admin).");
                return;
            }
            if (args.length < 2) {
                sender.sendMessage("§6TownyPolitics admin: §e reload | validate | migrate | export | inspect | diagnose | backup | mapbridge");
                sender.sendMessage("§7Backup usage: /townypolitics admin backup <create|list|restore <file>>");
                sender.sendMessage("§7MapBridge usage: /townypolitics admin mapbridge <reload|rebuild>");
                return;
            }
            switch (args[1].toLowerCase(java.util.Locale.ROOT)) {
                case "dashboard" -> {
                    if (!(sender instanceof Player player)) {
                        sender.sendMessage("§cDashboard only works for players.");
                        return;
                    }
                    plugin.getAdminDashboard().openDashboard(player);
                }
                case "reload" -> {
                    if (loadAndValidateConfig(sender) == null) return;
                    plugin.reloadConfig();
                    sender.sendMessage("§aTownyPolitics configuration reloaded and validated.");
                }
                case "validate" -> {
                    List<String> errors = ConfigurationValidator.validate(plugin.getConfig());
                    errors.addAll(dataManager.validateData());
                    sendValidation(sender, errors);
                }
                case "migrate" -> {
                    dataManager.migrateData();
                    List<String> errors = dataManager.validateData();
                    if (errors.isEmpty()) sender.sendMessage("§aData migration complete. " + dataManager.inspectData());
                    else sendValidation(sender, errors);
                }
                case "export" -> dataManager.exportData().ifPresentOrElse(
                        file -> sender.sendMessage("§aData exported to §e" + file.getName()),
                        () -> sender.sendMessage("§cData export failed; see the server log."));
                case "inspect" -> sender.sendMessage("§6TownyPolitics data: §e" + dataManager.inspectData());
                case "diagnose" -> {
                    sender.sendMessage("§6TownyPolitics diagnostics:");
                    sender.sendMessage("§7Towny dependency: "
                            + (Bukkit.getPluginManager().isPluginEnabled("Towny") ? "§aavailable" : "§cmissing"));
                    sender.sendMessage("§7Data file: " + (new java.io.File(plugin.getDataFolder(), "data.yml").isFile()
                            ? "§aavailable" : "§cmissing"));
                    List<String> errors = ConfigurationValidator.validate(plugin.getConfig());
                    errors.addAll(dataManager.validateData());
                    if (errors.isEmpty()) sender.sendMessage("§aConfiguration and stored data look valid.");
                    else sendValidation(sender, errors);
                }
                case "backup" -> handleBackupCommand(sender, args);
                case "mapbridge" -> {
                    if (args.length < 3) {
                        sender.sendMessage("§eUsage: /townypolitics admin mapbridge <reload|rebuild>");
                        return;
                    }
                    if (args[2].equalsIgnoreCase("reload")) {
                        plugin.getMapBridge().reload();
                        sender.sendMessage("§aMapBridge configuration reloaded.");
                    } else if (args[2].equalsIgnoreCase("rebuild")) {
                        plugin.getMapBridge().updateAll();
                        sender.sendMessage("§aMap markers rebuilt.");
                    } else {
                        sender.sendMessage("§cUnknown mapbridge command. Use reload or rebuild.");
                    }
                }
                default -> sender.sendMessage("§cUnknown admin command. Use /townypolitics admin for help.");
            }
            return;
        }

        List<String> entries = List.of(
                "/townrules [town] - View town rules",
                "/nationrules [nation] - View nation rules",
                "/ideology - View or select nation ideology",
                "/nationvote [withdraw] - Cast, change, or withdraw your ballot",
                "/electionterm <days> - Change your nation's election interval",
                "/politics party create <name> [manifesto] - Create a party",
                "/politics party join|leave|dissolve|list <name> - Manage party membership",
                "/politics party seats|preview <name> - Review party seats or permissions",
                "/politics candidate <manifesto|withdraw> - Manage candidacy",
                "/politics cabinet <role> <player> - Appoint a minister",
                "/politics cabinet preview <role> <player> - Preview appointment",
                "/politics legislature seats <count> - Set legislature size",
                "/politics legislature assign <seat> <player> - Assign a legislator",
                "/politics legislature propose <title> <text> - Propose a bill",
                "/politics legislature vote <bill> <aye|nay> - Vote on a bill",
                "/politics legislature conclude <bill> - Conclude a bill vote",
                "/politics legislature history - Review bills and voting records",
                "/politics election schedule <hours>|cancel|review - Manage elections",
                "/politics coalition form <party> <party>...|status - Manage coalition",
                "/politics confidence propose|vote|conclude|status - Manage confidence motions",
                "/stability [leaderboard] - View stability and approval contributions",
                "/laws - View or manage national laws",
                "/province gui|<name>|create|tax|nationtax|role|project|specialize|migrate|secede|consent - Manage provinces",
                "/referendum start|vote|conclude|status|list - Manage nation referendums",
                "/martiallaw declare|lift|status - Declare or lift martial law",
                "/trade establish|remove|list - Manage inter-nation trade routes",
                "/conquest occupy|liberate|status - Occupy or liberate rival nations",
                "/townblock zone|sell|buy|rent|info|improve - Manage your townblock (plot)",
                "/war declare|end|status - Declare, end, or view war status",
                "/treaty propose <nation> <type> <days>|vote <yes|no>|accept - Manage treaties",
                "/vassal subjugate|accept|release|revolt|list|autonomy|cap - Manage vassals",
                "/embargo add|remove <nation> - Manage trade embargoes",
                "/subplot pos1|pos2|create|view|price|mode|addrule|claim|confirm - Manage subplots",
                "/chronicle [book [page]]|filter <all|nation|election|war|law|treaty> - Browse history",
                "/congress warp|vote <aye|nay> - World Congress",
                "/congress admin pos1|pos2|setassembly|setspawn - Configure Congress",
                "/congress admin propose|seteffect|schedule|duration|interval|end - Manage Congress",
                "/season [status|advance|set <season>] - View or manage server seasons",
                "/event [status|start <event> [hours]|end] - View or manage global events",
                "/wonder [list|status <id>|contribute <id> <amount>] - View or manage world wonders",
                "/embassy build <nation> <name>|close <id>|list|status <id> - Manage embassies",
                "/spy recruit <name> <rank>|mission <id> <nation> <type>|retire <id>|list|status <id> - Manage spies",
                "/market list <item> <amount> <price>|buy <id>|cancel <id>|browse|my - Server market",
                "/infrastructure build <type> <id> <name>|demolish <type> <id>|list|status <type> <id> - Build infrastructure",
                "/transport build <type> <id> <name>|use <id>|list|status <type> <id> - Build transport",
                "/capital contribute <project> <amount>|list|status <project> - National capital projects",
                "/alliance create <name>|invite <nation>|accept <id>|leave|dissolve|kick <nation>|list|status <id>|my - Alliances",
                "/draft mobilize <count>|demobilize|status - Conscription & mobilization",
                "/customs set <nation> <rate>|remove <nation>|global <rate|remove>|list|status <nation> - Customs tariffs",
                "/tradebloc create <name>|invite <nation>|accept <id>|leave|dissolve|kick <nation>|list|status <id>|my - Trade blocs",
                "/propaganda launch <target> <type>|counter <id>|list|status <id> - Propaganda campaigns",
                "/investigate <target> <type>|expose <id>|suppress <id>|list|status <id> - Uncover scandals",
                "/zonelaws set <zone> <restriction> <value>|remove <zone>|list|get <zone> <restriction> - Town zoning laws",
                "/exile <player> <days>|unexile <player>|status <player> - Exile players from your nation",
                "/holiday declare <type>|end|status|list - Declare national holidays",
                "/monument build <type> <location>|remove <type>|list|info <type> - National monuments",
                "/ideologyevent trigger <type> - Trigger ideology-scaled event (Admin)",
                "/townypolitics admin reload|validate|migrate|export|inspect|diagnose|backup|mapbridge - Admin tools",
                "/townypolitics admin backup create|list|restore <file> - Manage data backups",
                "/townypolitics admin mapbridge reload|rebuild - MapBridge config/markers",
                "Aliases: /trules, /nrules, /nideology, /nvote, /setelectiondays, /puppet, /sanction, /approval, /loyalty, /prov, /diplomacy, /pact, /nationlaws, /decree, /sp, /apartment, /newspaper, /history, /un, /worldcongress, /party, /government, /tphelp, /ref, /vote, /ml, /traderoute, /occupy, /liberate, /tb, /war, /seasons, /globalevent, /wonders, /embassies, /espionage, /tradepost, /infra, /teleport, /travel, /capitalproject, /federation, /draft, /customs, /tradebloc, /prop, /scandal, /zoning, /defect, /fest - Command aliases"
        );
        sender.sendMessage("§6§lTownyPolitics Commands");
        for (String entry : entries) {
            if (entry.startsWith("Aliases:")) {
                sender.sendMessage(Component.text("§7" + entry));
                continue;
            }
            String command = entry.substring(0, entry.indexOf(" -"));
            sender.sendMessage(Component.text("§e" + entry)
                    .hoverEvent(HoverEvent.showText(Component.text("Click to suggest " + command)))
                    .clickEvent(ClickEvent.suggestCommand(command)));
        }
    }

    private void handleBackupCommand(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage("§eUsage: /townypolitics admin backup <create|list|restore <file>>");
            return;
        }
        switch (args[2].toLowerCase(java.util.Locale.ROOT)) {
            case "create" -> dataManager.createDataBackup().ifPresentOrElse(
                    file -> sender.sendMessage("§aBackup created: §e" + file.getName()),
                    () -> sender.sendMessage("§cBackup creation failed or backups are disabled; see the server log."));
            case "list" -> {
                List<java.io.File> backups = dataManager.listDataBackups();
                if (backups.isEmpty()) sender.sendMessage("§eNo data backups found.");
                else backups.forEach(file -> sender.sendMessage("§e" + file.getName()));
            }
            case "restore" -> {
                if (args.length < 4) {
                    sender.sendMessage("§eUsage: /townypolitics admin backup restore <file>");
                    return;
                }
                try {
                    dataManager.restoreDataBackup(args[3]);
                    sender.sendMessage("§aData restored from §e" + args[3] + "§a.");
                } catch (java.io.IOException e) {
                    sender.sendMessage("§cCould not restore backup: " + e.getMessage());
                }
            }
            default -> sender.sendMessage("§cUnknown backup action. Use create, list, or restore.");
        }
    }

    private YamlConfiguration loadAndValidateConfig(CommandSender sender) {
        YamlConfiguration loaded = new YamlConfiguration();
        try {
            loaded.load(new java.io.File(plugin.getDataFolder(), "config.yml"));
        } catch (java.io.IOException | InvalidConfigurationException e) {
            sender.sendMessage("§cConfiguration reload failed: " + e.getMessage());
            return null;
        }
        List<String> errors = ConfigurationValidator.validate(loaded);
        if (!errors.isEmpty()) {
            sendValidation(sender, errors);
            return null;
        }
        return loaded;
    }

    private void sendValidation(CommandSender sender, List<String> errors) {
        if (errors.isEmpty()) {
            sender.sendMessage("§aConfiguration and stored data are valid.");
            return;
        }
        sender.sendMessage("§cValidation found " + errors.size() + " issue(s):");
        errors.forEach(error -> sender.sendMessage("§c- " + error));
    }

    private void handlePoliticsCommand(Player player, Resident resident, String[] args) {
        Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cYou must belong to a nation."); return; }
        if (args.length == 0) {
            player.sendMessage("§6=== Politics 1.6 ===");
            player.sendMessage("§e/politics party create|join|leave|dissolve|list|seats|preview");
            player.sendMessage("§e/politics candidate <manifesto> | withdraw");
            player.sendMessage("§e/politics cabinet <role|preview> <player>");
            player.sendMessage("§e/politics legislature seats|assign|propose|vote|conclude|history");
            player.sendMessage("§e/politics election schedule|cancel|review");
            player.sendMessage("§e/politics coalition form|status | confidence propose|vote|conclude|status");
            return;
        }

        String section = args[0].toLowerCase(java.util.Locale.ROOT);
        switch (section) {
            case "party" -> {
                if (args.length < 2) { player.sendMessage("§cUsage: /politics party <create|join|leave|dissolve|list>"); return; }
                switch (args[1].toLowerCase()) {
                    case "create" -> {
                        if (args.length < 3) { player.sendMessage("§cUsage: /politics party create <name> [manifesto...]"); return; }
                        String manifesto = args.length > 3 ? String.join(" ", java.util.Arrays.copyOfRange(args, 3, args.length)) : "";
                        player.sendMessage(politicalManager.createParty(nation, resident, args[2], manifesto));
                    }
                    case "join" -> {
                        if (args.length < 3) { player.sendMessage("§cUsage: /politics party join <name>"); return; }
                        player.sendMessage(politicalManager.joinParty(nation, resident, args[2]));
                    }
                    case "leave" -> {
                        if (args.length < 3) { player.sendMessage("§cUsage: /politics party leave <name>"); return; }
                        player.sendMessage(politicalManager.leaveParty(nation, resident, args[2]));
                    }
                    case "dissolve" -> {
                        if (args.length < 3) { player.sendMessage("§cUsage: /politics party dissolve <name>"); return; }
                        player.sendMessage(politicalManager.dissolveParty(nation, resident, args[2]));
                    }
                    case "list" -> {
                        List<String> parties = dataManager.getPartyNames(nation.getUUID());
                        player.sendMessage(parties.isEmpty() ? "§eNo political parties registered." :
                                "§6Parties: §e" + String.join(", ", parties));
                    }
                    case "seats" -> player.sendMessage("§6Party seat allocation: §e"
                            + politicalManager.formatPartySeats(nation));
                    case "preview" -> {
                        if (args.length < 3) {
                            player.sendMessage("§cUsage: /politics party preview <name>");
                            return;
                        }
                        politicalManager.previewParty(nation, args[2]).forEach(player::sendMessage);
                    }
                }
            }
            case "candidate" -> {
                if (args.length == 1) {
                    player.sendMessage("§cUsage: /politics candidate <manifesto text> | withdraw");
                    return;
                }
                if (args[1].equalsIgnoreCase("withdraw")) {
                    if (!dataManager.getCandidates(nation.getUUID()).containsKey(resident.getUUID())) {
                        player.sendMessage("§cYou are not registered as a candidate.");
                        return;
                    }
                    dataManager.withdrawCandidate(nation.getUUID(), resident.getUUID());
                    chronicleManager.logEvent("Election", resident.getName() + " withdrew from the "
                            + nation.getName() + " election.");
                    player.sendMessage("§eYour election candidacy was withdrawn.");
                } else {
                    if (!plugin.getConfig().getBoolean("elections.candidate-registration", true)) {
                        player.sendMessage("§cCandidate registration is disabled by the server.");
                        return;
                    }
                    if (!resident.hasNation() || !nation.equals(resident.getNationOrNull())) {
                        player.sendMessage("§cOnly members of this nation can register as candidates.");
                        return;
                    }
                    int maxCandidates = plugin.getConfig().getInt("politics.max-candidates-per-election", 12);
                    Map<UUID, String> candidates = dataManager.getCandidates(nation.getUUID());
                    if (!candidates.containsKey(resident.getUUID()) && candidates.size() >= maxCandidates) {
                        player.sendMessage("§cThis election already has the maximum number of candidates.");
                        return;
                    }
                    String manifesto = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));
                    int maxManifestoLength = plugin.getConfig().getInt("politics.max-manifesto-length", 200);
                    if (manifesto.length() > maxManifestoLength) {
                        player.sendMessage("§cManifestos may be at most " + maxManifestoLength + " characters.");
                        return;
                    }
                    dataManager.registerCandidate(nation.getUUID(), resident.getUUID(), manifesto);
                    chronicleManager.logEvent("Election", resident.getName() + " registered as a candidate in "
                            + nation.getName() + ".");
                    player.sendMessage("§aYou registered as a candidate.");
                }
            }
            case "cabinet" -> {
                if (args.length == 4 && args[1].equalsIgnoreCase("preview")) {
                    Resident member = TownyAPI.getInstance().getResident(args[3]);
                    if (member == null) { player.sendMessage("§cUnknown resident."); return; }
                    player.sendMessage(politicalManager.previewCabinetAppointment(nation, args[2], member));
                    return;
                }
                if (args.length < 3) {
                    player.sendMessage("§cUsage: /politics cabinet <role> <player>");
                    return;
                }
                Resident member = TownyAPI.getInstance().getResident(args[2]);
                if (member == null) { player.sendMessage("§cUnknown resident."); return; }
                player.sendMessage(politicalManager.setCabinetMember(nation, resident, args[1], member));
            }
            case "legislature" -> {
                if (args.length < 2) { player.sendMessage("§cUsage: /politics legislature <seats|assign|propose|vote|conclude>"); return; }
                switch (args[1].toLowerCase()) {
                    case "seats" -> {
                        if (args.length < 3) { player.sendMessage("§cUsage: /politics legislature seats <1-50>"); return; }
                        try {
                            player.sendMessage(politicalManager.setLegislature(nation, resident, Integer.parseInt(args[2])));
                        } catch (NumberFormatException e) { player.sendMessage("§cInvalid seat count."); }
                    }
                    case "assign" -> {
                        if (args.length < 4) { player.sendMessage("§cUsage: /politics legislature assign <seat> <player>"); return; }
                        Resident member = TownyAPI.getInstance().getResident(args[3]);
                        if (member == null) { player.sendMessage("§cUnknown resident."); return; }
                        try {
                            player.sendMessage(politicalManager.assignLegislator(nation, resident, Integer.parseInt(args[2]), member));
                        } catch (NumberFormatException e) { player.sendMessage("§cInvalid seat number."); }
                    }
                    case "propose" -> {
                        if (args.length < 4) { player.sendMessage("§cUsage: /politics legislature propose <title> <text>"); return; }
                        String title = args[2];
                        String text = String.join(" ", java.util.Arrays.copyOfRange(args, 3, args.length));
                        player.sendMessage(politicalManager.proposeBill(nation, resident, title, text));
                    }
                    case "vote" -> {
                        if (args.length < 4) { player.sendMessage("§cUsage: /politics legislature vote <bill-id> <aye|nay>"); return; }
                        String billId = args[2].toLowerCase(java.util.Locale.ROOT);
                        boolean aye = args[3].equalsIgnoreCase("aye") || args[3].equalsIgnoreCase("yes");
                        player.sendMessage(politicalManager.castBillVote(nation, resident, billId, aye));
                    }
                    case "conclude" -> {
                        if (args.length < 3) { player.sendMessage("§cUsage: /politics legislature conclude <bill-id>"); return; }
                        player.sendMessage(politicalManager.concludeBill(nation, resident,
                                args[2].toLowerCase(java.util.Locale.ROOT)));
                    }
                    case "history" -> politicalManager.getBillHistory(nation).forEach(player::sendMessage);
                }
            }
            case "election" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /politics election <schedule|cancel|review> [hours]");
                    return;
                }
                switch (args[1].toLowerCase(java.util.Locale.ROOT)) {
                    case "schedule" -> {
                        if (!resident.isKing()) {
                            player.sendMessage("§cOnly the Nation Leader can schedule an election.");
                            return;
                        }
                        if (args.length < 3) {
                            player.sendMessage("§cUsage: /politics election schedule <hours>");
                            return;
                        }
                        try {
                            player.sendMessage(electionManager.scheduleElection(nation, Integer.parseInt(args[2])));
                        } catch (NumberFormatException e) {
                            player.sendMessage("§cInvalid hour count.");
                        }
                    }
                    case "cancel" -> {
                        if (!resident.isKing()) {
                            player.sendMessage("§cOnly the Nation Leader can cancel a scheduled election.");
                            return;
                        }
                        player.sendMessage(electionManager.cancelScheduledElection(nation));
                    }
                    case "review" -> {
                        long scheduled = dataManager.getScheduledElectionTime(nation.getUUID());
                        player.sendMessage("§6Election status: "
                                + (dataManager.isElectionActive(nation.getUUID()) ? "§aActive"
                                : scheduled > 0 ? "§eScheduled" : "§7Not active or scheduled"));
                        player.sendMessage("§7Ballot mode: §b"
                                + (plugin.getConfig().getBoolean("elections.ranked-voting", false)
                                ? "ranked-choice" : "single-choice"));
                        if (scheduled > 0) {
                            player.sendMessage("§7Scheduled for: §f"
                                    + java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
                                    .withZone(java.time.ZoneId.systemDefault())
                                    .format(java.time.Instant.ofEpochMilli(scheduled)));
                        }
                        Map<UUID, Integer> voteCounts = dataManager.getVoteCounts(nation.getUUID());
                        for (Map.Entry<UUID, String> candidate : dataManager.getCandidates(nation.getUUID()).entrySet()) {
                            Resident candidateResident = TownyAPI.getInstance().getResident(candidate.getKey());
                            player.sendMessage("§eCandidate: §f"
                                    + (candidateResident == null ? candidate.getKey() : candidateResident.getName())
                                    + " §7- " + candidate.getValue() + " §8| §b"
                                    + voteCounts.getOrDefault(candidate.getKey(), 0) + " first preference(s)");
                        }
                    }
                    default -> player.sendMessage("§cUnknown election action.");
                }
            }
            case "coalition" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /politics coalition <form <party> <party>...|status>");
                    return;
                }
                if (args[1].equalsIgnoreCase("status")) {
                    player.sendMessage(politicalManager.getCoalitionStatus(nation));
                } else if (args[1].equalsIgnoreCase("form")) {
                    if (args.length < 4) {
                        player.sendMessage("§cUsage: /politics coalition form <party> <party> [party...]");
                        return;
                    }
                    player.sendMessage(politicalManager.formCoalition(nation, resident,
                            java.util.Arrays.asList(args).subList(2, args.length)));
                } else {
                    player.sendMessage("§cUnknown coalition action.");
                }
            }
            case "confidence" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /politics confidence <propose|vote|conclude|status> [support|oppose]");
                    return;
                }
                switch (args[1].toLowerCase(java.util.Locale.ROOT)) {
                    case "propose" -> player.sendMessage(politicalManager.startConfidenceMotion(nation, resident));
                    case "vote" -> {
                        if (args.length < 3 || (!args[2].equalsIgnoreCase("support")
                                && !args[2].equalsIgnoreCase("oppose"))) {
                            player.sendMessage("§cUsage: /politics confidence vote <support|oppose>");
                            return;
                        }
                        player.sendMessage(politicalManager.castConfidenceVote(nation, resident,
                                args[2].equalsIgnoreCase("support")));
                    }
                    case "conclude" -> player.sendMessage(politicalManager.concludeConfidenceMotion(nation, resident));
                    case "status" -> player.sendMessage(politicalManager.getConfidenceSummary(nation));
                    default -> player.sendMessage("§cUnknown confidence action.");
                }
            }
            case "town" -> {
                Town t = resident.getTownOrNull();
                if (t == null) { player.sendMessage("§cYou must belong to a town."); return; }
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /politics town council|budget <subcommand>");
                    return;
                }
                String townSub = args[1].toLowerCase(java.util.Locale.ROOT);
                switch (townSub) {
                    case "council" -> {
                        if (args.length < 3) {
                            player.sendMessage("§cUsage: /politics town council appoint|remove|status <role> [player]");
                            return;
                        }
                        String councilSub = args[2].toLowerCase(java.util.Locale.ROOT);
                        switch (councilSub) {
                            case "appoint" -> {
                                if (args.length < 5) {
                                    player.sendMessage("§cUsage: /politics town council appoint <role> <player>");
                                    return;
                                }
                                Resident target = TownyAPI.getInstance().getResident(args[4]);
                                if (target == null) { player.sendMessage("§cUnknown resident."); return; }
                                String result = townManager.appointCouncilMember(player, t, args[3], target.getUUID());
                                if (result != null) player.sendMessage(result);
                            }
                            case "remove" -> {
                                if (args.length < 4) {
                                    player.sendMessage("§cUsage: /politics town council remove <role>");
                                    return;
                                }
                                String result = townManager.removeCouncilMember(player, t, args[3]);
                                if (result != null) player.sendMessage(result);
                            }
                            case "status" -> {
                                String result = townManager.councilStatus(player, t);
                                if (result != null) player.sendMessage(result);
                            }
                            default -> player.sendMessage("§cUnknown council action.");
                        }
                    }
                    case "budget" -> {
                        if (args.length < 3) {
                            player.sendMessage("§cUsage: /politics town budget set|status <category> [amount]");
                            return;
                        }
                        String budgetSub = args[2].toLowerCase(java.util.Locale.ROOT);
                        switch (budgetSub) {
                            case "set" -> {
                                if (args.length < 5) {
                                    player.sendMessage("§cUsage: /politics town budget set <category> <amount>");
                                    return;
                                }
                                try {
                                    double amount = Double.parseDouble(args[4]);
                                    String result = townManager.setBudget(player, t, args[3].toUpperCase(java.util.Locale.ROOT), amount);
                                    if (result != null) player.sendMessage(result);
                                } catch (NumberFormatException e) { player.sendMessage("§cInvalid amount."); }
                            }
                            case "status" -> {
                                String result = townManager.budgetStatus(player, t);
                                if (result != null) player.sendMessage(result);
                            }
                            default -> player.sendMessage("§cUnknown budget action.");
                        }
                    }
                    default -> player.sendMessage("§cUnknown town subcommand.");
                }
            }
        }
    }

    private void handleCongressCommand(Player player, Resident resident, String[] args) {
        Nation nation = resident.getNationOrNull();

        if (args.length == 0) {
            guiManager.openCongressGui(player, nation, nation != null && resident.isKing(), congressManager);
            return;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "warp" -> {
                Location warp = congressManager.getCongressWarp();
                if (warp == null) {
                    player.sendMessage("§cServer staff have not set the UN Assembly warp yet!");
                } else {
                    player.teleport(warp);
                    player.sendMessage("§b[World Congress] §aWelcome to the United Nations Assembly Building!");
                }
            }
            case "vote" -> {
                if (nation == null || !resident.isKing()) {
                    player.sendMessage("§cOnly a Nation Leader can vote in the World Congress.");
                    return;
                }
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /congress vote <aye|nay>");
                    return;
                }
                boolean support = args[1].equalsIgnoreCase("aye") || args[1].equalsIgnoreCase("yes");
                player.sendMessage(congressManager.castVote(player, nation, support));
            }
            case "admin" -> {
                if (!player.hasPermission("townypolitics.admin")) {
                    player.sendMessage("§cYou lack permission (townypolitics.admin).");
                    return;
                }
                if (args.length < 2) {
                    player.sendMessage("§6=== World Congress Admin Commands ===");
                    player.sendMessage("§e/congress admin pos1 | pos2 | setassembly | setspawn");
                    player.sendMessage("§e/congress admin propose <EFFECT> [5m..5d]");
                    player.sendMessage("§e/congress admin seteffect <EFFECT|NONE>");
                    player.sendMessage("§e/congress admin schedule <EFFECT|NONE>");
                    player.sendMessage("§e/congress admin duration <5m..5d>");
                    player.sendMessage("§e/congress admin interval <1-365>");
                    player.sendMessage("§e/congress admin end");
                    return;
                }
                switch (args[1].toLowerCase()) {
                    case "pos1" -> congressManager.setStaffPos1(player, player.getLocation());
                    case "pos2" -> congressManager.setStaffPos2(player, player.getLocation());
                    case "setassembly" -> player.sendMessage(congressManager.saveAssemblyZone(player));
                    case "setspawn" -> player.sendMessage(congressManager.setCongressWarp(player));
                    case "propose" -> {
                        if (args.length < 3) {
                            player.sendMessage("§cUsage: /congress admin propose <FREE_TRADE|ARMS_CONTROL|PEACEKEEPING|AGRICULTURAL_RELIEF|UPKEEP_REFORM> [5m..5d]");
                            return;
                        }
                        CongressManager.ResolutionEffect eff = CongressManager.ResolutionEffect.fromString(args[2]);
                        Integer mins = (args.length >= 4) ? CongressManager.parseDurationToMinutes(args[3]) : null;
                        player.sendMessage(congressManager.startStaffSession(eff, mins));
                    }
                    case "seteffect" -> {
                        if (args.length < 3) { player.sendMessage("§cUsage: /congress admin seteffect <EFFECT|NONE>"); return; }
                        CongressManager.ResolutionEffect eff = CongressManager.ResolutionEffect.fromString(args[2]);
                        player.sendMessage(congressManager.setDirectActiveEffect(eff));
                    }
                    case "schedule" -> {
                        if (args.length < 3) { player.sendMessage("§cUsage: /congress admin schedule <EFFECT|NONE>"); return; }
                        CongressManager.ResolutionEffect eff = CongressManager.ResolutionEffect.fromString(args[2]);
                        if (eff == null) { player.sendMessage("§cInvalid effect name."); return; }
                        dataManager.setCongressScheduledEffect(eff == CongressManager.ResolutionEffect.NONE ? "" : eff.name());
                        player.sendMessage("§a[World Congress] Scheduled auto-session effect set to §e" + eff.getDisplayName() + "§a.");
                    }
                    case "duration" -> {
                        if (args.length < 3) { player.sendMessage("§cUsage: /congress admin duration <5m..5d>"); return; }
                        int mins = CongressManager.parseDurationToMinutes(args[2]);
                        player.sendMessage(congressManager.setVotingDurationMinutes(mins));
                    }
                    case "interval" -> {
                        if (args.length < 3) { player.sendMessage("§cUsage: /congress admin interval <1-365>"); return; }
                        try {
                            player.sendMessage(congressManager.setResolutionIntervalDays(Integer.parseInt(args[2])));
                        } catch (NumberFormatException e) { player.sendMessage("§cInvalid day number."); }
                    }
                    case "end" -> {
                        congressManager.concludeSession();
                        player.sendMessage("§a[World Congress] Active voting session concluded early.");
                    }
                }
            }
        }
    }

    private void handleSubPlotCommand(Player player, Resident resident, String[] args) {
        if (args.length == 0) {
            player.sendMessage("§6=== 3D Sub-Plot Commands ===");
            player.sendMessage("§e/subplot pos1 | pos2 §7- Select 3D corners across 1 or more chunks");
            player.sendMessage("§e/subplot create <name> §7- Create an unlimited-size 3D sub-plot");
            player.sendMessage("§e/subplot view <name> §7- Project 3D particle border for 30s");
            player.sendMessage("§e/subplot price <name> <amount> §7- Set sale or 24h rent price");
            player.sendMessage("§e/subplot mode <name> <SALE|RENT> §7- Set sale vs daily rent");
            player.sendMessage("§e/subplot addrule <name> <rule> §7- Add mandatory renter rule");
            player.sendMessage("§e/subplot claim <name> §7- Inspect rules & claim a sub-plot");
            player.sendMessage("§e/subplot confirm §7- Accept rules & complete payment");
            return;
        }
        Town town = resident.getTownOrNull();
        switch (args[0].toLowerCase()) {
            case "pos1" -> subPlotManager.setPos1(player, player.getLocation());
            case "pos2" -> subPlotManager.setPos2(player, player.getLocation());
            case "create" -> {
                if (args.length < 2) { player.sendMessage("§cUsage: /subplot create <name>"); return; }
                player.sendMessage(subPlotManager.createSubPlot(player, resident, args[1]));
            }
            case "view" -> {
                if (town == null || args.length < 2) { player.sendMessage("§cUsage: /subplot view <name>"); return; }
                player.sendMessage(subPlotManager.visualizeSubPlot(player, town, args[1]));
            }
            case "price" -> {
                if (town == null || args.length < 3) { player.sendMessage("§cUsage: /subplot price <name> <amount>"); return; }
                if (!player.getUniqueId().equals(dataManager.getSubPlotOwner(town.getUUID(), args[1]))) {
                    player.sendMessage("§cOnly the sub-plot owner can set its price."); return;
                }
                try {
                    double price = Double.parseDouble(args[2]);
                    dataManager.setSubPlotPrice(town.getUUID(), args[1], Math.max(0, price));
                    player.sendMessage("§aPrice for §e" + args[1] + " §aset to §a$" + price + "§a.");
                } catch (NumberFormatException e) { player.sendMessage("§cInvalid price."); }
            }
            case "mode" -> {
                if (town == null || args.length < 3) { player.sendMessage("§cUsage: /subplot mode <name> <SALE|RENT>"); return; }
                if (!player.getUniqueId().equals(dataManager.getSubPlotOwner(town.getUUID(), args[1]))) {
                    player.sendMessage("§cOnly the sub-plot owner can change mode."); return;
                }
                String mode = args[2].toUpperCase();
                if (!mode.equals("SALE") && !mode.equals("RENT")) { player.sendMessage("§cMode must be SALE or RENT."); return; }
                dataManager.setSubPlotMode(town.getUUID(), args[1], mode);
                player.sendMessage("§aMode for §e" + args[1] + " §aset to §b" + mode + "§a.");
            }
            case "addrule" -> {
                if (town == null || args.length < 3) { player.sendMessage("§cUsage: /subplot addrule <name> <rule>"); return; }
                if (!player.getUniqueId().equals(dataManager.getSubPlotOwner(town.getUUID(), args[1]))) {
                    player.sendMessage("§cOnly the sub-plot owner can add rules."); return;
                }
                String rule = String.join(" ", java.util.Arrays.copyOfRange(args, 2, args.length));
                dataManager.addSubPlotRule(town.getUUID(), args[1], rule);
                player.sendMessage("§aAdded rule to §e" + args[1] + "§a: §f" + rule);
            }
            case "claim" -> {
                if (town == null || args.length < 2) { player.sendMessage("§cUsage: /subplot claim <name>"); return; }
                player.sendMessage(subPlotManager.initiateClaim(player, town, args[1]));
            }
            case "confirm" -> player.sendMessage(subPlotManager.confirmClaim(player, resident));
        }
    }

    private void handleProvinceCommand(Player player, Resident resident, String[] args) {
        Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cYou must belong to a nation."); return; }
        if (args.length == 0) {
            player.sendMessage("§6=== Province Commands ===");
            player.sendMessage("§e/province gui §7- Browse your nation's provinces");
            player.sendMessage("§e/province <name> §7- View province status screen");
            player.sendMessage("§e/province create <name> <governor> <town1> [town2...]");
            player.sendMessage("§e/province tax <name> <0-50%> §7- Governor provincial tax");
            player.sendMessage("§e/province nationtax <name> <0-50%> §7- King locked override tax");
            player.sendMessage("§e/province role <name> <LIEUTENANT_GOVERNOR|TREASURER|JUDGE> <player> §7- Appoint a role");
            player.sendMessage("§e/province project <name> <id> <title> <desc> <cost> §7- Propose a treasury project");
            player.sendMessage("§e/province specialize <name> <NONE|AGRICULTURE|MINING|TRADE|MILITARY>");
            player.sendMessage("§e/province migrate <town> <province> §7- Move town to another province");
            player.sendMessage("§e/province secede <name> §7- Call a province secession vote");
            player.sendMessage("§e/province consent <id> §7- Approve a Central-Wing proposal");
            return;
        }
        if (args[0].equalsIgnoreCase("gui")) {
            guiManager.openProvinceGui(player, nation, 0);
            return;
        }
        String sub = args[0].toLowerCase();
        if (sub.equals("create")) {
            if (!resident.isKing() || args.length < 4) { player.sendMessage("§cUsage: /province create <name> <governor> <town1> [town2...] (King only)"); return; }
            Resident governor = TownyAPI.getInstance().getResident(args[2]);
            if (governor == null) { player.sendMessage("§cGovernor must be a registered resident."); return; }
            List<Town> towns = new ArrayList<>();
            for (int i = 3; i < args.length; i++) {
                Town t = TownyAPI.getInstance().getTown(args[i]);
                if (t == null) { player.sendMessage("§cUnknown town: " + args[i]); return; }
                towns.add(t);
            }
            player.sendMessage(provinceManager.requestCreateProvince(nation, args[1], governor, towns));
        } else if (sub.equals("tax")) {
            if (args.length < 3) { player.sendMessage("§cUsage: /province tax <name> <percent>"); return; }
            try { player.sendMessage(provinceManager.requestGovernorTaxChange(nation, resident, args[1], Double.parseDouble(args[2]))); }
            catch (NumberFormatException e) { player.sendMessage("§cInvalid number."); }
        } else if (sub.equals("nationtax")) {
            if (!resident.isKing() || args.length < 3) { player.sendMessage("§cUsage: /province nationtax <name> <percent>"); return; }
            try { player.sendMessage(provinceManager.requestNationOverrideTax(nation, resident, args[1], Double.parseDouble(args[2]))); }
            catch (NumberFormatException e) { player.sendMessage("§cInvalid number."); }
        } else if (sub.equals("role")) {
            if (args.length < 4) { player.sendMessage("§cUsage: /province role <name> <LIEUTENANT_GOVERNOR|TREASURER|JUDGE> <player>"); return; }
            UUID target = TownyAPI.getInstance().getResident(args[3]) != null ? TownyAPI.getInstance().getResident(args[3]).getUUID() : null;
            if (target == null) { player.sendMessage("§cUnknown resident."); return; }
            player.sendMessage(provinceManager.requestAppointRole(nation, resident, args[1], args[2].toUpperCase(java.util.Locale.ROOT), target));
        } else if (sub.equals("project")) {
            if (args.length < 6) { player.sendMessage("§cUsage: /province project <name> <id> <title> <description...> <cost>"); return; }
            try {
                double cost = Double.parseDouble(args[args.length - 1]);
                String projectId = args[2].toLowerCase(java.util.Locale.ROOT).replace(" ", "-");
                String title = args[3];
                String desc = String.join(" ", java.util.Arrays.copyOfRange(args, 4, args.length - 1));
                player.sendMessage(provinceManager.requestProjectPropose(nation, resident, args[1], projectId, title, desc, cost));
            } catch (NumberFormatException e) { player.sendMessage("§cInvalid cost."); }
        } else if (sub.equals("specialize")) {
            if (args.length < 3) { player.sendMessage("§cUsage: /province specialize <name> <NONE|AGRICULTURE|MINING|TRADE|MILITARY>"); return; }
            player.sendMessage(provinceManager.requestSpecializationChange(nation, resident, args[1], args[2].toUpperCase(java.util.Locale.ROOT)));
        } else if (sub.equals("migrate")) {
            if (args.length < 3) { player.sendMessage("§cUsage: /province migrate <town> <province>"); return; }
            Town town = TownyAPI.getInstance().getTown(args[1]);
            if (town == null) { player.sendMessage("§cUnknown town."); return; }
            player.sendMessage(provinceManager.requestTownMigration(nation, resident, town.getUUID(), args[2]));
        } else if (sub.equals("secede")) {
            if (args.length < 2) { player.sendMessage("§cUsage: /province secede <name>"); return; }
            player.sendMessage(provinceManager.requestSecessionVote(nation, resident, args[1]));
        } else if (sub.equals("consent")) {
            if (args.length < 2) { player.sendMessage("§cUsage: /province consent <id>"); return; }
            player.sendMessage(provinceManager.signConsent(player, args[1]));
        } else {
            provinceManager.sendProvinceStatusScreen(player, nation, args[0]);
        }
    }

    private void handleTreatyCommand(Player player, Resident resident, String[] args) {
        Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cYou must belong to a nation."); return; }
        if (args.length == 0) {
            player.sendMessage("§6=== Diplomatic Treaty Commands ===");
            player.sendMessage("§e/treaty propose <nation> <NAP|CEASEFIRE|PEACE|OPEN_BORDERS|MDT|ALLIANCE> <days>");
            player.sendMessage("§e/treaty vote <yes|no> | accept");
            return;
        }
        if (args[0].equalsIgnoreCase("vote")) {
            if (args.length < 2 || (!args[1].equalsIgnoreCase("yes") && !args[1].equalsIgnoreCase("no"))) {
                player.sendMessage("§cUsage: /treaty vote <yes|no>");
                return;
            }
            player.sendMessage(treatyManager.castAllianceVote(nation, resident, args[1].equalsIgnoreCase("yes")));
            return;
        }
        if (!resident.isKing()) {
            player.sendMessage("§cOnly a Nation Leader can propose or accept treaties.");
            return;
        }
        if (args[0].equalsIgnoreCase("propose") && args.length >= 4) {
            Nation target = TownyAPI.getInstance().getNation(args[1]);
            if (target == null || target.equals(nation)) { player.sendMessage("§cInvalid target nation."); return; }
            TreatyManager.TreatyType type = TreatyManager.TreatyType.fromString(args[2]);
            if (type == null) { player.sendMessage("§cUnknown treaty type."); return; }
            try { player.sendMessage(treatyManager.proposeTreaty(nation, target, type, Integer.parseInt(args[3]))); }
            catch (NumberFormatException e) { player.sendMessage("§cInvalid days."); }
        } else if (args[0].equalsIgnoreCase("accept")) {
            player.sendMessage(treatyManager.acceptTreaty(nation));
        }
    }

    private void handleVassalCommand(Player player, Resident resident, String[] args) {
        Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cYou must belong to a nation."); return; }
        if (args.length == 0) {
            player.sendMessage("§6=== Vassalage Commands ===");
            player.sendMessage("§e/vassal subjugate <nation> | accept | release <nation> | revolt | list");
            player.sendMessage("§e/vassal autonomy <nation> <AUTONOMOUS|PROTECTED|DIRECT>");
            player.sendMessage("§e/vassal cap <nation> <0-100>");
            return;
        }
        switch (args[0].toLowerCase()) {
            case "subjugate" -> {
                if (!resident.isKing() || args.length < 2) return;
                Nation target = TownyAPI.getInstance().getNation(args[1]);
                if (target == null || target.equals(nation)) { player.sendMessage("§cInvalid nation."); return; }
                vassalManager.pendingSubjugations.put(target.getUUID(), nation.getUUID());
                player.sendMessage("§aSubjugation demand sent to §e" + target.getName() + "§a!");
                vassalManager.notifyNation(target, "§6[Vassalage] §c" + nation.getName() + " §edemands subjugation! King: §a/vassal accept");
            }
            case "accept" -> {
                if (!resident.isKing()) return;
                UUID ovId = vassalManager.pendingSubjugations.remove(nation.getUUID());
                Nation ov = ovId != null ? TownyAPI.getInstance().getNation(ovId) : null;
                if (ov == null) { player.sendMessage("§cNo pending demands."); return; }
                dataManager.setOverlord(nation.getUUID(), ov.getUUID());
                vassalManager.notifyNation(nation, "§6[Vassalage] §eNow a vassal of §b" + ov.getName() + "§e.");
            }
            case "release" -> {
                if (!resident.isKing() || args.length < 2) return;
                Nation target = TownyAPI.getInstance().getNation(args[1]);
                if (target != null && nation.getUUID().equals(dataManager.getOverlord(target.getUUID()))) {
                    dataManager.setOverlord(target.getUUID(), null);
                    player.sendMessage("§aReleased §e" + target.getName() + "§a.");
                }
            }
            case "revolt" -> {
                if (!resident.isKing()) return;
                if (dataManager.getOverlord(nation.getUUID()) != null) {
                    dataManager.setOverlord(nation.getUUID(), null);
                    vassalManager.notifyNation(nation, "§6[Vassalage] §cDeclared independence!");
                }
            }
            case "list" -> {
                UUID ovId = dataManager.getOverlord(nation.getUUID());
                Nation ov = ovId != null ? TownyAPI.getInstance().getNation(ovId) : null;
                player.sendMessage("§6Overlord: §e" + (ov != null ? ov.getName() : "None")
                        + " §7| Autonomy: §b" + dataManager.getVassalAutonomy(nation.getUUID())
                        + " §7| Tribute cap: §b" + dataManager.getVassalTributeCapPercent(nation.getUUID()) + "%");
            }
            case "autonomy" -> {
                if (!resident.isKing() || args.length < 3) {
                    player.sendMessage("§cUsage: /vassal autonomy <nation> <AUTONOMOUS|PROTECTED|DIRECT> (Overlord Leader only)");
                    return;
                }
                Nation target = TownyAPI.getInstance().getNation(args[1]);
                String level = args[2].toUpperCase(java.util.Locale.ROOT);
                if (target == null || !nation.getUUID().equals(dataManager.getOverlord(target.getUUID()))) {
                    player.sendMessage("§cThat nation is not your vassal.");
                    return;
                }
                if (!List.of("AUTONOMOUS", "PROTECTED", "DIRECT").contains(level)) {
                    player.sendMessage("§cAutonomy must be AUTONOMOUS, PROTECTED, or DIRECT.");
                    return;
                }
                dataManager.setVassalAutonomy(target.getUUID(), level);
                vassalManager.notifyNation(target, "§6[Vassalage] §eYour autonomy level is now §b" + level + "§e.");
                player.sendMessage("§aSet §e" + target.getName() + "§a autonomy to §b" + level + "§a.");
            }
            case "cap" -> {
                if (!resident.isKing() || args.length < 3) {
                    player.sendMessage("§cUsage: /vassal cap <nation> <0-100> (Overlord Leader only)");
                    return;
                }
                Nation target = TownyAPI.getInstance().getNation(args[1]);
                if (target == null || !nation.getUUID().equals(dataManager.getOverlord(target.getUUID()))) {
                    player.sendMessage("§cThat nation is not your vassal.");
                    return;
                }
                try {
                    double cap = Double.parseDouble(args[2]);
                    if (!Double.isFinite(cap) || cap < 0 || cap > 100) {
                        player.sendMessage("§cTribute cap must be between 0 and 100 percent.");
                        return;
                    }
                    dataManager.setVassalTributeCapPercent(target.getUUID(), cap);
                    player.sendMessage("§aTribute rate for §e" + target.getName() + " §ais capped at §b" + cap + "%§a.");
                } catch (NumberFormatException e) {
                    player.sendMessage("§cInvalid tribute cap.");
                }
            }
        }
    }

    private void handleEmbargoCommand(Player player, Resident resident, String[] args) {
        Nation nation = resident.getNationOrNull();
        if (nation == null || !resident.isKing() || args.length < 2) {
            player.sendMessage("§cUsage: /embargo <add|remove> <nation> (King only)");
            return;
        }
        Nation target = TownyAPI.getInstance().getNation(args[1]);
        if (target == null || target.equals(nation)) { player.sendMessage("§cInvalid target nation."); return; }
        if (args[0].equalsIgnoreCase("add")) {
            dataManager.addEmbargo(nation.getUUID(), target.getUUID());
            player.sendMessage("§cPlaced trade embargo on " + target.getName() + ".");
        } else if (args[0].equalsIgnoreCase("remove")) {
            dataManager.removeEmbargo(nation.getUUID(), target.getUUID());
            player.sendMessage("§aLifted trade embargo on " + target.getName() + ".");
        }
    }

    private void handleReferendumCommand(Player player, Resident resident, String[] args) {
        Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cYou must belong to a nation."); return; }
        if (args.length == 0) {
            player.sendMessage("§6=== Referendum Commands ===");
            player.sendMessage("§e/referendum start <type> <question...> <hours> §7- Call a referendum (King only)");
            player.sendMessage("§e/referendum vote <id> <yes|no> §7- Vote on an active referendum");
            player.sendMessage("§e/referendum conclude <id> §7- Conclude a referendum (King only)");
            player.sendMessage("§e/referendum status <id> §7- View referendum details");
            player.sendMessage("§e/referendum list §7- List active referendums");
            return;
        }
        switch (args[0].toLowerCase(java.util.Locale.ROOT)) {
            case "start" -> {
                if (args.length < 4) {
                    player.sendMessage("§cUsage: /referendum start <type> <question...> <hours>");
                    return;
                }
                String type = args[1];
                int lastNum = -1;
                for (int i = args.length - 1; i >= 2; i--) {
                    try {
                        Integer.parseInt(args[i]);
                        lastNum = i;
                        break;
                    } catch (NumberFormatException ignored) { }
                }
                if (lastNum < 2) { player.sendMessage("§cUsage: /referendum start <type> <question...> <hours>"); return; }
                String question = String.join(" ", java.util.Arrays.copyOfRange(args, 2, lastNum));
                int hours = Integer.parseInt(args[lastNum]);
                player.sendMessage(referendumManager.startReferendum(nation, resident, type, question, hours));
            }
            case "vote" -> {
                if (args.length < 3) {
                    player.sendMessage("§cUsage: /referendum vote <id> <yes|no>");
                    return;
                }
                boolean support = args[2].equalsIgnoreCase("yes") || args[2].equalsIgnoreCase("aye");
                player.sendMessage(referendumManager.voteReferendum(player, nation, args[1], support));
            }
            case "conclude" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /referendum conclude <id>");
                    return;
                }
                player.sendMessage(referendumManager.concludeReferendum(nation, resident, args[1]));
            }
            case "status" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /referendum status <id>");
                    return;
                }
                player.sendMessage(referendumManager.referendumStatus(nation, args[1]));
            }
            case "list" -> {
                List<String> active = referendumManager.listActiveReferendums(nation);
                player.sendMessage(active.isEmpty()
                        ? "§eNo active referendums in " + nation.getName() + "."
                        : "§6Active referendums: §e" + String.join("; ", active));
            }
            default -> player.sendMessage("§cUnknown referendum action.");
        }
    }

    private void handleMartialLawCommand(Player player, Resident resident, String[] args) {
        Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cYou must belong to a nation."); return; }
        if (args.length == 0) {
            player.sendMessage("§6=== Martial Law Commands ===");
            player.sendMessage("§e/martiallaw declare <hours> §7- Declare martial law (King only)");
            player.sendMessage("§e/martiallaw lift §7- Lift martial law (King only)");
            player.sendMessage("§e/martiallaw status §7- View martial law status");
            return;
        }
        switch (args[0].toLowerCase(java.util.Locale.ROOT)) {
            case "declare" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /martiallaw declare <hours>");
                    return;
                }
                try {
                    player.sendMessage(martialLawManager.declareMartialLaw(nation, resident, Integer.parseInt(args[1])));
                } catch (NumberFormatException e) { player.sendMessage("§cInvalid hours."); }
            }
            case "lift" -> player.sendMessage(martialLawManager.liftMartialLaw(nation, resident));
            case "status" -> player.sendMessage(martialLawManager.martialLawStatus(nation));
            default -> player.sendMessage("§cUnknown martial law action.");
        }
    }

    private void handleTradeCommand(Player player, Resident resident, String[] args) {
        Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cYou must belong to a nation."); return; }
        if (args.length == 0) {
            player.sendMessage("§6=== Trade Route Commands ===");
            player.sendMessage("§e/trade establish <nation> <route-id> <volume> §7- Establish a trade route (King only)");
            player.sendMessage("§e/trade remove <nation> <route-id> §7- Remove a trade route (King only)");
            player.sendMessage("§e/trade list §7- List your nation's trade routes");
            return;
        }
        switch (args[0].toLowerCase(java.util.Locale.ROOT)) {
            case "establish" -> {
                if (!resident.isKing() || args.length < 4) {
                    player.sendMessage("§cUsage: /trade establish <nation> <route-id> <volume> (King only)");
                    return;
                }
                Nation target = TownyAPI.getInstance().getNation(args[1]);
                if (target == null || target.equals(nation)) { player.sendMessage("§cInvalid target nation."); return; }
                try {
                    double volume = Double.parseDouble(args[3]);
                    player.sendMessage(tradeRouteManager.establishTradeRoute(nation, target, args[2], volume));
                } catch (NumberFormatException e) { player.sendMessage("§cInvalid volume."); }
            }
            case "remove" -> {
                if (!resident.isKing() || args.length < 3) {
                    player.sendMessage("§cUsage: /trade remove <nation> <route-id> (King only)");
                    return;
                }
                Nation target = TownyAPI.getInstance().getNation(args[1]);
                if (target == null) { player.sendMessage("§cInvalid nation."); return; }
                player.sendMessage(tradeRouteManager.removeTradeRoute(nation, target, args[2]));
            }
            case "list" -> {
                List<String> routes = tradeRouteManager.listTradeRoutes(nation);
                player.sendMessage(routes.isEmpty()
                        ? "§eNo trade routes for " + nation.getName() + "."
                        : "§6Trade routes: §e" + String.join("; ", routes));
            }
            default -> player.sendMessage("§cUnknown trade action.");
        }
    }

    private void handleConquestCommand(Player player, Resident resident, String[] args) {
        Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cYou must belong to a nation."); return; }
        if (args.length == 0) {
            player.sendMessage("§6=== Conquest Commands ===");
            player.sendMessage("§e/conquest occupy <nation> §7- Occupy a rival nation (King only)");
            player.sendMessage("§e/conquest liberate <nation> §7- Liberate an occupied nation (King only)");
            player.sendMessage("§e/conquest status <nation> §7- View occupation status");
            return;
        }
        switch (args[0].toLowerCase(java.util.Locale.ROOT)) {
            case "occupy" -> {
                if (!resident.isKing() || args.length < 2) {
                    player.sendMessage("§cUsage: /conquest occupy <nation> (King only)");
                    return;
                }
                Nation target = TownyAPI.getInstance().getNation(args[1]);
                if (target == null || target.equals(nation)) { player.sendMessage("§cInvalid target nation."); return; }
                player.sendMessage(conquestManager.occupyNation(nation, target, resident));
            }
            case "liberate" -> {
                if (!resident.isKing() || args.length < 2) {
                    player.sendMessage("§cUsage: /conquest liberate <nation> (King only)");
                    return;
                }
                Nation target = TownyAPI.getInstance().getNation(args[1]);
                if (target == null) { player.sendMessage("§cInvalid target nation."); return; }
                player.sendMessage(conquestManager.liberateNation(nation, target, resident));
            }
            case "status" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /conquest status <nation>");
                    return;
                }
                Nation target = TownyAPI.getInstance().getNation(args[1]);
                if (target == null) { player.sendMessage("§cInvalid nation."); return; }
                player.sendMessage(conquestManager.occupationStatus(target));
            }
            default -> player.sendMessage("§cUnknown conquest action.");
        }
    }

    private void handleTownblockCommand(Player player, Resident resident, String[] args) {
        if (args.length == 0) {
            player.sendMessage("§6=== Townblock Commands ===");
            player.sendMessage("§e/townblock zone <RESIDENTIAL|COMMERCIAL|INDUSTRIAL|AGRICULTURAL|GOVERNMENT>");
            player.sendMessage("§e/townblock sell <price> | buy");
            player.sendMessage("§e/townblock rent <player> <price> <days>");
            player.sendMessage("§e/townblock info");
            player.sendMessage("§e/townblock improve <PAVED_ROAD|STREET_LIGHTING|FENCING|DRAINAGE>");
            return;
        }
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "zone" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /townblock zone <RESIDENTIAL|COMMERCIAL|INDUSTRIAL|AGRICULTURAL|GOVERNMENT>");
                    return;
                }
                String result = plotManager.zonePlot(player, args[1]);
                if (result != null) player.sendMessage(result);
            }
            case "sell" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /townblock sell <price>");
                    return;
                }
                try {
                    double price = Double.parseDouble(args[1]);
                    String result = plotManager.sellPlot(player, price);
                    if (result != null) player.sendMessage(result);
                } catch (NumberFormatException e) { player.sendMessage("§cInvalid price."); }
            }
            case "buy" -> {
                String result = plotManager.buyPlot(player);
                if (result != null) player.sendMessage(result);
            }
            case "rent" -> {
                if (args.length < 4) {
                    player.sendMessage("§cUsage: /townblock rent <player> <price> <days>");
                    return;
                }
                Resident tenant = TownyAPI.getInstance().getResident(args[1]);
                if (tenant == null) { player.sendMessage("§cUnknown resident."); return; }
                try {
                    double price = Double.parseDouble(args[2]);
                    long days = Long.parseLong(args[3]);
                    String result = plotManager.rentPlot(player, tenant.getUUID(), price, days);
                    if (result != null) player.sendMessage(result);
                } catch (NumberFormatException e) { player.sendMessage("§cInvalid number."); }
            }
            case "info" -> {
                String result = plotManager.plotInfo(player);
                if (result != null) player.sendMessage(result);
            }
            case "improve" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /townblock improve <PAVED_ROAD|STREET_LIGHTING|FENCING|DRAINAGE>");
                    return;
                }
                String result = plotManager.addImprovement(player, args[1]);
                if (result != null) player.sendMessage(result);
            }
            default -> player.sendMessage("§cUnknown townblock action.");
        }
    }

    private void handleWarCommand(Player player, Resident resident, String[] args) {
        Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cYou must belong to a nation."); return; }
        if (args.length == 0) {
            player.sendMessage("§6=== War Commands ===");
            player.sendMessage("§e/war declare <nation> §7- Declare war (King only)");
            player.sendMessage("§e/war end <nation> §7- End a war (King only)");
            player.sendMessage("§e/war status §7- View war status");
            return;
        }
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "declare" -> {
                if (!resident.isKing() || args.length < 2) {
                    player.sendMessage("§cUsage: /war declare <nation> (King only)");
                    return;
                }
                Nation target = TownyAPI.getInstance().getNation(args[1]);
                if (target == null || target.equals(nation)) { player.sendMessage("§cInvalid target nation."); return; }
                String result = warManager.declareWar(nation, target, resident);
                if (result != null) player.sendMessage(result);
            }
            case "end" -> {
                if (!resident.isKing() || args.length < 2) {
                    player.sendMessage("§cUsage: /war end <nation> (King only)");
                    return;
                }
                Nation target = TownyAPI.getInstance().getNation(args[1]);
                if (target == null) { player.sendMessage("§cInvalid nation."); return; }
                String result = warManager.endWar(nation, target, resident);
                if (result != null) player.sendMessage(result);
            }
            case "status" -> {
                String result = warManager.warStatus(nation);
                if (result != null) player.sendMessage(result);
            }
            default -> player.sendMessage("§cUnknown war action.");
        }
    }

    private void handleSeasonCommand(Player player, Resident resident, String[] args) {
        if (args.length == 0) {
            player.sendMessage(seasonManager.seasonStatus());
            return;
        }
        if (!player.hasPermission("townypolitics.admin")) {
            player.sendMessage("§cYou lack permission (townypolitics.admin).");
            return;
        }
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "status" -> player.sendMessage(seasonManager.seasonStatus());
            case "advance" -> seasonManager.advanceSeason();
            case "set" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /season set <SPRING|SUMMER|AUTUMN|WINTER>");
                    return;
                }
                String season = args[1].toUpperCase(java.util.Locale.ROOT);
                if (!seasonManager.SEASONS.contains(season)) {
                    player.sendMessage("§cValid seasons: §e" + String.join(", ", seasonManager.SEASONS));
                    return;
                }
                dataManager.setCurrentSeason(season);
                dataManager.setSeasonStartTime(System.currentTimeMillis());
                chronicleManager.logEvent("World", "Season set to " + season + " by " + player.getName());
                player.sendMessage("§aSeason set to §e" + seasonManager.getSeasonDisplayName(season) + "§a.");
            }
            default -> player.sendMessage("§cUsage: /season [status|advance|set <season>]");
        }
    }

    private void handleEventCommand(Player player, Resident resident, String[] args) {
        if (args.length == 0) {
            player.sendMessage(globalEventManager.eventStatus());
            return;
        }
        if (!player.hasPermission("townypolitics.admin")) {
            player.sendMessage("§cYou lack permission (townypolitics.admin).");
            return;
        }
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "status" -> player.sendMessage(globalEventManager.eventStatus());
            case "start" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /event start <PLAGUE|FAMINE|GOLDEN_AGE|GREAT_DEPRESSION|METEOR_STRIKE> [hours]");
                    return;
                }
                String event = args[1].toUpperCase(java.util.Locale.ROOT);
                long hours = (args.length >= 3) ? parseHours(args[2]) : 24;
                player.sendMessage(globalEventManager.startEvent(event, hours));
            }
            case "end" -> player.sendMessage(globalEventManager.endEvent());
            default -> player.sendMessage("§cUsage: /event [status|start <event> [hours]|end]");
        }
    }

    private long parseHours(String s) {
        try {
            long h = Long.parseLong(s);
            return h < 1 ? 1 : h > 720 ? 720 : h;
        } catch (NumberFormatException e) {
            return 24;
        }
    }

    private void handleWonderCommand(Player player, Resident resident, String[] args) {
        if (args.length == 0) {
            player.sendMessage(worldWonderManager.listWonders());
            return;
        }
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "status" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /wonder status <wonder-id>");
                    return;
                }
                player.sendMessage(worldWonderManager.wonderStatus(args[1]));
            }
            case "list" -> player.sendMessage(worldWonderManager.listWonders());
            case "contribute" -> {
                if (!resident.hasNation()) {
                    player.sendMessage("§cYou must belong to a nation."); return;
                }
                if (args.length < 3) {
                    player.sendMessage("§cUsage: /wonder contribute <wonder-id> <amount>");
                    return;
                }
                com.palmergames.bukkit.towny.object.Nation nation = resident.getNationOrNull();
                if (nation == null) { player.sendMessage("§cInvalid nation."); return; }
                try {
                    double amount = Double.parseDouble(args[2]);
                    player.sendMessage(worldWonderManager.contributeToWonder(nation, args[1], amount));
                } catch (NumberFormatException e) { player.sendMessage("§cInvalid amount."); }
            }
            default -> player.sendMessage("§cUsage: /wonder [list|status <id>|contribute <id> <amount>]");
        }
    }

    private void handleEmbassyCommand(Player player, Resident resident, String[] args) {
        if (!resident.hasNation()) {
            player.sendMessage("§cYou must belong to a nation."); return;
        }
        com.palmergames.bukkit.towny.object.Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cInvalid nation."); return; }
        if (args.length == 0) {
            player.sendMessage("§6=== Embassy Commands ===");
            player.sendMessage("§e/embassy build <nation> <name> §7- Build an embassy in another nation");
            player.sendMessage("§e/embassy close <id> §7- Close an embassy");
            player.sendMessage("§e/embassy list §7- List your nation's embassies");
            player.sendMessage("§e/embassy status <id> §7- View embassy status");
            return;
        }
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "build" -> {
                if (args.length < 3) {
                    player.sendMessage("§cUsage: /embassy build <nation> <name>");
                    return;
                }
                com.palmergames.bukkit.towny.object.Nation target = TownyAPI.getInstance().getNation(args[1]);
                if (target == null) { player.sendMessage("§cNation not found."); return; }
                String name = String.join(" ", java.util.Arrays.copyOfRange(args, 2, args.length));
                player.sendMessage(embassyManager.buildEmbassy(target, nation, name));
            }
            case "close" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /embassy close <id>");
                    return;
                }
                player.sendMessage(embassyManager.closeEmbassy(args[1], nation));
            }
            case "list" -> player.sendMessage(embassyManager.listEmbassies(nation));
            case "status" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /embassy status <id>");
                    return;
                }
                player.sendMessage(embassyManager.embassyStatus(args[1]));
            }
            default -> player.sendMessage("§cUnknown embassy action.");
        }
    }

    private void handleSpyCommand(Player player, Resident resident, String[] args) {
        if (!resident.hasNation()) {
            player.sendMessage("§cYou must belong to a nation."); return;
        }
        com.palmergames.bukkit.towny.object.Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cInvalid nation."); return; }
        if (args.length == 0) {
            player.sendMessage("§6=== Spy Commands ===");
            player.sendMessage("§e/spy recruit <name> <INITIATE|AGENT|MASTER> §7- Recruit a spy");
            player.sendMessage("§e/spy mission <spy-id> <target-nation> <INTEL|SABOTAGE|COUNTER_ESPIONAGE>");
            player.sendMessage("§e/spy retire <spy-id> §7- Retire a spy");
            player.sendMessage("§e/spy list §7- List your nation's spies");
            player.sendMessage("§e/spy status <spy-id> §7- View spy status");
            return;
        }
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "recruit" -> {
                if (args.length < 3) {
                    player.sendMessage("§cUsage: /spy recruit <name> <INITIATE|AGENT|MASTER>");
                    return;
                }
                player.sendMessage(spyManager.recruitSpy(nation, args[1], args[2]));
            }
            case "mission" -> {
                if (args.length < 4) {
                    player.sendMessage("§cUsage: /spy mission <spy-id> <target-nation> <INTEL|SABOTAGE|COUNTER_ESPIONAGE>");
                    return;
                }
                com.palmergames.bukkit.towny.object.Nation target = TownyAPI.getInstance().getNation(args[2]);
                if (target == null) { player.sendMessage("§cTarget nation not found."); return; }
                player.sendMessage(spyManager.sendMission(args[1], nation, target, args[3]));
            }
            case "retire" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /spy retire <spy-id>");
                    return;
                }
                player.sendMessage(spyManager.retireSpy(args[1], nation));
            }
            case "list" -> player.sendMessage(spyManager.listSpies(nation));
            case "status" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /spy status <spy-id>");
                    return;
                }
                player.sendMessage(spyManager.spyStatus(args[1]));
            }
            default -> player.sendMessage("§cUnknown spy action.");
        }
    }

    private void handleMarketCommand(Player player, Resident resident, String[] args) {
        if (args.length == 0) {
            player.sendMessage("§6=== Market Commands ===");
            player.sendMessage("§e/market list <item> <amount> <price> §7- List an item for sale");
            player.sendMessage("§e/market buy <listing-id> §7- Buy a listing");
            player.sendMessage("§e/market cancel <listing-id> §7- Cancel your listing");
            player.sendMessage("§e/market list §7- Browse the market");
            player.sendMessage("§e/market my §7- View your listings");
            return;
        }
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "list" -> {
                if (args.length < 4) {
                    player.sendMessage("§cUsage: /market list <item> <amount> <price>");
                    return;
                }
                try {
                    int amount = Integer.parseInt(args[2]);
                    double price = Double.parseDouble(args[3]);
                    player.sendMessage(marketManager.listItem(player, args[1], amount, price));
                } catch (NumberFormatException e) { player.sendMessage("§cInvalid amount or price."); }
            }
            case "buy" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /market buy <listing-id>");
                    return;
                }
                player.sendMessage(marketManager.buyItem(player, args[1]));
            }
            case "cancel" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /market cancel <listing-id>");
                    return;
                }
                player.sendMessage(marketManager.cancelListing(player, args[1]));
            }
            case "browse" -> player.sendMessage(marketManager.listMarket(player));
            case "my" -> player.sendMessage(marketManager.myListings(player));
            default -> player.sendMessage("§cUnknown market action.");
        }
    }

    private void handleInfrastructureCommand(Player player, Resident resident, String[] args) {
        if (!resident.hasNation()) {
            player.sendMessage("§cYou must belong to a nation."); return;
        }
        com.palmergames.bukkit.towny.object.Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cInvalid nation."); return; }
        if (args.length == 0) {
            player.sendMessage("§6=== Infrastructure Commands ===");
            player.sendMessage("§e/infrastructure build <RAILWAY|ROAD|BRIDGE> <id> <name>");
            player.sendMessage("§e/infrastructure demolish <RAILWAY|ROAD|BRIDGE> <id>");
            player.sendMessage("§e/infrastructure list §7- List your nation's infrastructure");
            player.sendMessage("§e/infrastructure status <type> <id>");
            return;
        }
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "build" -> {
                if (args.length < 4) {
                    player.sendMessage("§cUsage: /infrastructure build <RAILWAY|ROAD|BRIDGE> <id> <name>");
                    return;
                }
                String name = String.join(" ", java.util.Arrays.copyOfRange(args, 3, args.length));
                player.sendMessage(infrastructureManager.buildInfrastructure(nation, args[1], args[2], name));
            }
            case "demolish" -> {
                if (args.length < 3) {
                    player.sendMessage("§cUsage: /infrastructure demolish <RAILWAY|ROAD|BRIDGE> <id>");
                    return;
                }
                player.sendMessage(infrastructureManager.demolishInfrastructure(args[1], args[2], nation));
            }
            case "list" -> player.sendMessage(infrastructureManager.listInfrastructure(nation));
            case "status" -> {
                if (args.length < 3) {
                    player.sendMessage("§cUsage: /infrastructure status <RAILWAY|ROAD|BRIDGE> <id>");
                    return;
                }
                player.sendMessage(infrastructureManager.infrastructureStatus(args[1], args[2]));
            }
            default -> player.sendMessage("§cUnknown infrastructure action.");
        }
    }

    private void handleTransportCommand(Player player, Resident resident, String[] args) {
        if (!resident.hasNation()) {
            player.sendMessage("§cYou must belong to a nation."); return;
        }
        com.palmergames.bukkit.towny.object.Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cInvalid nation."); return; }
        if (args.length == 0) {
            player.sendMessage("§6=== Transport Commands ===");
            player.sendMessage("§e/transport build <TELEPORT_PAD|FAST_TRAVEL> <id> <name>");
            player.sendMessage("§e/transport use <teleport-pad-id>");
            player.sendMessage("§e/transport list §7- List your nation's transport");
            player.sendMessage("§e/transport status <type> <id>");
            return;
        }
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "build" -> {
                if (args.length < 4) {
                    player.sendMessage("§cUsage: /transport build <TELEPORT_PAD|FAST_TRAVEL> <id> <name>");
                    return;
                }
                String name = String.join(" ", java.util.Arrays.copyOfRange(args, 3, args.length));
                player.sendMessage(transportManager.buildTransport(nation, args[1], args[2], name, player.getLocation()));
            }
            case "use" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /transport use <teleport-pad-id>");
                    return;
                }
                player.sendMessage(transportManager.useTeleport(player, args[1]));
            }
            case "list" -> player.sendMessage(transportManager.listTransport(nation));
            case "status" -> {
                if (args.length < 3) {
                    player.sendMessage("§cUsage: /transport status <TELEPORT_PAD|FAST_TRAVEL> <id>");
                    return;
                }
                player.sendMessage(transportManager.transportStatus(args[1], args[2]));
            }
            default -> player.sendMessage("§cUnknown transport action.");
        }
    }

    private void handleCapitalCommand(Player player, Resident resident, String[] args) {
        if (!resident.hasNation()) {
            player.sendMessage("§cYou must belong to a nation."); return;
        }
        Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cInvalid nation."); return; }
        if (args.length == 0) {
            player.sendMessage("§6=== Capital Projects ===");
            player.sendMessage("§e/capital contribute <project> <amount> §7- Contribute to a project");
            player.sendMessage("§e/capital list §7- List all projects and progress");
            player.sendMessage("§e/capital status <project> §7- View project status");
            player.sendMessage("§7Projects: NATIONAL_BANK, WAR_ACADEMY, GRAND_BAZAAR, MONUMENT, INTELLIGENCE_BUREAU");
            return;
        }
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "contribute" -> {
                if (args.length < 3) {
                    player.sendMessage("§cUsage: /capital contribute <project> <amount>");
                    return;
                }
                try {
                    double amount = Double.parseDouble(args[2]);
                    player.sendMessage(capitalProjectManager.contributeToProject(nation, args[1], amount));
                } catch (NumberFormatException e) { player.sendMessage("§cInvalid amount."); }
            }
            case "list" -> player.sendMessage(capitalProjectManager.listProjects(nation));
            case "status" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /capital status <project>");
                    return;
                }
                player.sendMessage(capitalProjectManager.projectStatus(nation.getUUID().toString(), args[1]));
            }
            default -> player.sendMessage("§cUnknown capital action.");
        }
    }

    private void handleAllianceCommand(Player player, Resident resident, String[] args) {
        if (!resident.hasNation()) {
            player.sendMessage("§cYou must belong to a nation."); return;
        }
        Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cInvalid nation."); return; }
        if (args.length == 0) {
            player.sendMessage("§6=== Alliances ===");
            player.sendMessage("§e/alliance create <name> §7- Found an alliance (§e$25,000§7)");
            player.sendMessage("§e/alliance invite <nation> §7- Invite a nation to your alliance");
            player.sendMessage("§e/alliance accept <alliance-id> §7- Accept an alliance invite");
            player.sendMessage("§e/alliance leave §7- Leave your alliance");
            player.sendMessage("§e/alliance dissolve §7- Dissolve your alliance (founder only)");
            player.sendMessage("§e/alliance kick <nation> §7- Kick a member (founder only)");
            player.sendMessage("§e/alliance list §7- List all alliances");
            player.sendMessage("§e/alliance status <id> §7- View alliance status");
            player.sendMessage("§e/alliance my §7- View your alliance");
            return;
        }
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "create" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /alliance create <name>");
                    return;
                }
                String name = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));
                player.sendMessage(allianceManager.createAlliance(nation, name));
            }
            case "invite" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /alliance invite <nation>");
                    return;
                }
                // Find the alliance this nation belongs to
                List<String> alliances = dataManager.getAlliancesForNation(nation.getUUID().toString());
                if (alliances.isEmpty()) {
                    player.sendMessage("§cYou are not in an alliance."); return;
                }
                String allianceId = alliances.get(0);
                Nation target = TownyAPI.getInstance().getNation(args[1]);
                if (target == null) { player.sendMessage("§cNation not found."); return; }
                player.sendMessage(allianceManager.inviteToAlliance(allianceId, nation, target));
            }
            case "accept" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /alliance accept <alliance-id>");
                    return;
                }
                player.sendMessage(allianceManager.joinAlliance(args[1], nation));
            }
            case "leave" -> {
                List<String> alliances = dataManager.getAlliancesForNation(nation.getUUID().toString());
                if (alliances.isEmpty()) {
                    player.sendMessage("§cYou are not in an alliance."); return;
                }
                player.sendMessage(allianceManager.leaveAlliance(alliances.get(0), nation));
            }
            case "dissolve" -> {
                List<String> alliances = dataManager.getAlliancesForNation(nation.getUUID().toString());
                if (alliances.isEmpty()) {
                    player.sendMessage("§cYou are not in an alliance."); return;
                }
                player.sendMessage(allianceManager.dissolveAlliance(alliances.get(0), nation));
            }
            case "kick" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /alliance kick <nation>");
                    return;
                }
                List<String> alliances = dataManager.getAlliancesForNation(nation.getUUID().toString());
                if (alliances.isEmpty()) {
                    player.sendMessage("§cYou are not in an alliance."); return;
                }
                player.sendMessage(allianceManager.kickFromAlliance(alliances.get(0), nation, args[1]));
            }
            case "list" -> player.sendMessage(allianceManager.listAlliances());
            case "status" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /alliance status <id>");
                    return;
                }
                player.sendMessage(allianceManager.allianceStatus(args[1]));
            }
            case "my" -> player.sendMessage(allianceManager.myAlliance(nation));
            default -> player.sendMessage("§cUnknown alliance action.");
        }
    }

    private void handleDraftCommand(Player player, Resident resident, String[] args) {
        if (!resident.hasNation()) {
            player.sendMessage("§cYou must belong to a nation."); return;
        }
        Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cInvalid nation."); return; }
        if (args.length == 0) {
            player.sendMessage("§6=== Conscription / Draft ===");
            player.sendMessage("§e/draft mobilize <count> §7- Mobilize conscripts (max " + ConscriptionManager.MAX_CONSCRIPTS_PER_NATION + ")");
            player.sendMessage("§e/draft demobilize §7- End mobilization");
            player.sendMessage("§e/draft status §7- View conscription status");
            return;
        }
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "mobilize" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /draft mobilize <count>");
                    return;
                }
                try {
                    int count = Integer.parseInt(args[1]);
                    player.sendMessage(conscriptionManager.mobilize(nation, count));
                } catch (NumberFormatException e) { player.sendMessage("§cInvalid count."); }
            }
            case "demobilize" -> player.sendMessage(conscriptionManager.demobilize(nation));
            case "status" -> player.sendMessage(conscriptionManager.conscriptionStatus(nation));
            default -> player.sendMessage("§cUnknown draft action.");
        }
    }

    private void handleCustomsCommand(Player player, Resident resident, String[] args) {
        if (!resident.hasNation()) {
            player.sendMessage("§cYou must belong to a nation."); return;
        }
        Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cInvalid nation."); return; }
        if (args.length == 0) {
            player.sendMessage("§6=== Customs Tariffs ===");
            player.sendMessage("§e/customs set <nation> <rate> §7- Set tariff on a nation (0-" + CustomsManager.MAX_TARIFF_RATE + "%)");
            player.sendMessage("§e/customs remove <nation> §7- Remove tariff on a nation");
            player.sendMessage("§e/customs global <rate> §7- Set global tariff on all imports");
            player.sendMessage("§e/customs global remove §7- Remove global tariff");
            player.sendMessage("§e/customs list §7- List all tariffs");
            player.sendMessage("§e/customs status <nation> §7- View tariff on a nation");
            return;
        }
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "set" -> {
                if (args.length < 3) {
                    player.sendMessage("§cUsage: /customs set <nation> <rate>");
                    return;
                }
                try {
                    double rate = Double.parseDouble(args[2]);
                    player.sendMessage(customsManager.setTariff(nation, args[1], rate));
                } catch (NumberFormatException e) { player.sendMessage("§cInvalid rate."); }
            }
            case "remove" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /customs remove <nation>");
                    return;
                }
                player.sendMessage(customsManager.removeTariff(nation, args[1]));
            }
            case "global" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /customs global <rate|remove>");
                    return;
                }
                if (args[1].equalsIgnoreCase("remove")) {
                    player.sendMessage(customsManager.removeGlobalTariff(nation));
                } else {
                    try {
                        double rate = Double.parseDouble(args[1]);
                        player.sendMessage(customsManager.setGlobalTariff(nation, rate));
                    } catch (NumberFormatException e) { player.sendMessage("§cInvalid rate."); }
                }
            }
            case "list" -> player.sendMessage(customsManager.listTariffs(nation));
            case "status" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /customs status <nation>");
                    return;
                }
                player.sendMessage(customsManager.tariffStatus(nation, args[1]));
            }
            default -> player.sendMessage("§cUnknown customs action.");
        }
    }

    private void handleTradeBlocCommand(Player player, Resident resident, String[] args) {
        if (!resident.hasNation()) {
            player.sendMessage("§cYou must belong to a nation."); return;
        }
        Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cInvalid nation."); return; }
        if (args.length == 0) {
            player.sendMessage("§6=== Trade Blocs ===");
            player.sendMessage("§e/tradebloc create <name> §7- Found a trade bloc (§e$50,000§7)");
            player.sendMessage("§e/tradebloc invite <nation> §7- Invite a nation to your trade bloc");
            player.sendMessage("§e/tradebloc accept <bloc-id> §7- Accept a trade bloc invite");
            player.sendMessage("§e/tradebloc leave §7- Leave your trade bloc");
            player.sendMessage("§e/tradebloc dissolve §7- Dissolve your trade bloc (founder only)");
            player.sendMessage("§e/tradebloc kick <nation> §7- Kick a member (founder only)");
            player.sendMessage("§e/tradebloc list §7- List all trade blocs");
            player.sendMessage("§e/tradebloc status <id> §7- View trade bloc status");
            player.sendMessage("§e/tradebloc my §7- View your trade bloc");
            return;
        }
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "create" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /tradebloc create <name>");
                    return;
                }
                String name = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));
                player.sendMessage(tradeBlocManager.createTradeBloc(nation, name));
            }
            case "invite" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /tradebloc invite <nation>");
                    return;
                }
                List<String> blocs = dataManager.getTradeBlocsForNation(nation.getUUID().toString());
                if (blocs.isEmpty()) {
                    player.sendMessage("§cYou are not in a trade bloc."); return;
                }
                String blocId = blocs.get(0);
                Nation target = TownyAPI.getInstance().getNation(args[1]);
                if (target == null) { player.sendMessage("§cNation not found."); return; }
                player.sendMessage(tradeBlocManager.inviteToTradeBloc(blocId, nation, target));
            }
            case "accept" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /tradebloc accept <bloc-id>");
                    return;
                }
                player.sendMessage(tradeBlocManager.joinTradeBloc(args[1], nation));
            }
            case "leave" -> {
                List<String> blocs = dataManager.getTradeBlocsForNation(nation.getUUID().toString());
                if (blocs.isEmpty()) {
                    player.sendMessage("§cYou are not in a trade bloc."); return;
                }
                player.sendMessage(tradeBlocManager.leaveTradeBloc(blocs.get(0), nation));
            }
            case "dissolve" -> {
                List<String> blocs = dataManager.getTradeBlocsForNation(nation.getUUID().toString());
                if (blocs.isEmpty()) {
                    player.sendMessage("§cYou are not in a trade bloc."); return;
                }
                player.sendMessage(tradeBlocManager.dissolveTradeBloc(blocs.get(0), nation));
            }
            case "kick" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /tradebloc kick <nation>");
                    return;
                }
                List<String> blocs = dataManager.getTradeBlocsForNation(nation.getUUID().toString());
                if (blocs.isEmpty()) {
                    player.sendMessage("§cYou are not in a trade bloc."); return;
                }
                player.sendMessage(tradeBlocManager.kickFromTradeBloc(blocs.get(0), nation, args[1]));
            }
            case "list" -> player.sendMessage(tradeBlocManager.listTradeBlocs());
            case "status" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /tradebloc status <id>");
                    return;
                }
                player.sendMessage(tradeBlocManager.tradeBlocStatus(args[1]));
            }
            case "my" -> player.sendMessage(tradeBlocManager.myTradeBloc(nation));
            default -> player.sendMessage("§cUnknown trade bloc action.");
        }
    }

    private void handlePropagandaCommand(Player player, Resident resident, String[] args) {
        if (!resident.hasNation()) {
            player.sendMessage("§cYou must belong to a nation."); return;
        }
        Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cInvalid nation."); return; }
        if (!resident.isKing()) {
            player.sendMessage("§cOnly the nation leader can use propaganda."); return;
        }
        if (args.length == 0) {
            player.sendMessage("§6=== Propaganda ===");
            player.sendMessage("§e/propaganda launch <target-nation> <type> §7- Launch a propaganda campaign");
            player.sendMessage("§e/propaganda counter <campaign-id> §7- Counter an active propaganda campaign");
            player.sendMessage("§e/propaganda list §7- List your nation's propaganda campaigns");
            player.sendMessage("§e/propaganda status <campaign-id> §7- View campaign status");
            return;
        }
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "launch" -> {
                if (args.length < 3) {
                    player.sendMessage("§cUsage: /propaganda launch <target-nation> <type>");
                    player.sendMessage("§7Types: BOOST_STABILITY, REDUCE_STABILITY, INTERFERE_ELECTION");
                    return;
                }
                Nation target = TownyAPI.getInstance().getNation(args[1]);
                if (target == null) { player.sendMessage("§cTarget nation not found."); return; }
                String type = args[2].toUpperCase(java.util.Locale.ROOT);
                player.sendMessage(propagandaManager.launchCampaign(nation, type, args[1]));
            }
            case "counter" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /propaganda counter <campaign-id>");
                    return;
                }
                player.sendMessage(propagandaManager.counterPropaganda(nation, args[1]));
            }
            case "list" -> player.sendMessage(propagandaManager.listPropaganda(nation));
            case "status" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /propaganda status <campaign-id>");
                    return;
                }
                player.sendMessage(propagandaManager.propagandaStatus(args[1]));
            }
            default -> player.sendMessage("§cUnknown propaganda action.");
        }
    }

    private void handleInvestigateCommand(Player player, Resident resident, String[] args) {
        if (!resident.hasNation()) {
            player.sendMessage("§cYou must belong to a nation."); return;
        }
        Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cInvalid nation."); return; }
        if (!resident.isKing()) {
            player.sendMessage("§cOnly the nation leader can investigate scandals."); return;
        }
        if (args.length == 0) {
            player.sendMessage("§6=== Investigations ===");
            player.sendMessage("§e/investigate <target-nation> <type> §7- Investigate a nation for a scandal");
            player.sendMessage("§e/investigate expose <scandal-id> §7- Expose an active scandal");
            player.sendMessage("§e/investigate suppress <scandal-id> §7- Suppress a scandal targeting your nation");
            player.sendMessage("§e/investigate list §7- List scandals your nation uncovered");
            player.sendMessage("§e/investigate status <scandal-id> §7- View scandal status");
            player.sendMessage("§7Types: CORRUPTION, ELECTION_FRAUD, EMBEZZLEMENT, ABUSE_OF_POWER");
            return;
        }
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "expose" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /investigate expose <scandal-id>");
                    return;
                }
                player.sendMessage(scandalManager.exposeScandal(nation, args[1]));
            }
            case "suppress" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /investigate suppress <scandal-id>");
                    return;
                }
                player.sendMessage(scandalManager.suppressScandal(nation, args[1]));
            }
            case "list" -> player.sendMessage(scandalManager.listScandals(nation));
            case "status" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /investigate status <scandal-id>");
                    return;
                }
                player.sendMessage(scandalManager.scandalStatus(args[1]));
            }
            default -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /investigate <target-nation> <type>");
                    player.sendMessage("§7Types: CORRUPTION, ELECTION_FRAUD, EMBEZZLEMENT, ABUSE_OF_POWER");
                    return;
                }
                Nation target = TownyAPI.getInstance().getNation(args[0]);
                if (target == null) { player.sendMessage("§cTarget nation not found."); return; }
                player.sendMessage(scandalManager.investigate(nation, args[0], args[1]));
            }
        }
    }

    private void handleZoningCommand(Player player, Resident resident, String[] args) {
        if (!resident.hasNation()) {
            player.sendMessage("§cYou must belong to a nation."); return;
        }
        Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cInvalid nation."); return; }
        var town = resident.getTownOrNull();
        if (town == null) { player.sendMessage("§cYou must belong to a town."); return; }
        if (!resident.isMayor()) {
            player.sendMessage("§cOnly the town mayor can set zoning laws."); return;
        }
        if (args.length == 0) {
            player.sendMessage("§6=== Zoning Laws ===");
            player.sendMessage("§e/zonelaws set <zone-type> <restriction> <value> §7- Set a zoning law");
            player.sendMessage("§e/zonelaws remove <zone-type> §7- Remove a zoning law");
            player.sendMessage("§e/zonelaws list §7- List your town's zoning laws");
            player.sendMessage("§e/zonelaws get <zone-type> <restriction> §7- View a zoning value");
            player.sendMessage("§7Zone Types: RESIDENTIAL, COMMERCIAL, INDUSTRIAL, AGRICULTURAL, GOVERNMENT");
            player.sendMessage("§7Restrictions: BUILD_MATERIAL, PLOT_USAGE, MAX_HEIGHT, MIN_LOT_SIZE");
            return;
        }
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "set" -> {
                if (args.length < 4) {
                    player.sendMessage("§cUsage: /zonelaws set <zone-type> <restriction> <value>");
                    return;
                }
                player.sendMessage(zoningManager.setZoningLaw(
                        town.getUUID().toString(), args[1], args[2], args[3]));
            }
            case "remove" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /zonelaws remove <zone-type>");
                    return;
                }
                player.sendMessage(zoningManager.removeZoningLaw(town.getUUID().toString(), args[1]));
            }
            case "list" -> player.sendMessage(zoningManager.listZoningLaws(town.getUUID().toString()));
            case "get" -> {
                if (args.length < 3) {
                    player.sendMessage("§cUsage: /zonelaws get <zone-type> <restriction>");
                    return;
                }
                player.sendMessage(zoningManager.getZoningLaw(town.getUUID().toString(), args[1], args[2]));
            }
            default -> player.sendMessage("§cUnknown zoning action.");
        }
    }

    private void handleExileCommand(Player player, Resident resident, String[] args) {
        if (!resident.hasNation()) {
            player.sendMessage("§cYou must belong to a nation."); return;
        }
        Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cInvalid nation."); return; }
        if (!resident.isKing()) {
            player.sendMessage("§cOnly the nation leader can exile players."); return;
        }
        if (args.length == 0) {
            player.sendMessage("§6=== Exile & Defection ===");
            player.sendMessage("§e/exile <player> <days> §7- Exile a player from your nation");
            player.sendMessage("§e/exile unexile <player> §7- Unexile a player");
            player.sendMessage("§e/exile status <player> §7- Check a player's exile status");
            player.sendMessage("§e/defect <nation> §7- Attempt to defect to another nation");
            return;
        }
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "unexile" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /exile unexile <player>");
                    return;
                }
                player.sendMessage(exileManager.unexilePlayer(nation, args[1]));
            }
            case "status" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /exile status <player>");
                    return;
                }
                player.sendMessage(exileManager.exileStatus(args[1]));
            }
            default -> {
                if (args.length == 1) {
                    // /defect <nation> invoked via exile alias
                    Nation target = TownyAPI.getInstance().getNation(args[0]);
                    if (target == null) { player.sendMessage("§cNation not found."); return; }
                    player.sendMessage(exileManager.defectPlayer(player, target));
                    return;
                }
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /exile <player> <days>");
                    return;
                }
                int days;
                try {
                    days = Integer.parseInt(args[1]);
                } catch (NumberFormatException e) {
                    player.sendMessage("§cDays must be a number."); return;
                }
                player.sendMessage(exileManager.exilePlayer(nation, args[0], days));
            }
        }
    }

    private void handleHolidayCommand(Player player, Resident resident, String[] args) {
        if (!resident.hasNation()) {
            player.sendMessage("§cYou must belong to a nation."); return;
        }
        Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cInvalid nation."); return; }
        if (!resident.isKing()) {
            player.sendMessage("§cOnly the nation leader can declare holidays."); return;
        }
        if (args.length == 0) {
            player.sendMessage("§6=== Holidays ===");
            player.sendMessage("§e/holiday declare <type> §7- Declare a national holiday");
            player.sendMessage("§e/holiday end §7- End your nation's active holiday");
            player.sendMessage("§e/holiday status §7- View your holiday status");
            player.sendMessage("§e/holiday list §7- List your holiday history");
            player.sendMessage("§7Types: STABILITY_BOOST, UPKEEP_REDUCTION, CELEBRATION");
            return;
        }
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "declare" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /holiday declare <type>");
                    player.sendMessage("§7Types: STABILITY_BOOST, UPKEEP_REDUCTION, CELEBRATION");
                    return;
                }
                player.sendMessage(holidayManager.declareHoliday(nation, args[1]));
            }
            case "end" -> player.sendMessage(holidayManager.endHoliday(nation));
            case "status" -> player.sendMessage(holidayManager.holidayStatus(nation));
            case "list" -> player.sendMessage(holidayManager.listHolidays(nation));
            default -> player.sendMessage("§cUnknown holiday action.");
        }
    }

    private void handleMonumentCommand(Player player, Resident resident, String[] args) {
        if (!resident.hasNation()) {
            player.sendMessage("§cYou must belong to a nation."); return;
        }
        Nation nation = resident.getNationOrNull();
        if (nation == null) { player.sendMessage("§cInvalid nation."); return; }
        if (!resident.isKing()) {
            player.sendMessage("§cOnly the nation leader can manage monuments."); return;
        }
        if (args.length == 0) {
            player.sendMessage("§6=== National Monuments ===");
            player.sendMessage("§e/monument build <type> <location> §7- Build a national monument");
            player.sendMessage("§e/monument remove <type> §7- Demolish a monument");
            player.sendMessage("§e/monument list §7- List your nation's monuments");
            player.sendMessage("§e/monument info <type> §7- View monument details");
            player.sendMessage("§7Types: STATUE_OF_LIBERTY, WAR_MEMORIAL, GRAND_UNIVERSITY,");
            player.sendMessage("§7       CENTRAL_BANK, SUPREME_COURT, OLYMPIC_STADIUM,");
            player.sendMessage("§7       INTERNATIONAL_AIRPORT, SPACE_PORT");
            return;
        }
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "build" -> {
                if (args.length < 3) {
                    player.sendMessage("§cUsage: /monument build <type> <location>");
                    return;
                }
                String type = args[1].toUpperCase(java.util.Locale.ROOT);
                String location = String.join(" ", java.util.Arrays.copyOfRange(args, 2, args.length));
                player.sendMessage(plugin.getNationalMonumentManager().startMonument(nation, type, location));
            }
            case "remove" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /monument remove <type>");
                    return;
                }
                player.sendMessage(plugin.getNationalMonumentManager().removeMonument(nation, args[1]));
            }
            case "list" -> player.sendMessage(plugin.getNationalMonumentManager().listMonuments(nation));
            case "info" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /monument info <type>");
                    return;
                }
                player.sendMessage(plugin.getNationalMonumentManager().monumentInfo(nation, args[1]));
            }
            default -> player.sendMessage("§cUnknown monument action.");
        }
    }

    private void handleIdeologyEventCommand(Player player, Resident resident, String[] args) {
        if (!player.hasPermission("townypolitics.admin")) {
            player.sendMessage("§cYou lack permission (townypolitics.admin).");
            return;
        }
        if (args.length == 0) {
            player.sendMessage("§6=== Ideology Events ===");
            player.sendMessage("§e/ideologyevent trigger <type> §7- Trigger an ideology-scaled global event");
            player.sendMessage("§7Types: LEFT_REVOLUTION, CENTRAL_REFORMS, RIGHT_MILITARIZATION,");
            player.sendMessage("§7       GLOBAL_DEPRESSION, TECHNOLOGICAL_BOOM, CULTURAL_RENAISSANCE");
            return;
        }
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        if (sub.equals("trigger")) {
            if (args.length < 2) {
                player.sendMessage("§cUsage: /ideologyevent trigger <type>");
                return;
            }
            player.sendMessage(plugin.getIdeologyEventManager().triggerIdeologyEvent(args[1]));
        } else {
            player.sendMessage("§cUnknown action. Use: trigger");
        }
    }
}
