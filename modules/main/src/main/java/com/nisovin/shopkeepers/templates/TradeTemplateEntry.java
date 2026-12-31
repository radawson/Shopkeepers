package com.nisovin.shopkeepers.templates;

import org.checkerframework.checker.nullness.qual.Nullable;

import com.nisovin.shopkeepers.util.java.Validate;

/**
 * One trade inside a {@link TradeTemplate}.
 */
public final class TradeTemplateEntry {

	private final TemplateItemSpec result;
	private final TemplateItemSpec item1;
	private final @Nullable TemplateItemSpec item2;

	/**
	 * Creates a new {@link TradeTemplateEntry}.
	 *
	 * @param result
	 *            the result item
	 * @param item1
	 *            the first cost item
	 * @param item2
	 *            the optional second cost item
	 */
	public TradeTemplateEntry(
			TemplateItemSpec result,
			TemplateItemSpec item1,
			@Nullable TemplateItemSpec item2
	) {
		Validate.notNull(result, "result is null");
		Validate.notNull(item1, "item1 is null");
		this.result = result;
		this.item1 = item1;
		this.item2 = item2;
	}

	/**
	 * Gets the result item.
	 *
	 * @return the result item
	 */
	public TemplateItemSpec getResult() {
		return result;
	}

	/**
	 * Gets the first cost item.
	 *
	 * @return the first cost item
	 */
	public TemplateItemSpec getItem1() {
		return item1;
	}

	/**
	 * Gets the second cost item.
	 *
	 * @return the second cost item, or <code>null</code> if the trade has one cost item
	 */
	public @Nullable TemplateItemSpec getItem2() {
		return item2;
	}
}
