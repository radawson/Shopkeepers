package com.nisovin.shopkeepers.tradelog.sqlite;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

import org.junit.Test;

/**
 * Tests SQLite trade log table prefix handling for the default empty prefix and a custom prefix.
 */
public class SQLiteTradeLogSchemaTest {

	@Test
	public void defaultPrefixKeepsHistoricalTableName() {
		assertEquals("trade", SQLiteTradeLogSchema.tableName(""));
		assertEquals("trade", SQLiteTradeLogSchema.tableName(null));
		assertEquals("trade", SQLiteTradeLogSchema.tableName("   "));
	}

	@Test
	public void customPrefixIsAppliedToTableAndIndexNames() {
		assertEquals("shopkeepers_trade", SQLiteTradeLogSchema.tableName("shopkeepers_"));
		assertEquals("shopkeepers_trade_timestamp", SQLiteTradeLogSchema.indexName("shopkeepers_", "timestamp"));
		assertEquals("trade_timestamp", SQLiteTradeLogSchema.indexName("", "timestamp"));
	}

	@Test
	public void defaultPrefixSqlUsesHistoricalTableName() {
		assertSqlUsesTable("", "trade");
	}

	@Test
	public void customPrefixSqlUsesPrefixedTableName() {
		assertSqlUsesTable("shopkeepers_", "shopkeepers_trade");
	}

	@Test
	public void defaultPrefixCreatesHistoricalSqliteTable() throws Exception {
		assertSqliteTableCreated("", "trade");
	}

	@Test
	public void customPrefixCreatesPrefixedSqliteTable() throws Exception {
		assertSqliteTableCreated("shopkeepers_", "shopkeepers_trade");
	}

	@Test
	public void prefixValidationAcceptsEmptyAndIdentifierPrefixes() {
		assertTrue(SQLiteTradeLogSchema.isValidPrefix(""));
		assertTrue(SQLiteTradeLogSchema.isValidPrefix(null));
		assertTrue(SQLiteTradeLogSchema.isValidPrefix("shopkeepers_"));
		assertTrue(SQLiteTradeLogSchema.isValidPrefix("SK1_"));
		assertTrue(SQLiteTradeLogSchema.isValidPrefix("sqlite"));
		assertFalse(SQLiteTradeLogSchema.isValidPrefix("shopkeepers-"));
		assertFalse(SQLiteTradeLogSchema.isValidPrefix("1shop_"));
		assertFalse(SQLiteTradeLogSchema.isValidPrefix("shop keepers_"));
		assertFalse(SQLiteTradeLogSchema.isValidPrefix("trade;drop"));
		assertFalse(SQLiteTradeLogSchema.isValidPrefix("sqlite_"));
		assertFalse(SQLiteTradeLogSchema.isValidPrefix("SQLITE_"));
		assertFalse(SQLiteTradeLogSchema.isValidPrefix("Sqlite_logs_"));
	}

	private static void assertSqliteTableCreated(String tablePrefix, String tableName) throws Exception {
		try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:");
				Statement statement = connection.createStatement()) {
			statement.execute(SQLiteTradeLogSchema.createTableSql(tablePrefix));
			try (PreparedStatement insert = connection.prepareStatement(
					SQLiteTradeLogSchema.insertTradeSql(tablePrefix)
			)) {
				for (int i = 1; i <= 21; i++) {
					insert.setString(i, "test");
				}
				insert.executeUpdate();
			}

			try (ResultSet tables = statement.executeQuery(
					"SELECT name FROM sqlite_master WHERE type='table' AND name='" + tableName + "'"
			)) {
				assertTrue(tables.next());
				assertEquals(tableName, tables.getString(1));
			}

			try (ResultSet count = statement.executeQuery(
					SQLiteTradeLogSchema.toTradesCountSql(
							SQLiteTradeLogSchema.selectTradesSql(tablePrefix, false, false, false, false, false)
					)
			)) {
				assertTrue(count.next());
				assertEquals(1, count.getInt(1));
			}
		}
	}

	private static void assertSqlUsesTable(String tablePrefix, String tableName) {
		String createTableSql = SQLiteTradeLogSchema.createTableSql(tablePrefix);
		String insertTradeSql = SQLiteTradeLogSchema.insertTradeSql(tablePrefix);
		String selectTradesSql = SQLiteTradeLogSchema.selectTradesSql(
				tablePrefix,
				true,
				true,
				true,
				false,
				false
		);
		String tradesCountSql = SQLiteTradeLogSchema.toTradesCountSql(selectTradesSql);

		assertTrue(createTableSql.contains("CREATE TABLE IF NOT EXISTS " + tableName + " ("));
		assertTrue(insertTradeSql.contains("INSERT INTO " + tableName + "("));
		assertTrue(selectTradesSql.contains("SELECT * FROM " + tableName));
		assertTrue(tradesCountSql.contains("SELECT COUNT(*) FROM " + tableName));

		if (!tableName.equals(SQLiteTradeLogSchema.BASE_TABLE_NAME)) {
			assertFalse(createTableSql.contains("EXISTS " + SQLiteTradeLogSchema.BASE_TABLE_NAME + " "));
			assertFalse(insertTradeSql.contains("INTO " + SQLiteTradeLogSchema.BASE_TABLE_NAME + "("));
			assertFalse(selectTradesSql.contains("FROM " + SQLiteTradeLogSchema.BASE_TABLE_NAME));
			assertFalse(tradesCountSql.contains("FROM " + SQLiteTradeLogSchema.BASE_TABLE_NAME));
		}
	}
}
