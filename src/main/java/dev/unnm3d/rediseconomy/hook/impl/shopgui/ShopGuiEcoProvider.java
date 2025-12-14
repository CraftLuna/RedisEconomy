package dev.unnm3d.rediseconomy.hook.impl.shopgui;

import dev.unnm3d.rediseconomy.RedisEconomyPlugin;
import dev.unnm3d.rediseconomy.currency.Currency;
import net.brcdev.shopgui.provider.economy.EconomyProvider;
import org.bukkit.Bukkit;

import java.util.UUID;

public class ShopGuiEcoProvider extends EconomyProvider {
    private final RedisEconomyPlugin plugin;

    public ShopGuiEcoProvider (RedisEconomyPlugin plugin) {
        this.plugin = plugin;
        this.loadCurrencies();
    }

    private void loadCurrencies() {
        for (Currency currency : plugin.getCurrenciesManager().getCurrencies()) {
            net.brcdev.shopgui.economy.Currency shopCurrency = new net.brcdev.shopgui.economy.Currency(currency.getCurrencyName(), currency.getCurrencyName(), "", "", "", "") {
                @Override
                public double getBalance(UUID uuid) {
                    return currency.getBalance(uuid);
                }

                @Override
                public void deposit(UUID uuid, double v) {
                    currency.depositPlayer(Bukkit.getOfflinePlayer(uuid), v);
                }

                @Override
                public void withdraw(UUID uuid, double v) {
                    currency.withdrawPlayer(Bukkit.getOfflinePlayer(uuid), v);
                }
            };
            addCurrency(shopCurrency);
            if (currency.getCurrencyName().equalsIgnoreCase("vault")) {
                setDefaultCurrency(shopCurrency);
            }
        }
    }

    @Override
    public String getName() {
        return "RedisEconomy";
    }
}