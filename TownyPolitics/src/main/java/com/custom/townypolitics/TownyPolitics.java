package com.custom.townypolitics;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public class TownyPolitics extends JavaPlugin {

    private DataManager dataManager;
    private GuiManager guiManager;
    private ElectionManager electionManager;
    private VassalManager vassalManager;
    private StabilityManager stabilityManager;
    private LawManager lawManager;
    private ProvinceManager provinceManager;
    private TreatyManager treatyManager;
    private SubPlotManager subPlotManager;
    private ChronicleManager chronicleManager;
    private CongressManager congressManager;
    private PoliticalManager politicalManager;
    private AnnouncementManager announcementManager;
    private ReferendumManager referendumManager;
    private MartialLawManager martialLawManager;
    private TradeRouteManager tradeRouteManager;
    private ConquestManager conquestManager;
    private PlotManager plotManager;
    private TownManager townManager;
    private WarManager warManager;
    private SeasonManager seasonManager;
    private GlobalEventManager globalEventManager;
    private WorldWonderManager worldWonderManager;
    private EmbassyManager embassyManager;
    private SpyManager spyManager;
    private MarketManager marketManager;
    private InfrastructureManager infrastructureManager;
    private TransportManager transportManager;
    private CapitalProjectManager capitalProjectManager;
    private AllianceManager allianceManager;
    private ConscriptionManager conscriptionManager;
    private CustomsManager customsManager;
    private TradeBlocManager tradeBlocManager;
    private PropagandaManager propagandaManager;
    private ScandalManager scandalManager;
    private ZoningManager zoningManager;
    private ExileManager exileManager;
    private HolidayManager holidayManager;
    private DiscordBridge discordBridge;
    private MapBridge mapBridge;
    private AdminDashboard adminDashboard;
    private NationalMonumentManager nationalMonumentManager;
    private IdeologyEventManager ideologyEventManager;
    private SiegeWarBridge siegeWarBridge;
    private NotificationManager notificationManager;
    private EconomyHookManager economyHookManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        List<String> configErrors = ConfigurationValidator.validate(getConfig());
        if (!configErrors.isEmpty()) {
            configErrors.forEach(error -> getLogger().severe("Invalid configuration: " + error));
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        if (!new java.io.File(getDataFolder(), "messages.yml").exists()) {
            saveResource("messages.yml", false);
        }

        this.dataManager = new DataManager(this);
        for (String error : dataManager.validateData()) {
            getLogger().warning("Invalid data.yml: " + error);
        }
        this.guiManager = new GuiManager(this, dataManager);
        this.lawManager = new LawManager(this, dataManager);
        this.vassalManager = new VassalManager(this, dataManager);
        this.stabilityManager = new StabilityManager(this, dataManager);
        this.provinceManager = new ProvinceManager(this, dataManager);
        this.subPlotManager = new SubPlotManager(this, dataManager);
        this.discordBridge = new DiscordBridge(this, dataManager);
        this.chronicleManager = new ChronicleManager(this, dataManager, discordBridge);
        this.treatyManager = new TreatyManager(this, dataManager, chronicleManager);
        this.congressManager = new CongressManager(this, dataManager, chronicleManager);
        this.politicalManager = new PoliticalManager(this, dataManager, chronicleManager);
        this.electionManager = new ElectionManager(this, dataManager, lawManager, chronicleManager, politicalManager);
        this.announcementManager = new AnnouncementManager(this, dataManager);
        this.referendumManager = new ReferendumManager(this, dataManager, chronicleManager);
        this.martialLawManager = new MartialLawManager(this, dataManager, chronicleManager);
        this.tradeRouteManager = new TradeRouteManager(this, dataManager, chronicleManager);
        this.conquestManager = new ConquestManager(this, dataManager, chronicleManager,
                new CivilWarManager(this, dataManager, stabilityManager, chronicleManager));
        this.plotManager = new PlotManager(this, dataManager, chronicleManager);
        this.townManager = new TownManager(this, dataManager, chronicleManager);
        this.warManager = new WarManager(this, dataManager, chronicleManager);

        this.seasonManager = new SeasonManager(this, dataManager, chronicleManager);
        this.globalEventManager = new GlobalEventManager(this, dataManager, chronicleManager, seasonManager);
        this.worldWonderManager = new WorldWonderManager(this, dataManager, chronicleManager);
        this.worldWonderManager.initializeWonders();

        this.embassyManager = new EmbassyManager(this, dataManager, chronicleManager);
        this.spyManager = new SpyManager(this, dataManager, chronicleManager);
        this.marketManager = new MarketManager(this, dataManager, chronicleManager);
        this.infrastructureManager = new InfrastructureManager(this, dataManager, chronicleManager);
        this.transportManager = new TransportManager(this, dataManager, chronicleManager);

        this.capitalProjectManager = new CapitalProjectManager(this, dataManager, chronicleManager);
        this.allianceManager = new AllianceManager(this, dataManager, chronicleManager);

        this.conscriptionManager = new ConscriptionManager(this, dataManager, chronicleManager);
        this.customsManager = new CustomsManager(this, dataManager, chronicleManager);
        this.tradeBlocManager = new TradeBlocManager(this, dataManager, chronicleManager);

        this.propagandaManager = new PropagandaManager(this, dataManager, chronicleManager);
        this.scandalManager = new ScandalManager(this, dataManager, chronicleManager, spyManager);
        this.zoningManager = new ZoningManager(this, dataManager, chronicleManager);
        this.exileManager = new ExileManager(this, dataManager, chronicleManager);
        this.holidayManager = new HolidayManager(this, dataManager, chronicleManager);

        this.mapBridge = new MapBridge(this, dataManager, provinceManager, tradeRouteManager);

        this.adminDashboard = new AdminDashboard(this, dataManager, stabilityManager, electionManager,
                warManager, provinceManager, scandalManager, propagandaManager,
                holidayManager, exileManager, congressManager);

        this.nationalMonumentManager = new NationalMonumentManager(this, dataManager, chronicleManager);

        this.ideologyEventManager = new IdeologyEventManager(this, dataManager, chronicleManager, globalEventManager, stabilityManager);

        this.siegeWarBridge = new SiegeWarBridge(this, dataManager, stabilityManager, chronicleManager);

        this.notificationManager = new NotificationManager(this, dataManager, chronicleManager);

        this.economyHookManager = new EconomyHookManager(this, dataManager, customsManager);

        this.mapBridge = new MapBridge(this, dataManager, provinceManager, tradeRouteManager);

        CommandManager cmdManager = new CommandManager(
                this, dataManager, guiManager, electionManager, vassalManager,
                stabilityManager, lawManager, provinceManager, treatyManager,
                subPlotManager, chronicleManager, congressManager, politicalManager,
                referendumManager, martialLawManager, tradeRouteManager, conquestManager,
                plotManager, townManager, warManager,
                seasonManager, globalEventManager, worldWonderManager,
                embassyManager, spyManager, marketManager,
                infrastructureManager, transportManager,
                capitalProjectManager, allianceManager,
                conscriptionManager, customsManager, tradeBlocManager,
                propagandaManager, scandalManager, zoningManager, exileManager,
                holidayManager, mapBridge
        );
        PoliticsTabCompleter tabCompleter = new PoliticsTabCompleter(dataManager);

        List<String> commands = List.of(
                "townrules", "nationrules", "ideology", "nationvote", "electionterm",
                "vassal", "embargo", "stability", "province", "treaty", "laws",
                "subplot", "chronicle", "congress", "politics", "townypolitics",
                "referendum", "martiallaw", "trade", "conquest", "townblock", "war",
                "season", "event", "wonder",
                "embassy", "spy", "market", "infrastructure", "transport",
                "capital", "alliance",
                "draft", "customs", "tradebloc",
                "propaganda", "investigate", "zonelaws", "exile", "holiday", "monument", "ideologyevent", "ievent"
        );
        for (String name : commands) {
            PluginCommand cmd = getCommand(name);
            if (cmd != null) {
                cmd.setExecutor(cmdManager);
                cmd.setTabCompleter(tabCompleter);
            }
        }

        getServer().getPluginManager().registerEvents(
                new PoliticsListener(this, dataManager, guiManager, stabilityManager,
                        lawManager, provinceManager, treatyManager, subPlotManager,
                        chronicleManager, congressManager), this);
        getServer().getPluginManager().registerEvents(
                new CivilWarManager(this, dataManager, stabilityManager, chronicleManager), this);

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new PoliticsExpansion(this, dataManager, stabilityManager, congressManager,
                    propagandaManager, scandalManager, zoningManager, exileManager,
                    holidayManager, discordBridge).register();
            getLogger().info("Hooked into PlaceholderAPI successfully!");
        }

        // Tick elections, tributes, laws, treaties, province taxes, rents & World Congress every 1 minute (1200 ticks)
        getServer().getScheduler().runTaskTimer(this, () -> {
            electionManager.tickElections();
            vassalManager.tickVassalTributes();
            lawManager.tickLaws();
            treatyManager.tickTreaties();
            provinceManager.tickProvinceTaxes();
            subPlotManager.tickSubPlotRents();
            congressManager.tickCongress();
            announcementManager.tickAnnouncements();
            referendumManager.tickReferendums();
            martialLawManager.tickMartialLaw();
            tradeRouteManager.tickTradeRoutes();
            conquestManager.tickOccupation();
            plotManager.tickPlotRents();
            plotManager.tickPlotDecay();
            warManager.tickWar();
            seasonManager.tickSeason();
            globalEventManager.tickEvents();
        }, 200L, 1200L);

        getLogger().info("TownyPolitics v1.11.0 enabled successfully!");
    }

    @Override
    public void onDisable() {
        if (dataManager != null) {
            dataManager.saveData();
        }
    }

    public ChronicleManager getChronicleManager() { return chronicleManager; }
    public DataManager getDataManager() { return dataManager; }
    public ProvinceManager getProvinceManager() { return provinceManager; }
    public PoliticalManager getPoliticalManager() { return politicalManager; }
    public ElectionManager getElectionManager() { return electionManager; }
    public StabilityManager getStabilityManager() { return stabilityManager; }
    public LawManager getLawManager() { return lawManager; }
    public VassalManager getVassalManager() { return vassalManager; }
    public TreatyManager getTreatyManager() { return treatyManager; }
    public SubPlotManager getSubPlotManager() { return subPlotManager; }
    public CongressManager getCongressManager() { return congressManager; }
    public AnnouncementManager getAnnouncementManager() { return announcementManager; }
    public ReferendumManager getReferendumManager() { return referendumManager; }
    public MartialLawManager getMartialLawManager() { return martialLawManager; }
    public TradeRouteManager getTradeRouteManager() { return tradeRouteManager; }
    public ConquestManager getConquestManager() { return conquestManager; }
    public PlotManager getPlotManager() { return plotManager; }
    public TownManager getTownManager() { return townManager; }
    public WarManager getWarManager() { return warManager; }
    public SeasonManager getSeasonManager() { return seasonManager; }
    public GlobalEventManager getGlobalEventManager() { return globalEventManager; }
    public WorldWonderManager getWorldWonderManager() { return worldWonderManager; }
    public EmbassyManager getEmbassyManager() { return embassyManager; }
    public SpyManager getSpyManager() { return spyManager; }
    public MarketManager getMarketManager() { return marketManager; }
    public InfrastructureManager getInfrastructureManager() { return infrastructureManager; }
    public TransportManager getTransportManager() { return transportManager; }
    public CapitalProjectManager getCapitalProjectManager() { return capitalProjectManager; }
    public AllianceManager getAllianceManager() { return allianceManager; }
    public ConscriptionManager getConscriptionManager() { return conscriptionManager; }
    public CustomsManager getCustomsManager() { return customsManager; }
    public TradeBlocManager getTradeBlocManager() { return tradeBlocManager; }
    public PropagandaManager getPropagandaManager() { return propagandaManager; }
    public ScandalManager getScandalManager() { return scandalManager; }
    public ZoningManager getZoningManager() { return zoningManager; }
    public ExileManager getExileManager() { return exileManager; }
    public HolidayManager getHolidayManager() { return holidayManager; }
    public DiscordBridge getDiscordBridge() { return discordBridge; }
    public MapBridge getMapBridge() { return mapBridge; }
    public AdminDashboard getAdminDashboard() { return adminDashboard; }
    public NationalMonumentManager getNationalMonumentManager() { return nationalMonumentManager; }
    public IdeologyEventManager getIdeologyEventManager() { return ideologyEventManager; }
    public SiegeWarBridge getSiegeWarBridge() { return siegeWarBridge; }
    public NotificationManager getNotificationManager() { return notificationManager; }
    public EconomyHookManager getEconomyHookManager() { return economyHookManager; }
}
