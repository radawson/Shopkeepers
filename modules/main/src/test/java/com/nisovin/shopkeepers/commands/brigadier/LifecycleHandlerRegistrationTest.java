package com.nisovin.shopkeepers.commands.brigadier;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Tests the guard that keeps Paper lifecycle handler registration to a single attempt.
 */
public class LifecycleHandlerRegistrationTest {

	@Test
	public void registersOnlyOnce() {
		LifecycleHandlerRegistration registration = new LifecycleHandlerRegistration();

		assertFalse(registration.isRegistered());
		assertTrue(registration.markRegistered());
		assertTrue(registration.isRegistered());
		assertFalse(registration.markRegistered());
		assertTrue(registration.isRegistered());
	}
}
