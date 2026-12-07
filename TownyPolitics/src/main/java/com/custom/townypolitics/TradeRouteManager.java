package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;

import java.util.*;
import java.util.stream.Collectors;

public class TradeRouteManager {

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;

    public TradeRouteManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    public String establishTradeRoute(Nation nationA, Nation nationB, String routeId, double volume) {
        if (nationA.equals(nationB)) return "§cCannot establish a trade route with yourself.";
        if (dataManager.isEmbargoedBy(nationA.getUUID(), nationB.getUUID())
                || dataManager.isEmbargoedBy(nationB.getUUID(), nationA.getUUID())) {
            return "§cCannot trade with an embargoed nation.";
        }
        if (volume < 1 || volume > 1000) return "§cTrade volume must be between 1 and 1000.";
        if (routeId == null || routeId.isBlank()) return "§cInvalid route ID.";

        List<String> existing = dataManager.getTradeRouteIds(nationA.getUUID());
        if (existing.stream().anyMatch(id -> id.startsWith(nationA.getUUID() + "_" + nationB.getUUID() + ":")
                || id.startsWith(nationB.getUUID() + "_" + nationA.getUUID() + ":"))) {
            return "§cA trade route already exists between these nations.";
        }

        String key = nationA.getUUID() + "_" + nationB.getUUID();
        dataManager.saveTradeRoute(nationA.getUUID(), nationB.getUUID(), routeId, volume, System.currentTimeMillis());
        chronicleManager.logEvent("Trade", "Trade route §e" + routeId + " §aestablished between "
                + nationA.getName() + " and " + nationB.getName() + " (volume " + volume + ").");
        return "§aTrade route §e" + routeId + " §aestablished between §b" + nationA.getName()
                + " §aand §b" + nationB.getName() + " §a(volume §e" + volume + "§a).";
    }

    public String removeTradeRoute(Nation nationA, Nation nationB, String routeId) {
        String key1 = nationA.getUUID() + "_" + nationB.getUUID();
        String key2 = nationB.getUUID() + "_" + nationA.getUUID();
        dataManager.removeTradeRoute(nationA.getUUID(), nationB.getUUID(), routeId);
        dataManager.removeTradeRoute(nationB.getUUID(), nationA.getUUID(), routeId);
        chronicleManager.logEvent("Trade", "Trade route §e" + routeId + " §aremoved between "
                + nationA.getName() + " and " + nationB.getName() + ".");
        return "§aTrade route §e" + routeId + " §aremoved.";
    }

    public List<String> listTradeRoutes(Nation nation) {
        List<String> routes = new ArrayList<>();
        for (String id : dataManager.getTradeRouteIds(nation.getUUID())) {
            String[] parts = id.split(":");
            String key = parts[0];
            String routeId = parts[1];
            String[] nationIds = key.split("_");
            UUID a = UUID.fromString(nationIds[0]);
            UUID b = UUID.fromString(nationIds[1]);
            Nation other = a.equals(nation.getUUID())
                    ? TownyAPI.getInstance().getNation(b) : TownyAPI.getInstance().getNation(a);
            double volume = dataManager.getTradeRouteVolume(a, b, routeId);
            routes.add("§e" + routeId + " §7→ §b" + (other != null ? other.getName() : "Unknown")
                    + " §7(volume §f" + volume + "§7)");
        }
        return routes;
    }

    public void tickTradeRoutes() {
        long now = System.currentTimeMillis();
        long dayMs = 86400000L;

        for (Nation nation : TownyAPI.getInstance().getNations()) {
            for (String id : dataManager.getTradeRouteIds(nation.getUUID())) {
                String[] parts = id.split(":");
                String key = parts[0];
                String routeId = parts[1];
                String[] nationIds = key.split("_");
                UUID a = UUID.fromString(nationIds[0]);
                UUID b = UUID.fromString(nationIds[1]);
                long lastTick = dataManager.getTradeRouteLastTick(a, b, routeId);
                if (now - lastTick < dayMs) continue;

                double volume = dataManager.getTradeRouteVolume(a, b, routeId);
                double tariffA = dataManager.getTariffRate(a);
                double tariffB = dataManager.getTariffRate(b);

                dataManager.setTradeRouteLastTick(a, b, routeId, now);

                if (tariffA > 0) {
                    double fee = volume * (tariffA / 100.0);
                    Nation nationA = TownyAPI.getInstance().getNation(a);
                    if (nationA != null && nationA.getAccount() != null) {
                        nationA.getAccount().deposit(fee, "Trade route tariff from " + routeId);
                    }
                }
                if (tariffB > 0) {
                    double fee = volume * (tariffB / 100.0);
                    Nation nationB = TownyAPI.getInstance().getNation(b);
                    if (nationB != null && nationB.getAccount() != null) {
                        nationB.getAccount().deposit(fee, "Trade route tariff from " + routeId);
                    }
                }
            }
        }
    }
}
