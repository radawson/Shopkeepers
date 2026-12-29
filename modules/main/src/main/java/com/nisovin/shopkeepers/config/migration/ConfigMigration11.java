package com.nisovin.shopkeepers.config.migration;

import static com.nisovin.shopkeepers.config.migration.ConfigMigrationHelper.*;

import com.nisovin.shopkeepers.util.data.container.DataContainer;

/**
 * Migrates the config from version 10 to version 11.
 */
public class ConfigMigration11 implements ConfigMigration {

	@Override
	public void apply(DataContainer configData) {
		// Add the SQLite trade log table prefix. The empty default keeps the historical table name
		// 'trade' for existing installations.
		addSetting(configData, "trade-log-table-prefix", "");
	}
}
