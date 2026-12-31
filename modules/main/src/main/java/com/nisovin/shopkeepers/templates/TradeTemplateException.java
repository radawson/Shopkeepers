package com.nisovin.shopkeepers.templates;

/**
 * Thrown when a trade template cannot be parsed, resolved, or applied.
 */
public class TradeTemplateException extends Exception {

	private static final long serialVersionUID = 1L;

	/**
	 * Creates a new {@link TradeTemplateException}.
	 *
	 * @param message
	 *            the error message
	 */
	public TradeTemplateException(String message) {
		super(message);
	}

	/**
	 * Creates a new {@link TradeTemplateException}.
	 *
	 * @param message
	 *            the error message
	 * @param cause
	 *            the cause
	 */
	public TradeTemplateException(String message, Throwable cause) {
		super(message, cause);
	}
}
