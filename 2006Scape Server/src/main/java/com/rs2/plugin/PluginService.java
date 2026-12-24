package com.rs2.plugin;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Modifier;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.rs2.Constants;
import com.rs2.event.EventSubscriber;
import com.rs2.game.players.Player;
import com.rs2.util.LoggerUtils;

/**
 * The service that discovers, loads, and manages server plugins.
 *
 * @author Vult-R
 */
public final class PluginService {

	/**
	 * The single logger for this class.
	 */
	private static final Logger logger = LoggerUtils.getLogger(PluginService.class);

	/**
	 * The list of subscribers registered to the server.
	 */
	private static final List<EventSubscriber<?>> subscribers = new ArrayList<>();

	/**
	 * The list of loaded {@link PluginModule} instances.
	 */
	private static final List<PluginModule> pluginModules = new ArrayList<>();

	/**
	 * Loads the plugins.
	 */
	public void load() {
		try {
			Collection<EventSubscriber<?>> plugins = findPlugins();

			plugins.forEach(this::register);
		} catch (IOException e) {
			logger.log(Level.SEVERE, "A problem was encountered while trying to load plugins.", e);
		}
		System.out.println("Loaded: " + (subscribers.size() + pluginModules.size()) + " plugins.");
	}

	/**
	 * Finds plugins in a given directory.
	 */
	private Collection<EventSubscriber<?>> findPlugins() throws IOException {
		return findPlugins(new File("./plugins"));
	}

	/**
	 * Finds plugins in a specified directory.
	 */
	private Collection<EventSubscriber<?>> findPlugins(File dir) throws IOException {
		Collection<EventSubscriber<?>> plugins = new ArrayList<>();
		File[] files = dir.listFiles();
		if (files == null) {
			return Collections.unmodifiableCollection(plugins);
		}
		for (File file : files) {
			String base = file.getPath();

			base = base.replace("\\", ".");
			base = base.replace("/", ".");
			base = base.replace("..plugins.", "");

			// Plugin sources live directly under ./plugins, while their Java and
			// Kotlin packages all begin with "plugin.".
			if (!base.startsWith("plugin.")) {
				base = "plugin." + base;
			}

			base = base.replace(".kt", "");
			base = base.replace(".java", "");

			if (!file.isDirectory()) {
				try {
					Class<?> clazz = null;
					try {
						clazz = Class.forName(base);
					} catch (ClassNotFoundException e) {
						try {
							clazz = Class.forName(base + "Kt");
						} catch (ClassNotFoundException ignored) {
						}
					}

					if (clazz != null && !Modifier.isInterface(clazz.getModifiers()) && !Modifier.isAbstract(clazz.getModifiers())) {
						if (EventSubscriber.class.isAssignableFrom(clazz)) {
							final EventSubscriber<?> sub = (EventSubscriber<?>) clazz.getDeclaredConstructor().newInstance();
							plugins.add(sub);
						} else if (PluginModule.class.isAssignableFrom(clazz)) {
							final PluginModule module = (PluginModule) clazz.getDeclaredConstructor().newInstance();
							pluginModules.add(module);
						}

						if (Constants.SERVER_DEBUG) {
							System.out.println(clazz.getName());
						}
					}
				} catch (NoSuchMethodException e) {
					logger.log(Level.WARNING, "Plugin class lacks a no-arg constructor: " + base, e);
				} catch (Exception e) {
					logger.log(Level.SEVERE, "Failed to load plugin: " + base, e);
				}
			} else {
				plugins.addAll(findPlugins(file));
			}
		}
		return Collections.unmodifiableCollection(plugins);
	}

	/**
	 * Assigns a plugin to a subscriber.
	 */
	private void register(EventSubscriber<?> subscriber) {
		Player.provideSubscriber(subscriber);
		subscribers.add(subscriber);
	}

	/**
	 * Unregisters all loaded plugins and re-registers them from the classpath.
	 * Note: this resets plugin state/registrations; replacing compiled bytecode
	 * still requires a separate ClassLoader or server restart.
	 */
	public void reload() {
		for (EventSubscriber<?> subscriber : subscribers) {
			Player.depriveSubscriber(subscriber);
		}
		subscribers.clear();
		for (PluginModule module : pluginModules) {
			module.unregisterAll();
		}
		pluginModules.clear();
		load();
	}

	/**
	 * Gets the list of subscribers registered to the server.
	 */
	public List<EventSubscriber<?>> getSubscribers() {
		return subscribers;
	}

	/**
	 * Gets the list of loaded {@link PluginModule} instances.
	 */
	public List<PluginModule> getPluginModules() {
		return Collections.unmodifiableList(pluginModules);
	}
}
