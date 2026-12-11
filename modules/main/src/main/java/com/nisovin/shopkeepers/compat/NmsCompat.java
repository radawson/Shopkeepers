package com.nisovin.shopkeepers.compat;

import org.bukkit.Bukkit;

/**
 * Detects whether this build's CraftBukkit/NMS calls match the running server.
 * <p>
 * This Paper-only build is compiled against Paper 26.3 with Mojang mappings, the same approach as
 * upstream Shopkeepers' {@code v26_3_R1_paper} compat module. Paper 26.3 removed
 * {@code CraftItemStack.asCraftMirror} and replaced it with {@code asBukkitMirror}, and mob AI
 * goals are reached through {@code Mob.getGoalSelector()} instead of the {@code goalSelector}
 * field. Calling the removed method throws {@link NoSuchMethodError}. That error is not an
 * {@link Exception}, so it used to escape shop loading and still let plugin disable write the save
 * file. When this probe fails, startup must stop before any shop data is loaded, migrated, or
 * saved.
 */
public final class NmsCompat {

	private static final boolean SUPPORTED = detect();

	/**
	 * Checks whether the running server provides the CraftBukkit methods this build calls.
	 * 
	 * @return <code>true</code> if the compatibility layer is supported
	 */
	public static boolean isSupported() {
		return SUPPORTED;
	}

	/**
	 * Gets the message logged when {@link #isSupported()} is <code>false</code>.
	 * 
	 * @return the unsupported-server message, not <code>null</code>
	 */
	public static String unsupportedMessage() {
		return "Unsupported server compatibility layer for " + Bukkit.getVersion()
				+ " (expected Paper 26.3: CraftItemStack.asBukkitMirror and Mob.getGoalSelector()). "
				+ "Shopkeepers will not load, migrate, or save shop data.";
	}

	private static boolean detect() {
		try {
			Class<?> craftItemStack = Class.forName("org.bukkit.craftbukkit.inventory.CraftItemStack");
			Class<?> nmsItemStack = Class.forName("net.minecraft.world.item.ItemStack");
			// Paper 26.3 renamed asCraftMirror to asBukkitMirror. Resolving it here avoids a
			// NoSuchMethodError later, during shop-data migration.
			craftItemStack.getMethod("asBukkitMirror", nmsItemStack);
			Class<?> mob = Class.forName("net.minecraft.world.entity.Mob");
			mob.getMethod("getGoalSelector");
			return true;
		} catch (Throwable throwable) {
			return false;
		}
	}

	private NmsCompat() {
	}
}
