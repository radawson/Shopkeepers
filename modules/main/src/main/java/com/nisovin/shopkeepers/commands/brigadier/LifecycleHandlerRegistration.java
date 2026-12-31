package com.nisovin.shopkeepers.commands.brigadier;

/**
 * Tracks whether a Paper lifecycle event handler has already been registered.
 * <p>
 * Paper only allows lifecycle event handlers to be registered during plugin bootstrap or the
 * initial enable. A later registration, for example during {@code /shopkeeper reload}, throws
 * {@link IllegalStateException}. This guard keeps registration to a single successful attempt.
 */
public final class LifecycleHandlerRegistration {

	private boolean registered = false;

	/**
	 * Marks the handler as registered if it has not been registered yet.
	 *
	 * @return <code>true</code> if the caller should register the handler now, <code>false</code>
	 *         if the handler is already registered
	 */
	public synchronized boolean markRegistered() {
		if (registered) {
			return false;
		}
		registered = true;
		return true;
	}

	/**
	 * Checks whether the handler has already been registered.
	 *
	 * @return <code>true</code> if the handler is registered
	 */
	public synchronized boolean isRegistered() {
		return registered;
	}
}
