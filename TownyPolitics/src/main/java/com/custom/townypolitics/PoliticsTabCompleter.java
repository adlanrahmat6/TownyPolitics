package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import com.palmergames.bukkit.towny.object.Town;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class PoliticsTabCompleter implements TabCompleter {

    private final DataManager dataManager;

    public PoliticsTabCompleter(DataManager dataManager) {
        this.dataManager = dataManager;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String cmd = command.getName().toLowerCase();
        List<String> suggestions = new ArrayList<>();

        switch (cmd) {
            case "townrules" -> {
                if (args.length == 1) suggestions.addAll(getTownNames());
            }
            case "nationrules" -> {
                if (args.length == 1) suggestions.addAll(getNationNames());
            }
            case "nationvote" -> {
                if (args.length == 1) suggestions.add("withdraw");
            }
            case "stability" -> {
                if (args.length == 1) suggestions.add("leaderboard");
            }
            case "electionterm" -> {
                if (args.length == 1) suggestions.addAll(List.of("7", "14", "30", "60", "90"));
            }
            case "vassal" -> {
                if (args.length == 1) suggestions.addAll(List.of(
                        "subjugate", "accept", "release", "revolt", "list", "autonomy", "cap"));
                else if (args.length == 2 && (args[0].equalsIgnoreCase("subjugate") || args[0].equalsIgnoreCase("release"))) {
                    suggestions.addAll(getNationNames());
                } else if (args.length == 2 && (args[0].equalsIgnoreCase("autonomy")
                        || args[0].equalsIgnoreCase("cap"))) {
                    suggestions.addAll(getNationNames());
                } else if (args.length == 3 && args[0].equalsIgnoreCase("autonomy")) {
                    suggestions.addAll(List.of("AUTONOMOUS", "PROTECTED", "DIRECT"));
                } else if (args.length == 3 && args[0].equalsIgnoreCase("cap")) {
                    suggestions.addAll(List.of("0", "5", "10", "15", "25", "50", "100"));
                }
            }
            case "embargo" -> {
                if (args.length == 1) suggestions.addAll(List.of("add", "remove"));
                else if (args.length == 2) suggestions.addAll(getNationNames());
            }
            case "province" -> {
                if (args.length == 1) {
                    suggestions.addAll(List.of("gui", "create", "tax", "nationtax", "consent"));
                    if (sender instanceof Player p && getPlayerNation(p) != null) {
                        suggestions.addAll(dataManager.getProvinceNames(getPlayerNation(p).getUUID()));
                    }
                } else if (args.length == 2 && (args[0].equalsIgnoreCase("tax") || args[0].equalsIgnoreCase("nationtax"))) {
                    if (sender instanceof Player p && getPlayerNation(p) != null) {
                        suggestions.addAll(dataManager.getProvinceNames(getPlayerNation(p).getUUID()));
                    }
                } else if (args.length == 3) {
                    if (args[0].equalsIgnoreCase("create")) suggestions.addAll(getOnlinePlayerNames());
                    else if (args[0].equalsIgnoreCase("tax") || args[0].equalsIgnoreCase("nationtax")) {
                        suggestions.addAll(List.of("0", "10", "25", "50"));
                    }
                } else if (args.length >= 4 && args[0].equalsIgnoreCase("create")) {
                    suggestions.addAll(getTownNames());
                }
            }
            case "treaty" -> {
                if (args.length == 1) suggestions.addAll(List.of("propose", "vote", "accept"));
                else if (args.length == 2 && args[0].equalsIgnoreCase("propose")) suggestions.addAll(getNationNames());
                else if (args.length == 2 && args[0].equalsIgnoreCase("vote")) suggestions.addAll(List.of("yes", "no"));
                else if (args.length == 3 && args[0].equalsIgnoreCase("propose")) {
                    suggestions.addAll(List.of("NAP", "CEASEFIRE", "PEACE", "OPEN_BORDERS", "MDT", "ALLIANCE"));
                }
                else if (args.length == 4 && args[0].equalsIgnoreCase("propose")) suggestions.addAll(List.of("7", "14", "30"));
            }
            case "subplot" -> {
                if (args.length == 1) {
                    suggestions.addAll(List.of("pos1", "pos2", "create", "price", "mode", "addrule", "claim", "confirm", "view"));
                } else if (args.length == 2 && List.of("price", "mode", "addrule", "claim", "view").contains(args[0].toLowerCase())) {
                    if (sender instanceof Player p && getPlayerTown(p) != null) {
                        suggestions.addAll(dataManager.getSubPlotIds(getPlayerTown(p).getUUID()));
                    }
                } else if (args.length == 3) {
                    if (args[0].equalsIgnoreCase("mode")) suggestions.addAll(List.of("SALE", "RENT"));
                    else if (args[0].equalsIgnoreCase("price")) suggestions.addAll(List.of("100", "500", "1000", "5000"));
                }
            }
            case "chronicle" -> {
                if (args.length == 1) suggestions.addAll(List.of("book", "filter"));
                else if (args.length == 2 && args[0].equalsIgnoreCase("filter")) {
                    suggestions.addAll(List.of("all", "nation", "election", "war", "law", "treaty"));
                }
            }
            case "politics" -> {
                if (args.length == 1) suggestions.addAll(List.of(
                        "party", "candidate", "cabinet", "legislature", "election",
                        "coalition", "confidence"));
                else if (args.length == 2 && args[0].equalsIgnoreCase("party")) {
                    suggestions.addAll(List.of("create", "join", "leave", "dissolve", "list", "seats", "preview"));
                } else if (args.length == 3 && args[0].equalsIgnoreCase("party")
                        && List.of("join", "leave", "dissolve", "preview").contains(args[1].toLowerCase())) {
                    if (sender instanceof Player p && getPlayerNation(p) != null) {
                        suggestions.addAll(dataManager.getPartyNames(getPlayerNation(p).getUUID()));
                    }
                } else if (args.length == 2 && args[0].equalsIgnoreCase("legislature")) {
                    suggestions.addAll(List.of("seats", "assign", "propose", "vote", "conclude", "history"));
                } else if (args.length == 2 && args[0].equalsIgnoreCase("cabinet")) {
                    suggestions.addAll(PoliticalManager.CABINET_ROLES);
                    suggestions.add("preview");
                } else if (args.length == 3 && args[0].equalsIgnoreCase("cabinet")
                        && args[1].equalsIgnoreCase("preview")) {
                    suggestions.addAll(PoliticalManager.CABINET_ROLES);
                } else if (args.length == 4 && args[0].equalsIgnoreCase("cabinet")
                        && args[1].equalsIgnoreCase("preview")) {
                    suggestions.addAll(getOnlinePlayerNames());
                } else if (args.length == 2 && args[0].equalsIgnoreCase("election")) {
                    suggestions.addAll(List.of("schedule", "cancel", "review"));
                } else if (args.length == 3 && args[0].equalsIgnoreCase("election")
                        && args[1].equalsIgnoreCase("schedule")) {
                    suggestions.addAll(List.of("1", "6", "12", "24", "48", "168"));
                } else if (args.length == 2 && args[0].equalsIgnoreCase("coalition")) {
                    suggestions.addAll(List.of("form", "status"));
                } else if (args.length >= 3 && args[0].equalsIgnoreCase("coalition")
                        && args[1].equalsIgnoreCase("form")) {
                    if (sender instanceof Player p && getPlayerNation(p) != null) {
                        suggestions.addAll(dataManager.getPartyNames(getPlayerNation(p).getUUID()));
                    }
                } else if (args.length == 2 && args[0].equalsIgnoreCase("confidence")) {
                    suggestions.addAll(List.of("propose", "vote", "conclude", "status"));
                } else if (args.length == 3 && args[0].equalsIgnoreCase("confidence")
                        && args[1].equalsIgnoreCase("vote")) {
                    suggestions.addAll(List.of("support", "oppose"));
                } else if (args.length == 3 && args[0].equalsIgnoreCase("cabinet")) {
                    suggestions.addAll(getOnlinePlayerNames());
                } else if (args.length == 3 && args[0].equalsIgnoreCase("legislature")
                        && args[1].equalsIgnoreCase("assign")) {
                    suggestions.addAll(List.of("1", "2", "3", "4", "5"));
                } else if (args.length == 4 && args[0].equalsIgnoreCase("legislature")
                        && args[1].equalsIgnoreCase("assign")) {
                    suggestions.addAll(getOnlinePlayerNames());
                } else if (args.length == 1 && args[0].equalsIgnoreCase("candidate")) {
                    suggestions.add("withdraw");
                }
            }
            case "congress" -> {
                if (args.length == 1) {
                    suggestions.addAll(List.of("warp", "vote"));
                    if (sender.hasPermission("townypolitics.admin")) suggestions.add("admin");
                } else if (args.length == 2 && args[0].equalsIgnoreCase("vote")) {
                    suggestions.addAll(List.of("aye", "nay"));
                } else if (args.length == 2 && args[0].equalsIgnoreCase("admin") && sender.hasPermission("townypolitics.admin")) {
                    suggestions.addAll(List.of("pos1", "pos2", "setassembly", "setspawn", "propose", "seteffect", "schedule", "duration", "interval", "end"));
                } else if (args.length == 3 && args[0].equalsIgnoreCase("admin")) {
                    String sub = args[1].toLowerCase();
                    if (sub.equals("propose") || sub.equals("seteffect") || sub.equals("schedule")) {
                        suggestions.addAll(List.of("FREE_TRADE", "ARMS_CONTROL", "PEACEKEEPING", "AGRICULTURAL_RELIEF", "UPKEEP_REFORM", "NONE"));
                    } else if (sub.equals("duration")) {
                        suggestions.addAll(List.of("5m", "15m", "30m", "1h", "6h", "12h", "1d", "3d", "5d"));
                    } else if (sub.equals("interval")) {
                        suggestions.addAll(List.of("1", "7", "14", "30", "90", "365"));
                    }
                } else if (args.length == 4 && args[0].equalsIgnoreCase("admin") && args[1].equalsIgnoreCase("propose")) {
                    suggestions.addAll(List.of("5m", "15m", "30m", "1h", "12h", "1d", "5d"));
                }
            }
            case "townypolitics" -> {
                if (args.length == 1) {
                    suggestions.addAll(List.of("admin"));
                } else if (args.length == 2 && args[0].equalsIgnoreCase("admin")
                        && sender.hasPermission("townypolitics.admin")) {
                    suggestions.addAll(List.of("reload", "validate", "migrate", "export",
                            "inspect", "diagnose", "backup"));
                } else if (args.length == 3 && args[0].equalsIgnoreCase("admin")
                        && args[1].equalsIgnoreCase("backup")
                        && sender.hasPermission("townypolitics.admin")) {
                    suggestions.addAll(List.of("create", "list", "restore"));
                } else if (args.length == 4 && args[0].equalsIgnoreCase("admin")
                        && args[1].equalsIgnoreCase("backup")
                        && args[2].equalsIgnoreCase("restore")
                        && sender.hasPermission("townypolitics.admin")) {
                    suggestions.addAll(dataManager.listDataBackups().stream()
                            .map(java.io.File::getName).toList());
                }
            }
        }

        String last = args.length > 0 ? args[args.length - 1].toLowerCase() : "";
        return suggestions.stream()
                .filter(s -> s.toLowerCase().startsWith(last))
                .collect(Collectors.toList());
    }

    private List<String> getTownNames() {
        return TownyAPI.getInstance().getTowns().stream().map(Town::getName).collect(Collectors.toList());
    }

    private List<String> getNationNames() {
        return TownyAPI.getInstance().getNations().stream().map(Nation::getName).collect(Collectors.toList());
    }

    private List<String> getOnlinePlayerNames() {
        return Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList());
    }

    private Town getPlayerTown(Player p) {
        Resident res = TownyAPI.getInstance().getResident(p);
        return res != null ? res.getTownOrNull() : null;
    }

    private Nation getPlayerNation(Player p) {
        Resident res = TownyAPI.getInstance().getResident(p);
        return res != null ? res.getNationOrNull() : null;
    }
}
