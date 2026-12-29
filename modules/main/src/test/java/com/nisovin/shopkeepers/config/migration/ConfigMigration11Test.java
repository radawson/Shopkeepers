package com.nisovin.shopkeepers.config.migration;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.logging.Logger;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.nisovin.shopkeepers.util.data.container.DataContainer;
import com.nisovin.shopkeepers.util.logging.Log;

/**
 * Tests the config migration that adds the SQLite trade log table prefix setting.
 */
public class ConfigMigration11Test {

	@Before
	public void setUp() {
		Log.setLogger(Logger.getLogger("ConfigMigration11Test"));
	}

	@After
	public void tearDown() {
		Log.setLogger(null);
	}

	@Test
	public void addsEmptyTablePrefixWhenMissing() {
		DataContainer configData = DataContainer.create();
		configData.set("config-version", 10);

		new ConfigMigration11().apply(configData);

		assertEquals("", configData.getString("trade-log-table-prefix"));
	}

	@Test
	public void keepsExistingTablePrefix() {
		DataContainer configData = DataContainer.create();
		configData.set("trade-log-table-prefix", "shopkeepers_");

		new ConfigMigration11().apply(configData);

		assertEquals("shopkeepers_", configData.getString("trade-log-table-prefix"));
	}

	@Test
	public void migratesConfigFromVersion10To11() throws Exception {
		DataContainer configData = DataContainer.create();
		configData.set("config-version", 10);
		configData.set("trade-log-storage", "SQLITE");

		assertTrue(ConfigMigrations.applyMigrations(configData));
		assertEquals(11, configData.getInt("config-version"));
		assertEquals("", configData.getString("trade-log-table-prefix"));
		assertEquals(11, ConfigMigrations.getLatestVersion());
	}
}
