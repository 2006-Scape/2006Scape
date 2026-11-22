import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.*;

/**
 * Central singleton coordinator for plugins, scripts, configuration, and event dispatch.
 */
public class PluginManager {

    private static volatile PluginManager instance;

    private final Game game;
    private final PluginContext context;
    private final PluginGraphics graphics;
    private final File pluginBaseDir;
    private final Properties configProps = new Properties();
    private final File configFile;

    private final List<ClientPlugin> plugins = new ArrayList<>();
    private final List<ClientScript> scripts = new ArrayList<>();
    private ClientScript activeScript = null;

    private PluginManager(Game game) {
        this.game = game;
        this.context = new PluginContext(game);
        this.graphics = new PluginGraphics(game);

        String cacheDir = Signlink.findcachedir();
        this.pluginBaseDir = new File(cacheDir);
        this.configFile = new File(cacheDir, "plugin_settings.properties");

        loadConfig();
        registerBuiltIns();
        loadExternal();
    }

    public static synchronized PluginManager init(Game game) {
        if (instance == null) {
            instance = new PluginManager(game);
        }
        return instance;
    }

    public static PluginManager get() {
        return instance;
    }

    public PluginContext getContext() {
        return context;
    }

    public PluginGraphics getGraphics() {
        return graphics;
    }

    public List<ClientPlugin> getPlugins() {
        return Collections.unmodifiableList(plugins);
    }

    public static boolean isScriptsAvailable() {
        return ClientSettings.SERVER_WORLD == 1;
    }

    public List<ClientScript> getScripts() {
        if (!isScriptsAvailable()) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(scripts);
    }

    public List<ClientScript> getAllRegisteredScripts() {
        return Collections.unmodifiableList(scripts);
    }

    public ClientScript getActiveScript() {
        return activeScript;
    }

    // =========================================================================
    // Registration & Loading
    // =========================================================================

    private void registerBuiltIns() {
        registerPlugin(new MenuEntrySwapperPlugin());
        registerPlugin(new GroundItemsOverlayPlugin());
        registerScript(new ChickenFeatherFarmerScript());
        registerScript(new CowKillerScript());
    }

    public synchronized void registerPlugin(ClientPlugin plugin) {
        if (plugin == null) return;
        for (ClientPlugin existing : plugins) {
            if (existing.getName().equalsIgnoreCase(plugin.getName())) {
                return; // Already registered
            }
        }
        plugins.add(plugin);

        // Load saved enabled state or default
        String key = "plugin." + plugin.getName().replace(' ', '_') + ".enabled";
        boolean enabled = Boolean.parseBoolean(configProps.getProperty(key, String.valueOf(plugin.isEnabledByDefault())));
        plugin.setEnabled(enabled);

        // Load saved config items
        for (PluginConfigItem item : plugin.getConfigItems()) {
            String propKey = "config." + plugin.getName().replace(' ', '_') + "." + item.getKey();
            if (configProps.containsKey(propKey)) {
                String valStr = configProps.getProperty(propKey);
                applyConfigValue(plugin, item, valStr);
            }
        }

        if (enabled) {
            try {
                plugin.onStart(context);
            } catch (Throwable t) {
                System.err.println("Error starting plugin " + plugin.getName() + ": " + t.getMessage());
            }
        }
    }

    public synchronized void registerScript(ClientScript script) {
        if (script == null) return;
        for (ClientScript existing : scripts) {
            if (existing.getName().equalsIgnoreCase(script.getName())) {
                return;
            }
        }
        scripts.add(script);

        // Load saved config items for script
        for (PluginConfigItem item : script.getConfigItems()) {
            String propKey = "config." + script.getName().replace(' ', '_') + "." + item.getKey();
            if (configProps.containsKey(propKey)) {
                String valStr = configProps.getProperty(propKey);
                applyScriptConfigValue(script, item, valStr);
            }
        }
    }

    public synchronized void loadExternal() {
        try {
            ExternalPluginLoader.LoadedContainer container = ExternalPluginLoader.loadExternal(pluginBaseDir);
            for (ClientPlugin p : container.plugins) {
                registerPlugin(p);
            }
            for (ClientScript s : container.scripts) {
                registerScript(s);
            }
        } catch (Throwable t) {
            System.err.println("Error loading external plugins: " + t.getMessage());
            t.printStackTrace();
        }
    }

    public synchronized void reloadExternal() {
        // Stop active external scripts/plugins first
        if (activeScript != null && !(activeScript instanceof ChickenFeatherFarmerScript) && !(activeScript instanceof CowKillerScript)) {
            stopScript(activeScript);
        }

        Iterator<ClientPlugin> pIter = plugins.iterator();
        while (pIter.hasNext()) {
            ClientPlugin p = pIter.next();
            if (p instanceof ScriptInterpreter.InterpretedPlugin) {
                if (p.isEnabled()) {
                    try { p.onStop(); } catch (Throwable ignored) {}
                }
                pIter.remove();
            }
        }

        Iterator<ClientScript> sIter = scripts.iterator();
        while (sIter.hasNext()) {
            ClientScript s = sIter.next();
            if (s instanceof ScriptInterpreter.InterpretedScript) {
                sIter.remove();
            }
        }

        loadExternal();
        if (context != null) {
            context.sendClientMessage("External plugins and scripts reloaded successfully.");
        }
    }

    // =========================================================================
    // Control & Toggling
    // =========================================================================

    public synchronized void togglePlugin(ClientPlugin plugin) {
        if (plugin == null) return;
        boolean newState = !plugin.isEnabled();
        plugin.setEnabled(newState);

        String key = "plugin." + plugin.getName().replace(' ', '_') + ".enabled";
        configProps.setProperty(key, String.valueOf(newState));
        saveConfig();

        try {
            if (newState) {
                plugin.onStart(context);
                context.sendClientMessage(plugin.getName() + " enabled.");
            } else {
                plugin.onStop();
                context.sendClientMessage(plugin.getName() + " disabled.");
            }
        } catch (Throwable t) {
            System.err.println("Error toggling plugin " + plugin.getName() + ": " + t.getMessage());
            t.printStackTrace();
        }
    }

    public synchronized void startScript(ClientScript script) {
        if (script == null) return;
        if (!isScriptsAvailable()) {
            if (context != null) {
                context.sendClientMessage("Automation scripts are only available on World 1.");
            }
            return;
        }
        if (activeScript != null && activeScript != script) {
            stopScript(activeScript);
        }
        activeScript = script;
        script.start(context);
    }

    public synchronized void stopScript(ClientScript script) {
        if (script == null) return;
        script.stop();
        if (activeScript == script) {
            activeScript = null;
        }
    }

    public synchronized void stopAllScripts() {
        if (activeScript != null) {
            stopScript(activeScript);
        }
        for (ClientScript s : scripts) {
            if (s.isRunning()) {
                s.stop();
            }
        }
    }

    public synchronized void onLogout() {
        stopAllScripts();
        for (ClientPlugin p : plugins) {
            if (p.isEnabled()) {
                try {
                    p.onLogout();
                } catch (Throwable t) {
                    System.err.println("Plugin " + p.getName() + " onLogout error: " + t.getMessage());
                }
            }
        }
    }

    public synchronized void pauseResumeScript(ClientScript script) {
        if (script == null) return;
        if (script.isPaused()) {
            script.resume();
        } else {
            script.pause();
        }
    }

    // =========================================================================
    // Configuration Persistence
    // =========================================================================

    private void loadConfig() {
        if (!configFile.exists()) return;
        try (FileInputStream fis = new FileInputStream(configFile)) {
            configProps.load(fis);
        } catch (IOException e) {
            System.err.println("Failed to load plugin config: " + e.getMessage());
        }
    }

    public synchronized void saveConfig() {
        try (FileOutputStream fos = new FileOutputStream(configFile)) {
            configProps.store(fos, "2006Scape Plugin System Configuration");
        } catch (IOException e) {
            System.err.println("Failed to save plugin config: " + e.getMessage());
        }
    }

    public synchronized void setPluginConfig(ClientPlugin plugin, String key, Object value) {
        String propKey = "config." + plugin.getName().replace(' ', '_') + "." + key;
        configProps.setProperty(propKey, String.valueOf(value));
        plugin.onConfigChanged(key, value);
        saveConfig();
    }

    public synchronized void setScriptConfig(ClientScript script, String key, Object value) {
        String propKey = "config." + script.getName().replace(' ', '_') + "." + key;
        configProps.setProperty(propKey, String.valueOf(value));
        script.onConfigChanged(key, value);
        saveConfig();
    }

    public synchronized Object getConfigValue(Object target, PluginConfigItem item) {
        if (target == null || item == null) return null;
        String name = (target instanceof ClientPlugin) ? ((ClientPlugin) target).getName()
                : (target instanceof ClientScript) ? ((ClientScript) target).getName() : "";
        String propKey = "config." + name.replace(' ', '_') + "." + item.getKey();
        if (configProps.containsKey(propKey)) {
            String valStr = configProps.getProperty(propKey);
            try {
                switch (item.getType()) {
                    case BOOLEAN:
                        return Boolean.parseBoolean(valStr);
                    case INTEGER:
                        return Integer.parseInt(valStr);
                    case STRING:
                    case CHOICE:
                        return valStr;
                }
            } catch (Throwable ignored) {}
        }
        return item.getDefaultValue();
    }

    public synchronized boolean getConfigBoolean(Object target, PluginConfigItem item) {
        Object val = getConfigValue(target, item);
        if (val instanceof Boolean) return (Boolean) val;
        return Boolean.parseBoolean(String.valueOf(val));
    }

    public synchronized int getConfigInt(Object target, PluginConfigItem item) {
        Object val = getConfigValue(target, item);
        if (val instanceof Number) return ((Number) val).intValue();
        try {
            return Integer.parseInt(String.valueOf(val));
        } catch (Throwable ignored) {
            return item.getMinValue();
        }
    }

    public synchronized void setConfigValue(Object target, PluginConfigItem item, Object value) {
        if (target instanceof ClientPlugin) {
            setPluginConfig((ClientPlugin) target, item.getKey(), value);
        } else if (target instanceof ClientScript) {
            setScriptConfig((ClientScript) target, item.getKey(), value);
        }
    }

    private void applyConfigValue(ClientPlugin plugin, PluginConfigItem item, String valStr) {
        try {
            switch (item.getType()) {
                case BOOLEAN:
                    plugin.onConfigChanged(item.getKey(), Boolean.parseBoolean(valStr));
                    break;
                case INTEGER:
                    plugin.onConfigChanged(item.getKey(), Integer.parseInt(valStr));
                    break;
                case STRING:
                case CHOICE:
                    plugin.onConfigChanged(item.getKey(), valStr);
                    break;
            }
        } catch (Throwable ignored) {}
    }

    private void applyScriptConfigValue(ClientScript script, PluginConfigItem item, String valStr) {
        try {
            switch (item.getType()) {
                case BOOLEAN:
                    script.onConfigChanged(item.getKey(), Boolean.parseBoolean(valStr));
                    break;
                case INTEGER:
                    script.onConfigChanged(item.getKey(), Integer.parseInt(valStr));
                    break;
                case STRING:
                case CHOICE:
                    script.onConfigChanged(item.getKey(), valStr);
                    break;
            }
        } catch (Throwable ignored) {}
    }

    // =========================================================================
    // Event Dispatch Hooks
    // =========================================================================

    public void onGameTick() {
        if (!context.isLoggedIn()) {
            if (activeScript != null) {
                stopAllScripts();
            }
            return;
        }

        // Process plugins
        for (int i = 0; i < plugins.size(); i++) {
            ClientPlugin p = plugins.get(i);
            if (p.isEnabled()) {
                try {
                    p.onGameTick();
                } catch (Throwable t) {
                    System.err.println("Plugin " + p.getName() + " tick error: " + t.getMessage());
                }
            }
        }

        // Process active script
        if (isScriptsAvailable()) {
            if (activeScript != null && activeScript.isRunning()) {
                activeScript.processTick();
            }
        } else if (activeScript != null) {
            stopAllScripts();
        }
    }

    public void onPostBuildMenu() {
        if (game.menuActionRow <= 0) return;

        List<MenuEntry> entries = context.getMenuEntries();
        for (int i = 0; i < plugins.size(); i++) {
            ClientPlugin p = plugins.get(i);
            if (p.isEnabled()) {
                try {
                    p.onPreMenuRender(entries);
                } catch (Throwable t) {
                    System.err.println("Plugin " + p.getName() + " menu error: " + t.getMessage());
                }
            }
        }
        context.setMenuEntries(entries);
    }

    public boolean onMenuAction(int row) {
        if (row < 0 || row >= game.menuActionRow) return true;
        MenuEntry entry = new MenuEntry(
                game.menuActionName[row],
                game.menuActionID[row],
                game.menuActionCmd1[row],
                game.menuActionCmd2[row],
                game.menuActionCmd3[row]
        );

        for (int i = 0; i < plugins.size(); i++) {
            ClientPlugin p = plugins.get(i);
            if (p.isEnabled()) {
                try {
                    if (!p.onMenuAction(entry)) {
                        return false;
                    }
                } catch (Throwable t) {
                    System.err.println("Plugin " + p.getName() + " action error: " + t.getMessage());
                }
            }
        }
        return true;
    }

    public void onChatMessage(int type, String sender, String message) {
        for (int i = 0; i < plugins.size(); i++) {
            ClientPlugin p = plugins.get(i);
            if (p.isEnabled()) {
                try {
                    p.onChatMessage(type, sender, message);
                } catch (Throwable ignored) {}
            }
        }
        if (isScriptsAvailable() && activeScript != null && activeScript.isRunning()) {
            try {
                activeScript.onChatMessage(type, sender, message);
            } catch (Throwable ignored) {}
        }
    }

    public void onGroundItemSpawn(int itemId, int amount, int worldX, int worldY, int plane) {
        for (int i = 0; i < plugins.size(); i++) {
            ClientPlugin p = plugins.get(i);
            if (p.isEnabled()) {
                try {
                    p.onGroundItemSpawn(itemId, amount, worldX, worldY, plane);
                } catch (Throwable ignored) {}
            }
        }
    }

    public void onRenderOverlays() {
        if (!context.isLoggedIn()) return;

        for (int i = 0; i < plugins.size(); i++) {
            ClientPlugin p = plugins.get(i);
            if (p.isEnabled()) {
                try {
                    p.onRenderOverlay(graphics);
                } catch (Throwable t) {
                    System.err.println("Plugin " + p.getName() + " overlay error: " + t.getMessage());
                }
            }
        }

        if (isScriptsAvailable() && activeScript != null && activeScript.isRunning()) {
            try {
                activeScript.onRenderOverlay(graphics);
            } catch (Throwable t) {
                System.err.println("Script " + activeScript.getName() + " overlay error: " + t.getMessage());
            }
        }
    }

    public boolean onCommand(String input) {
        if (input == null || !input.startsWith("::")) return false;
        String clean = input.substring(2).trim();
        String[] parts = clean.split("\\s+");
        if (parts.length == 0 || parts[0].isEmpty()) return false;

        String cmd = parts[0].toLowerCase();
        String[] args = new String[parts.length - 1];
        System.arraycopy(parts, 1, args, 0, args.length);

        if ("plugins".equalsIgnoreCase(cmd) || "scripts".equalsIgnoreCase(cmd) || "pluginhub".equalsIgnoreCase(cmd)) {
            if ("scripts".equalsIgnoreCase(cmd) && !isScriptsAvailable()) {
                if (context != null) {
                    context.sendClientMessage("Automation scripts are only available on World 1.");
                }
                PluginPanelUI.openModal(0);
                return true;
            }
            PluginPanelUI.openModal("scripts".equalsIgnoreCase(cmd) ? 1 : 0);
            return true;
        }

        if ("reloadplugins".equalsIgnoreCase(cmd) || "reloadscripts".equalsIgnoreCase(cmd)) {
            reloadExternal();
            return true;
        }

        if ("files".equalsIgnoreCase(cmd) || "scriptsdir".equalsIgnoreCase(cmd) || "openfiles".equalsIgnoreCase(cmd)) {
            AndroidHooks.openScriptsFolder();
            if (context != null) {
                context.sendClientMessage(isScriptsAvailable() ? "Opened external plugins and scripts storage." : "Opened external plugins storage.");
            }
            return true;
        }

        if ("feather".equalsIgnoreCase(cmd) || "featherfarmer".equalsIgnoreCase(cmd)) {
            if (!isScriptsAvailable()) {
                if (context != null) {
                    context.sendClientMessage("Automation scripts are only available on World 1.");
                }
                return true;
            }
            for (ClientScript s : scripts) {
                if (s instanceof ChickenFeatherFarmerScript) {
                    if (s.isRunning()) {
                        stopScript(s);
                    } else {
                        startScript(s);
                    }
                    return true;
                }
            }
        }

        if ("cow".equalsIgnoreCase(cmd) || "cows".equalsIgnoreCase(cmd) || "cowkiller".equalsIgnoreCase(cmd)) {
            if (!isScriptsAvailable()) {
                if (context != null) {
                    context.sendClientMessage("Automation scripts are only available on World 1.");
                }
                return true;
            }
            for (ClientScript s : scripts) {
                if (s instanceof CowKillerScript) {
                    if (s.isRunning()) {
                        stopScript(s);
                    } else {
                        startScript(s);
                    }
                    return true;
                }
            }
        }

        // Pass to active plugins
        for (ClientPlugin p : plugins) {
            if (p.isEnabled() && p.onCommand(cmd, args)) {
                return true;
            }
        }

        return false;
    }
}
