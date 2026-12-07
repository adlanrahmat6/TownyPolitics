package com.custom.townypolitics;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.Plugin;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

public class DiscordBridge {

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private final Plugin discordSRV;

    private String channelId;
    private Set<String> eventCategories;
    private int embedColor;
    private boolean includeTimestamp;
    private boolean enabled;

    public DiscordBridge(TownyPolitics plugin, DataManager dataManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.discordSRV = Bukkit.getPluginManager().getPlugin("DiscordSRV");

        loadConfig();
        if (enabled && discordSRV != null && discordSRV.isEnabled()) {
            hookChronicle();
        } else if (enabled && (discordSRV == null || !discordSRV.isEnabled())) {
            plugin.getLogger().warning("DiscordSRV bridge enabled but DiscordSRV not found or not enabled!");
        }
    }

    private void loadConfig() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("discordsrv");
        if (section == null) {
            enabled = false;
            return;
        }
        enabled = section.getBoolean("enabled", false);
        if (!enabled) return;

        channelId = section.getString("channel-id", "world-news");
        List<String> cats = section.getStringList("event-categories");
        eventCategories = cats.isEmpty() ? Set.of("founding", "fall", "war", "civil war", "election", "wonder", "province", "government", "politics") : Set.copyOf(cats);
        embedColor = section.getInt("embed-color", 0x3498DB);
        includeTimestamp = section.getBoolean("include-timestamp", true);
    }

    private void hookChronicle() {
        // We can't directly hook into ChronicleManager.logEvent without modifying it,
        // so we'll expose a method that ChronicleManager can call
        plugin.getLogger().info("DiscordSRV bridge initialized. Posting to channel: " + channelId);
    }

    public void onChronicleEvent(String category, String headline) {
        if (!enabled || discordSRV == null || !discordSRV.isEnabled()) return;
        if (eventCategories != null && !eventCategories.contains(category.toLowerCase(java.util.Locale.ROOT))) return;

        CompletableFuture.runAsync(() -> sendToDiscord(category, headline));
    }

    private void sendToDiscord(String category, String headline) {
        try {
            Class<?> apiClass = Class.forName("github.scarsz.discordsrv.DiscordSRV");
            Class<?> embedClass = Class.forName("github.scarsz.discordsrv.util.DiscordUtil");

            Object api = apiClass.getMethod("getPlugin").invoke(null);
            Object jda = apiClass.getMethod("getJDA").invoke(api);

            if (jda == null) return;

            Object textChannel = jda.getClass().getMethod("getTextChannelById", String.class).invoke(jda, channelId);
            if (textChannel == null) {
                plugin.getLogger().warning("DiscordSRV bridge: channel '" + channelId + "' not found!");
                return;
            }

            Object embedBuilder = Class.forName("net.dv8tion.jda.api.EmbedBuilder").getDeclaredConstructor().newInstance();
            embedBuilder.getClass().getMethod("setTitle", String.class).invoke(embedBuilder, "📜 " + capitalize(category));
            embedBuilder.getClass().getMethod("setDescription", String.class).invoke(embedBuilder, headline);
            embedBuilder.getClass().getMethod("setColor", int.class).invoke(embedBuilder, embedColor);
            if (includeTimestamp) {
                embedBuilder.getClass().getMethod("setTimestamp", Class.forName("java.time.OffsetDateTime")).invoke(embedBuilder, java.time.OffsetDateTime.now());
            }
            embedBuilder.getClass().getMethod("setFooter", String.class).invoke(embedBuilder, "TownyPolitics Chronicle");

            Object embed = embedBuilder.getClass().getMethod("build").invoke(embedBuilder);
            textChannel.getClass().getMethod("sendMessageEmbeds", embed.getClass()).invoke(textChannel, embed);

        } catch (ClassNotFoundException e) {
            // DiscordSRV not using JDA or different version - silent fail
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "DiscordSRV bridge failed to send message", e);
        }
    }

    private String capitalize(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + str.substring(1);
    }

    public boolean isEnabled() {
        return enabled && discordSRV != null && discordSRV.isEnabled();
    }

    public void reload() {
        loadConfig();
    }
}
