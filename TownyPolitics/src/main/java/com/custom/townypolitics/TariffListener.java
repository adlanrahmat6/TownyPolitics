package com.custom.townypolitics;

import com.ghostchu.quickshop.api.event.ShopSuccessPurchaseEvent;
import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import com.palmergames.bukkit.towny.object.Town;
import com.palmergames.bukkit.towny.object.TownBlock;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.RegisteredServiceProvider;

public class TariffListener implements Listener {

    private final TownyPolitics plugin;
    private final DataManager dataManager;
    private Economy econ;

    public TariffListener(TownyPolitics plugin, DataManager dataManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        RegisteredServiceProvider<Economy> rsp = Bukkit.getServicesManager().getRegistration(Economy.class);
        if (rsp != null) {
            this.econ = rsp.getProvider();
        }
    }

    @EventHandler
    public void onShopPurchase(ShopSuccessPurchaseEvent event) {
        if (econ == null) return;

        Player buyer = Bukkit.getPlayer(event.getPurchaser().getUniqueId());
        if (buyer == null) return;

        TownBlock tb = TownyAPI.getInstance().getTownBlock(event.getShop().getLocation());
        if (tb == null || !tb.hasTown()) return;

        Town shopTown = tb.getTownOrNull();
        if (shopTown == null || !shopTown.hasNation()) return;

        Nation shopNation = shopTown.getNationOrNull();
        Resident buyerRes = TownyAPI.getInstance().getResident(buyer);
        Nation buyerNation = (buyerRes != null) ? buyerRes.getNationOrNull() : null;

        // Only apply tariff to foreign trade (buyer is not in the shop's nation)
        if (shopNation == null || shopNation.equals(buyerNation)) return;

        double tariffRate = dataManager.getTariffRate(shopNation.getUUID());
        if (tariffRate <= 0.0) return;

        double total = event.getBalanceWithoutTax();
        double tax = total * (tariffRate / 100.0);

        if (econ.has(buyer, tax)) {
            econ.withdrawPlayer(buyer, tax);
            shopNation.getAccount().deposit(tax, "Foreign trade tariff from " + buyer.getName());
            buyer.sendMessage(String.format("§6[Tariff] §ePaid §c$%.2f §e(%.1f%%) foreign trade tariff to §b%s§e.",
                    tax, tariffRate, shopNation.getName()));
        }
    }
}