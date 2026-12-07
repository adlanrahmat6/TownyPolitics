package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.TownyUniverse;
import com.palmergames.bukkit.towny.event.NewDayEvent;
import com.palmergames.bukkit.towny.object.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class CivilWarManager implements Listener {

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final StabilityManager stabilityManager;
    private final ChronicleManager chronicleManager;

    public CivilWarManager(TownyPolitics plugin, DataManager dataManager,
                           StabilityManager stabilityManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.stabilityManager = stabilityManager;
        this.chronicleManager = chronicleManager;
    }

    @EventHandler
    public void onNewDay(NewDayEvent event) {
        double threshold = plugin.getConfig().getDouble("stability.civil-war-threshold", 10.0);
        for (Nation nation : new ArrayList<>(TownyAPI.getInstance().getNations())) {
            double stability = stabilityManager.getNationStability(nation);
            if (StabilityManager.isCivilWarTriggered(stability, threshold)) {
                triggerCivilWar(nation, stability);
            }
        }
    }

    public void triggerCivilWar(Nation oldNation, double stability) {
        List<Resident> rebels = stabilityManager.getNonLoyalists(oldNation);
        if (rebels.isEmpty()) return;

        List<TownBlock> rebelPlots = new ArrayList<>();
        for (Resident rebel : rebels) {
            for (TownBlock tb : new ArrayList<>(rebel.getTownBlocks())) {
                Town tbTown = tb.getTownOrNull();
                if (tbTown != null && tbTown.hasNation() && oldNation.equals(tbTown.getNationOrNull()) && !tb.isHomeBlock()) {
                    rebelPlots.add(tb);
                }
            }
        }
        if (rebelPlots.isEmpty()) return;

        Resident rebelLeader = rebels.stream().filter(r -> !r.getTownBlocks().isEmpty()).findFirst().orElse(rebels.get(0));
        String suffix = String.valueOf(System.currentTimeMillis() % 1000);
        String rebelTownName = ("Rebel_" + oldNation.getName() + "_" + suffix);
        if (rebelTownName.length() > 30) rebelTownName = rebelTownName.substring(0, 30);
        String rebelNationName = ("Free_" + oldNation.getName() + "_" + suffix);
        if (rebelNationName.length() > 30) rebelNationName = rebelNationName.substring(0, 30);

        try {
            TownyUniverse universe = TownyUniverse.getInstance();
            TownBlock capitalBlock = rebelPlots.get(0);

            for (TownBlock tb : rebelPlots) {
                Town oldTown = tb.getTownOrNull();
                if (oldTown != null) {
                    oldTown.removeTownBlock(tb);
                    TownyAPI.getInstance().getDataSource().saveTown(oldTown);
                }
            }
            for (Resident rebel : rebels) {
                if (rebel.hasTown() && !rebel.isMayor()) {
                    Town oldTown = rebel.getTownOrNull();
                    if (oldTown != null) {
                        oldTown.removeResident(rebel);
                        TownyAPI.getInstance().getDataSource().saveTown(oldTown);
                    }
                }
            }

            universe.newTown(rebelTownName);
            Town rebelTown = TownyAPI.getInstance().getTown(rebelTownName);
            rebelTown.addResidentCheck(rebelLeader);
            rebelTown.setMayor(rebelLeader);
            capitalBlock.setTown(rebelTown);
            rebelTown.setHomeBlock(capitalBlock);
            rebelTown.setSpawn(capitalBlock.getWorldCoord().getBukkitWorld()
                    .getHighestBlockAt(capitalBlock.getX() * 16 + 8, capitalBlock.getZ() * 16 + 8)
                    .getLocation().add(0, 1, 0));

            for (TownBlock tb : rebelPlots) {
                if (!tb.equals(capitalBlock)) tb.setTown(rebelTown);
            }
            for (Resident rebel : rebels) {
                if (!rebel.hasTown()) rebelTown.addResidentCheck(rebel);
            }
            TownyAPI.getInstance().getDataSource().saveTown(rebelTown);

            universe.getDataSource().newNation(rebelNationName);
            Nation rebelNation = TownyAPI.getInstance().getNation(rebelNationName);
            rebelNation.addTown(rebelTown);
            rebelNation.setKing(rebelLeader);
            rebelNation.addEnemy(oldNation);
            oldNation.addEnemy(rebelNation);
            TownyAPI.getInstance().getDataSource().saveNation(rebelNation);
            TownyAPI.getInstance().getDataSource().saveNation(oldNation);

            dataManager.clearStabilityVotes(oldNation.getUUID());
            chronicleManager.logEvent("Civil War", rebelLeader.getName() + " sparked a Civil War in " + oldNation.getName() + " and formed " + rebelNation.getName() + "!");

            Bukkit.broadcast(Component.text("⚔ [CIVIL WAR] Stability in " + oldNation.getName()
                    + " collapsed (" + String.format("%.1f%%", stability) + ")! "
                    + rebelLeader.getName() + " formed " + rebelNation.getName() + "!", NamedTextColor.DARK_RED));

            if (Bukkit.getPluginManager().isPluginEnabled("SiegeWar") && oldNation.getCapital() != null) {
                Town cap = oldNation.getCapital();
                Location bannerLoc = findSiegeBannerLocation(cap);
                if (bannerLoc != null) {
                    bannerLoc.getBlock().setType(Material.RED_BANNER);
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                            String.format("swa startsiege %s %s %s", rebelNation.getName(), cap.getName(), rebelLeader.getName()));
                } else {
                    plugin.getLogger().warning("SiegeWar: no valid wilderness-border banner location found for capital " + cap.getName());
                }
            }
        } catch (Exception e) {
            plugin.getLogger().severe("Civil War failed: " + e.getMessage());
        }
    }

    private Location findSiegeBannerLocation(Town cap) {
        TownBlock home = cap.getHomeBlockOrNull();
        if (home == null || home.getWorldCoord().getBukkitWorld() == null) return null;
        World w = home.getWorldCoord().getBukkitWorld();
        List<TownBlock> townBlocks = new ArrayList<>(cap.getTownBlocks());

        List<Location> edgeBlocks = new ArrayList<>();
        for (TownBlock tb : townBlocks) {
            int bx = tb.getX();
            int bz = tb.getZ();
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] dir : dirs) {
                Location nLoc = new Location(w, (bx + dir[0]) * 16 + 8, 64, (bz + dir[1]) * 16 + 8);
                TownBlock neighbor = TownyAPI.getInstance().getTownBlock(nLoc);
                if (neighbor == null || !neighbor.hasTown()) {
                    edgeBlocks.add(nLoc);
                }
            }
        }

        if (edgeBlocks.isEmpty()) return null;

        Location chosen = edgeBlocks.get(ThreadLocalRandom.current().nextInt(edgeBlocks.size()));
        return w.getHighestBlockAt(chosen.getBlockX(), chosen.getBlockZ())
                .getLocation().add(0, 1, 0);
    }
}
