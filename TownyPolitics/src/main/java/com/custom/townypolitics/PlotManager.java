package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.exceptions.NotRegisteredException;
import com.palmergames.bukkit.towny.object.Resident;
import com.palmergames.bukkit.towny.object.Town;
import com.palmergames.bukkit.towny.object.TownBlock;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class PlotManager {

    public static final List<String> PLOT_ZONES = List.of("RESIDENTIAL", "COMMERCIAL", "INDUSTRIAL", "AGRICULTURAL", "GOVERNMENT");
    public static final List<String> PLOT_IMPROVEMENTS = List.of("PAVED_ROAD", "STREET_LIGHTING", "FENCING", "DRAINAGE");

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    public PlotManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    private String plotId(TownBlock block) {
        return block.getWorld() + ":" + block.getX() + ":" + block.getZ();
    }

    private TownBlock getBlockAt(Location loc) {
        return TownyAPI.getInstance().getTownBlock(loc);
    }

    private Town getTownSafe(TownBlock block) {
        try {
            return block.getTown();
        } catch (NotRegisteredException e) {
            return null;
        }
    }

    public String zonePlot(Player player, String zone) {
        zone = zone.toUpperCase(java.util.Locale.ROOT);
        if (!PLOT_ZONES.contains(zone)) {
            return "§cInvalid zone. Use: §e" + String.join(", ", PLOT_ZONES);
        }
        TownBlock block = getBlockAt(player.getLocation());
        if (block == null) return "§cYou are not in a claimed townblock.";
        Town town = getTownSafe(block);
        if (town == null) return "§cThis townblock belongs to no town.";
        Resident resident = TownyAPI.getInstance().getResident(player);
        if (resident == null || !town.equals(resident.getTownOrNull())) {
            return "§cYou must be a resident of this town.";
        }
        boolean isMayor = resident.isMayor() && town.equals(resident.getTownOrNull());
        Map<String, UUID> council = dataManager.getTownCouncil(town.getUUID());
        boolean isBuilder = council.containsKey("BUILDER") && council.get("BUILDER").equals(resident.getUUID());
        if (!isMayor && !isBuilder) {
            return "§cOnly the Mayor or Builder can zone this townblock.";
        }
        String pid = plotId(block);
        dataManager.setPlotZone(town.getUUID(), pid, zone);
        dataManager.addPlotAuditEntry(town.getUUID(), pid, player.getName() + " zoned plot to §e" + zone);
        chronicleManager.logEvent("Town", town.getName() + " townblock §e" + pid + " §azoned to §b" + zone + "§a by §e" + player.getName() + "§a.");
        return "§aTownblock §e" + pid + " §azoned to §b" + zone + "§a.";
    }

    public String sellPlot(Player player, double price) {
        if (price < 0) return "§cPrice cannot be negative.";
        TownBlock block = getBlockAt(player.getLocation());
        if (block == null) return "§cYou are not in a claimed townblock.";
        Town town = getTownSafe(block);
        if (town == null) return "§cThis townblock belongs to no town.";
        Resident resident = TownyAPI.getInstance().getResident(player);
        if (resident == null || !town.equals(resident.getTownOrNull())) {
            return "§cYou must be a resident of this town.";
        }
        boolean isMayor = resident.isMayor() && town.equals(resident.getTownOrNull());
        Map<String, UUID> council = dataManager.getTownCouncil(town.getUUID());
        boolean isBuilder = council.containsKey("BUILDER") && council.get("BUILDER").equals(resident.getUUID());
        if (!isMayor && !isBuilder) {
            return "§cOnly the Mayor or Builder can list this townblock for sale.";
        }
        String pid = plotId(block);
        dataManager.setPlotForSale(town.getUUID(), pid, true);
        dataManager.setPlotSalePrice(town.getUUID(), pid, price);
        dataManager.addPlotAuditEntry(town.getUUID(), pid, player.getName() + " listed plot for sale at §e$" + price);
        return "§aTownblock §e" + pid + " §alisted for sale at §e$" + String.format("%.2f", price) + "§a.";
    }

    public String buyPlot(Player player) {
        TownBlock block = getBlockAt(player.getLocation());
        if (block == null) return "§cYou are not in a claimed townblock.";
        Town town = getTownSafe(block);
        if (town == null) return "§cThis townblock belongs to no town.";
        Resident resident = TownyAPI.getInstance().getResident(player);
        if (resident == null || !town.equals(resident.getTownOrNull())) {
            return "§cYou must be a resident of this town.";
        }
        String pid = plotId(block);
        if (!dataManager.isPlotForSale(town.getUUID(), pid)) {
            return "§cThis townblock is not for sale.";
        }
        double price = dataManager.getPlotSalePrice(town.getUUID(), pid);
        double balance = resident.getAccount() != null ? resident.getAccount().getHoldingBalance() : 0.0;
        if (balance < price) {
            return "§cYou cannot afford §e$" + String.format("%.2f", price) + "§c.";
        }
        resident.getAccount().withdraw(price, "Purchase of townblock " + pid);
        // Funds go to town treasury (simplified; previous owner was town)
        dataManager.setPlotForSale(town.getUUID(), pid, false);
        dataManager.setPlotSalePrice(town.getUUID(), pid, 0.0);
        dataManager.addPlotAuditEntry(town.getUUID(), pid, player.getName() + " bought plot for §e$" + price);
        chronicleManager.logEvent("Town", town.getName() + " townblock §e" + pid + " §asold to §e" + player.getName()
                + " §afor §e$" + String.format("%.2f", price) + "§a.");
        return "§aYou purchased townblock §e" + pid + " §afor §e$" + String.format("%.2f", price) + "§a.";
    }

    public String rentPlot(Player player, UUID tenant, double price, long days) {
        if (price < 0 || days < 1) return "§cInvalid price or duration.";
        TownBlock block = getBlockAt(player.getLocation());
        if (block == null) return "§cYou are not in a claimed townblock.";
        Town town = getTownSafe(block);
        if (town == null) return "§cThis townblock belongs to no town.";
        Resident resident = TownyAPI.getInstance().getResident(player);
        if (resident == null || !town.equals(resident.getTownOrNull())) {
            return "§cYou must be a resident of this town.";
        }
        boolean isMayor = resident.isMayor() && town.equals(resident.getTownOrNull());
        Map<String, UUID> council = dataManager.getTownCouncil(town.getUUID());
        boolean isBuilder = council.containsKey("BUILDER") && council.get("BUILDER").equals(resident.getUUID());
        if (!isMayor && !isBuilder) {
            return "§cOnly the Mayor or Builder can rent this townblock.";
        }
        Resident tResident = TownyAPI.getInstance().getResident(tenant);
        if (tResident == null || !town.equals(tResident.getTownOrNull())) {
            return "§cTenant must be a resident of this town.";
        }
        String pid = plotId(block);
        dataManager.setPlotRentedTo(town.getUUID(), pid, tenant);
        dataManager.setPlotRentPrice(town.getUUID(), pid, price);
        dataManager.setPlotRentUntil(town.getUUID(), pid, System.currentTimeMillis() + days * 24 * 60 * 60 * 1000L);
        dataManager.addPlotAuditEntry(town.getUUID(), pid, player.getName() + " rented plot to §e" + tResident.getName()
                + " §afor §e$" + price + "/day §auntil " + days + " days");
        return "§aTownblock §e" + pid + " §arented to §e" + tResident.getName() + " §afor §e$" + price + "/day§a.";
    }

    public String plotInfo(Player player) {
        TownBlock block = getBlockAt(player.getLocation());
        if (block == null) return "§cYou are not in a claimed townblock.";
        Town town = getTownSafe(block);
        if (town == null) return "§cThis townblock belongs to no town.";
        String pid = plotId(block);
        String zone = dataManager.getPlotZone(town.getUUID(), pid);
        boolean forSale = dataManager.isPlotForSale(town.getUUID(), pid);
        double salePrice = dataManager.getPlotSalePrice(town.getUUID(), pid);
        UUID rentedTo = dataManager.getPlotRentedTo(town.getUUID(), pid);
        Resident tenant = rentedTo != null ? TownyAPI.getInstance().getResident(rentedTo) : null;
        long rentUntil = dataManager.getPlotRentUntil(town.getUUID(), pid);
        double rentPrice = dataManager.getPlotRentPrice(town.getUUID(), pid);
        List<String> improvements = dataManager.getPlotImprovements(town.getUUID(), pid);
        List<String> audit = dataManager.getPlotAuditLog(town.getUUID(), pid);

        List<String> lines = new ArrayList<>();
        lines.add("§6=== Townblock §e" + pid + " §6===");
        lines.add("§2Town: §f" + town.getName());
        lines.add("§2Zone: §b" + zone);
        lines.add("§2For Sale: §" + (forSale ? "a" : "c") + (forSale ? "Yes (§e$" + String.format("%.2f", salePrice) + "§" + (forSale ? "a" : "c") + ")" : "No"));
        if (rentedTo != null) {
            lines.add("§2Rented to: §f" + (tenant != null ? tenant.getName() : rentedTo.toString())
                    + " §7(§e$" + rentPrice + "/day§7, until " + (rentUntil > 0 ? rentUntil / (60 * 60 * 1000) + "h" : "N/A") + "§7)");
        }
        lines.add("§2Improvements: §f" + (improvements.isEmpty() ? "None" : String.join(", ", improvements)));
        lines.add("§2Audit (last 3):");
        int start = Math.max(0, audit.size() - 3);
        for (int i = start; i < audit.size(); i++) {
            lines.add("  §7" + audit.get(i));
        }
        player.sendMessage(String.join("\n", lines));
        return null;
    }

    public String addImprovement(Player player, String improvement) {
        improvement = improvement.toUpperCase(java.util.Locale.ROOT);
        if (!PLOT_IMPROVEMENTS.contains(improvement)) {
            return "§cInvalid improvement. Use: §e" + String.join(", ", PLOT_IMPROVEMENTS);
        }
        TownBlock block = getBlockAt(player.getLocation());
        if (block == null) return "§cYou are not in a claimed townblock.";
        Town town = getTownSafe(block);
        if (town == null) return "§cThis townblock belongs to no town.";
        Resident resident = TownyAPI.getInstance().getResident(player);
        if (resident == null || !town.equals(resident.getTownOrNull())) {
            return "§cYou must be a resident of this town.";
        }
        boolean isMayor = resident.isMayor() && town.equals(resident.getTownOrNull());
        Map<String, UUID> council = dataManager.getTownCouncil(town.getUUID());
        boolean isBuilder = council.containsKey("BUILDER") && council.get("BUILDER").equals(resident.getUUID());
        if (!isMayor && !isBuilder) {
            return "§cOnly the Mayor or Builder can add improvements.";
        }
        String pid = plotId(block);
        List<String> current = dataManager.getPlotImprovements(town.getUUID(), pid);
        if (current.contains(improvement)) {
            return "§cThis townblock already has §e" + improvement + "§c.";
        }
        dataManager.addPlotImprovement(town.getUUID(), pid, improvement);
        dataManager.addPlotAuditEntry(town.getUUID(), pid, player.getName() + " added improvement §e" + improvement);
        chronicleManager.logEvent("Town", town.getName() + " townblock §e" + pid + " §agot improvement §b" + improvement + "§a.");
        return "§aAdded §e" + improvement + " §ato townblock §e" + pid + "§a.";
    }

    public void tickPlotRents() {
        // Rent collection handled lazily; placeholder for future per-tick processing
    }

    public void tickPlotDecay() {
        // Decay handled lazily on access; placeholder for future per-tick processing
    }

    public boolean isPlotExpired(UUID townUuid, String plotId) {
        long rentUntil = dataManager.getPlotRentUntil(townUuid, plotId);
        UUID rentedTo = dataManager.getPlotRentedTo(townUuid, plotId);
        return rentedTo != null && rentUntil > 0 && System.currentTimeMillis() > rentUntil;
    }

    public void expireRent(UUID townUuid, String plotId) {
        dataManager.setPlotRentedTo(townUuid, plotId, null);
        dataManager.setPlotRentUntil(townUuid, plotId, 0L);
        dataManager.setPlotRentPrice(townUuid, plotId, 0.0);
        dataManager.addPlotAuditEntry(townUuid, plotId, "Rent expired, plot returned to owner");
    }
}
