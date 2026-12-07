package com.custom.townypolitics;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ChronicleManager {

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final DiscordBridge discordBridge;
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("MMM dd, HH:mm");

    public ChronicleManager(TownyPolitics plugin, DataManager dataManager, DiscordBridge discordBridge) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.discordBridge = discordBridge;
    }

    public void logEvent(String category, String headline) {
        String timestamp = LocalDateTime.now().format(FORMATTER);
        String entry = "[" + timestamp + "] [" + category + "] " + headline;
        dataManager.addChronicleEntry(entry, plugin.getConfig().getInt("chronicle.max-stored-entries", 100));

        if (discordBridge != null && discordBridge.isEnabled()) {
            discordBridge.onChronicleEvent(category, headline);
        }
    }

    public List<String> getRecentEntries(int limit) {
        return getRecentEntries(limit, "all");
    }

    public List<String> getRecentEntries(int limit, String filter) {
        List<String> all = dataManager.getChronicleEntries();
        if (all.isEmpty()) return List.of("No historical events recorded yet.");
        String normalized = filter == null ? "all" : filter.toLowerCase(java.util.Locale.ROOT);
        List<String> filtered = all.stream()
                .filter(entry -> matchesFilter(entry, normalized))
                .limit(Math.max(0, limit))
                .toList();
        return filtered.isEmpty() ? List.of("No " + normalized + " events recorded yet.") : filtered;
    }

    public static boolean matchesFilter(String entry, String filter) {
        if (filter.equals("all")) return true;
        int categoryStart = entry.indexOf("] [");
        int categoryEnd = categoryStart < 0 ? -1 : entry.indexOf(']', categoryStart + 3);
        String category = categoryEnd < 0 ? "" : entry.substring(categoryStart + 3, categoryEnd);
        return switch (filter) {
            case "nation" -> List.of("founding", "fall", "empire", "collapse", "nation",
                    "government", "politics", "ideology", "province", "civil war").contains(category.toLowerCase(java.util.Locale.ROOT));
            case "election" -> category.equalsIgnoreCase("election");
            case "war" -> category.equalsIgnoreCase("war") || category.equalsIgnoreCase("civil war");
            case "law" -> category.equalsIgnoreCase("law") || category.equalsIgnoreCase("legislature");
            case "treaty" -> category.equalsIgnoreCase("treaty");
            default -> false;
        };
    }

    public static String filterForEntry(String entry) {
        for (String filter : List.of("election", "war", "law", "treaty", "nation")) {
            if (matchesFilter(entry, filter)) return filter;
        }
        return "all";
    }

    /**
     * Gives the player a formatted, multi-page Written Book newspaper of recent server events.
     * If page is specified (1-based), gives only that page; otherwise gives the full book.
     */
    public void giveNewspaperBook(Player player, Integer page) {
        List<String> entries = getRecentEntries(30);
        List<String> pages = buildBookPages(entries);

        if (pages.isEmpty()) {
            player.sendMessage("§cNo historical events recorded yet.");
            return;
        }

        if (page != null) {
            int pageIndex = page - 1; // Convert to 0-based
            if (pageIndex < 0 || pageIndex >= pages.size()) {
                player.sendMessage("§cInvalid page. The chronicle has " + pages.size() + " pages (1-" + pages.size() + ").");
                return;
            }
            giveBookPage(player, pages.get(pageIndex), page, pages.size());
        } else {
            giveFullBook(player, pages);
        }
    }

    private List<String> buildBookPages(List<String> entries) {
        List<String> pages = new ArrayList<>();
        StringBuilder currentPage = new StringBuilder("§l§nTHE WORLD CHRONICLE§r\n§8Latest Server Headlines\n\n");
        int linesOnPage = 3;

        for (String entry : entries) {
            if (linesOnPage >= 11) {
                pages.add(currentPage.toString());
                currentPage = new StringBuilder();
                linesOnPage = 0;
            }
            currentPage.append("§0• ").append(entry).append("\n\n");
            linesOnPage += 3;
        }
        if (!currentPage.isEmpty()) {
            pages.add(currentPage.toString());
        }
        return pages;
    }

    private void giveBookPage(Player player, String pageContent, int pageNum, int totalPages) {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta meta = (BookMeta) book.getItemMeta();
        meta.setTitle("The World Chronicle");
        meta.setAuthor("TownyPolitics Press");
        meta.pages(List.of(Component.text(pageContent + "\n§8Page " + pageNum + " of " + totalPages)));
        book.setItemMeta(meta);
        player.getInventory().addItem(book);
        player.sendMessage("§a[Chronicle] Page §e" + pageNum + "§a of §e" + totalPages + "§a received!");
    }

    private void giveFullBook(Player player, List<String> pages) {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta meta = (BookMeta) book.getItemMeta();
        meta.setTitle("The World Chronicle");
        meta.setAuthor("TownyPolitics Press");
        List<Component> components = new ArrayList<>();
        for (String page : pages) {
            components.add(Component.text(page));
        }
        meta.pages(components);
        book.setItemMeta(meta);
        player.getInventory().addItem(book);
        player.sendMessage("§a[Chronicle] You received a fresh copy of §eThe World Chronicle§a!");
    }
}
