package com.nisovin.shopkeepers.templates;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.checkerframework.checker.nullness.qual.Nullable;
import org.yaml.snakeyaml.Yaml;

import com.nisovin.shopkeepers.util.java.Validate;

/**
 * Parses admin shop trade templates from YAML maps or YAML text.
 * <p>
 * Item data uses the same format as Shopkeepers config items: a compact material id, or a map with
 * {@code id} and optional {@code components}. The keywords {@code currency} and
 * {@code high-currency} refer to the configured currency items.
 */
public final class TradeTemplateParser {

	static final int MIN_AMOUNT = 1;
	static final int MAX_AMOUNT = 99;

	private TradeTemplateParser() {
	}

	/**
	 * Parses a template from YAML text.
	 *
	 * @param name
	 *            the template name
	 * @param yamlText
	 *            the YAML text
	 * @return the parsed template
	 * @throws TradeTemplateException
	 *             if the YAML is invalid
	 */
	public static TradeTemplate parseYaml(String name, String yamlText) throws TradeTemplateException {
		Validate.notNull(yamlText, "yamlText is null");
		Object loaded;
		try {
			loaded = new Yaml().load(yamlText);
		} catch (RuntimeException e) {
			throw new TradeTemplateException("Template '" + name + "' is not valid YAML: "
					+ e.getMessage(), e);
		}
		if (loaded == null) {
			throw new TradeTemplateException("Template '" + name + "' is empty.");
		}
		if (!(loaded instanceof Map<?, ?> map)) {
			throw new TradeTemplateException("Template '" + name
					+ "' must be a YAML mapping with a 'trades' list.");
		}
		return parse(name, map);
	}

	/**
	 * Parses a template from a YAML mapping.
	 *
	 * @param name
	 *            the template name
	 * @param root
	 *            the YAML mapping
	 * @return the parsed template
	 * @throws TradeTemplateException
	 *             if the mapping is invalid
	 */
	public static TradeTemplate parse(String name, Map<?, ?> root) throws TradeTemplateException {
		Validate.notEmpty(name, "name is null or empty");
		Validate.notNull(root, "root is null");

		Object tradesData = root.get("trades");
		if (tradesData == null) {
			throw new TradeTemplateException("Template '" + name + "' is missing a 'trades' list.");
		}
		if (!(tradesData instanceof List<?> tradesList)) {
			throw new TradeTemplateException("Template '" + name + "': 'trades' must be a list.");
		}
		if (tradesList.isEmpty()) {
			throw new TradeTemplateException("Template '" + name + "' does not contain any trades.");
		}

		List<TradeTemplateEntry> trades = new ArrayList<>(tradesList.size());
		for (int i = 0; i < tradesList.size(); i++) {
			Object tradeData = tradesList.get(i);
			int tradeNumber = i + 1;
			if (!(tradeData instanceof Map<?, ?> tradeMap)) {
				throw new TradeTemplateException("Template '" + name + "', trade " + tradeNumber
						+ ": each trade must be a mapping with 'result' and 'item1'.");
			}
			trades.add(parseTrade(name, tradeNumber, tradeMap));
		}
		return new TradeTemplate(name, trades);
	}

	private static TradeTemplateEntry parseTrade(
			String templateName,
			int tradeNumber,
			Map<?, ?> tradeMap
	) throws TradeTemplateException {
		TemplateItemSpec result = parseRequiredItem(
				templateName,
				tradeNumber,
				tradeMap,
				"result",
				"result-amount"
		);
		TemplateItemSpec item1 = parseRequiredItem(
				templateName,
				tradeNumber,
				tradeMap,
				"item1",
				"item1-amount"
		);
		TemplateItemSpec item2 = parseOptionalItem(
				templateName,
				tradeNumber,
				tradeMap,
				"item2",
				"item2-amount"
		);
		return new TradeTemplateEntry(result, item1, item2);
	}

	private static TemplateItemSpec parseRequiredItem(
			String templateName,
			int tradeNumber,
			Map<?, ?> tradeMap,
			String itemKey,
			String amountKey
	) throws TradeTemplateException {
		if (!tradeMap.containsKey(itemKey) || tradeMap.get(itemKey) == null) {
			throw new TradeTemplateException("Template '" + templateName + "', trade " + tradeNumber
					+ ": missing '" + itemKey + "'.");
		}
		return parseItem(templateName, tradeNumber, itemKey, tradeMap.get(itemKey),
				tradeMap.get(amountKey));
	}

	private static @Nullable TemplateItemSpec parseOptionalItem(
			String templateName,
			int tradeNumber,
			Map<?, ?> tradeMap,
			String itemKey,
			String amountKey
	) throws TradeTemplateException {
		if (!tradeMap.containsKey(itemKey) || tradeMap.get(itemKey) == null) {
			if (tradeMap.get(amountKey) != null) {
				throw new TradeTemplateException("Template '" + templateName + "', trade "
						+ tradeNumber + ": '" + amountKey + "' was set without '" + itemKey + "'.");
			}
			return null;
		}
		return parseItem(templateName, tradeNumber, itemKey, tradeMap.get(itemKey),
				tradeMap.get(amountKey));
	}

	static TemplateItemSpec parseItem(
			String templateName,
			int tradeNumber,
			String itemKey,
			Object rawItem,
			@Nullable Object amountOverride
	) throws TradeTemplateException {
		String location = "Template '" + templateName + "', trade " + tradeNumber + ", " + itemKey;

		if (rawItem instanceof String itemString) {
			String trimmed = itemString.trim();
			if (trimmed.isEmpty()) {
				throw new TradeTemplateException(location + ": item is empty.");
			}
			int amount = parseAmount(location, amountOverride, MIN_AMOUNT);
			CurrencyKeyword keyword = CurrencyKeyword.parse(trimmed);
			if (keyword != null) {
				return TemplateItemSpec.currency(keyword, amount);
			}
			return TemplateItemSpec.item(trimmed, amount);
		}

		if (!(rawItem instanceof Map<?, ?> itemMap)) {
			throw new TradeTemplateException(location
					+ ": item must be a material id, a currency keyword, or an item-data mapping.");
		}

		Object itemKeyword = firstPresent(itemMap, "item", "currency");
		if (itemKeyword instanceof String keywordString) {
			CurrencyKeyword keyword = CurrencyKeyword.parse(keywordString);
			if (keyword != null) {
				int amount = parseAmount(location, firstAmount(amountOverride, itemMap), MIN_AMOUNT);
				return TemplateItemSpec.currency(keyword, amount);
			}
		}

		Map<?, ?> itemDataMap = itemMap;
		if (itemMap.containsKey("item") && !itemMap.containsKey("id")
				&& !itemMap.containsKey("type")) {
			Object itemValue = itemMap.get("item");
			if (!(itemValue instanceof String materialValue)) {
				throw new TradeTemplateException(location
						+ ": item must be a material id or a currency keyword.");
			}
			String material = materialValue.trim();
			if (material.isEmpty()) {
				throw new TradeTemplateException(location + ": item is empty.");
			}
			if (!hasItemDataBesidesShorthand(itemMap)) {
				int amount = parseAmount(location, firstAmount(amountOverride, itemMap), MIN_AMOUNT);
				return TemplateItemSpec.item(material, amount);
			}
			// Keep sibling item data such as components by treating the shorthand 'item' key as
			// the config 'id' key.
			itemDataMap = withMaterialId(itemMap, material);
		}

		Object itemData = copyItemData(itemDataMap);
		int amount = parseAmount(
				location,
				amountOverride != null ? amountOverride : firstPresent(itemDataMap, "amount", "count"),
				MIN_AMOUNT
		);
		return TemplateItemSpec.item(itemData, amount);
	}

	private static boolean hasItemDataBesidesShorthand(Map<?, ?> itemMap) {
		for (Map.Entry<?, ?> entry : itemMap.entrySet()) {
			if (entry.getKey() == null) {
				continue;
			}
			String key = String.valueOf(entry.getKey());
			if (isAmountKey(key) || key.equals("item") || key.equals("currency")) {
				continue;
			}
			return true;
		}
		return false;
	}

	private static Map<String, Object> withMaterialId(Map<?, ?> itemMap, String material) {
		Map<String, Object> copy = new LinkedHashMap<>();
		copy.put("id", material);
		for (Map.Entry<?, ?> entry : itemMap.entrySet()) {
			if (entry.getKey() == null) {
				continue;
			}
			String key = String.valueOf(entry.getKey());
			if (key.equals("item")) {
				continue;
			}
			copy.put(key, entry.getValue());
		}
		return copy;
	}

	private static Object copyItemData(Map<?, ?> itemMap) {
		Map<String, Object> copy = new LinkedHashMap<>();
		for (Map.Entry<?, ?> entry : itemMap.entrySet()) {
			if (entry.getKey() == null) {
				continue;
			}
			String key = String.valueOf(entry.getKey());
			if (isAmountKey(key) || key.equals("item") || key.equals("currency")) {
				continue;
			}
			copy.put(key, entry.getValue());
		}
		return copy;
	}

	private static @Nullable Object firstAmount(@Nullable Object amountOverride, Map<?, ?> itemMap) {
		if (amountOverride != null) {
			return amountOverride;
		}
		return firstPresent(itemMap, "amount", "count");
	}

	private static @Nullable Object firstPresent(Map<?, ?> map, String first, String second) {
		if (map.containsKey(first) && map.get(first) != null) {
			return map.get(first);
		}
		if (map.containsKey(second) && map.get(second) != null) {
			return map.get(second);
		}
		return null;
	}

	private static boolean isAmountKey(String key) {
		String normalized = key.toLowerCase(Locale.ROOT);
		return normalized.equals("amount") || normalized.equals("count");
	}

	static int parseAmount(String location, @Nullable Object rawAmount, int defaultAmount)
			throws TradeTemplateException {
		if (rawAmount == null) {
			return defaultAmount;
		}
		int amount;
		if (rawAmount instanceof Number number) {
			double doubleValue = number.doubleValue();
			if (doubleValue != Math.rint(doubleValue)) {
				throw new TradeTemplateException(location + ": amount must be a whole number.");
			}
			amount = number.intValue();
		} else if (rawAmount instanceof String string) {
			try {
				amount = Integer.parseInt(string.trim());
			} catch (NumberFormatException e) {
				throw new TradeTemplateException(location + ": amount '" + string
						+ "' is not a number.");
			}
		} else {
			throw new TradeTemplateException(location + ": amount must be a number.");
		}
		if (amount < MIN_AMOUNT || amount > MAX_AMOUNT) {
			throw new TradeTemplateException(location + ": amount must be between " + MIN_AMOUNT
					+ " and " + MAX_AMOUNT + ", but was " + amount + ".");
		}
		return amount;
	}
}
