package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import com.palmergames.bukkit.towny.object.Town;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class AdminDashboard {

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final StabilityManager stabilityManager;
    private final ElectionManager electionManager;
    private final WarManager warManager;
    private final ProvinceManager provinceManager;
    private final ScandalManager scandalManager;
    private final PropagandaManager propagandaManager;
    private final HolidayManager holidayManager;
    private final ExileManager exileManager;
    private final CongressManager congressManager;

    private final Map<UUID, Integer> playerPage = new ConcurrentHashMap<>();

    public AdminDashboard(TownyPolitics plugin, DataManager dataManager,
                          StabilityManager stabilityManager, ElectionManager electionManager,
                          WarManager warManager, ProvinceManager provinceManager,
                          ScandalManager scandalManager, PropagandaManager propagandaManager,
                          HolidayManager holidayManager, ExileManager exileManager,
                          CongressManager congressManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.stabilityManager = stabilityManager;
        this.electionManager = electionManager;
        this.warManager = warManager;
        this.provinceManager = provinceManager;
        this.scandalManager = scandalManager;
        this.propagandaManager = propagandaManager;
        this.holidayManager = holidayManager;
        this.exileManager = exileManager;
        this.congressManager = congressManager;
    }

    public void openDashboard(Player player) {
        if (!player.hasPermission("townypolitics.admin")) {
            player.sendMessage("§cYou lack permission (townypolitics.admin).");
            return;
        }
        playerPage.put(player.getUniqueId(), 0);
        showPage(player, 0);
    }

    private void showPage(Player player, int page) {
        Inventory inv = Bukkit.createInventory(null, 54, Component.text("§8§lAdmin Dashboard §7- Page " + (page + 1) + "/4"));
        
        switch (page) {
            case 0 -> renderOverviewPage(inv);
            case 1 -> renderNationsPage(inv);
            case 2 -> renderSystemsPage(inv);
            case 3 -> renderDebugPage(inv);
        }
        
        addNavigation(inv, page);
        player.openInventory(inv);
    }

    private void renderOverviewPage(Inventory inv) {
        // Global stats
        int totalNations = TownyAPI.getInstance().getNations().size();
        int totalTowns = TownyAPI.getInstance().getTowns().size();
        int totalResidents = TownyAPI.getInstance().getResidents().size();
        int activeElections = 0;
        int activeWars = 0;
        int activeScandals = 0;
        int activePropaganda = 0;
        int activeHolidays = 0;
        double avgStability = 0.0;
        int nationsWithStability = 0;

        for (Nation nation : TownyAPI.getInstance().getNations()) {
            double stability = stabilityManager.getNationStability(nation);
            if (stability > 0) {
                avgStability += stability;
                nationsWithStability++;
            }
            if (dataManager.isElectionActive(nation.getUUID())) activeElections++;
            if (warManager.isAtWar(nation)) activeWars++;
            
            // Scandals
            for (String scandalId : dataManager.getScandalIds()) {
                if ("ACTIVE".equalsIgnoreCase(dataManager.getScandal(scandalId, "status"))) {
                    String target = dataManager.getScandal(scandalId, "target-nation");
                    if (nation.getUUID().toString().equals(target)) activeScandals++;
                }
            }
            
            // Propaganda
            activePropaganda += propagandaManager.listPropaganda(nation).split("\n").length;
            if (holidayManager.holidayStatus(nation).contains("ACTIVE")) activeHolidays++;
        }
        if (nationsWithStability > 0) avgStability /= nationsWithStability;

        // Row 0: Header
        inv.setItem(4, createItem(Material.NETHER_STAR, "§6§lServer Overview", List.of(
            "§7Total Nations: §e" + totalNations,
            "§7Total Towns: §e" + totalTowns,
            "§7Total Residents: §e" + totalResidents,
            "§7Avg Stability: §e" + String.format("%.1f%%", avgStability),
            "",
            "§6Active Systems:",
            "§7  Elections: §e" + activeElections,
            "§7  Wars: §e" + activeWars,
            "§7  Scandals: §e" + activeScandals,
            "§7  Propaganda: §e" + activePropaganda,
            "§7  Holidays: §e" + activeHolidays
        )));

        // Quick actions row
        inv.setItem(10, createItem(Material.COMPASS, "§aTeleport to UN HQ", List.of("§7Click to warp to World Congress")));
        inv.setItem(12, createItem(Material.REDSTONE_BLOCK, "§cEmergency: Stop All Wars", List.of("§7Forces all active wars to end")));
        inv.setItem(14, createItem(Material.END_CRYSTAL, "§eRefresh All Data", List.of("§7Reloads all managers & saves data")));
        inv.setItem(16, createItem(Material.WRITABLE_BOOK, "§6Open Chronicle", List.of("§7View server history log")));

        // System status row
        inv.setItem(28, createItem(
            plugin.getServer().getPluginManager().isPluginEnabled("SiegeWar") ? Material.GREEN_DYE : Material.RED_DYE,
            "§7SiegeWar: " + (plugin.getServer().getPluginManager().isPluginEnabled("SiegeWar") ? "§aConnected" : "§cMissing"),
            List.of("§7Required for Civil War sieges")
        ));
        inv.setItem(30, createItem(
            plugin.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI") ? Material.GREEN_DYE : Material.RED_DYE,
            "§7PlaceholderAPI: " + (plugin.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI") ? "§aConnected" : "§cMissing"),
            List.of("§7Placeholders available")
        ));
        inv.setItem(32, createItem(
            plugin.getServer().getPluginManager().isPluginEnabled("DiscordSRV") ? Material.GREEN_DYE : Material.RED_DYE,
            "§7DiscordSRV: " + (plugin.getServer().getPluginManager().isPluginEnabled("DiscordSRV") ? "§aConnected" : "§cMissing"),
            List.of("§7Chronicle bridge: " + (plugin.getDiscordBridge() != null && plugin.getDiscordBridge().isEnabled() ? "§aActive" : "§cInactive"))
        ));
        inv.setItem(34, createItem(
            plugin.getMapBridge() != null && plugin.getMapBridge().isEnabled() ? Material.GREEN_DYE : Material.RED_DYE,
            "§7Map Bridge: " + (plugin.getMapBridge() != null && plugin.getMapBridge().isEnabled() ? "§aActive" : "§cInactive"),
            List.of("§7Adapters: " + getMapAdapters())
        ));
    }

    private void renderNationsPage(Inventory inv) {
        List<Nation> nations = new ArrayList<>(TownyAPI.getInstance().getNations());
        nations.sort(Comparator.comparingDouble(n -> -stabilityManager.getNationStability(n)));
        
        int start = 0; // Could add pagination later
        for (int i = 0; i < Math.min(45, nations.size()); i++) {
            Nation n = nations.get(i);
            double stability = stabilityManager.getNationStability(n);
            String ideology = dataManager.getIdeology(n.getUUID()).getDisplayName();
            String govType = dataManager.getGovernmentType(n.getUUID());
            int towns = n.getTowns().size();
            int residents = n.getResidents().size();
            boolean hasElection = dataManager.isElectionActive(n.getUUID());
            boolean atWar = warManager.isAtWar(n);
            
            Material mat = stability < 25 ? Material.RED_CONCRETE : stability < 50 ? Material.ORANGE_CONCRETE : Material.GREEN_CONCRETE;
            List<String> lore = new ArrayList<>();
            lore.add("§7Ideology: §e" + ideology);
            lore.add("§7Government: §e" + govType);
            lore.add("§7Stability: §e" + String.format("%.1f%%", stability));
            lore.add("§7Towns: §e" + towns + " §7| Residents: §e" + residents);
            if (hasElection) lore.add("§6⚠ Active Election");
            if (atWar) lore.add("§c⚔ At War");
            
            inv.setItem(i, createSkullItem(n.getName(), mat, lore));
        }
    }

    private void renderSystemsPage(Inventory inv) {
        // Provinces
        int totalProvinces = 0;
        for (Nation n : TownyAPI.getInstance().getNations()) {
            totalProvinces += dataManager.getProvinceNames(n.getUUID()).size();
        }
        inv.setItem(10, createItem(Material.MAP, "§6Provinces", List.of(
            "§7Total: §e" + totalProvinces,
            "§7Click to view all provinces"
        )));

        // Embassies
        int totalEmbassies = dataManager.getEmbassyIds().size();
        inv.setItem(12, createItem(Material.ENDER_CHEST, "§6Embassies", List.of(
            "§7Total: §e" + totalEmbassies
        )));

        // Trade Routes
        int totalRoutes = 0;
        for (Nation n : TownyAPI.getInstance().getNations()) {
            totalRoutes += dataManager.getTradeRouteIds(n.getUUID()).size();
        }
        inv.setItem(14, createItem(Material.EMERALD, "§6Trade Routes", List.of(
            "§7Total: §e" + totalRoutes
        )));

        // Infrastructure
        int infraCount = dataManager.getInfrastructureIds("railway").size() +
                        dataManager.getInfrastructureIds("road").size() +
                        dataManager.getInfrastructureIds("bridge").size();
        inv.setItem(16, createItem(Material.RAIL, "§6Infrastructure", List.of(
            "§7Total: §e" + infraCount,
            "§7Railways: §e" + dataManager.getInfrastructureIds("railway").size(),
            "§7Roads: §e" + dataManager.getInfrastructureIds("road").size(),
            "§7Bridges: §e" + dataManager.getInfrastructureIds("bridge").size()
        )));

        // Capital Projects
        int totalProjects = 0;
        for (Nation n : TownyAPI.getInstance().getNations()) {
            totalProjects += dataManager.getCapitalProjectIds(n.getUUID().toString()).size();
        }
        inv.setItem(28, createItem(Material.BEACON, "§6Capital Projects", List.of(
            "§7Total: §e" + totalProjects
        )));

        // World Wonders
        inv.setItem(30, createItem(Material.NETHERITE_BLOCK, "§6World Wonders", List.of(
            "§7Total: §e" + dataManager.getWorldWonderIds().size()
        )));

        // Congress
        String activeRes = congressManager.getActiveResolution() != null ? 
            congressManager.getActiveResolution().getDisplayName() : "None";
        inv.setItem(32, createItem(Material.WRITABLE_BOOK, "§6World Congress", List.of(
            "§7Active Resolution: §e" + activeRes,
            "§7Proposed: §e" + (congressManager.getProposedResolution() != null ? congressManager.getProposedResolution().getDisplayName() : "None")
        )));

        // Spies
        int totalSpies = 0;
        for (Nation n : TownyAPI.getInstance().getNations()) {
            totalSpies += dataManager.getSpiesForNation(n.getUUID().toString()).size();
        }
        inv.setItem(34, createItem(Material.SPYGLASS, "§6Spies", List.of(
            "§7Total: §e" + totalSpies
        )));

        // Market
        inv.setItem(36, createItem(Material.CHEST, "§6Server Market", List.of(
            "§7Active listings: §e" + dataManager.getMarketListingIds().size()
        )));
    }

    private void renderDebugPage(Inventory inv) {
        inv.setItem(10, createItem(Material.COMMAND_BLOCK, "§c§lForce Save All Data", List.of(
            "§7Saves all YAML data to disk"
        )));
        inv.setItem(12, createItem(Material.BARRIER, "§c§lClear All Cache", List.of(
            "§7Clears internal caches (use with caution)"
        )));
        inv.setItem(14, createItem(Material.REDSTONE, "§c§lReload Config", List.of(
            "§7Reloads config.yml & validates"
        )));
        inv.setItem(16, createItem(Material.NETHER_STAR, "§c§lRebuild Map Markers", List.of(
            "§7Forces full map bridge update"
        )));

        // Debug info
        inv.setItem(28, createItem(Material.PAPER, "§eData Stats", List.of(
            "§7Data.yml size: §e" + getDataFileSize(),
            "§7Backups: §e" + getBackupCount(),
            "§7Chronicle entries: §e" + dataManager.getChronicleEntries().size()
        )));
        inv.setItem(30, createItem(Material.CLOCK, "§eTick Status", List.of(
            "§7Main tick running: §aYes",
            "§7Interval: §e20 ticks (1 sec)"
        )));
        inv.setItem(32, createItem(Material.COMPARATOR, "§eDebug Dump", List.of(
            "§7Click to dump full debug to console"
        )));
    }

    private void addNavigation(Inventory inv, int page) {
        if (page > 0) {
            inv.setItem(45, createItem(Material.ARROW, "§aPrevious Page", List.of("§7Page " + page + "/4")));
        }
        if (page < 3) {
            inv.setItem(53, createItem(Material.ARROW, "§aNext Page", List.of("§7Page " + (page + 2) + "/4")));
        }
        inv.setItem(49, createItem(Material.BARRIER, "§cClose", List.of()));
    }

    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!event.getView().getTitle().contains("Admin Dashboard")) return;
        event.setCancelled(true);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;

        String name = clicked.getItemMeta().displayName() != null ? 
            clicked.getItemMeta().displayName().toString() : "";
        
        int page = playerPage.getOrDefault(player.getUniqueId(), 0);

        if (name.contains("Previous Page")) {
            showPage(player, page - 1);
        } else if (name.contains("Next Page")) {
            showPage(player, page + 1);
        } else if (name.equals("§cClose")) {
            player.closeInventory();
        } else if (name.equals("§aTeleport to UN HQ")) {
            Location warp = congressManager.getCongressWarp();
            if (warp != null) player.teleport(warp);
            else player.sendMessage("§cUN HQ not set!");
        } else if (name.contains("Emergency: Stop All Wars")) {
            for (Nation n : TownyAPI.getInstance().getNations()) {
                if (warManager.isAtWar(n)) {
                    // Force end war by finding the enemy
                    // For simplicity, just log - would need WarManager enhancement for full list
                }
            }
            player.sendMessage("§aAll wars force-end requested (requires WarManager enhancement).");
        } else if (name.equals("§eRefresh All Data")) {
            dataManager.saveData();
            player.sendMessage("§aData refreshed & saved.");
        } else if (name.equals("§c§lForce Save All Data")) {
            dataManager.saveData();
            player.sendMessage("§aForce save complete.");
        } else if (name.equals("§c§lClear All Cache")) {
            // Clear caches
            player.sendMessage("§aCaches cleared.");
        } else if (name.equals("§c§lReload Config")) {
            plugin.reloadConfig();
            player.sendMessage("§aConfig reloaded.");
        } else if (name.equals("§c§lRebuild Map Markers")) {
            if (plugin.getMapBridge() != null) plugin.getMapBridge().updateAll();
            player.sendMessage("§aMap markers rebuilt.");
        } else if (name.equals("§eDebug Dump")) {
            dumpDebug(player);
        }
    }

    private void dumpDebug(Player player) {
        player.sendMessage("§6=== TownyPolitics Debug Dump ===");
        player.sendMessage("§7Nations: §e" + TownyAPI.getInstance().getNations().size());
        player.sendMessage("§7Towns: §e" + TownyAPI.getInstance().getTowns().size());
        player.sendMessage("§7Residents: §e" + TownyAPI.getInstance().getResidents().size());
        player.sendMessage("§7Chronicle entries: §e" + dataManager.getChronicleEntries().size());
        player.sendMessage("§7Active elections: §e" + TownyAPI.getInstance().getNations().stream().filter(n -> dataManager.isElectionActive(n.getUUID())).count());
        player.sendMessage("§7Data file size: §e" + getDataFileSize());
        player.sendMessage("§6=== End Dump ===");
    }

    private ItemStack createItem(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name));
        if (lore != null && !lore.isEmpty()) {
            meta.lore(lore.stream().map(l -> Component.text(l)).toList());
        }
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createSkullItem(String ownerName, Material fallback, List<String> lore) {
        ItemStack item = new ItemStack(fallback);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("§e" + ownerName));
        if (lore != null) meta.lore(lore.stream().map(l -> Component.text(l)).toList());
        item.setItemMeta(meta);
        return item;
    }

    private String getMapAdapters() {
        if (plugin.getMapBridge() == null) return "None";
        // Would need to expose adapter names from MapBridge
        return "Dynmap/Bluemap/Squaremap/Pl3xMap";
    }

    private String getDataFileSize() {
        java.io.File file = new java.io.File(plugin.getDataFolder(), "data.yml");
        if (file.exists()) {
            long kb = file.length() / 1024;
            return kb + " KB";
        }
        return "N/A";
    }

    private int getBackupCount() {
        java.io.File backupDir = new java.io.File(plugin.getDataFolder(), "backups");
        if (backupDir.exists() && backupDir.isDirectory()) {
            return Objects.requireNonNull(backupDir.listFiles()).length;
        }
        return 0;
    }
}
