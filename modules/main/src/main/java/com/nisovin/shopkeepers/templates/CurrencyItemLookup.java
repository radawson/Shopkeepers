package com.nisovin.shopkeepers.templates;

import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Looks up the configured currency item data used to resolve template keywords.
 */
public interface CurrencyItemLookup {

	/**
	 * Gets the item data for the given currency keyword.
	 *
	 * @param keyword
	 *            the currency keyword
	 * @return the item data in Shopkeepers config item-data format, or <code>null</code> if that
	 *         currency is not configured
	 */
	public @Nullable Object getCurrencyItemData(CurrencyKeyword keyword);
}
