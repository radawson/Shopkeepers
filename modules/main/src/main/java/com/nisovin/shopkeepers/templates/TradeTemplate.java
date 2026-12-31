package com.nisovin.shopkeepers.templates;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.nisovin.shopkeepers.util.java.Validate;

/**
 * A named list of admin shop trades loaded from a template file.
 */
public final class TradeTemplate {

	private final String name;
	private final List<TradeTemplateEntry> trades;

	/**
	 * Creates a new {@link TradeTemplate}.
	 *
	 * @param name
	 *            the template name
	 * @param trades
	 *            the trades
	 */
	public TradeTemplate(String name, List<? extends TradeTemplateEntry> trades) {
		Validate.notEmpty(name, "name is null or empty");
		Validate.notNull(trades, "trades is null");
		Validate.noNullElements(trades, "trades contains null");
		this.name = name;
		this.trades = Collections.unmodifiableList(new ArrayList<>(trades));
	}

	/**
	 * Gets the template name.
	 *
	 * @return the template name
	 */
	public String getName() {
		return name;
	}

	/**
	 * Gets the trades.
	 *
	 * @return an unmodifiable view of the trades
	 */
	public List<? extends TradeTemplateEntry> getTrades() {
		return trades;
	}
}
