package com.custom.townypolitics;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import com.palmergames.bukkit.towny.object.Town;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class LawManager {

    private final TownyPolitics plugin;
    private final DataManager dataManager;

    public LawManager(TownyPolitics plugin, DataManager dataManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
    }

    public List<NationalLaw> getActiveLaws(UUID nationUuid) {
        List<NationalLaw> active = new ArrayList<>();
        for (String raw : dataManager.getActiveLawNames(nationUuid)) {
            NationalLaw law = NationalLaw.fromString(raw);
            if (law != null) active.add(law);
        }
        return active;
    }

    public boolean hasLaw(UUID nationUuid, NationalLaw law) {
        return dataManager.getActiveLawNames(nationUuid).contains(law.name());
    }

    public boolean isMartialLawActive(UUID nationUuid) {
        return hasLaw(nationUuid, NationalLaw.MARTIAL_LAW);
    }

    /**
     * Checks if any town in the nation is currently under an active SiegeWar siege.
     */
    public boolean isNationUnderSiege(Nation nation) {
        if (!Bukkit.getPluginManager().isPluginEnabled("SiegeWar")) return false;
        try {
            Class<?> apiClass = Class.forName("com.gmail.goosius.siegewar.SiegeWarAPI");
            Method hasSiegeMethod = apiClass.getMethod("hasSiege", Town.class);
            Method getSiegeMethod = apiClass.getMethod("getSiege", Town.class);

            for (Town town : nation.getTowns()) {
                Boolean hasSiege = (Boolean) hasSiegeMethod.invoke(null, town);
                if (Boolean.TRUE.equals(hasSiege)) {
                    Object siege = getSiegeMethod.invoke(null, town);
                    if (siege != null) {
                        Method isActiveMethod = siege.getClass().getMethod("isActive");
                        Object active = isActiveMethod.invoke(siege);
                        if (Boolean.TRUE.equals(active)) return true;
                    }
                }
            }
        } catch (Exception ignored) {
            // Fallback: check if nation has active Towny enemies when SiegeWar reflection isn't matched
        }
        return false;
    }

    /**
     * Returns true if the nation is currently at war (has enemies in Towny or an active siege).
     */
    public boolean isNationAtWar(Nation nation) {
        return !nation.getEnemies().isEmpty() || isNationUnderSiege(nation);
    }

    /**
     * Maximum allowed active laws: 1 in peace, 2 in war.
     */
    public int getMaxAllowedLaws(Nation nation) {
        return isNationAtWar(nation)
                ? plugin.getConfig().getInt("laws.max-laws-war", 2)
                : plugin.getConfig().getInt("laws.max-laws-peace", 1);
    }

    public String toggleLaw(Nation nation, NationalLaw law) {
        UUID uuid = nation.getUUID();
        List<String> current = new ArrayList<>(dataManager.getActiveLawNames(uuid));

        if (current.contains(law.name())) {
            current.remove(law.name());
            dataManager.setActiveLawNames(uuid, current);
            broadcastNation(nation, "§6[National Law] §eRepealed §b" + law.getDisplayName() + "§e.");
            return "§eRepealed §b" + law.getDisplayName() + "§e.";
        }

        // Check max law limit (1 in peace, 2 in war)
        int maxLaws = getMaxAllowedLaws(nation);
        if (current.size() >= maxLaws) {
            return "§cLaw limit reached! You can only have §e" + maxLaws + " §cactive law(s) during "
                    + (isNationAtWar(nation) ? "wartime" : "peacetime") + ". Repeal one first.";
        }

        // Martial Law checks: Central-Wing only + active siege required
        if (law.isCentralWingOnly()) {
            Ideology ideology = dataManager.getIdeology(uuid);
            if (ideology.getWing() != Ideology.Wing.CENTER) {
                return "§cOnly Central-Winged nations (Democracy, Liberalism, Republic) can enact " + law.getDisplayName() + "!";
            }
        }

        if (law.requiresActiveSiege() && !isNationUnderSiege(nation)) {
            return "§c" + law.getDisplayName() + " can only be activated while a town in your nation is being sieged!";
        }

        current.add(law.name());
        dataManager.setActiveLawNames(uuid, current);
        broadcastNation(nation, "§6[National Law] §aEnacted §b" + law.getDisplayName() + "§a!");
        return "§aEnacted §b" + law.getDisplayName() + "§a!";
    }

    /**
     * Periodic tick: enforces law limits when transitioning from war -> peace,
     * and automatically lifts Martial Law if no town is being sieged anymore.
     */
    public void tickLaws() {
        for (Nation nation : TownyAPI.getInstance().getNations()) {
            UUID uuid = nation.getUUID();
            List<String> active = new ArrayList<>(dataManager.getActiveLawNames(uuid));
            if (active.isEmpty()) continue;

            boolean changed = false;

            if (active.contains(NationalLaw.MARTIAL_LAW.name()) && !isNationUnderSiege(nation)) {
                active.remove(NationalLaw.MARTIAL_LAW.name());
                changed = true;
                broadcastNation(nation, "§6[Martial Law] §eAll sieges on your nation have ended. §bMartial Law §ehas been automatically lifted and elections may resume.");
            }

            int maxAllowed = getMaxAllowedLaws(nation);
            while (active.size() > maxAllowed) {
                String removed = active.remove(active.size() - 1);
                NationalLaw law = NationalLaw.fromString(removed);
                changed = true;
                broadcastNation(nation, "§6[National Law] §ePeacetime law limit reached. §b"
                        + (law != null ? law.getDisplayName() : removed) + " §ehas expired.");
            }

            if (changed) {
                dataManager.setActiveLawNames(uuid, active);
            }
        }
    }

    // --- Aggregated Law Modifiers ---
    public double getTotalStabilityModifier(UUID nationUuid) {
        return getActiveLaws(nationUuid).stream().mapToDouble(NationalLaw::getStabilityModifier).sum();
    }

    public double getTotalMilitaryDamageBonus(UUID nationUuid) {
        return getActiveLaws(nationUuid).stream().mapToDouble(NationalLaw::getMilitaryDamageBonus).sum();
    }

    public double getTotalExtraDepositTax(UUID nationUuid) {
        return getActiveLaws(nationUuid).stream().mapToDouble(NationalLaw::getExtraDepositTax).sum();
    }

    public double getTotalUpkeepMultiplier(UUID nationUuid) {
        double mult = 1.0;
        for (NationalLaw law : getActiveLaws(nationUuid)) {
            mult *= law.getUpkeepMultiplier();
        }
        return mult;
    }

    public double getTotalCropGrowthBonus(UUID nationUuid) {
        return getActiveLaws(nationUuid).stream().mapToDouble(NationalLaw::getCropGrowthBonus).sum();
    }

    public boolean isDissidentVotingBlocked(UUID nationUuid) {
        return getActiveLaws(nationUuid).stream().anyMatch(NationalLaw::blocksDissidentVoting);
    }

    private void broadcastNation(Nation nation, String message) {
        for (Resident res : nation.getResidents()) {
            Player p = Bukkit.getPlayer(res.getUUID());
            if (p != null && p.isOnline()) {
                p.sendMessage(Component.text(message));
            }
        }
    }
}
