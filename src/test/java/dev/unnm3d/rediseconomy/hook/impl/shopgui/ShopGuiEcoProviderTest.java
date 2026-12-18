package dev.unnm3d.rediseconomy.hook.impl.shopgui;

import dev.unnm3d.rediseconomy.RedisEconomyPlugin;
import dev.unnm3d.rediseconomy.currency.CurrenciesManager;
import dev.unnm3d.rediseconomy.currency.Currency;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * ShopGUIPlus upper-cases currency identifiers, RedisEconomy currency names are case-sensitive:
 * a lower-case currency such as "shard" must still reach its RedisEconomy currency.
 */
class ShopGuiEcoProviderTest {

    private final UUID player = UUID.randomUUID();
    private Currency shard;
    private ShopGuiEcoProvider provider;

    @BeforeEach
    void setUp() {
        final Currency vault = mock(Currency.class);
        when(vault.getCurrencyName()).thenReturn("vault");
        shard = mock(Currency.class);
        when(shard.getCurrencyName()).thenReturn("shard");
        when(shard.getBalance(player)).thenReturn(4000d);
        when(shard.has(player, 4000d)).thenReturn(true);

        final CurrenciesManager currenciesManager = mock(CurrenciesManager.class);
        when(currenciesManager.getCurrencies()).thenReturn(List.of(vault, shard));
        when(currenciesManager.getDefaultCurrency()).thenReturn(vault);
        // Case-sensitive, like the real HashMap lookup
        when(currenciesManager.getCurrencyByName("vault")).thenReturn(vault);
        when(currenciesManager.getCurrencyByName("shard")).thenReturn(shard);
        when(currenciesManager.getUsernameFromUUIDCache(player)).thenReturn("Steve");

        final RedisEconomyPlugin plugin = mock(RedisEconomyPlugin.class);
        when(plugin.getCurrenciesManager()).thenReturn(currenciesManager);
        provider = new ShopGuiEcoProvider(plugin);
    }

    @Test
    void lowerCaseCurrencyIsFoundThroughShopGuiIdentifier() {
        final net.brcdev.shopgui.economy.Currency shopCurrency = provider.getCurrency("shard");

        assertThat(shopCurrency.getIdentifier()).isEqualTo("SHARD");
        assertThat(shopCurrency.getBalance(player)).isEqualTo(4000d);
        assertThat(shopCurrency.has(player, 4000d)).isTrue();
    }

    @Test
    void withdrawAndDepositReachTheRedisEconomyCurrency() {
        final net.brcdev.shopgui.economy.Currency shopCurrency = provider.getCurrency("shard");

        shopCurrency.withdraw(player, 4000d);
        shopCurrency.deposit(player, 250d);

        verify(shard).withdrawPlayer(player, "Steve", 4000d, "ShopGUIPlus");
        verify(shard).depositPlayer(player, "Steve", 250d, "ShopGUIPlus");
    }

    @Test
    void defaultCurrencyIsTheRedisEconomyDefault() {
        assertThat(provider.getDefaultCurrency().getIdentifier()).isEqualTo("VAULT");
    }
}
