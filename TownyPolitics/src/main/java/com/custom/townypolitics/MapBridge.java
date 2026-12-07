package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Town;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.Plugin;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class MapBridge {

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ProvinceManager provinceManager;
    private final TradeRouteManager tradeRouteManager;

    private boolean enabled;
    private boolean useDynmap;
    private boolean useBluemap;
    private boolean useSquaremap;
    private boolean usePl3xMap;

    private Plugin dynmap;
    private Plugin bluemap;
    private Plugin squaremap;
    private Plugin pl3xMap;

    private Object dynmapAPI;
    private Object bluemapAPI;
    private Object squaremapAPI;
    private Object pl3xMapAPI;

    private final Map<String, Object> dynmapMarkerSets = new ConcurrentHashMap<>();
    private final Map<String, Object> bluemapMarkerSets = new ConcurrentHashMap<>();
    private final Map<String, Object> squaremapMarkerSets = new ConcurrentHashMap<>();
    private final Map<String, Object> pl3xMapMarkerSets = new ConcurrentHashMap<>();

    public MapBridge(TownyPolitics plugin, DataManager dataManager,
                     ProvinceManager provinceManager, TradeRouteManager tradeRouteManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.provinceManager = provinceManager;
        this.tradeRouteManager = tradeRouteManager;
        loadConfig();
        if (enabled) {
            detectMapPlugins();
            if (anyProviderEnabled()) {
                Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::updateAllMarkers,
                        20L * 60, 20L * 60 * 5); // Initial delay 1min, repeat every 5min
                plugin.getLogger().info("MapBridge: Enabled with providers: " + getEnabledProviders());
            }
        }
    }

    private void loadConfig() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("map-bridge");
        if (section == null) {
            enabled = false;
            return;
        }
        enabled = section.getBoolean("enabled", false);
        useDynmap = section.getBoolean("dynmap", true);
        useBluemap = section.getBoolean("bluemap", true);
        useSquaremap = section.getBoolean("squaremap", true);
        usePl3xMap = section.getBoolean("pl3xmap", true);
    }

    private void detectMapPlugins() {
        dynmap = useDynmap ? Bukkit.getPluginManager().getPlugin("dynmap") : null;
        bluemap = useBluemap ? Bukkit.getPluginManager().getPlugin("BlueMap") : null;
        squaremap = useSquaremap ? Bukkit.getPluginManager().getPlugin("Squaremap") : null;
        pl3xMap = usePl3xMap ? Bukkit.getPluginManager().getPlugin("Pl3xMap") : null;

        if (dynmap != null && dynmap.isEnabled()) {
            try {
                dynmapAPI = dynmap.getClass().getMethod("getAPI").invoke(dynmap);
                plugin.getLogger().info("MapBridge: Dynmap API detected");
            } catch (Exception e) {
                plugin.getLogger().warning("MapBridge: Failed to get Dynmap API: " + e.getMessage());
                dynmap = null;
            }
        }
        if (bluemap != null && bluemap.isEnabled()) {
            try {
                bluemapAPI = bluemap.getClass().getMethod("getAPI").invoke(bluemap);
                plugin.getLogger().info("MapBridge: BlueMap API detected");
            } catch (Exception e) {
                plugin.getLogger().warning("MapBridge: Failed to get BlueMap API: " + e.getMessage());
                bluemap = null;
            }
        }
        if (squaremap != null && squaremap.isEnabled()) {
            try {
                squaremapAPI = squaremap.getClass().getMethod("getAPI").invoke(squaremap);
                plugin.getLogger().info("MapBridge: Squaremap API detected");
            } catch (Exception e) {
                plugin.getLogger().warning("MapBridge: Failed to get Squaremap API: " + e.getMessage());
                squaremap = null;
            }
        }
        if (pl3xMap != null && pl3xMap.isEnabled()) {
            try {
                pl3xMapAPI = pl3xMap.getClass().getMethod("getAPI").invoke(pl3xMap);
                plugin.getLogger().info("MapBridge: Pl3xMap API detected");
            } catch (Exception e) {
                plugin.getLogger().warning("MapBridge: Failed to get Pl3xMap API: " + e.getMessage());
                pl3xMap = null;
            }
        }
    }

    private boolean anyProviderEnabled() {
        return (dynmap != null) || (bluemap != null) || (squaremap != null) || (pl3xMap != null);
    }

    private String getEnabledProviders() {
        List<String> providers = new ArrayList<>();
        if (dynmap != null) providers.add("Dynmap");
        if (bluemap != null) providers.add("BlueMap");
        if (squaremap != null) providers.add("Squaremap");
        if (pl3xMap != null) providers.add("Pl3xMap");
        return String.join(", ", providers);
    }

    private void updateAllMarkers() {
        if (!enabled || !anyProviderEnabled()) return;

        try {
            updateProvinceMarkers();
            updateTradeRouteMarkers();
            updateCapitalMarkers();
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "MapBridge: Error updating markers", e);
        }
    }

    private void updateProvinceMarkers() {
        for (Nation nation : TownyAPI.getInstance().getNations()) {
            List<String> provinceNames = dataManager.getProvinceNames(nation.getUUID());
            for (String provName : provinceNames) {
                List<String> townIds = dataManager.getProvinceTownIds(nation.getUUID(), provName);
                if (townIds.isEmpty()) continue;

                String markerId = "tp_province_" + nation.getUUID() + "_" + provName;
                String label = "§6" + provName + " §7(" + nation.getName() + ")";
                
                for (String townIdStr : townIds) {
                    UUID townUuid = UUID.fromString(townIdStr);
                    Town town;
                    try {
                        town = TownyAPI.getInstance().getTown(townUuid);
                    } catch (Exception e) {
                        continue;
                    }
                    if (town == null) continue;
                    
                    double x, z;
                    String world;
                    try {
                        x = town.getSpawn().getX();
                        z = town.getSpawn().getZ();
                        world = town.getSpawn().getWorld().getName();
                    } catch (Exception e) {
                        continue;
                    }
                    
                    addMarkerToAll(markerId, label, world, x, z);
                }
            }
        }
    }

    private void updateTradeRouteMarkers() {
        for (Nation nation : TownyAPI.getInstance().getNations()) {
            List<String> routeIds = dataManager.getTradeRouteIds(nation.getUUID());
            for (String routeId : routeIds) {
                String[] parts = routeId.split(":");
                if (parts.length != 2) continue;
                
                UUID nationA = UUID.fromString(parts[0]);
                UUID nationB = UUID.fromString(parts[1]);
                
                double volume = dataManager.getTradeRouteVolume(nationA, nationB, routeId);
                if (volume <= 0) continue;
                
                Nation nA, nB;
                try {
                    nA = TownyAPI.getInstance().getNation(nationA);
                    nB = TownyAPI.getInstance().getNation(nationB);
                } catch (Exception e) {
                    continue;
                }
                if (nA == null || nB == null) continue;
                
                Town capitalA, capitalB;
                try {
                    capitalA = nA.getCapital();
                    capitalB = nB.getCapital();
                } catch (Exception e) {
                    continue;
                }
                if (capitalA == null || capitalB == null) continue;
                
                String markerId = "tp_trade_" + routeId.replace(":", "_");
                String label = "§bTrade: §e" + nA.getName() + " §7↔ §e" + nB.getName() + 
                              " §7(§a" + String.format("%.1f", volume) + "§7)";
                
                double x1, z1, x2, z2;
                String world1, world2;
                try {
                    x1 = capitalA.getSpawn().getX();
                    z1 = capitalA.getSpawn().getZ();
                    x2 = capitalB.getSpawn().getX();
                    z2 = capitalB.getSpawn().getZ();
                    world1 = capitalA.getSpawn().getWorld().getName();
                    world2 = capitalB.getSpawn().getWorld().getName();
                } catch (Exception e) {
                    continue;
                }
                
                if (!world1.equals(world2)) continue;
                
                addLineMarkerToAll(markerId, label, world1, x1, z1, x2, z2);
            }
        }
    }

    private void updateCapitalMarkers() {
        for (Nation nation : TownyAPI.getInstance().getNations()) {
            Town capital;
            try {
                capital = nation.getCapital();
            } catch (Exception e) {
                continue;
            }
            if (capital == null) continue;
            
            String markerId = "tp_capital_" + nation.getUUID();
            String label = "§c★ " + nation.getName() + " Capital";
            
            double x, z;
            String world;
            try {
                x = capital.getSpawn().getX();
                z = capital.getSpawn().getZ();
                world = capital.getSpawn().getWorld().getName();
            } catch (Exception e) {
                continue;
            }
            
            addMarkerToAll(markerId, label, world, x, z);
        }
    }

    private void addMarkerToAll(String id, String label, String world, double x, double z) {
        if (dynmap != null) addDynmapMarker(id, label, world, x, z);
        if (bluemap != null) addBluemapMarker(id, label, world, x, z);
        if (squaremap != null) addSquaremapMarker(id, label, world, x, z);
        if (pl3xMap != null) addPl3xMapMarker(id, label, world, x, z);
    }

    private void addLineMarkerToAll(String id, String label, String world, double x1, double z1, double x2, double z2) {
        if (dynmap != null) addDynmapLine(id, label, world, x1, z1, x2, z2);
        if (bluemap != null) addBluemapLine(id, label, world, x1, z1, x2, z2);
        if (squaremap != null) addSquaremapLine(id, label, world, x1, z1, x2, z2);
        if (pl3xMap != null) addPl3xMapLine(id, label, world, x1, z1, x2, z2);
    }

    // --- Dynmap ---
    private void addDynmapMarker(String id, String label, String world, double x, double z) {
        try {
            Object markerAPI = dynmapAPI.getClass().getMethod("getMarkerAPI").invoke(dynmapAPI);
            Object markerSet = dynmapMarkerSets.computeIfAbsent("TownyPolitics", k -> {
                try {
                    return markerAPI.getClass().getMethod("getMarkerSet", String.class).invoke(markerAPI, "TownyPolitics");
                } catch (Exception e) {
                    try {
                        return markerAPI.getClass().getMethod("createMarkerSet", String.class, String.class, boolean.class, boolean.class)
                                .invoke(markerAPI, "TownyPolitics", "TownyPolitics", true, false);
                    } catch (Exception ex) {
                        return null;
                    }
                }
            });
            if (markerSet == null) return;
            
            Object worldObj = markerAPI.getClass().getMethod("getWorld", String.class).invoke(markerAPI, world);
            if (worldObj == null) return;
            
            Object marker = markerSet.getClass().getMethod("createMarker", String.class, String.class, Object.class, double.class, double.class, double.class, boolean.class)
                    .invoke(markerSet, id, label, worldObj, x, 64, z, false);
            
            marker.getClass().getMethod("setMarkerIcon", String.class).invoke(marker, "townypolitics");
        } catch (Exception e) {
            // Ignore - Dynmap API may vary
        }
    }

    private void addDynmapLine(String id, String label, String world, double x1, double z1, double x2, double z2) {
        try {
            Object markerAPI = dynmapAPI.getClass().getMethod("getMarkerAPI").invoke(dynmapAPI);
            Object markerSet = dynmapMarkerSets.computeIfAbsent("TownyPolitics", k -> {
                try {
                    return markerAPI.getClass().getMethod("getMarkerSet", String.class).invoke(markerAPI, "TownyPolitics");
                } catch (Exception e) {
                    try {
                        return markerAPI.getClass().getMethod("createMarkerSet", String.class, String.class, boolean.class, boolean.class)
                                .invoke(markerAPI, "TownyPolitics", "TownyPolitics", true, false);
                    } catch (Exception ex) {
                        return null;
                    }
                }
            });
            if (markerSet == null) return;
            
            Object worldObj = markerAPI.getClass().getMethod("getWorld", String.class).invoke(markerAPI, world);
            if (worldObj == null) return;
            
            List<Object> points = new ArrayList<>();
            points.add(createDynmapPoint(markerAPI, worldObj, x1, 64, z1));
            points.add(createDynmapPoint(markerAPI, worldObj, x2, 64, z2));
            
            markerSet.getClass().getMethod("createAreaMarker", String.class, String.class, Object.class, List.class, boolean.class, boolean.class)
                    .invoke(markerSet, id, label, worldObj, points, false, false);
        } catch (Exception e) {
            // Ignore
        }
    }

    private Object createDynmapPoint(Object markerAPI, Object worldObj, double x, double y, double z) {
        try {
            return markerAPI.getClass().getMethod("createPoint", Object.class, double.class, double.class, double.class)
                    .invoke(markerAPI, worldObj, x, y, z);
        } catch (Exception e) {
            return null;
        }
    }

    // --- BlueMap ---
    private void addBluemapMarker(String id, String label, String world, double x, double z) {
        try {
            Object mapAPI = bluemapAPI.getClass().getMethod("getMapManager").invoke(bluemapAPI);
            Object worldObj = mapAPI.getClass().getMethod("getWorld", String.class).invoke(mapAPI, world);
            if (worldObj == null) return;
            
            Object markerSet = bluemapMarkerSets.computeIfAbsent("TownyPolitics", k -> {
                try {
                    return mapAPI.getClass().getMethod("getMarkerSet", String.class).invoke(mapAPI, "TownyPolitics");
                } catch (Exception e) {
                    try {
                        return mapAPI.getClass().getMethod("createMarkerSet", String.class, String.class).invoke(mapAPI, "TownyPolitics", "TownyPolitics");
                    } catch (Exception ex) {
                        return null;
                    }
                }
            });
            if (markerSet == null) return;
            
            Object marker = markerSet.getClass().getMethod("createPOIMarker", String.class, String.class, Object.class, double.class, double.class, double.class)
                    .invoke(markerSet, id, label, worldObj, x, 64, z);
            
            marker.getClass().getMethod("setIcon", String.class).invoke(marker, "townypolitics");
        } catch (Exception e) {
            // Ignore
        }
    }

    private void addBluemapLine(String id, String label, String world, double x1, double z1, double x2, double z2) {
        try {
            Object mapAPI = bluemapAPI.getClass().getMethod("getMapManager").invoke(bluemapAPI);
            Object worldObj = mapAPI.getClass().getMethod("getWorld", String.class).invoke(mapAPI, world);
            if (worldObj == null) return;
            
            Object markerSet = bluemapMarkerSets.computeIfAbsent("TownyPolitics", k -> {
                try {
                    return mapAPI.getClass().getMethod("getMarkerSet", String.class).invoke(mapAPI, "TownyPolitics");
                } catch (Exception e) {
                    try {
                        return mapAPI.getClass().getMethod("createMarkerSet", String.class, String.class).invoke(mapAPI, "TownyPolitics", "TownyPolitics");
                    } catch (Exception ex) {
                        return null;
                    }
                }
            });
            if (markerSet == null) return;
            
            List<Object> points = new ArrayList<>();
            points.add(createBluemapPoint(worldObj, x1, 64, z1));
            points.add(createBluemapPoint(worldObj, x2, 64, z2));
            
            markerSet.getClass().getMethod("createLineMarker", String.class, String.class, List.class)
                    .invoke(markerSet, id, label, points);
        } catch (Exception e) {
            // Ignore
        }
    }

    private Object createBluemapPoint(Object worldObj, double x, double y, double z) {
        try {
            Class<?> pointClass = Class.forName("de.bluecolored.bluemap.api.markers.Point");
            return pointClass.getMethod("of", double.class, double.class, double.class).invoke(null, x, y, z);
        } catch (Exception e) {
            return null;
        }
    }

    // --- Squaremap ---
    private void addSquaremapMarker(String id, String label, String world, double x, double z) {
        try {
            Object mapAPI = squaremapAPI.getClass().getMethod("getAPI").invoke(squaremapAPI);
            Object markerSet = squaremapMarkerSets.computeIfAbsent("TownyPolitics", k -> {
                try {
                    return mapAPI.getClass().getMethod("getMarkerSet", String.class).invoke(mapAPI, "TownyPolitics");
                } catch (Exception e) {
                    try {
                        return mapAPI.getClass().getMethod("createMarkerSet", String.class).invoke(mapAPI, "TownyPolitics");
                    } catch (Exception ex) {
                        return null;
                    }
                }
            });
            if (markerSet == null) return;
            
            Object worldObj = mapAPI.getClass().getMethod("getWorld", String.class).invoke(mapAPI, world);
            if (worldObj == null) return;
            
            markerSet.getClass().getMethod("createMarker", String.class, String.class, Object.class, double.class, double.class, double.class)
                    .invoke(markerSet, id, label, worldObj, x, 64, z);
        } catch (Exception e) {
            // Ignore
        }
    }

    private void addSquaremapLine(String id, String label, String world, double x1, double z1, double x2, double z2) {
        try {
            Object mapAPI = squaremapAPI.getClass().getMethod("getAPI").invoke(squaremapAPI);
            Object markerSet = squaremapMarkerSets.computeIfAbsent("TownyPolitics", k -> {
                try {
                    return mapAPI.getClass().getMethod("getMarkerSet", String.class).invoke(mapAPI, "TownyPolitics");
                } catch (Exception e) {
                    try {
                        return mapAPI.getClass().getMethod("createMarkerSet", String.class).invoke(mapAPI, "TownyPolitics");
                    } catch (Exception ex) {
                        return null;
                    }
                }
            });
            if (markerSet == null) return;
            
            Object worldObj = mapAPI.getClass().getMethod("getWorld", String.class).invoke(mapAPI, world);
            if (worldObj == null) return;
            
            List<Object> points = new ArrayList<>();
            points.add(createSquaremapPoint(worldObj, x1, 64, z1));
            points.add(createSquaremapPoint(worldObj, x2, 64, z2));
            
            markerSet.getClass().getMethod("createPolylineMarker", String.class, String.class, List.class)
                    .invoke(markerSet, id, label, points);
        } catch (Exception e) {
            // Ignore
        }
    }

    private Object createSquaremapPoint(Object worldObj, double x, double y, double z) {
        try {
            Class<?> pointClass = Class.forName("io.github.mqzen.squaremap.api.Point");
            return pointClass.getMethod("of", double.class, double.class, double.class).invoke(null, x, y, z);
        } catch (Exception e) {
            return null;
        }
    }

    // --- Pl3xMap ---
    private void addPl3xMapMarker(String id, String label, String world, double x, double z) {
        try {
            Object mapAPI = pl3xMapAPI.getClass().getMethod("getAPI").invoke(pl3xMapAPI);
            Object markerSet = pl3xMapMarkerSets.computeIfAbsent("TownyPolitics", k -> {
                try {
                    return mapAPI.getClass().getMethod("getMarkerSet", String.class).invoke(mapAPI, "TownyPolitics");
                } catch (Exception e) {
                    try {
                        return mapAPI.getClass().getMethod("createMarkerSet", String.class, String.class).invoke(mapAPI, "TownyPolitics", "TownyPolitics");
                    } catch (Exception ex) {
                        return null;
                    }
                }
            });
            if (markerSet == null) return;
            
            Object worldObj = mapAPI.getClass().getMethod("getWorld", String.class).invoke(mapAPI, world);
            if (worldObj == null) return;
            
            markerSet.getClass().getMethod("createMarker", String.class, String.class, Object.class, double.class, double.class, double.class)
                    .invoke(markerSet, id, label, worldObj, x, 64, z);
        } catch (Exception e) {
            // Ignore
        }
    }

    private void addPl3xMapLine(String id, String label, String world, double x1, double z1, double x2, double z2) {
        try {
            Object mapAPI = pl3xMapAPI.getClass().getMethod("getAPI").invoke(pl3xMapAPI);
            Object markerSet = pl3xMapMarkerSets.computeIfAbsent("TownyPolitics", k -> {
                try {
                    return mapAPI.getClass().getMethod("getMarkerSet", String.class).invoke(mapAPI, "TownyPolitics");
                } catch (Exception e) {
                    try {
                        return mapAPI.getClass().getMethod("createMarkerSet", String.class, String.class).invoke(mapAPI, "TownyPolitics", "TownyPolitics");
                    } catch (Exception ex) {
                        return null;
                    }
                }
            });
            if (markerSet == null) return;
            
            Object worldObj = mapAPI.getClass().getMethod("getWorld", String.class).invoke(mapAPI, world);
            if (worldObj == null) return;
            
            List<Object> points = new ArrayList<>();
            points.add(createPl3xMapPoint(worldObj, x1, 64, z1));
            points.add(createPl3xMapPoint(worldObj, x2, 64, z2));
            
            markerSet.getClass().getMethod("createPolylineMarker", String.class, String.class, List.class)
                    .invoke(markerSet, id, label, points);
        } catch (Exception e) {
            // Ignore
        }
    }

    private Object createPl3xMapPoint(Object worldObj, double x, double y, double z) {
        try {
            Class<?> pointClass = Class.forName("com.pl3x.map.api.Point");
            return pointClass.getMethod("of", double.class, double.class, double.class).invoke(null, x, y, z);
        } catch (Exception e) {
            return null;
        }
    }

    public void updateAll() {
        if (!enabled || !anyProviderEnabled()) return;
        updateAllMarkers();
    }

    public void reload() {
        loadConfig();
        detectMapPlugins();
    }

    public boolean isEnabled() {
        return enabled && anyProviderEnabled();
    }
}