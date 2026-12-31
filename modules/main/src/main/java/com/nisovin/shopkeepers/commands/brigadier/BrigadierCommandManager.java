package com.nisovin.shopkeepers.commands.brigadier;

import org.bukkit.plugin.Plugin;
import org.checkerframework.checker.nullness.qual.Nullable;

import com.nisovin.shopkeepers.SKShopkeepersPlugin;
import com.nisovin.shopkeepers.commands.Confirmations;
import com.nisovin.shopkeepers.util.java.Validate;
import com.nisovin.shopkeepers.util.logging.Log;

import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.LifecycleEventManager;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;

/**
 * Manages registration of Brigadier commands for the Shopkeepers plugin.
 * <p>
 * This class handles the registration of all plugin commands using Paper's Brigadier Command API,
 * which provides client-side command validation, rich suggestions, and a natural command tree
 * structure.
 * <p>
 * Paper's {@link LifecycleEvents#COMMANDS} handler is registered once. Later plugin reloads rebuild
 * the local command tree and leave the lifecycle registration untouched. When Paper re-fires the
 * commands lifecycle event, the already registered handler publishes the current command tree.
 */
public class BrigadierCommandManager {

	private final SKShopkeepersPlugin plugin;
	private final LifecycleHandlerRegistration lifecycleHandlerRegistration = new LifecycleHandlerRegistration();
	private @Nullable Confirmations confirmations;
	private @Nullable ShopkeepersCommandTree commandTree;

	/**
	 * Creates a new BrigadierCommandManager.
	 *
	 * @param plugin
	 *            the plugin instance, not null
	 */
	public BrigadierCommandManager(SKShopkeepersPlugin plugin) {
		Validate.notNull(plugin, "plugin is null");
		this.plugin = plugin;
	}

	/**
	 * Registers all plugin commands with Paper's command system.
	 * <p>
	 * This should be called during plugin enable. Commands are registered via Paper's Lifecycle
	 * event system which integrates with Brigadier. Subsequent calls, such as during
	 * {@code /shopkeeper reload}, rebuild the command tree without registering the lifecycle
	 * handler again.
	 *
	 * @param confirmations
	 *            the confirmations handler for commands that require confirmation
	 */
	@SuppressWarnings("UnstableApiUsage")
	public void registerCommands(Confirmations confirmations) {
		Validate.notNull(confirmations, "confirmations is null");
		this.confirmations = confirmations;
		this.rebuildCommandTree();

		if (!lifecycleHandlerRegistration.markRegistered()) {
			// Paper forbids registering lifecycle handlers after startup. The original COMMANDS
			// handler remains registered and republishes this command tree if Paper reloads
			// commands. The previously registered Brigadier nodes keep working in the meantime,
			// because their executors use the same plugin, registry, and confirmation instances.
			Log.info("Brigadier lifecycle handler is already registered. Rebuilt the command tree.");
			return;
		}

		Log.info("Registering Brigadier commands...");

		LifecycleEventManager<Plugin> manager = plugin.getLifecycleManager();
		manager.registerEventHandler(LifecycleEvents.COMMANDS, event -> {
			Commands commands = event.registrar();

			// Rebuild from the current plugin state so Paper command reloads pick up changes.
			this.rebuildCommandTree();
			ShopkeepersCommandTree currentCommandTree = this.commandTree;
			Validate.State.notNull(currentCommandTree, "commandTree is null");
			currentCommandTree.register(commands);

			Log.info("Brigadier commands registered successfully.");
		});
	}

	private void rebuildCommandTree() {
		Confirmations currentConfirmations = this.confirmations;
		Validate.State.notNull(currentConfirmations, "confirmations is null");
		this.commandTree = new ShopkeepersCommandTree(plugin, currentConfirmations);
	}

	/**
	 * Gets the command tree, if registered.
	 *
	 * @return the command tree, or null if not yet registered
	 */
	public @Nullable ShopkeepersCommandTree getCommandTree() {
		return commandTree;
	}

	/**
	 * Unregisters all plugin commands.
	 * <p>
	 * Note: Brigadier commands registered via Paper's Lifecycle API are automatically unregistered
	 * when the plugin is disabled. This method is provided for explicit cleanup if needed. The
	 * lifecycle handler registration flag is kept, because Paper does not allow registering the
	 * handler again after startup.
	 */
	public void unregisterCommands() {
		commandTree = null;
		Log.info("Brigadier commands unregistered.");
	}
}
