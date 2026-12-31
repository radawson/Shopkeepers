package com.nisovin.shopkeepers.templates;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.checkerframework.checker.nullness.qual.Nullable;

import com.nisovin.shopkeepers.util.java.Validate;

/**
 * Resolves currency keywords in a {@link TradeTemplate} to concrete item data.
 */
public final class TradeTemplateResolver {

	private TradeTemplateResolver() {
	}

	/**
	 * Resolves one template item.
	 *
	 * @param spec
	 *            the template item
	 * @param currencies
	 *            the currency item lookup
	 * @return the resolved item
	 * @throws TradeTemplateException
	 *             if a currency keyword cannot be resolved
	 */
	public static ResolvedTemplateItem resolveItem(
			TemplateItemSpec spec,
			CurrencyItemLookup currencies
	) throws TradeTemplateException {
		Validate.notNull(spec, "spec is null");
		Validate.notNull(currencies, "currencies is null");

		if (!spec.isCurrency()) {
			Object itemData = Validate.notNull(spec.getItemData(), "itemData is null");
			return new ResolvedTemplateItem(withAmount(itemData, spec.getAmount()), spec.getAmount());
		}

		CurrencyKeyword keyword = Validate.notNull(spec.getCurrencyKeyword(), "currencyKeyword is null");
		Object currencyItemData = currencies.getCurrencyItemData(keyword);
		if (currencyItemData == null) {
			throw new TradeTemplateException("Currency '" + keyword.getKeyword()
					+ "' is not configured.");
		}
		return new ResolvedTemplateItem(
				withAmount(currencyItemData, spec.getAmount()),
				spec.getAmount()
		);
	}

	/**
	 * Resolves every item of every trade.
	 *
	 * @param template
	 *            the template
	 * @param currencies
	 *            the currency item lookup
	 * @return the resolved trades, each as a list of result, item1, and optional item2
	 * @throws TradeTemplateException
	 *             if a currency keyword cannot be resolved
	 */
	public static List<ResolvedTrade> resolve(
			TradeTemplate template,
			CurrencyItemLookup currencies
	) throws TradeTemplateException {
		Validate.notNull(template, "template is null");
		List<ResolvedTrade> resolvedTrades = new ArrayList<>(template.getTrades().size());
		int tradeNumber = 1;
		for (TradeTemplateEntry entry : template.getTrades()) {
			try {
				ResolvedTemplateItem result = resolveItem(entry.getResult(), currencies);
				ResolvedTemplateItem item1 = resolveItem(entry.getItem1(), currencies);
				@Nullable TemplateItemSpec item2Spec = entry.getItem2();
				ResolvedTemplateItem item2 = item2Spec != null
						? resolveItem(item2Spec, currencies)
						: null;
				resolvedTrades.add(new ResolvedTrade(result, item1, item2));
			} catch (TradeTemplateException e) {
				throw new TradeTemplateException("Trade " + tradeNumber + ": " + e.getMessage(), e);
			}
			tradeNumber++;
		}
		return resolvedTrades;
	}

	/**
	 * Copies item data and writes the given stack amount as {@code count}.
	 *
	 * @param itemData
	 *            the item data
	 * @param amount
	 *            the stack amount
	 * @return the item data with the amount applied
	 */
	public static Object withAmount(Object itemData, int amount) {
		Validate.notNull(itemData, "itemData is null");
		if (itemData instanceof String material) {
			Map<String, Object> map = new LinkedHashMap<>();
			map.put("id", material);
			map.put("count", amount);
			return map;
		}
		if (itemData instanceof Map<?, ?> map) {
			Map<String, Object> copy = new LinkedHashMap<>();
			for (Map.Entry<?, ?> entry : map.entrySet()) {
				if (entry.getKey() == null) {
					continue;
				}
				copy.put(String.valueOf(entry.getKey()), entry.getValue());
			}
			copy.put("count", amount);
			return copy;
		}
		return itemData;
	}

	/**
	 * One resolved trade.
	 */
	public static final class ResolvedTrade {

		private final ResolvedTemplateItem result;
		private final ResolvedTemplateItem item1;
		private final @Nullable ResolvedTemplateItem item2;

		ResolvedTrade(
				ResolvedTemplateItem result,
				ResolvedTemplateItem item1,
				@Nullable ResolvedTemplateItem item2
		) {
			this.result = result;
			this.item1 = item1;
			this.item2 = item2;
		}

		/**
		 * Gets the result item.
		 *
		 * @return the result item
		 */
		public ResolvedTemplateItem getResult() {
			return result;
		}

		/**
		 * Gets the first cost item.
		 *
		 * @return the first cost item
		 */
		public ResolvedTemplateItem getItem1() {
			return item1;
		}

		/**
		 * Gets the second cost item.
		 *
		 * @return the second cost item, or <code>null</code>
		 */
		public @Nullable ResolvedTemplateItem getItem2() {
			return item2;
		}
	}
}
