import java.io.*;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Loads external plugins and scripts from disk across Desktop and Android.
 */
public class ExternalPluginLoader {

    public static class LoadedContainer {
        public final List<ClientPlugin> plugins = new ArrayList<>();
        public final List<ClientScript> scripts = new ArrayList<>();
    }

    /**
     * Loads external plugins and scripts from the specified directory.
     */
    public static LoadedContainer loadExternal(File baseDir) {
        LoadedContainer container = new LoadedContainer();
        if (baseDir == null) return container;

        File pluginsDir = new File(baseDir, "plugins");
        File scriptsDir = new File(baseDir, "scripts");

        if (!pluginsDir.exists()) pluginsDir.mkdirs();
        if (!scriptsDir.exists()) scriptsDir.mkdirs();

        writeSampleTemplatesIfEmpty(pluginsDir, scriptsDir);

        // Load plugins directory
        loadDirectory(pluginsDir, "plugin", container);

        // Load scripts directory
        loadDirectory(scriptsDir, "script", container);

        return container;
    }

    private static void loadDirectory(File dir, String defaultType, LoadedContainer container) {
        File[] files = dir.listFiles();
        if (files == null) return;

        for (File f : files) {
            if (f.isDirectory()) continue;
            String name = f.getName().toLowerCase();

            try {
                if (name.endsWith(".bsh") || name.endsWith(".java")) {
                    loadSourceScript(f, defaultType, container);
                } else if (name.endsWith(".jar") || name.endsWith(".dex")) {
                    loadJarOrDex(f, container);
                }
            } catch (Throwable t) {
                System.err.println("Failed to load external file: " + f.getName() + " - " + t.getMessage());
                t.printStackTrace();
            }
        }
    }

    private static void loadSourceScript(File file, String defaultType, LoadedContainer container) {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append("\n");
            }
        } catch (IOException e) {
            System.err.println("Could not read script file: " + file.getPath());
            return;
        }

        String source = sb.toString();
        ScriptInterpreter.ScriptMetadata meta = ScriptInterpreter.parseMetadata(source);
        if ("Unnamed Script".equals(meta.name)) {
            String cleanName = file.getName();
            int dot = cleanName.lastIndexOf('.');
            if (dot != -1) cleanName = cleanName.substring(0, dot);
            meta.name = cleanName.replace('_', ' ');
        }
        if (meta.type == null || meta.type.isEmpty()) {
            meta.type = defaultType;
        }

        ScriptInterpreter.Environment env = ScriptInterpreter.compile(source);

        if ("plugin".equalsIgnoreCase(meta.type)) {
            container.plugins.add(new ScriptInterpreter.InterpretedPlugin(meta, env));
            System.out.println("Loaded external plugin: " + meta.name + " from " + file.getName());
        } else {
            container.scripts.add(new ScriptInterpreter.InterpretedScript(meta, env));
            System.out.println("Loaded external script: " + meta.name + " from " + file.getName());
        }
    }

    private static void loadJarOrDex(File file, LoadedContainer container) {
        if (ClientSettings.ANDROID) {
            // Android uses DexClassLoader via AndroidHooks
            AndroidHooks.loadExternalDexPlugins(file, container.plugins, container.scripts);
            return;
        }

        // Desktop Java URLClassLoader
        try {
            URL url = file.toURI().toURL();
            URLClassLoader classLoader = new URLClassLoader(new URL[]{url}, ExternalPluginLoader.class.getClassLoader());

            try (JarFile jar = new JarFile(file)) {
                Enumeration<JarEntry> entries = jar.entries();
                while (entries.hasMoreElements()) {
                    JarEntry entry = entries.nextElement();
                    if (entry.isDirectory() || !entry.getName().endsWith(".class")) continue;

                    String className = entry.getName().replace('/', '.').substring(0, entry.getName().length() - 6);
                    try {
                        Class<?> cls = classLoader.loadClass(className);
                        if (ClientPlugin.class.isAssignableFrom(cls) && !cls.isInterface()) {
                            ClientPlugin plugin = (ClientPlugin) cls.getDeclaredConstructor().newInstance();
                            container.plugins.add(plugin);
                            System.out.println("Loaded JAR plugin: " + plugin.getName());
                        } else if (ClientScript.class.isAssignableFrom(cls) && !cls.isInterface()) {
                            ClientScript script = (ClientScript) cls.getDeclaredConstructor().newInstance();
                            container.scripts.add(script);
                            System.out.println("Loaded JAR script: " + script.getName());
                        }
                    } catch (Throwable ignored) {
                    }
                }
            }
        } catch (Throwable t) {
            System.err.println("Error loading JAR: " + file.getName() + " - " + t.getMessage());
        }
    }

    private static void writeSampleTemplatesIfEmpty(File pluginsDir, File scriptsDir) {
        File samplePlugin = new File(pluginsDir, "example_custom_swapper.bsh");
        if (!samplePlugin.exists()) {
            String content = "// @name Custom Swapper Rule\n" +
                    "// @author 2006Scape\n" +
                    "// @description Promotes configured actions to left-click\n" +
                    "// @type plugin\n\n" +
                    "void onPreMenuRender(ctx, entries) {\n" +
                    "    // Promote 'Bank' to default left click on Banker\n" +
                    "    ctx.promoteMenuEntry(\"Bank\", \"Banker\");\n" +
                    "}\n";
            writeFileQuietly(samplePlugin, content);
        }

        File sampleScript = new File(scriptsDir, "example_chicken_farmer.bsh");
        if (!sampleScript.exists()) {
            String content = "// @name Example Feather Farmer\n" +
                    "// @author 2006Scape\n" +
                    "// @description Simple demonstration feather looting script\n" +
                    "// @type script\n\n" +
                    "int feathersCount = 0;\n\n" +
                    "void onStart(ctx) {\n" +
                    "    ctx.sendClientMessage(\"Example Feather Farmer loaded!\");\n" +
                    "}\n\n" +
                    "int loop(ctx) {\n" +
                    "    if (!ctx.isLoggedIn()) return 1000;\n" +
                    "    var feather = ctx.findNearestGroundItem(\"Feather\");\n" +
                    "    if (feather != null && feather.getDistance() <= 12) {\n" +
                    "        ctx.takeGroundItem(feather);\n" +
                    "        feathersCount = feathersCount + feather.amount;\n" +
                    "        return 1200;\n" +
                    "    }\n" +
                    "    if (ctx.isPlayerIdle()) {\n" +
                    "        var chicken = ctx.findNearestAttackableNpc(\"Chicken\");\n" +
                    "        if (chicken != null && chicken.getDistance() <= 8) {\n" +
                    "            ctx.interactNpc(chicken, \"Attack\");\n" +
                    "            return 1800;\n" +
                    "        }\n" +
                    "    }\n" +
                    "    return 600;\n" +
                    "}\n\n" +
                    "void onRenderOverlay(ctx, g) {\n" +
                    "    g.drawPanel(8, 25, 140, 40, \"Feather Farmer\");\n" +
                    "    g.drawString(\"Looted: \" + feathersCount, 14, 50, 0xffff00, true);\n" +
                    "}\n";
            writeFileQuietly(sampleScript, content);
        }
    }

    private static void writeFileQuietly(File f, String text) {
        try (FileWriter fw = new FileWriter(f)) {
            fw.write(text);
        } catch (IOException ignored) {
        }
    }
}
