package com.rs2.plugin;

/**
 * A modular plugin that registers one or more event subscribers during
 * construction and supports clean unregistration on reload.
 */
public interface PluginModule {

	/**
	 * Unregisters all event subscribers owned by this module.
	 */
	void unregisterAll();
}
