package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Resident;
import com.palmergames.bukkit.towny.object.Town;
import com.palmergames.bukkit.towny.object.TownBlock;
import com.palmergames.bukkit.towny.object.WorldCoord;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.*;

public class SubPlotManager {

    private final TownyPolitics plugin;
    private final DataManager dataManager;

    private final Map<UUID, Location> pos1Map = new HashMap<>();
    private final Map<UUID, Location> pos2Map = new HashMap<>();
    public final Map<UUID, PendingClaim> pendingClaims = new HashMap<>();

    public record PendingClaim(UUID townUuid, String subPlotId) {}

    public SubPlotManager(TownyPolitics plugin, DataManager dataManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
    }

    public void setPos1(Player player, Location loc) {
        pos1Map.put(player.getUniqueId(), loc.getBlock().getLocation());
        player.sendMessage("§a[SubPlot] Position 1 set to §e(" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + ")§a.");
    }

    public void setPos2(Player player, Location loc) {
        pos2Map.put(player.getUniqueId(), loc.getBlock().getLocation());
        player.sendMessage("§a[SubPlot] Position 2 set to §e(" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + ")§a.");
    }

    /**
     * Creates an unlimited-size 3D sub-plot across 1 or more chunks, verifying the creator
     * owns every intersected chunk (or is Mayor of the town).
     */
    public String createSubPlot(Player player, Resident resident, String id) {
        Location p1 = pos1Map.get(player.getUniqueId());
        Location p2 = pos2Map.get(player.getUniqueId());
        if (p1 == null || p2 == null || p1.getWorld() == null || !p1.getWorld().equals(p2.getWorld())) {
            return "§cYou must set both §e/subplot pos1 §cand §e/subplot pos2 §cin the same world first!";
        }

        Town town = resident.getTownOrNull();
        if (town == null) return "§cYou must belong to a town to create 3D sub-plots.";
        if (dataManager.subPlotExists(town.getUUID(), id)) {
            return "§cA sub-plot named §e" + id + " §calready exists in this town.";
        }

        int minX = Math.min(p1.getBlockX(), p2.getBlockX());
        int minY = Math.min(p1.getBlockY(), p2.getBlockY());
        int minZ = Math.min(p1.getBlockZ(), p2.getBlockZ());
        int maxX = Math.max(p1.getBlockX(), p2.getBlockX());
        int maxY = Math.max(p1.getBlockY(), p2.getBlockY());
        int maxZ = Math.max(p1.getBlockZ(), p2.getBlockZ());

        int minChunkX = Math.floorDiv(minX, 16);
        int maxChunkX = Math.floorDiv(maxX, 16);
        int minChunkZ = Math.floorDiv(minZ, 16);
        int maxChunkZ = Math.floorDiv(maxZ, 16);

        boolean isMayor = resident.isMayor() && town.equals(resident.getTownOrNull());

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                WorldCoord wc = new WorldCoord(p1.getWorld().getName(), cx, cz);
                TownBlock tb = TownyAPI.getInstance().getTownBlock(wc);
                if (tb == null || !tb.hasTown() || !town.equals(tb.getTownOrNull())) {
                    return "§cEvery chunk inside the 3D sub-plot must belong to §e" + town.getName() + "§c!";
                }
                Resident plotOwner = tb.getResidentOrNull();
                if (!isMayor && (plotOwner == null || !plotOwner.equals(resident))) {
                    return "§cYou must personally own all chunks inside this 3D selection (chunk " + cx + ", " + cz + " is not yours)!";
                }
            }
        }

        int chunksSpanned = (maxChunkX - minChunkX + 1) * (maxChunkZ - minChunkZ + 1);
        dataManager.saveSubPlot(town.getUUID(), id, player.getUniqueId(), p1.getWorld().getName(),
                minX, minY, minZ, maxX, maxY, maxZ);

        return "§aCreated 3D Sub-Plot §e" + id + " §a(Spanning §b" + chunksSpanned + " chunk(s)§a)! Set price with §e/subplot price " + id + " <amount>§a.";
    }

    /**
     * Projects a 30-second glowing 3D particle outline around a sub-plot's bounding box.
     */
    public String visualizeSubPlot(Player player, Town town, String id) {
        if (!dataManager.subPlotExists(town.getUUID(), id)) {
            return "§cSub-plot §e" + id + " §cnot found in " + town.getName() + ".";
        }
        int[] b = dataManager.getSubPlotBounds(town.getUUID(), id);
        int minX = b[0], minY = b[1], minZ = b[2];
        int maxX = b[3] + 1, maxY = b[4] + 1, maxZ = b[5] + 1;
        World world = player.getWorld();

        int seconds = plugin.getConfig().getInt("subplots.visualizer-seconds", 30);
        final int[] ticks = {0};

        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            if (!player.isOnline() || ticks[0] >= seconds * 20) {
                task.cancel();
                return;
            }
            // Draw the 12 wireframe edges of the 3D bounding box
            for (int x = minX; x <= maxX; x += 1) {
                spawnEdgeParticle(player, world, x, minY, minZ);
                spawnEdgeParticle(player, world, x, minY, maxZ);
                spawnEdgeParticle(player, world, x, maxY, minZ);
                spawnEdgeParticle(player, world, x, maxY, maxZ);
            }
            for (int y = minY; y <= maxY; y += 1) {
                spawnEdgeParticle(player, world, minX, y, minZ);
                spawnEdgeParticle(player, world, maxX, y, minZ);
                spawnEdgeParticle(player, world, minX, y, maxZ);
                spawnEdgeParticle(player, world, maxX, y, maxZ);
            }
            for (int z = minZ; z <= maxZ; z += 1) {
                spawnEdgeParticle(player, world, minX, minY, z);
                spawnEdgeParticle(player, world, maxX, minY, z);
                spawnEdgeParticle(player, world, minX, maxY, z);
                spawnEdgeParticle(player, world, maxX, maxY, z);
            }
            ticks[0] += 10;
        }, 0L, 10L);

        return "§b[SubPlot] Displaying 3D wireframe border for §e" + id + " §bfor " + seconds + " seconds!";
    }

    private void spawnEdgeParticle(Player player, World world, double x, double y, double z) {
        player.spawnParticle(Particle.END_ROD, new Location(world, x, y, z), 1, 0, 0, 0, 0);
    }

    public String initiateClaim(Player player, Town town, String id) {
        if (!dataManager.subPlotExists(town.getUUID(), id)) {
            return "§cSub-plot §e" + id + " §cnot found in " + town.getName() + ".";
        }
        if (dataManager.getSubPlotTenant(town.getUUID(), id) != null) {
            return "§cThat sub-plot is already claimed/rented!";
        }
        double price = dataManager.getSubPlotPrice(town.getUUID(), id);
        if (price <= 0) {
            return "§cThis sub-plot is not currently listed for sale or rent (price is $0).";
        }

        String mode = dataManager.getSubPlotMode(town.getUUID(), id);
        List<String> rules = dataManager.getSubPlotRules(town.getUUID(), id);

        player.sendMessage("§6=== Sub-Plot Agreement: §e" + id + " §6===");
        player.sendMessage("§7Type: §b" + mode + " §7| Price: §a$" + String.format("%.2f", price)
                + (mode.equals("RENT") ? " / 24h" : " (One-time purchase)"));
        if (rules.isEmpty()) {
            player.sendMessage("§7Owner Rules: §fNone");
        } else {
            player.sendMessage("§eOwner Rules (You must follow these):");
            for (int i = 0; i < rules.size(); i++) {
                player.sendMessage(" §7" + (i + 1) + ". §f" + rules.get(i));
            }
        }
        pendingClaims.put(player.getUniqueId(), new PendingClaim(town.getUUID(), id));
        return "§aType §e/subplot confirm §ato accept these rules and complete your payment!";
    }

    public String confirmClaim(Player player, Resident resident) {
        PendingClaim pending = pendingClaims.remove(player.getUniqueId());
        if (pending == null) return "§cYou have no pending sub-plot claim. Use §e/subplot claim <name> §cfirst.";

        Town town = TownyAPI.getInstance().getTown(pending.townUuid());
        if (town == null || !dataManager.subPlotExists(town.getUUID(), pending.subPlotId())) {
            return "§cThat sub-plot no longer exists.";
        }
        if (dataManager.getSubPlotTenant(town.getUUID(), pending.subPlotId()) != null) {
            return "§cSomeone else claimed that sub-plot first!";
        }

        double price = dataManager.getSubPlotPrice(town.getUUID(), pending.subPlotId());
        if (!resident.getAccount().canPayFromHoldings(price)) {
            return "§cYou do not have enough money ($" + String.format("%.2f", price) + ")!";
        }

        UUID ownerUuid = dataManager.getSubPlotOwner(town.getUUID(), pending.subPlotId());
        Resident ownerRes = ownerUuid != null ? TownyAPI.getInstance().getResident(ownerUuid) : null;

        resident.getAccount().withdraw(price, "Claimed 3D Sub-Plot " + pending.subPlotId());
        if (ownerRes != null) {
            ownerRes.getAccount().deposit(price, "3D Sub-Plot payment for " + pending.subPlotId());
        } else {
            town.getAccount().deposit(price, "3D Sub-Plot payment for " + pending.subPlotId());
        }

        dataManager.setSubPlotTenant(town.getUUID(), pending.subPlotId(), player.getUniqueId());
        return "§a§lSuccess! §aYou now hold the keys to 3D Sub-Plot §e" + pending.subPlotId() + "§a!";
    }

    public boolean canAccessLocation(Player player, Town town, Location loc) {
        String subId = dataManager.getSubPlotAt(town.getUUID(), loc.getWorld().getName(),
                loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
        if (subId == null) return true;

        UUID owner = dataManager.getSubPlotOwner(town.getUUID(), subId);
        UUID tenant = dataManager.getSubPlotTenant(town.getUUID(), subId);
        UUID pId = player.getUniqueId();
        return pId.equals(owner) || pId.equals(tenant);
    }

    public void tickSubPlotRents() {
        long dayMs = plugin.getConfig().getLong("subplots.default-rent-hours", 24) * 3600000L;
        long now = System.currentTimeMillis();

        for (Town town : TownyAPI.getInstance().getTowns()) {
            for (String id : dataManager.getSubPlotIds(town.getUUID())) {
                if (!"RENT".equalsIgnoreCase(dataManager.getSubPlotMode(town.getUUID(), id))) continue;
                UUID tenantId = dataManager.getSubPlotTenant(town.getUUID(), id);
                if (tenantId == null) continue;

                long last = dataManager.getSubPlotLastRent(town.getUUID(), id);
                if (now - last < dayMs) continue;

                double price = dataManager.getSubPlotPrice(town.getUUID(), id);
                Resident tenant = TownyAPI.getInstance().getResident(tenantId);
                UUID ownerId = dataManager.getSubPlotOwner(town.getUUID(), id);
                Resident owner = ownerId != null ? TownyAPI.getInstance().getResident(ownerId) : null;

                if (tenant != null && tenant.getAccount().canPayFromHoldings(price)) {
                    tenant.getAccount().withdraw(price, "3D Sub-Plot rent: " + id);
                    if (owner != null) owner.getAccount().deposit(price, "3D Sub-Plot rent collected: " + id);
                    dataManager.setSubPlotLastRent(town.getUUID(), id, now);
                } else {
                    dataManager.setSubPlotTenant(town.getUUID(), id, null);
                    Player onlineTenant = Bukkit.getPlayer(tenantId);
                    if (onlineTenant != null && onlineTenant.isOnline()) {
                        onlineTenant.sendMessage(Component.text("⚠ Your lease on 3D Sub-Plot " + id + " expired due to insufficient funds!", NamedTextColor.RED));
                    }
                }
            }
        }
    }
}
