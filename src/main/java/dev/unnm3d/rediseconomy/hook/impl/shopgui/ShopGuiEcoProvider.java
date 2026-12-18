package dev.unnm3d.rediseconomy.hook.impl.shopgui;

import dev.unnm3d.rediseconomy.RedisEconomyPlugin;
import dev.unnm3d.rediseconomy.currency.CurrenciesManager;
import dev.unnm3d.rediseconomy.currency.Currency;
import net.brcdev.shopgui.provider.economy.EconomyProvider;

import java.util.UUID;

/**
 * Exposes every RedisEconomy currency to ShopGUIPlus (multi-currency economy API, ShopGUIPlus 1.114.0+).
 * <p>
 * ShopGUIPlus reads prefixes, suffixes and the default currency of a custom provider from the
 * <code>economyTypes.CUSTOM</code> section of its config right after registration, so the currencies
 * have to be added in the constructor.
 */
public class ShopGuiEcoProvider extends EconomyProvider {

    private static final String TRANSACTION_REASON = "ShopGUIPlus";

    private final CurrenciesManager currenciesManager;

    public ShopGuiEcoProvider(RedisEconomyPlugin plugin) {
        this.currenciesManager = plugin.getCurrenciesManager();
        this.loadCurrencies();
    }

    private void loadCurrencies() {
        final Currency defaultCurrency = currenciesManager.getDefaultCurrency();
        for (Currency currency : currenciesManager.getCurrencies()) {
            final net.brcdev.shopgui.economy.Currency shopCurrency = new RedisShopCurrency(currency);
            addCurrency(shopCurrency);
            if (currency == defaultCurrency) {
                setDefaultCurrency(shopCurrency);
            }
        }
    }

    @Override
    public String getName() {
        return "RedisEconomy";
    }

    private final class RedisShopCurrency extends net.brcdev.shopgui.economy.Currency {

        /**
         * RedisEconomy currency names are case-sensitive, while ShopGUIPlus upper-cases the identifier it is
         * given ("shard" becomes "SHARD"), so {@link #getIdentifier()} cannot be used to find the currency again.
         */
        private final String currencyName;

        private RedisShopCurrency(Currency currency) {
            super(currency.getCurrencyName(), currency.getCurrencyName(), "", "", "", "");
            this.currencyName = currency.getCurrencyName();
        }

        /**
         * Looked up on every call: "/rediseconomy reload" replaces the currency instances and shuts the old
         * ones down, so a cached reference would silently stop saving balances after a reload.
         */
        private Currency currency() {
            return currenciesManager.getCurrencyByName(currencyName);
        }

        @Override
        public double getBalance(UUID uuid) {
            final Currency currency = currency();
            return currency == null ? 0d : currency.getBalance(uuid);
        }

        @Override
        public void deposit(UUID uuid, double amount) {
            final Currency currency = currency();
            if (currency == null) return;
            currency.depositPlayer(uuid, currenciesManager.getUsernameFromUUIDCache(uuid), amount, TRANSACTION_REASON);
        }

        @Override
        public void withdraw(UUID uuid, double amount) {
            final Currency currency = currency();
            if (currency == null) return;
            currency.withdrawPlayer(uuid, currenciesManager.getUsernameFromUUIDCache(uuid), amount, TRANSACTION_REASON);
        }

        /**
         * A withdraw also takes the transaction tax (unless the tax is pay-only), so check the taxed amount:
         * otherwise ShopGUIPlus would hand out the item while the withdraw fails for insufficient funds.
         */
        @Override
        public boolean has(UUID uuid, double amount) {
            final Currency currency = currency();
            if (currency == null) return false;
            final double taxed = amount + (currency.isTaxOnlyPay() ? 0d : amount * currency.getTransactionTax());
            return currency.has(uuid, taxed);
        }
    }
}
