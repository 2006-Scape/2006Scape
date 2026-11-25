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
        public final List<String> errors = new ArrayList<>();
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

        copySampleScriptsIfMissing(scriptsDir);

        // Load plugins directory
        loadDirectory(pluginsDir, "plugin", container);

        // Load scripts directory
        loadDirectory(scriptsDir, "script", container);

        return container;
    }

    private static void copySampleScriptsIfMissing(File scriptsDir) {
        try (InputStream manifestStream = ExternalPluginLoader.class.getResourceAsStream("/scripts/samples.txt")) {
            if (manifestStream == null) return;
            try (BufferedReader br = new BufferedReader(new InputStreamReader(manifestStream))) {
                String line;
                while ((line = br.readLine()) != null) {
                    String fileName = line.trim();
                    if (fileName.isEmpty() || fileName.startsWith("#")) continue;
                    File target = new File(scriptsDir, fileName);
                    if (target.exists()) continue;
                    try (InputStream src = ExternalPluginLoader.class.getResourceAsStream("/scripts/" + fileName)) {
                        if (src == null) continue;
                        try (FileOutputStream out = new FileOutputStream(target)) {
                            byte[] buf = new byte[4096];
                            int read;
                            while ((read = src.read(buf)) != -1) {
                                out.write(buf, 0, read);
                            }
                        }
                    } catch (IOException e) {
                        System.err.println("Failed to copy sample script " + fileName + ": " + e.getMessage());
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Failed to read sample script manifest: " + e.getMessage());
        }
    }

    private static void loadDirectory(File dir, String defaultType, LoadedContainer container) {
        File[] files = dir.listFiles();
        if (files == null) return;

        for (File f : files) {
            if (f.isDirectory()) continue;
            String name = f.getName().toLowerCase();

            try {
                if (name.endsWith(".script") || name.endsWith(".bsh") || name.endsWith(".java")) {
                    loadSourceScript(f, defaultType, container);
                } else if (name.endsWith(".jar") || name.endsWith(".dex")) {
                    loadJarOrDex(f, container);
                }
            } catch (Throwable t) {
                String msg = f.getName() + ": " + (t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName());
                container.errors.add(msg);
                System.err.println("Failed to load external file: " + msg);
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
            String msg = file.getName() + ": " + e.getMessage();
            container.errors.add(msg);
            System.err.println("Could not read script file: " + file.getPath());
            return;
        }

        String source = sb.toString();
        ScriptInterpreter.ScriptMetadata meta = ScriptInterpreter.parseMetadata(source);
        if ("Example Feather Farmer".equalsIgnoreCase(meta.name)) {
            try {
                file.delete();
            } catch (Throwable ignored) {}
            return;
        }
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
}
