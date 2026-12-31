package com.nisovin.shopkeepers.commands.brigadier.executors;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.nisovin.shopkeepers.SKShopkeepersPlugin;
import com.nisovin.shopkeepers.api.ShopkeepersPlugin;
import com.nisovin.shopkeepers.api.shopkeeper.Shopkeeper;
import com.nisovin.shopkeepers.api.shopkeeper.admin.regular.RegularAdminShopkeeper;
import com.nisovin.shopkeepers.api.shopkeeper.offers.TradeOffer;
import com.nisovin.shopkeepers.lang.Messages;
import com.nisovin.shopkeepers.shopkeeper.registry.SKShopkeeperRegistry;
import com.nisovin.shopkeepers.templates.TradeTemplate;
import com.nisovin.shopkeepers.templates.TradeTemplateException;
import com.nisovin.shopkeepers.templates.TradeTemplateManager;
import com.nisovin.shopkeepers.util.bukkit.PermissionUtils;
import com.nisovin.shopkeepers.util.bukkit.TextUtils;
import com.nisovin.shopkeepers.util.java.Validate;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

/**
 * Executor for {@code /shopkeeper template} commands.
 * <p>
 * Lists, applies, exports, and reloads admin shop trade templates.
 */
@SuppressWarnings("UnstableApiUsage")
public class TemplateExecutor {

	private static final String ARGUMENT_SHOP = "shop";
	private static final String ARGUMENT_TEMPLATE = "template";

	private final SKShopkeepersPlugin plugin;

	/**
	 * Creates a new {@link TemplateExecutor}.
	 *
	 * @param plugin
	 *            the plugin instance
	 */
	public TemplateExecutor(SKShopkeepersPlugin plugin) {
		Validate.notNull(plugin, "plugin is null");
		this.plugin = plugin;
	}

	/**
	 * Builds the template command node.
	 *
	 * @return the command builder
	 */
	public LiteralArgumentBuilder<CommandSourceStack> build() {
		return Commands.literal("template")
				.requires(source -> PermissionUtils.hasPermission(
						source.getSender(),
						ShopkeepersPlugin.ADMIN_PERMISSION
				))
				.then(Commands.literal("list")
						.executes(this::executeList))
				.then(Commands.literal("reload")
						.executes(this::executeReload))
				.then(Commands.literal("apply")
						.then(Commands.argument(ARGUMENT_SHOP, StringArgumentType.string())
								.suggests(this::suggestShops)
								.then(Commands.argument(ARGUMENT_TEMPLATE, StringArgumentType.word())
										.suggests(this::suggestTemplates)
										.executes(context -> this.executeApply(context, true))
										.then(Commands.literal("--replace")
												.executes(context -> this.executeApply(context, true)))
										.then(Commands.literal("--append")
												.executes(context -> this.executeApply(context, false))))))
				.then(Commands.literal("export")
						.then(Commands.argument(ARGUMENT_SHOP, StringArgumentType.string())
								.suggests(this::suggestShops)
								.then(Commands.argument(ARGUMENT_TEMPLATE, StringArgumentType.word())
										.suggests(this::suggestTemplates)
										.executes(this::executeExport))));
	}

	private int executeList(CommandContext<CommandSourceStack> context) {
		CommandSender sender = context.getSource().getSender();
		List<String> names = plugin.getTradeTemplateManager().getTemplateNames();
		if (names.isEmpty()) {
			TextUtils.sendMessage(sender, Messages.templateListEmpty);
			return Command.SINGLE_SUCCESS;
		}
		TextUtils.sendMessage(sender, Messages.templateListHeader.setPlaceholderArguments(
				"count", names.size()
		));
		for (String name : names) {
			TradeTemplate template = plugin.getTradeTemplateManager().getTemplate(name);
			int tradeCount = template != null ? template.getTrades().size() : 0;
			TextUtils.sendMessage(sender, Messages.templateListEntry.setPlaceholderArguments(
					"name", name,
					"trades", tradeCount
			));
		}
		return Command.SINGLE_SUCCESS;
	}

	private int executeReload(CommandContext<CommandSourceStack> context) {
		CommandSender sender = context.getSource().getSender();
		try {
			plugin.getTradeTemplateManager().reload();
			TextUtils.sendMessage(sender, Messages.templatesReloaded.setPlaceholderArguments(
					"count", plugin.getTradeTemplateManager().getTemplateNames().size()
			));
			return Command.SINGLE_SUCCESS;
		} catch (TradeTemplateException e) {
			TextUtils.sendMessage(sender, Messages.templateReloadFailed.setPlaceholderArguments(
					"error", e.getMessage()
			));
			return 0;
		}
	}

	private int executeApply(CommandContext<CommandSourceStack> context, boolean replace) {
		CommandSender sender = context.getSource().getSender();
		if (!Bukkit.isPrimaryThread()) {
			TextUtils.sendMessage(sender, Messages.templateMustRunOnMainThread);
			return 0;
		}

		String shopInput = StringArgumentType.getString(context, ARGUMENT_SHOP);
		String templateName = StringArgumentType.getString(context, ARGUMENT_TEMPLATE);
		RegularAdminShopkeeper shopkeeper = this.findAdminShop(sender, shopInput);
		if (shopkeeper == null) {
			return 0;
		}

		TradeTemplateManager manager = plugin.getTradeTemplateManager();
		TradeTemplate template = manager.getTemplate(templateName);
		if (template == null) {
			TextUtils.sendMessage(sender, Messages.unknownTemplate.setPlaceholderArguments(
					"template", templateName
			));
			return 0;
		}

		List<TradeOffer> offers;
		try {
			offers = manager.createOffers(template);
		} catch (TradeTemplateException e) {
			TextUtils.sendMessage(sender, Messages.templateApplyFailed.setPlaceholderArguments(
					"error", e.getMessage()
			));
			return 0;
		}

		shopkeeper.abortUISessionsDelayed();
		if (replace) {
			shopkeeper.setOffers(offers);
		} else {
			shopkeeper.addOffers(offers);
		}
		shopkeeper.save();

		TextUtils.sendMessage(sender, Messages.templateApplied.setPlaceholderArguments(
				"template", template.getName(),
				"shop", shopkeeper.getId(),
				"count", offers.size(),
				"mode", replace ? "replace" : "append"
		));
		return Command.SINGLE_SUCCESS;
	}

	private int executeExport(CommandContext<CommandSourceStack> context) {
		CommandSender sender = context.getSource().getSender();
		if (!Bukkit.isPrimaryThread()) {
			TextUtils.sendMessage(sender, Messages.templateMustRunOnMainThread);
			return 0;
		}

		String shopInput = StringArgumentType.getString(context, ARGUMENT_SHOP);
		String templateName = StringArgumentType.getString(context, ARGUMENT_TEMPLATE);
		RegularAdminShopkeeper shopkeeper = this.findAdminShop(sender, shopInput);
		if (shopkeeper == null) {
			return 0;
		}

		try {
			plugin.getTradeTemplateManager().exportTemplate(templateName, shopkeeper.getOffers());
			TextUtils.sendMessage(sender, Messages.templateExported.setPlaceholderArguments(
					"template", templateName,
					"shop", shopkeeper.getId(),
					"count", shopkeeper.getOffers().size()
			));
			return Command.SINGLE_SUCCESS;
		} catch (TradeTemplateException e) {
			TextUtils.sendMessage(sender, Messages.templateExportFailed.setPlaceholderArguments(
					"error", e.getMessage()
			));
			return 0;
		}
	}

	private @org.checkerframework.checker.nullness.qual.Nullable RegularAdminShopkeeper findAdminShop(
			CommandSender sender,
			String input
	) {
		SKShopkeeperRegistry registry = plugin.getShopkeeperRegistry();
		Shopkeeper shopkeeper = null;

		try {
			int id = Integer.parseInt(input);
			shopkeeper = registry.getShopkeeperById(id);
		} catch (NumberFormatException ignored) {
			// Not an id.
		}

		if (shopkeeper == null) {
			try {
				UUID uuid = UUID.fromString(input);
				shopkeeper = registry.getShopkeeperByUniqueId(uuid);
			} catch (IllegalArgumentException ignored) {
				// Not a UUID.
			}
		}

		if (shopkeeper == null) {
			Shopkeeper matched = null;
			for (Shopkeeper candidate : registry.getAllShopkeepers()) {
				if (candidate.getName().equalsIgnoreCase(input)) {
					if (matched != null) {
						TextUtils.sendMessage(sender, Messages.ambiguousShopkeeper);
						return null;
					}
					matched = candidate;
				}
			}
			shopkeeper = matched;
		}

		if (shopkeeper == null) {
			TextUtils.sendMessage(sender, Messages.unknownShopkeeper.setPlaceholderArguments(
					"shopkeeper", input
			));
			return null;
		}
		if (!(shopkeeper instanceof RegularAdminShopkeeper adminShopkeeper)) {
			TextUtils.sendMessage(sender, Messages.templateAdminShopRequired);
			return null;
		}
		return adminShopkeeper;
	}

	private CompletableFuture<Suggestions> suggestShops(
			CommandContext<CommandSourceStack> context,
			SuggestionsBuilder builder
	) {
		String remaining = builder.getRemainingLowerCase();
		int count = 0;
		for (Shopkeeper shopkeeper : plugin.getShopkeeperRegistry().getAllShopkeepers()) {
			if (!(shopkeeper instanceof RegularAdminShopkeeper)) {
				continue;
			}
			if (count >= 20) {
				break;
			}
			String id = String.valueOf(shopkeeper.getId());
			if (id.startsWith(remaining)) {
				builder.suggest(id);
				count++;
			}
			String name = shopkeeper.getName();
			if (!name.isEmpty() && name.toLowerCase().startsWith(remaining)) {
				builder.suggest(name);
				count++;
			}
		}
		return builder.buildFuture();
	}

	private CompletableFuture<Suggestions> suggestTemplates(
			CommandContext<CommandSourceStack> context,
			SuggestionsBuilder builder
	) {
		String remaining = builder.getRemainingLowerCase();
		for (String name : plugin.getTradeTemplateManager().getTemplateNames()) {
			if (name.toLowerCase().startsWith(remaining)) {
				builder.suggest(name);
			}
		}
		return builder.buildFuture();
	}
}
