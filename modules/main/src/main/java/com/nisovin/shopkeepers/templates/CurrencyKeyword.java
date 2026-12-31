package com.nisovin.shopkeepers.templates;

import org.checkerframework.checker.nullness.qual.Nullable;

import com.nisovin.shopkeepers.util.java.StringUtils;

/**
 * Keywords that refer to the configured currency items inside trade templates.
 */
public enum CurrencyKeyword {

	/**
	 * The base currency item ({@code currency-item}).
	 */
	BASE("currency", "base", "base-currency"),
	/**
	 * The high currency item ({@code high-currency-item}).
	 */
	HIGH("high-currency", "high_currency", "high");

	private final String[] aliases;

	CurrencyKeyword(String... aliases) {
		this.aliases = aliases;
	}

	/**
	 * Parses a currency keyword.
	 *
	 * @param input
	 *            the raw keyword, can be <code>null</code>
	 * @return the matching keyword, or <code>null</code> if the input is not a currency keyword
	 */
	public static @Nullable CurrencyKeyword parse(@Nullable String input) {
		if (input == null) {
			return null;
		}
		String normalized = StringUtils.normalize(input);
		for (CurrencyKeyword keyword : values()) {
			for (String alias : keyword.aliases) {
				if (normalized.equals(StringUtils.normalize(alias))) {
					return keyword;
				}
			}
		}
		return null;
	}

	/**
	 * Gets the canonical keyword used in templates and exports.
	 *
	 * @return the canonical keyword
	 */
	public String getKeyword() {
		return aliases[0];
	}
}
