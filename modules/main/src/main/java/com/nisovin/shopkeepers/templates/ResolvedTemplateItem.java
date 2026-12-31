package com.nisovin.shopkeepers.templates;

import com.nisovin.shopkeepers.util.java.Validate;

/**
 * A template item after currency keywords have been replaced with concrete item data.
 */
public final class ResolvedTemplateItem {

	private final Object itemData;
	private final int amount;

	/**
	 * Creates a new {@link ResolvedTemplateItem}.
	 *
	 * @param itemData
	 *            the item data in Shopkeepers config item-data format
	 * @param amount
	 *            the stack amount
	 */
	public ResolvedTemplateItem(Object itemData, int amount) {
		Validate.notNull(itemData, "itemData is null");
		this.itemData = itemData;
		this.amount = amount;
	}

	/**
	 * Gets the item data.
	 *
	 * @return the item data
	 */
	public Object getItemData() {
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
