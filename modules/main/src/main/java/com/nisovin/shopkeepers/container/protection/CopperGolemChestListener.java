package com.nisovin.shopkeepers.container.protection;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import com.nisovin.shopkeepers.api.internal.util.Unsafe;

import io.papermc.paper.event.entity.ItemTransportingEntityValidateTargetEvent;

/**
 * Stops copper golems from taking items out of protected shop chests.
 * <p>
 * Paper-only listener. Upstream wires the same event from the 26.3 compat module
 * ({@code 37168c7b} / {@code v26_3_R1_paper.CopperChestProtectionListener}). This fork has no
 * compat module, so the listener lives with the other container protection listeners.
 */
class CopperGolemChestListener implements Listener {

	private final ProtectedContainers protectedContainers;

	CopperGolemChestListener(ProtectedContainers protectedContainers) {
		this.protectedContainers = protectedContainers;
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	void onItemTransportingEntityValidateTarget(ItemTransportingEntityValidateTargetEvent event) {
		if (!event.isAllowed()) {
			return;
		}
		if (!protectedContainers.isProtectedContainer(Unsafe.assertNonNull(event.getBlock()))) {
			return;
		}
		event.setAllowed(false);
	}
}
