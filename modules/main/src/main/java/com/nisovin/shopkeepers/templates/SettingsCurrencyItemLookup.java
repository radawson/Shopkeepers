package com.nisovin.shopkeepers.templates;

import org.checkerframework.checker.nullness.qual.Nullable;

import com.nisovin.shopkeepers.currency.Currencies;
import com.nisovin.shopkeepers.currency.Currency;

/**
 * Resolves template currency keywords from the currently loaded Shopkeepers currencies.
 */
public final class SettingsCurrencyItemLookup implements CurrencyItemLookup {

	/**
	 * Shared instance.
	 */
	public static final SettingsCurrencyItemLookup INSTANCE = new SettingsCurrencyItemLookup();

	private SettingsCurrencyItemLookup() {
	}

	@Override
	public @Nullable Object getCurrencyItemData(CurrencyKeyword keyword) {
		if (keyword == CurrencyKeyword.BASE) {
			return Currencies.getBase().getItemData().serialize();
		}
		if (keyword == CurrencyKeyword.HIGH) {
			Currency highCurrency = Currencies.getHighOrNull();
			if (highCurrency == null) {
				return null;
			}
			return highCurrency.getItemData().serialize();
		}
		return null;
	}
}
