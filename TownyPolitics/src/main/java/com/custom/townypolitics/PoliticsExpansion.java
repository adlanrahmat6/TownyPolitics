package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import com.palmergames.bukkit.towny.object.Town;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;

public class PoliticsExpansion extends PlaceholderExpansion {

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final StabilityManager stabilityManager;
    private final CongressManager congressManager;
    private final PropagandaManager propagandaManager;
    private final ScandalManager scandalManager;
    private final ZoningManager zoningManager;
    private final ExileManager exileManager;
    private final HolidayManager holidayManager;
    private final DiscordBridge discordBridge;

    public PoliticsExpansion(TownyPolitics plugin, DataManager dataManager,
                             StabilityManager stabilityManager, CongressManager congressManager,
                             PropagandaManager propagandaManager, ScandalManager scandalManager,
                             ZoningManager zoningManager, ExileManager exileManager,
                             HolidayManager holidayManager, DiscordBridge discordBridge) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.stabilityManager = stabilityManager;
        this.congressManager = congressManager;
        this.propagandaManager = propagandaManager;
        this.scandalManager = scandalManager;
        this.zoningManager = zoningManager;
        this.exileManager = exileManager;
        this.holidayManager = holidayManager;
        this.discordBridge = discordBridge;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "townypolitics";
    }

    @Override
    public @NotNull String getAuthor() {
        return String.join(", ", plugin.getPluginMeta().getAuthors());
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        // Resolve resident/town/nation first for all placeholders
        Resident res = null;
        Town town = null;
        Nation nation = null;
        if (player != null) {
            res = TownyAPI.getInstance().getResident(player.getUniqueId());
            if (res != null) {
                town = res.getTownOrNull();
                nation = res.getNationOrNull();
            }
        }

        if (params.equalsIgnoreCase("congress_resolution")) {
            CongressManager.ResolutionEffect active = congressManager.getActiveResolution();
            return (active != null && active != CongressManager.ResolutionEffect.NONE) ? active.getDisplayName() : "None";
        }
        if (params.equalsIgnoreCase("congress_proposed")) {
            CongressManager.ResolutionEffect prop = congressManager.getProposedResolution();
            return (prop != null && prop != CongressManager.ResolutionEffect.NONE) ? prop.getDisplayName() : "None";
        }

        // Nation-level placeholders (require nation)
        if (params.startsWith("propaganda_")) {
            if (nation == null) return "None";
            String sub = params.substring("propaganda_".length());
            return switch (sub.toLowerCase()) {
                case "active_count" -> String.valueOf(propagandaManager.listPropaganda(nation).split("\n").length);
                case "stability_impact" -> String.format("%.1f", propagandaManager.getStabilityImpact(nation.getUUID().toString()));
                case "election_interfered" -> String.valueOf(propagandaManager.isElectionInterfered(nation.getUUID().toString()));
                default -> null;
            };
        }

        if (params.startsWith("scandal_")) {
            if (nation == null) return "None";
            String sub = params.substring("scandal_".length());
            return switch (sub.toLowerCase()) {
                case "active_count" -> String.valueOf(scandalManager.getStabilityImpact(nation.getUUID().toString()) != 0 ? 1 : 0);
                case "stability_impact" -> String.format("%.1f", scandalManager.getStabilityImpact(nation.getUUID().toString()));
                default -> null;
            };
        }

        if (params.startsWith("holiday_")) {
            if (nation == null) return "None";
            String sub = params.substring("holiday_".length());
            return switch (sub.toLowerCase()) {
                case "active" -> holidayManager.holidayStatus(nation).contains("ACTIVE") ? "Yes" : "No";
                case "type" -> {
                    String status = holidayManager.holidayStatus(nation);
                    if (status.contains("ACTIVE")) {
                        int idx = status.indexOf("Type: ");
                        if (idx >= 0) yield status.substring(idx + 6, status.indexOf('\n', idx)).trim();
                    }
                    yield "None";
                }
                case "stability_boost" -> String.format("%.1f", holidayManager.getStabilityBoost(nation.getUUID().toString()));
                case "upkeep_reduction" -> String.format("%.0f%%", holidayManager.getUpkeepReduction(nation.getUUID().toString()) * 100);
                case "count_this_term" -> String.valueOf(holidayManager.listHolidays(nation).split("\n").length - 1);
                default -> null;
            };
        }

        if (params.startsWith("exile_")) {
            if (player == null) return "N/A";
            String sub = params.substring("exile_".length());
            return switch (sub.toLowerCase()) {
                case "is_exiled" -> String.valueOf(exileManager.isExiled(player.getUniqueId().toString()));
                case "can_defect" -> String.valueOf(exileManager.canDefect(player.getUniqueId().toString()));
                default -> null;
            };
        }

        if (params.startsWith("zoning_")) {
            if (town == null) return "None";
            String sub = params.substring("zoning_".length());
            if (sub.startsWith("has_")) {
                String zone = sub.substring("has_".length()).toUpperCase(java.util.Locale.ROOT);
                return String.valueOf(zoningManager.hasZoningLaw(town.getUUID().toString(), zone));
            }
            if (sub.startsWith("get_")) {
                String rest = sub.substring("get_".length());
                String[] parts = rest.split("_", 2);
                if (parts.length == 2) {
                    return zoningManager.getZoningValue(town.getUUID().toString(), parts[0].toUpperCase(java.util.Locale.ROOT), parts[1].toUpperCase(java.util.Locale.ROOT));
                }
            }
            return null;
        }

        if (params.equalsIgnoreCase("discord_bridge_enabled")) {
            return String.valueOf(discordBridge != null && discordBridge.isEnabled());
        }

        if (player == null || res == null) return "";

        return switch (params.toLowerCase()) {
            case "ideology" -> nation != null ? dataManager.getIdeology(nation.getUUID()).getDisplayName() : "None";
            case "sub_ideology" -> nation != null ? dataManager.getSubIdeology(nation.getUUID()).getDisplayName() : "None";
            case "wing" -> nation != null ? dataManager.getIdeology(nation.getUUID()).getWing().getDisplayName() : "None";
            case "stability" -> nation != null ? String.format("%.1f%%", stabilityManager.getNationStability(nation)) : "N/A";
            case "deposit_tax" -> nation != null ? String.format("%.0f%%", stabilityManager.getEffectiveDepositTax(nation)) : "0%";
            case "province" -> {
                if (nation == null || town == null) yield "None";
                String p = dataManager.getTownProvince(nation.getUUID(), town.getUUID());
                yield p != null ? p : "Unassigned";
            }
            case "laws" -> {
                if (nation == null) yield "None";
                List<String> laws = dataManager.getActiveLawNames(nation.getUUID());
                yield laws.isEmpty() ? "None" : String.join(", ", laws);
            }
            case "overlord" -> {
                if (nation == null) yield "Independent";
                UUID ovId = dataManager.getOverlord(nation.getUUID());
                Nation ov = ovId != null ? TownyAPI.getInstance().getNation(ovId) : null;
                yield ov != null ? ov.getName() : "Independent";
            }
            default -> null;
        };
    }
}
