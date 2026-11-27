import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Lightweight file + stdout logger for script lifecycle, status transitions, and game actions.
 * Writes to &lt;cacheDir&gt;/logs/scripts.log with 1 MB rotation.
 */
public final class ScriptLogger {

    private static final long MAX_LOG_BYTES = 1024L * 1024L;
    private static final SimpleDateFormat TIME_FMT = new SimpleDateFormat("HH:mm:ss.SSS");
    private static volatile boolean enabled = true;
    private static File logFileOverride = null;

    private ScriptLogger() {
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setLogFileOverride(File file) {
        logFileOverride = file;
    }

    public static File getLogFile() {
        if (logFileOverride != null) {
            return logFileOverride;
        }
        try {
            String base = Signlink.findcachedir();
            if (base != null && !base.isEmpty()) {
                return new File(new File(base, "logs"), "scripts.log");
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    public static synchronized void log(String scriptName, String message) {
        if (!enabled || message == null) return;
        String name = (scriptName != null && !scriptName.isEmpty()) ? scriptName : "Script";
        String ts;
        synchronized (TIME_FMT) {
            ts = TIME_FMT.format(new Date());
        }
        String line = "[" + ts + "] [" + name + "] " + message;
        System.out.println("[ScriptLog] " + line);

        File logFile = getLogFile();
        if (logFile == null) return;
        try {
            File parent = logFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            if (logFile.exists() && logFile.length() > MAX_LOG_BYTES) {
                File backup = new File(parent, logFile.getName() + ".1");
                if (backup.exists()) backup.delete();
                logFile.renameTo(backup);
            }
            try (PrintWriter out = new PrintWriter(new FileWriter(logFile, true))) {
                out.println(line);
            }
        } catch (IOException ignored) {
        }
    }

    public static void logActiveAction(String actionMessage) {
        PluginManager pm = PluginManager.get();
        if (pm == null) return;
        ClientScript active = pm.getActiveScript();
        if (active == null || !active.isRunning()) return;
        log(active.getName(), "ACTION: " + actionMessage);
    }
}
