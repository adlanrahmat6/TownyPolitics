package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class TransportManager {

    public static final List<String> TRANSPORT_TYPES = List.of("TELEPORT_PAD", "FAST_TRAVEL");
    public static final Map<String, Double> TRANSPORT_COSTS = Map.of(
            "TELEPORT_PAD", 25000.0,
            "FAST_TRAVEL", 50000.0
    );
    public static final long TELEPORT_COOLDOWN_MS = 300000; // 5 minutes

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final ChronicleManager chronicleManager;
    private final Map<UUID, Long> teleportCooldowns = new HashMap<>();

    public TransportManager(TownyPolitics plugin, DataManager dataManager, ChronicleManager chronicleManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.chronicleManager = chronicleManager;
    }

    public String buildTransport(Nation nation, String type, String transportId, String name, Location location) {
        type = type.toUpperCase(java.util.Locale.ROOT);
        if (!TRANSPORT_TYPES.contains(type)) {
            return "§cInvalid type. Use: §e" + String.join(", ", TRANSPORT_TYPES);
        }
        if (transportId == null || transportId.isBlank() || !transportId.matches("^[a-z0-9_]+$")) {
            return "§cInvalid ID. Use lowercase letters, numbers, and underscores.";
        }
        if (dataManager.transportExists(type, transportId)) {
            return "§cTransport §e" + type + ":" + transportId + " §calready exists.";
        }
        double cost = TRANSPORT_COSTS.get(type);
        if (nation.getAccount() == null || nation.getAccount().getHoldingBalance() < cost) {
            return "§cNation treasury cannot afford §e$" + String.format("%.2f", cost) + "§c.";
        }

        String base = "server.transport." + type + "." + transportId;
        dataManager.saveTransport(type, transportId, name, nation.getUUID().toString(), "ACTIVE", cost);
        dataManager.setLong(base + ".world", location.getWorld().getName().hashCode()); // store world hash
        // Store coords as separate fields
        dataManager.setLong(base + ".x", location.getBlockX());
        dataManager.setLong(base + ".y", location.getBlockY());
        dataManager.setLong(base + ".z", location.getBlockZ());

        nation.getAccount().withdraw(cost, "Build transport: " + name);

        chronicleManager.logEvent("Transport", nation.getName() + " built " + type.toLowerCase()
                + " §e" + name + "§a (" + transportId + ").");
        return "§aBuilt " + type + " §e" + name + " §a(ID: §e" + transportId + "§a, cost §e$"
                + String.format("%.2f", cost) + "§a).";
    }

    public String useTeleport(Player player, String transportId) {
        if (!dataManager.transportExists("TELEPORT_PAD", transportId)) {
            return "§cTeleport pad not found.";
        }
        String status = dataManager.getTransport("TELEPORT_PAD", transportId, "status");
        if (!"ACTIVE".equalsIgnoreCase(status)) {
            return "§cThis teleport pad is not active.";
        }
        Long lastUse = teleportCooldowns.get(player.getUniqueId());
        if (lastUse != null && System.currentTimeMillis() - lastUse < TELEPORT_COOLDOWN_MS) {
            long remaining = (TELEPORT_COOLDOWN_MS - (System.currentTimeMillis() - lastUse)) / 1000;
            return "§cTeleport cooldown: §e" + remaining + " §cseconds remaining.";
        }

        int x = (int) dataManager.getLong("server.transport.TELEPORT_PAD." + transportId + ".x", 0);
        int y = (int) dataManager.getLong("server.transport.TELEPORT_PAD." + transportId + ".y", 0);
        int z = (int) dataManager.getLong("server.transport.TELEPORT_PAD." + transportId + ".z", 0);

        // Find the world by name hash - simplified: use player's current world
        Location dest = new Location(player.getWorld(), x, y, z);
        player.teleport(dest);
        teleportCooldowns.put(player.getUniqueId(), System.currentTimeMillis());

        chronicleManager.logEvent("Transport", player.getName() + " used teleport pad §e" + transportId + "§a.");
        return "§aTeleported to §e" + transportId + "§a.";
    }

    public String listTransport(Nation nation) {
        List<String> lines = new ArrayList<>();
        lines.add("§6=== Transport Network ===");
        boolean any = false;
        for (String type : TRANSPORT_TYPES) {
            for (String id : dataManager.getTransportIds(type)) {
                String ownerUuid = dataManager.getTransport(type, id, "owner");
                if (!nation.getUUID().toString().equals(ownerUuid)) continue;
                String name = dataManager.getTransport(type, id, "name");
                String status = dataManager.getTransport(type, id, "status");
                double cost = dataManager.getTransportDouble(type, id, "cost");
                lines.add("§e" + type + ":" + id + " §7| §f" + name + " §7| §"
                        + ("ACTIVE".equalsIgnoreCase(status) ? "a" : "c") + status
                        + " §7| §e$" + String.format("%.2f", cost));
                any = true;
            }
        }
        if (!any) {
            lines.add("§7No transport built by " + nation.getName() + ".");
        }
        return String.join("\n", lines);
    }

    public String transportStatus(String type, String transportId) {
        type = type.toUpperCase(java.util.Locale.ROOT);
        if (!dataManager.transportExists(type, transportId)) {
            return "§cTransport not found.";
        }
        String name = dataManager.getTransport(type, transportId, "name");
        String ownerUuid = dataManager.getTransport(type, transportId, "owner");
        String status = dataManager.getTransport(type, transportId, "status");
        double cost = dataManager.getTransportDouble(type, transportId, "cost");
        Nation owner = TownyAPI.getInstance().getNation(java.util.UUID.fromString(ownerUuid));

        List<String> lines = new ArrayList<>();
        lines.add("§6=== " + type + ": §e" + name + " §6===");
        lines.add("§2ID: §f" + transportId);
        lines.add("§2Status: §" + ("ACTIVE".equalsIgnoreCase(status) ? "a" : "c") + status);
        lines.add("§2Owner: §f" + (owner != null ? owner.getName() : ownerUuid));
        lines.add("§2Cost: §e$" + String.format("%.2f", cost));
        return String.join("\n", lines);
    }

    public boolean isOnCooldown(UUID playerUuid) {
        Long lastUse = teleportCooldowns.get(playerUuid);
        return lastUse != null && System.currentTimeMillis() - lastUse < TELEPORT_COOLDOWN_MS;
    }
}
