package com.nisovin.shopkeepers.tradelog.sqlite;

import java.util.ArrayList;
import java.util.regex.Pattern;

import org.checkerframework.checker.nullness.qual.Nullable;

import com.nisovin.shopkeepers.util.java.StringUtils;
import com.nisovin.shopkeepers.util.java.Validate;

/**
 * Resolves SQLite trade log table and index names from the configured table prefix, and builds the
 * SQL statements that operate on that table.
 * <p>
 * An empty prefix keeps the historical table name {@code trade}, so existing databases continue to
 * work without changes.
 */
public final class SQLiteTradeLogSchema {

	/**
	 * The unprefixed SQLite trade log table name used by existing installations.
	 */
	public static final String BASE_TABLE_NAME = "trade";

	static final String COLUMN_TIMESTAMP = "timestamp";
	static final String COLUMN_PLAYER_UUID = "player_uuid";
	static final String COLUMN_PLAYER_NAME = "player_name";
	static final String COLUMN_SHOP_UUID = "shop_uuid";
	static final String COLUMN_SHOP_TYPE = "shop_type";
	static final String COLUMN_SHOP_WORLD = "shop_world";
	static final String COLUMN_SHOP_X = "shop_x";
	static final String COLUMN_SHOP_Y = "shop_y";
	static final String COLUMN_SHOP_Z = "shop_z";
	static final String COLUMN_SHOP_OWNER_UUID = "shop_owner_uuid";
	static final String COLUMN_SHOP_OWNER_NAME = "shop_owner_name";
	static final String COLUMN_ITEM_1_TYPE = "item_1_type";
	static final String COLUMN_ITEM_1_AMOUNT = "item_1_amount";
	static final String COLUMN_ITEM_1_METADATA = "item_1_metadata";
	static final String COLUMN_ITEM_2_TYPE = "item_2_type";
	static final String COLUMN_ITEM_2_AMOUNT = "item_2_amount";
	static final String COLUMN_ITEM_2_METADATA = "item_2_metadata";
	static final String COLUMN_RESULT_ITEM_TYPE = "result_item_type";
	static final String COLUMN_RESULT_ITEM_AMOUNT = "result_item_amount";
	static final String COLUMN_RESULT_ITEM_METADATA = "result_item_metadata";
	static final String COLUMN_TRADE_COUNT = "trade_count";

	// Allowed table prefixes: empty, or a SQL identifier that starts with a letter or underscore
	// and otherwise contains only letters, digits, and underscores.
	private static final Pattern VALID_PREFIX_PATTERN = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
	// SQLite reserves object names that begin with "sqlite_" (case-insensitive).
	private static final String SQLITE_RESERVED_PREFIX = "sqlite_";

	private SQLiteTradeLogSchema() {
	}

	/**
	 * Normalizes a configured table prefix.
	 *
	 * @param tablePrefix
	 *            the configured prefix, may be {@code null}
	 * @return the trimmed prefix, or an empty string if the prefix is missing
	 */
	public static String normalizePrefix(@Nullable String tablePrefix) {
		if (tablePrefix == null) {
			return "";
		}
		return tablePrefix.trim();
	}

	/**
	 * Checks whether the given table prefix is safe to use in SQL identifiers.
	 *
	 * @param tablePrefix
	 *            the prefix to check, may be {@code null}
	 * @return {@code true} if the prefix is empty or a valid SQL identifier prefix that does not
	 *         produce a reserved SQLite table name
	 */
	public static boolean isValidPrefix(@Nullable String tablePrefix) {
		String prefix = normalizePrefix(tablePrefix);
		if (prefix.isEmpty()) {
			return true;
		}
		if (!VALID_PREFIX_PATTERN.matcher(prefix).matches()) {
			return false;
		}
		// Reject prefixes that would create a table named sqlite_*.
		return !startsWithReservedSqlitePrefix(prefix + BASE_TABLE_NAME);
	}

	private static boolean startsWithReservedSqlitePrefix(String identifier) {
		return identifier.regionMatches(true, 0, SQLITE_RESERVED_PREFIX, 0, SQLITE_RESERVED_PREFIX.length());
	}

	/**
	 * Resolves the SQLite trade log table name for the given prefix.
	 * <p>
	 * An empty prefix keeps the historical table name {@code trade}.
	 *
	 * @param tablePrefix
	 *            the configured prefix, may be {@code null}
	 * @return the table name, not {@code null}
	 * @throws IllegalArgumentException
	 *             if the prefix is not a valid SQL identifier prefix, or if the resulting table
	 *             name starts with the reserved {@code sqlite_} prefix
	 */
	public static String tableName(@Nullable String tablePrefix) {
		String prefix = normalizePrefix(tablePrefix);
		Validate.isTrue(isValidPrefix(prefix), () -> "Invalid trade log table prefix: " + tablePrefix);
		return prefix + BASE_TABLE_NAME;
	}

	/**
	 * Resolves an index name for the trade log table.
	 * <p>
	 * Index names use the resolved table name as their prefix so that a custom table prefix also
	 * applies to indexes.
	 *
	 * @param tablePrefix
	 *            the configured prefix, may be {@code null}
	 * @param indexSuffix
	 *            the index suffix, not {@code null} or empty
	 * @return the prefixed index name, not {@code null}
	 */
	public static String indexName(@Nullable String tablePrefix, String indexSuffix) {
		Validate.notEmpty(indexSuffix, "indexSuffix is null or empty");
		return tableName(tablePrefix) + "_" + indexSuffix;
	}

	/**
	 * Builds the {@code CREATE TABLE} statement for the given table prefix.
	 *
	 * @param tablePrefix
	 *            the configured prefix, may be {@code null}
	 * @return the SQL statement, not {@code null}
	 */
	public static String createTableSql(@Nullable String tablePrefix) {
		String tableName = tableName(tablePrefix);
		// Note: SQLite does not have rigid data types, but storage classes and type affinity. The
		// data types specified here are not enforced by SQLite or us, but only used to document the
		// expected structure of the data.
		return "CREATE TABLE IF NOT EXISTS " + tableName + " ("
				// ISO 8601 UTC date time with fractional seconds:
				+ COLUMN_TIMESTAMP + " VARCHAR(30) NOT NULL, "
				+ COLUMN_PLAYER_UUID + " CHARACTER(36) NOT NULL, "
				+ COLUMN_PLAYER_NAME + " VARCHAR(16) NOT NULL, "
				+ COLUMN_SHOP_UUID + " CHARACTER(36) NOT NULL, "
				+ COLUMN_SHOP_TYPE + " VARCHAR(32) NOT NULL, "
				+ COLUMN_SHOP_WORLD + " VARCHAR(32), " // Null for virtual shops
				+ COLUMN_SHOP_X + " INTEGER NOT NULL, " // 0 for virtual shops
				+ COLUMN_SHOP_Y + " INTEGER NOT NULL, "
				+ COLUMN_SHOP_Z + " INTEGER NOT NULL, "
				+ COLUMN_SHOP_OWNER_UUID + " CHARACTER(36), " // Shop owner, null for admin shops
				+ COLUMN_SHOP_OWNER_NAME + " VARCHAR(16), "
				+ COLUMN_ITEM_1_TYPE + " VARCHAR(64) NOT NULL, "
				+ COLUMN_ITEM_1_AMOUNT + " TINYINT UNSIGNED NOT NULL, "
				+ COLUMN_ITEM_1_METADATA + " TEXT NOT NULL, " // Empty if the item has no metadata
				+ COLUMN_ITEM_2_TYPE + " VARCHAR(64), " // Second item is optional and can thus be null
				+ COLUMN_ITEM_2_AMOUNT + " TINYINT UNSIGNED, "
				+ COLUMN_ITEM_2_METADATA + " TEXT, "
				+ COLUMN_RESULT_ITEM_TYPE + " VARCHAR(64) NOT NULL, "
				+ COLUMN_RESULT_ITEM_AMOUNT + " TINYINT UNSIGNED NOT NULL, "
				+ COLUMN_RESULT_ITEM_METADATA + " TEXT NOT NULL, "
				+ COLUMN_TRADE_COUNT + " SMALLINT UNSIGNED NOT NULL"
				+ ");";
	}

	/**
	 * Builds the {@code INSERT} statement for the given table prefix.
	 *
	 * @param tablePrefix
	 *            the configured prefix, may be {@code null}
	 * @return the SQL statement, not {@code null}
	 */
	public static String insertTradeSql(@Nullable String tablePrefix) {
		return "INSERT INTO " + tableName(tablePrefix)
				+ "(" + String.join(", ",
						COLUMN_TIMESTAMP,
						COLUMN_PLAYER_UUID,
						COLUMN_PLAYER_NAME,
						COLUMN_SHOP_UUID,
						COLUMN_SHOP_TYPE,
						COLUMN_SHOP_WORLD,
						COLUMN_SHOP_X,
						COLUMN_SHOP_Y,
						COLUMN_SHOP_Z,
						COLUMN_SHOP_OWNER_UUID,
						COLUMN_SHOP_OWNER_NAME,
						COLUMN_ITEM_1_TYPE,
						COLUMN_ITEM_1_AMOUNT,
						COLUMN_ITEM_1_METADATA,
						COLUMN_ITEM_2_TYPE,
						COLUMN_ITEM_2_AMOUNT,
						COLUMN_ITEM_2_METADATA,
						COLUMN_RESULT_ITEM_TYPE,
						COLUMN_RESULT_ITEM_AMOUNT,
						COLUMN_RESULT_ITEM_METADATA,
						COLUMN_TRADE_COUNT)
				+ ") "
				+ "VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
	}

	/**
	 * Builds the {@code SELECT} statement used to query trading history.
	 *
	 * @param tablePrefix
	 *            the configured prefix, may be {@code null}
	 * @param filterByPlayer
	 *            whether to filter by player UUID
	 * @param filterByShop
	 *            whether to filter by shop UUID
	 * @param filterByOwner
	 *            whether to filter by shop owner UUID
	 * @param filterByAdminShop
	 *            whether to filter to admin shops
	 * @param filterByPlayerShop
	 *            whether to filter to player shops
	 * @return the SQL statement, not {@code null}
	 */
	public static String selectTradesSql(
			@Nullable String tablePrefix,
			boolean filterByPlayer,
			boolean filterByShop,
			boolean filterByOwner,
			boolean filterByAdminShop,
			boolean filterByPlayerShop
	) {
		var query = "SELECT * FROM " + tableName(tablePrefix);

		var filters = new ArrayList<String>();
		if (filterByPlayer) {
			filters.add(COLUMN_PLAYER_UUID + "=?");
		}
		if (filterByShop) {
			filters.add(COLUMN_SHOP_UUID + "=?");
		}
		if (filterByOwner) {
			filters.add(COLUMN_SHOP_OWNER_UUID + "=?");
		}
		// Assumption: All player shops always have an owner and all admin shops always have no
		// owner.
		if (filterByAdminShop) {
			filters.add(COLUMN_SHOP_OWNER_UUID + " IS NULL");
		}
		if (filterByPlayerShop) {
			filters.add(COLUMN_SHOP_OWNER_UUID + " IS NOT NULL");
		}

		if (!filters.isEmpty()) {
			query += " WHERE " + String.join(" AND ", filters);
		}

		query += " ORDER BY " + COLUMN_TIMESTAMP + " DESC LIMIT ? OFFSET ?;";
		return query;
	}

	/**
	 * Converts a trade history {@code SELECT} statement into the corresponding {@code COUNT}
	 * statement.
	 *
	 * @param selectTradesSql
	 *            the select statement, not {@code null}
	 * @return the count statement, not {@code null}
	 */
	public static String toTradesCountSql(String selectTradesSql) {
		Validate.notNull(selectTradesSql, "selectTradesSql is null");
		String tradesCountSql = selectTradesSql;
		tradesCountSql = StringUtils.replaceFirst(tradesCountSql, "SELECT *", "SELECT COUNT(*)");
		tradesCountSql = StringUtils.replaceFirst(tradesCountSql, " ORDER BY " + COLUMN_TIMESTAMP + " DESC", "");
		tradesCountSql = StringUtils.replaceFirst(tradesCountSql, " LIMIT ? OFFSET ?", "");
		return tradesCountSql;
	}
}
