package com.nisovin.shopkeepers.templates;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import org.bukkit.inventory.ItemStack;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;

import com.nisovin.shopkeepers.SKShopkeepersPlugin;
import com.nisovin.shopkeepers.api.shopkeeper.offers.TradeOffer;
import com.nisovin.shopkeepers.api.util.UnmodifiableItemStack;
import com.nisovin.shopkeepers.currency.Currencies;
import com.nisovin.shopkeepers.currency.Currency;
import com.nisovin.shopkeepers.shopkeeper.offers.SKTradeOffer;
import com.nisovin.shopkeepers.templates.TradeTemplateResolver.ResolvedTrade;
import com.nisovin.shopkeepers.util.data.serialization.InvalidDataException;
import com.nisovin.shopkeepers.util.inventory.ItemData;
import com.nisovin.shopkeepers.util.inventory.ItemUtils;
import com.nisovin.shopkeepers.util.java.Validate;
import com.nisovin.shopkeepers.util.logging.Log;

/**
 * Loads, saves, and applies admin shop trade templates from
 * {@code plugins/Shopkeepers/templates/}.
 */
public class TradeTemplateManager {

	/**
	 * Folder name inside the plugin data folder.
	 */
	public static final String TEMPLATES_FOLDER = "templates";
	/**
	 * Example template copied from the plugin jar when it is missing.
	 */
	public static final String EXAMPLE_TEMPLATE_NAME = "example-admin-shop";

	private static final Pattern TEMPLATE_NAME_PATTERN = Pattern.compile("[A-Za-z0-9._-]+");

	private final SKShopkeepersPlugin plugin;
	private final Map<String, TradeTemplate> templates = new LinkedHashMap<>();

	/**
	 * Creates a new {@link TradeTemplateManager}.
	 *
	 * @param plugin
	 *            the plugin instance
	 */
	public TradeTemplateManager(SKShopkeepersPlugin plugin) {
		Validate.notNull(plugin, "plugin is null");
		this.plugin = plugin;
	}

	/**
	 * Creates the templates folder, copies the example template if needed, and loads templates.
	 */
	public void onEnable() {
		this.ensureExampleTemplate();
		try {
			this.reload();
		} catch (TradeTemplateException e) {
			Log.warning("Failed to load shop trade templates: " + e.getMessage(), e);
		}
	}

	/**
	 * Reloads all templates from disk.
	 *
	 * @throws TradeTemplateException
	 *             if a template file cannot be read or parsed
	 */
	public void reload() throws TradeTemplateException {
		File folder = this.getTemplatesFolder();
		if (!folder.exists() && !folder.mkdirs()) {
			throw new TradeTemplateException("Could not create templates folder: "
					+ folder.getPath());
		}

		File[] files = folder.listFiles((dir, fileName) -> fileName.toLowerCase(Locale.ROOT)
				.endsWith(".yml"));
		Map<String, TradeTemplate> loaded = new LinkedHashMap<>();
		List<String> errors = new ArrayList<>();
		if (files != null) {
			for (File file : files) {
				String name = file.getName().substring(0, file.getName().length() - 4);
				try {
					loaded.put(normalizeName(name), this.loadFile(name, file));
				} catch (TradeTemplateException e) {
					errors.add(e.getMessage());
				}
			}
		}

		this.templates.clear();
		this.templates.putAll(loaded);
		Log.info("Loaded " + this.templates.size() + " shop trade template(s).");
		if (!errors.isEmpty()) {
			throw new TradeTemplateException(String.join(" ", errors));
		}
	}

	/**
	 * Gets the loaded template names.
	 *
	 * @return the template names
	 */
	public List<String> getTemplateNames() {
		List<String> names = new ArrayList<>(templates.size());
		for (TradeTemplate template : templates.values()) {
			names.add(template.getName());
		}
		Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
		return names;
	}

	/**
	 * Gets a loaded template.
	 *
	 * @param name
	 *            the template name
	 * @return the template, or <code>null</code> if it is not loaded
	 */
	public @Nullable TradeTemplate getTemplate(String name) {
		Validate.notNull(name, "name is null");
		return templates.get(normalizeName(name));
	}

	/**
	 * Resolves a template into trade offers.
	 *
	 * @param template
	 *            the template
	 * @return the trade offers
	 * @throws TradeTemplateException
	 *             if an item cannot be resolved or is invalid
	 */
	public List<TradeOffer> createOffers(TradeTemplate template) throws TradeTemplateException {
		Validate.notNull(template, "template is null");
		List<ResolvedTrade> resolvedTrades = TradeTemplateResolver.resolve(
				template,
				SettingsCurrencyItemLookup.INSTANCE
		);
		List<TradeOffer> offers = new ArrayList<>(resolvedTrades.size());
		int tradeNumber = 1;
		for (ResolvedTrade resolvedTrade : resolvedTrades) {
			ItemStack result = this.createItemStack(resolvedTrade.getResult(), tradeNumber, "result");
			ItemStack item1 = this.createItemStack(resolvedTrade.getItem1(), tradeNumber, "item1");
			@Nullable ItemStack item2 = resolvedTrade.getItem2() != null
					? this.createItemStack(resolvedTrade.getItem2(), tradeNumber, "item2")
					: null;
			offers.add(new SKTradeOffer(result, item1, item2));
			tradeNumber++;
		}
		return offers;
	}

	/**
	 * Exports an admin shop's current trades as a template file.
	 *
	 * @param name
	 *            the template name
	 * @param offers
	 *            the shop offers
	 * @throws TradeTemplateException
	 *             if the template cannot be written
	 */
	public void exportTemplate(String name, List<? extends TradeOffer> offers)
			throws TradeTemplateException {
		this.validateTemplateName(name);
		Validate.notNull(offers, "offers is null");
		if (offers.isEmpty()) {
			throw new TradeTemplateException("The shop has no trades to export.");
		}

		Map<String, Object> root = new LinkedHashMap<>();
		List<Map<String, Object>> trades = new ArrayList<>(offers.size());
		for (TradeOffer offer : offers) {
			Map<String, Object> trade = new LinkedHashMap<>();
			trade.put("result", this.exportItem(offer.getResultItem()));
			trade.put("item1", this.exportItem(offer.getItem1()));
			UnmodifiableItemStack item2 = offer.getItem2();
			if (item2 != null) {
				trade.put("item2", this.exportItem(item2));
			}
			trades.add(trade);
		}
		root.put("trades", trades);

		File file = this.getTemplateFile(name);
		File folder = this.getTemplatesFolder();
		if (!folder.exists() && !folder.mkdirs()) {
			throw new TradeTemplateException("Could not create templates folder: "
					+ folder.getPath());
		}

		DumperOptions options = new DumperOptions();
		options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
		options.setPrettyFlow(true);
		options.setIndent(2);
		String yaml = new Yaml(options).dump(root);
		try {
			Files.writeString(file.toPath(), yaml, StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new TradeTemplateException("Could not write template '" + name + "': "
					+ e.getMessage(), e);
		}

		this.templates.put(normalizeName(name), TradeTemplateParser.parse(name, root));
	}

	/**
	 * Gets the templates folder.
	 *
	 * @return the templates folder
	 */
	public File getTemplatesFolder() {
		return new File(plugin.getDataFolder(), TEMPLATES_FOLDER);
	}

	private void ensureExampleTemplate() {
		File folder = this.getTemplatesFolder();
		if (!folder.exists() && !folder.mkdirs()) {
			Log.warning("Could not create templates folder: " + folder.getPath());
			return;
		}
		File exampleFile = this.getTemplateFile(EXAMPLE_TEMPLATE_NAME);
		if (!exampleFile.exists()) {
			plugin.saveResource(TEMPLATES_FOLDER + "/" + EXAMPLE_TEMPLATE_NAME + ".yml", false);
		}
	}

	private TradeTemplate loadFile(String name, File file) throws TradeTemplateException {
		this.validateTemplateName(name);
		String yamlText;
		try {
			yamlText = Files.readString(file.toPath(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new TradeTemplateException("Could not read template '" + name + "': "
					+ e.getMessage(), e);
		}
		return TradeTemplateParser.parseYaml(name, yamlText);
	}

	private File getTemplateFile(String name) {
		return new File(this.getTemplatesFolder(), name + ".yml");
	}

	private void validateTemplateName(String name) throws TradeTemplateException {
		if (name == null || !TEMPLATE_NAME_PATTERN.matcher(name).matches()) {
			throw new TradeTemplateException("Invalid template name '" + name
					+ "'. Use only letters, numbers, dots, underscores, and hyphens.");
		}
	}

	private static String normalizeName(String name) {
		return name.toLowerCase(Locale.ROOT);
	}

	private ItemStack createItemStack(
			ResolvedTemplateItem resolvedItem,
			int tradeNumber,
			String itemKey
	) throws TradeTemplateException {
		ItemData itemData;
		try {
			itemData = ItemData.SERIALIZER.deserialize(resolvedItem.getItemData());
		} catch (InvalidDataException e) {
			throw new TradeTemplateException("Trade " + tradeNumber + ", " + itemKey
					+ ": invalid item data: " + e.getMessage(), e);
		}
		if (ItemUtils.isEmpty(itemData.asUnmodifiableItemStack())) {
			throw new TradeTemplateException("Trade " + tradeNumber + ", " + itemKey
					+ ": item is empty.");
		}
		int amount = resolvedItem.getAmount();
		int maxStackSize = itemData.getMaxStackSize();
		if (amount > maxStackSize) {
			throw new TradeTemplateException("Trade " + tradeNumber + ", " + itemKey
					+ ": amount " + amount + " exceeds the maximum stack size of " + maxStackSize
					+ ".");
		}
		return itemData.createItemStack(amount);
	}

	private Object exportItem(UnmodifiableItemStack itemStack) {
		Currency currency = Currencies.match(itemStack);
		if (currency != null) {
			Map<String, Object> currencyItem = new LinkedHashMap<>();
			if (Currencies.isHighCurrencyEnabled()
					&& currency.getId().equals(Currencies.getHigh().getId())) {
				currencyItem.put("item", CurrencyKeyword.HIGH.getKeyword());
			} else {
				currencyItem.put("item", CurrencyKeyword.BASE.getKeyword());
			}
			currencyItem.put("amount", itemStack.getAmount());
			return currencyItem;
		}

		ItemData itemData = new ItemData(itemStack);
		Object serialized = itemData.serialize();
		if (itemStack.getAmount() == 1) {
			return serialized;
		}
		Map<String, Object> withAmount = new LinkedHashMap<>();
		if (serialized instanceof Map<?, ?> map) {
			for (Map.Entry<?, ?> entry : map.entrySet()) {
				if (entry.getKey() != null) {
					withAmount.put(String.valueOf(entry.getKey()), entry.getValue());
				}
			}
		} else {
			withAmount.put("id", serialized);
		}
		withAmount.put("amount", itemStack.getAmount());
		return withAmount;
	}
}
