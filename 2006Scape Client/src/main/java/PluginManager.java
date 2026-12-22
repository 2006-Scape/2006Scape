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
    public static final String API_VERSION = "1.0.0";

    private final Game game;
    private final PluginContext context;
    private final PluginGraphics graphics;
    private final File pluginBaseDir;
    private final Properties configProps = new Properties();
    private final File configFile;

    private final List<ClientPlugin> plugins = new ArrayList<>();
    private final List<ClientScript> scripts = new ArrayList<>();
    private final List<String> lastLoadErrors = new ArrayList<>();
    private final Set<String> reportedPluginErrors = new HashSet<>();
    private ClientScript activeScript = null;
    private final int[] lastSkillXp = new int[25];
    private int lastPlayerAnim = Integer.MIN_VALUE;
    private boolean wasLoggedIn = false;
    private boolean deathNotified = false;
    private long lastPluginTickMs = 0L;

    private PluginManager(Game game) {
        this.game = game;
        this.context = new PluginContext(game);
        this.graphics = new PluginGraphics(game);
        Arrays.fill(lastSkillXp, -1);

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
        registerPlugin(new Hd317Plugin());
    }

    public synchronized void syncPluginEnabledState(String pluginName, boolean enabled) {
        for (ClientPlugin p : plugins) {
            if (p.getName().equalsIgnoreCase(pluginName)) {
                p.setEnabled(enabled);
                String key = "plugin." + p.getName().replace(' ', '_') + ".enabled";
                configProps.setProperty(key, String.valueOf(enabled));
                saveConfig();
                break;
            }
        }
    }

    public static boolean isApiCompatible(String minApiVersion) {
        return SemVer.parse(API_VERSION).compareTo(SemVer.parse(minApiVersion)) >= 0;
    }

    public synchronized void registerPlugin(ClientPlugin plugin) {
        if (plugin == null) return;
        if (!isApiCompatible(plugin.getMinApiVersion())) {
            String err = plugin.getName() + ": requires API >= " + plugin.getMinApiVersion() + " (current " + API_VERSION + ")";
            lastLoadErrors.add(err);
            System.err.println("Skipping plugin " + err);
            return;
        }
        for (int i = 0; i < plugins.size(); i++) {
            ClientPlugin existing = plugins.get(i);
            if (existing.getName().equalsIgnoreCase(plugin.getName())) {
                if (plugin.getSemVer().isNewerThan(existing.getSemVer())) {
                    if (existing.isEnabled()) {
                        try { existing.onStop(); } catch (Throwable ignored) {}
                        existing.setEnabled(false);
                    }
                    plugins.set(i, plugin);
                    break;
                }
                return; // Existing version is same or newer
            }
        }
        if (!plugins.contains(plugin)) {
            plugins.add(plugin);
        }

        applyConfigToPlugin(plugin, true);
    }

    private void applyConfigToPlugin(ClientPlugin plugin, boolean startIfEnabled) {
        String key = "plugin." + plugin.getName().replace(' ', '_') + ".enabled";
        boolean wasEnabled = plugin.isEnabled();
        boolean enabled = Boolean.parseBoolean(configProps.getProperty(key, String.valueOf(plugin.isEnabledByDefault())));
        plugin.setEnabled(enabled);

        for (PluginConfigItem item : plugin.getConfigItems()) {
            String propKey = "config." + plugin.getName().replace(' ', '_') + "." + item.getKey();
            if (configProps.containsKey(propKey)) {
                applyConfigValue(plugin, item, configProps.getProperty(propKey));
            }
        }

        if (enabled && (!wasEnabled || startIfEnabled)) {
            try {
                plugin.onStart(context);
            } catch (Throwable t) {
                System.err.println("Error starting plugin " + plugin.getName() + ": " + t.getMessage());
            }
        } else if (!enabled && wasEnabled) {
            try {
                plugin.onStop();
            } catch (Throwable ignored) {}
        }
    }

    public synchronized void reloadStorage() {
        configProps.clear();
        loadConfig();
        for (int i = 0; i < plugins.size(); i++) {
            ClientPlugin p = plugins.get(i);
            if (!(p instanceof ScriptInterpreter.InterpretedPlugin)) {
                applyConfigToPlugin(p, false);
            }
        }
        reloadExternal();
    }

    public synchronized void registerScript(ClientScript script) {
        if (script == null) return;
        if (!isApiCompatible(script.getMinApiVersion())) {
            String err = script.getName() + ": requires API >= " + script.getMinApiVersion() + " (current " + API_VERSION + ")";
            lastLoadErrors.add(err);
            System.err.println("Skipping script " + err);
            return;
        }
        for (int i = 0; i < scripts.size(); i++) {
            ClientScript existing = scripts.get(i);
            if (existing.getName().equalsIgnoreCase(script.getName())) {
                if (script.getSemVer().isNewerThan(existing.getSemVer())) {
                    if (activeScript == existing) {
                        stopScript(existing);
                    }
                    scripts.set(i, script);
                    break;
                }
                return;
            }
        }
        if (!scripts.contains(script)) {
            scripts.add(script);
        }

        // Load saved config items for script
        for (PluginConfigItem item : script.getConfigItems()) {
            String propKey = "config." + script.getName().replace(' ', '_') + "." + item.getKey();
            if (configProps.containsKey(propKey)) {
                String valStr = configProps.getProperty(propKey);
                applyScriptConfigValue(script, item, valStr);
            }
        }
    }

    public synchronized List<String> getLastLoadErrors() {
        return Collections.unmodifiableList(new ArrayList<>(lastLoadErrors));
    }

    public File getPluginBaseDir() {
        return pluginBaseDir;
    }

    public synchronized void loadExternal() {
        lastLoadErrors.clear();
        try {
            ExternalPluginLoader.LoadedContainer container = ExternalPluginLoader.loadExternal(pluginBaseDir);
            lastLoadErrors.addAll(container.errors);
            for (ClientPlugin p : container.plugins) {
                registerPlugin(p);
            }
            for (ClientScript s : container.scripts) {
                registerScript(s);
            }
        } catch (Throwable t) {
            lastLoadErrors.add(t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName());
            System.err.println("Error loading external plugins: " + t.getMessage());
            t.printStackTrace();
        }
    }

    public synchronized void reloadExternal() {
        reportedPluginErrors.clear();
        // Stop active external scripts/plugins first
        if (activeScript != null) {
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
            if (lastLoadErrors.isEmpty()) {
                context.sendClientMessage("External plugins and scripts reloaded successfully.");
            } else {
                context.sendClientMessage("Reload finished with " + lastLoadErrors.size() + " error(s): " + lastLoadErrors.get(0));
            }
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
        Game.minimapBezelDirty = true;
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
        if (wasLoggedIn) {
            wasLoggedIn = false;
            notifyDisconnect();
        }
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
        String webCfg = DesktopHooks.loadPluginConfig();
        if (webCfg != null) {
            parseConfigLines(webCfg);
            return;
        }
        // Seed web localStorage config on first boot so the Storage editor sees plugin_config.ini
        saveConfig();
        if (!configFile.exists()) return;
        try (FileInputStream fis = new FileInputStream(configFile);
             java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(fis, java.nio.charset.StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
            parseConfigLines(sb.toString());
        } catch (IOException e) {
            System.err.println("Failed to load plugin config: " + e.getMessage());
        }
    }

    private void parseConfigLines(String text) {
        if (text == null || text.isEmpty()) return;
        for (String line : text.split("\r?\n")) {
            if (line.isEmpty() || line.charAt(0) == '#' || line.charAt(0) == '!') continue;
            int eq = line.indexOf('=');
            if (eq > 0) {
                String k = line.substring(0, eq).trim();
                String v = line.substring(eq + 1).replace("\\=", "=").replace("\\n", "\n").replace("\\r", "\r").replace("\\\\", "\\");
                configProps.setProperty(k, v);
            }
        }
    }

    public synchronized void saveConfig() {
        StringBuilder sb = new StringBuilder();
        sb.append("#2006Scape Plugin System Configuration\n");
        for (String k : configProps.stringPropertyNames()) {
            String v = configProps.getProperty(k, "").replace("\\", "\\\\").replace("\r", "\\r").replace("\n", "\\n");
            sb.append(k).append('=').append(v).append('\n');
        }
        String serialized = sb.toString();
        if (DesktopHooks.savePluginConfig(serialized)) {
            return;
        }
        File parent = configFile.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        try (FileOutputStream fos = new FileOutputStream(configFile);
             java.io.OutputStreamWriter writer = new java.io.OutputStreamWriter(fos, java.nio.charset.StandardCharsets.UTF_8)) {
            writer.write(serialized);
        } catch (IOException e) {
            System.err.println("Failed to save plugin config: " + e.getMessage());
        }
    }

    public synchronized void setPluginConfig(ClientPlugin plugin, String key, Object value) {
        String propKey = "config." + plugin.getName().replace(' ', '_') + "." + key;
        configProps.setProperty(propKey, String.valueOf(value));
        plugin.onConfigChanged(key, value);
        saveConfig();
        Game.minimapBezelDirty = true;
    }

    public synchronized boolean setPluginConfigByName(String pluginName, String key, Object value) {
        if (pluginName == null || key == null) return false;
        for (ClientPlugin p : plugins) {
            if (p != null && pluginName.equalsIgnoreCase(p.getName())) {
                String propKey = "config." + p.getName().replace(' ', '_') + "." + key;
                configProps.setProperty(propKey, String.valueOf(value));
                saveConfig();
                Game.minimapBezelDirty = true;
                return true;
            }
        }
        return false;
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

    public synchronized boolean isChatCommandsEnabled(Object target) {
        if (target == null) return false;
        String name = (target instanceof ClientPlugin) ? ((ClientPlugin) target).getName()
                : (target instanceof ClientScript) ? ((ClientScript) target).getName() : "";
        if (name.isEmpty()) return true;
        String propKey = "config." + name.replace(' ', '_') + ".chatCommands";
        return Boolean.parseBoolean(configProps.getProperty(propKey, "true"));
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

    public void resetEventTracking() {
        Arrays.fill(lastSkillXp, -1);
        lastPlayerAnim = Integer.MIN_VALUE;
        deathNotified = false;
    }

    private void notifyLogin() {
        for (int i = 0; i < plugins.size(); i++) {
            ClientPlugin p = plugins.get(i);
            if (p.isEnabled()) {
                try { p.onLogin(); } catch (Throwable ignored) {}
            }
        }
        if (isScriptsAvailable() && activeScript != null && activeScript.isRunning()) {
            try { activeScript.onLogin(); } catch (Throwable ignored) {}
        }
    }

    private void notifyDisconnect() {
        for (int i = 0; i < plugins.size(); i++) {
            ClientPlugin p = plugins.get(i);
            if (p.isEnabled()) {
                try { p.onDisconnect(); } catch (Throwable ignored) {}
            }
        }
        if (isScriptsAvailable() && activeScript != null && activeScript.isRunning()) {
            try { activeScript.onDisconnect(); } catch (Throwable ignored) {}
        }
    }

    private void notifyPlayerDeath() {
        for (int i = 0; i < plugins.size(); i++) {
            ClientPlugin p = plugins.get(i);
            if (p.isEnabled()) {
                try { p.onPlayerDeath(); } catch (Throwable ignored) {}
            }
        }
        if (isScriptsAvailable() && activeScript != null && activeScript.isRunning()) {
            try { activeScript.onPlayerDeath(); } catch (Throwable ignored) {}
        }
    }

    public void onGameTick() {
        if (!context.isLoggedIn()) {
            if (wasLoggedIn) {
                wasLoggedIn = false;
                notifyDisconnect();
            }
            resetEventTracking();
            if (activeScript != null) {
                stopAllScripts();
            }
            return;
        }

        if (!wasLoggedIn) {
            wasLoggedIn = true;
            notifyLogin();
        }

        if (game.myPlayer != null && game.myPlayer.maxHealth > 0) {
            if (game.myPlayer.currentHealth == 0) {
                if (!deathNotified) {
                    deathNotified = true;
                    notifyPlayerDeath();
                }
            } else {
                deathNotified = false;
            }
        }

        int currentAnim = context.getPlayerAnim();
        if (lastPlayerAnim == Integer.MIN_VALUE) {
            lastPlayerAnim = currentAnim;
        } else if (currentAnim != lastPlayerAnim) {
            lastPlayerAnim = currentAnim;
            onAnimationChanged(currentAnim);
        }

        // Process plugins (throttled to ~5Hz / 200ms instead of 50Hz client loop)
        long nowMs = System.currentTimeMillis();
        if (nowMs - lastPluginTickMs >= 200L) {
            lastPluginTickMs = nowMs;
            for (int i = 0; i < plugins.size(); i++) {
                ClientPlugin p = plugins.get(i);
                if (p.isEnabled()) {
                    try {
                        p.onGameTick();
                    } catch (Throwable t) {
                        reportPluginError(p, "onGameTick", t);
                    }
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
                    reportPluginError(p, "onPreMenuRender", t);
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
        if (message != null && message.toLowerCase().contains("oh dear, you are dead") && !deathNotified) {
            deathNotified = true;
            notifyPlayerDeath();
        }
    }

    public void onGroundItemSpawn(int itemId, int amount, int worldX, int worldY, int plane) {
        int baseX = context.isLoggedIn() ? context.getBaseX() : 0;
        int baseY = context.isLoggedIn() ? context.getBaseY() : 0;
        int px = context.isLoggedIn() ? context.getPlayerX() : worldX;
        int py = context.isLoggedIn() ? context.getPlayerY() : worldY;
        PluginContext.GroundItemWrapper wrapper = new PluginContext.GroundItemWrapper(
                itemId, amount, worldX, worldY, plane, baseX, baseY, px, py
        );

        for (int i = 0; i < plugins.size(); i++) {
            ClientPlugin p = plugins.get(i);
            if (p.isEnabled()) {
                try {
                    p.onGroundItemSpawn(itemId, amount, worldX, worldY, plane);
                    p.onGroundItemSpawned(wrapper);
                } catch (Throwable ignored) {}
            }
        }
        if (isScriptsAvailable() && activeScript != null && activeScript.isRunning()) {
            try {
                activeScript.onGroundItemSpawned(wrapper);
            } catch (Throwable ignored) {}
        }
    }

    public void onSkillUpdate(int skillId, int experience, int level) {
        if (skillId < 0 || skillId >= lastSkillXp.length) return;
        if (lastSkillXp[skillId] == -1) {
            lastSkillXp[skillId] = experience;
            return;
        }
        int deltaXp = experience - lastSkillXp[skillId];
        lastSkillXp[skillId] = experience;
        if (deltaXp <= 0) return;

        for (int i = 0; i < plugins.size(); i++) {
            ClientPlugin p = plugins.get(i);
            if (p.isEnabled()) {
                try {
                    p.onXpGained(skillId, deltaXp);
                } catch (Throwable ignored) {}
            }
        }
        if (isScriptsAvailable() && activeScript != null && activeScript.isRunning()) {
            try {
                activeScript.onXpGained(skillId, deltaXp);
            } catch (Throwable ignored) {}
        }
    }

    public void onAnimationChanged(int animId) {
        for (int i = 0; i < plugins.size(); i++) {
            ClientPlugin p = plugins.get(i);
            if (p.isEnabled()) {
                try {
                    p.onAnimationChanged(animId);
                } catch (Throwable ignored) {}
            }
        }
        if (isScriptsAvailable() && activeScript != null && activeScript.isRunning()) {
            try {
                activeScript.onAnimationChanged(animId);
            } catch (Throwable ignored) {}
        }
    }

    public void onRenderOverlays() {
        if (!context.isLoggedIn()) return;
        graphics.resetOverlayPanelStack();

        for (int i = 0; i < plugins.size(); i++) {
            ClientPlugin p = plugins.get(i);
            if (p.isEnabled()) {
                try {
                    p.onRenderOverlay(graphics);
                } catch (Throwable t) {
                    reportPluginError(p, "onRenderOverlay", t);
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

    public void onRenderMinimap() {
        if (!context.isLoggedIn()) return;

        for (int i = 0; i < plugins.size(); i++) {
            ClientPlugin p = plugins.get(i);
            if (p.isEnabled()) {
                try {
                    p.onRenderMinimap(graphics);
                } catch (Throwable t) {
                    reportPluginError(p, "onRenderMinimap", t);
                }
            }
        }
    }

    public boolean onMinimapClick(int localX, int localY) {
        if (!context.isLoggedIn()) return false;

        for (int i = 0; i < plugins.size(); i++) {
            ClientPlugin p = plugins.get(i);
            if (p.isEnabled()) {
                try {
                    if (p.onMinimapClick(localX, localY)) {
                        return true;
                    }
                } catch (Throwable t) {
                    reportPluginError(p, "onMinimapClick", t);
                }
            }
        }
        return false;
    }

    public void onRenderMinimapBezel() {
        if (!context.isLoggedIn()) return;

        for (int i = 0; i < plugins.size(); i++) {
            ClientPlugin p = plugins.get(i);
            if (p.isEnabled()) {
                try {
                    p.onRenderMinimapBezel(graphics);
                } catch (Throwable t) {
                    reportPluginError(p, "onRenderMinimapBezel", t);
                }
            }
        }
    }

    public void onRenderChatArea() {
        if (!context.isLoggedIn()) return;

        for (int i = 0; i < plugins.size(); i++) {
            ClientPlugin p = plugins.get(i);
            if (p.isEnabled()) {
                try {
                    p.onRenderChatArea(graphics);
                } catch (Throwable t) {
                    reportPluginError(p, "onRenderChatArea", t);
                }
            }
        }
    }

    public void onRenderTabArea(int tabId) {
        if (!context.isLoggedIn()) return;

        for (int i = 0; i < plugins.size(); i++) {
            ClientPlugin p = plugins.get(i);
            if (p.isEnabled()) {
                try {
                    p.onRenderTabArea(graphics, tabId);
                } catch (Throwable t) {
                    reportPluginError(p, "onRenderTabArea", t);
                }
            }
        }
    }

    public boolean onMinimapBezelClick(int bezelX, int bezelY) {
        if (!context.isLoggedIn()) return false;

        for (int i = 0; i < plugins.size(); i++) {
            ClientPlugin p = plugins.get(i);
            if (p.isEnabled()) {
                try {
                    if (p.onMinimapBezelClick(bezelX, bezelY)) {
                        return true;
                    }
                } catch (Throwable t) {
                    reportPluginError(p, "onMinimapBezelClick", t);
                }
            }
        }
        return false;
    }

    private void reportPluginError(ClientPlugin p, String phase, Throwable t) {
        String msg = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
        System.err.println("Plugin " + p.getName() + " " + phase + " error: " + msg);
        String key = p.getName() + ":" + phase;
        if (reportedPluginErrors.add(key) && context != null && context.isLoggedIn()) {
            context.sendClientMessage("@red@[Plugin Error] " + p.getName() + " (" + phase + "): " + msg);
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

        // Script-defined :: commands (toggleable per script via chatCommands config)
        for (ClientScript s : scripts) {
            List<String> cmds = s.getCommandNames();
            if (cmds == null || cmds.isEmpty()) continue;
            for (String c : cmds) {
                if (cmd.equalsIgnoreCase(c)) {
                    if (!isChatCommandsEnabled(s)) {
                        return false;
                    }
                    if (!isScriptsAvailable()) {
                        if (context != null) {
                            context.sendClientMessage("Automation scripts are only available on World 1.");
                        }
                        return true;
                    }
                    if (s.isRunning()) {
                        stopScript(s);
                    } else {
                        startScript(s);
                    }
                    return true;
                }
            }
        }

        // Pass to plugins
        for (ClientPlugin p : plugins) {
            if ((p.isEnabled() || p.handlesCommandsWhenDisabled()) && isChatCommandsEnabled(p) && p.onCommand(cmd, args)) {
                return true;
            }
        }

        return false;
    }
}
