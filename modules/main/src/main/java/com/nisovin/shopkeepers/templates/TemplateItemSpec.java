package com.nisovin.shopkeepers.templates;

import org.checkerframework.checker.nullness.qual.Nullable;

import com.nisovin.shopkeepers.util.java.Validate;

/**
 * One item entry inside a trade template, before currency keywords are resolved.
 */
public final class TemplateItemSpec {

	private final @Nullable CurrencyKeyword currencyKeyword;
	private final @Nullable Object itemData;
	private final int amount;

	private TemplateItemSpec(
			@Nullable CurrencyKeyword currencyKeyword,
			@Nullable Object itemData,
			int amount
	) {
		this.currencyKeyword = currencyKeyword;
		this.itemData = itemData;
		this.amount = amount;
	}

	/**
	 * Creates a currency keyword item.
	 *
	 * @param currencyKeyword
	 *            the currency keyword
	 * @param amount
	 *            the stack amount
	 * @return the item spec
	 */
	public static TemplateItemSpec currency(CurrencyKeyword currencyKeyword, int amount) {
		Validate.notNull(currencyKeyword, "currencyKeyword is null");
		return new TemplateItemSpec(currencyKeyword, null, amount);
	}

	/**
	 * Creates an item spec from Shopkeepers item data.
	 *
	 * @param itemData
	 *            the item data, in the same format as Shopkeepers config item data
	 * @param amount
	 *            the stack amount
	 * @return the item spec
	 */
	public static TemplateItemSpec item(Object itemData, int amount) {
		Validate.notNull(itemData, "itemData is null");
		return new TemplateItemSpec(null, itemData, amount);
	}

	/**
	 * Checks whether this item refers to a configured currency item.
	 *
	 * @return <code>true</code> if this is a currency keyword
	 */
	public boolean isCurrency() {
		return currencyKeyword != null;
	}

	/**
	 * Gets the currency keyword.
	 *
	 * @return the currency keyword, or <code>null</code> if this is a regular item
	 */
	public @Nullable CurrencyKeyword getCurrencyKeyword() {
		return currencyKeyword;
	}

	/**
	 * Gets the raw item data.
	 *
	 * @return the item data, or <code>null</code> if this is a currency keyword
	 */
	public @Nullable Object getItemData() {
		return itemData;
	}

	/**
	 * Gets the stack amount.
	 *
	 * @return the amount
	 */
	public int getAmount() {
		return amount;
	}
}
