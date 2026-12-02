import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Fetches, parses, installs, updates, and removes plugins/scripts from the online repository.
 */
public class PluginRepoClient {

    public static final String PLUGIN_REPO_SLUG = "2006-Scape/Client-Extensions";
    public static final String PLUGIN_REPO_BRANCH = "main";
    public static final String PLUGIN_REPO_URL = "https://github.com/" + PLUGIN_REPO_SLUG;
    public static final String PLUGIN_REPO_RAW_BASE =
            "https://raw.githubusercontent.com/" + PLUGIN_REPO_SLUG + "/";
    public static final String DEFAULT_REPO_INDEX_URL =
            PLUGIN_REPO_RAW_BASE + PLUGIN_REPO_BRANCH + "/index.json";
    private static final String REPO_INFO_REFS_URL =
            PLUGIN_REPO_URL + ".git/info/refs?service=git-upload-pack";
    private static final String REPO_COMMIT_API_URL =
            "https://api.github.com/repos/" + PLUGIN_REPO_SLUG + "/commits/" + PLUGIN_REPO_BRANCH;
    private static volatile String resolvedMainSha = null;

    public enum InstallStatus {
        NOT_INSTALLED,
        UPDATE_AVAILABLE,
        UP_TO_DATE,
        INCOMPATIBLE
    }

    public static final class RepoEntry {
        public final String id;
        public final String name;
        public final String version;
        public final String minApi;
        public final String type;
        public final String author;
        public final String description;
        public final String fileName;
        public final String downloadUrl;

        public RepoEntry(String id, String name, String version, String minApi,
                         String type, String author, String description,
                         String fileName, String downloadUrl) {
            this.id = id != null ? id : "";
            this.name = name != null ? name : "";
            this.version = (version != null && !version.isEmpty()) ? version : "1.0.0";
            this.minApi = (minApi != null && !minApi.isEmpty()) ? minApi : "1.0.0";
            this.type = (type != null && !type.isEmpty()) ? type.toLowerCase() : "script";
            this.author = author != null ? author : "Unknown";
            this.description = description != null ? description : "";
            this.fileName = fileName != null ? fileName : "";
            this.downloadUrl = downloadUrl != null ? downloadUrl : "";
        }

        public SemVer getSemVer() {
            return SemVer.parse(version);
        }
    }

    private static volatile List<RepoEntry> cachedEntries = Collections.emptyList();
    private static volatile boolean loading = false;
    private static volatile boolean loadedOnce = false;
    private static volatile long lastFetchMs = 0L;
    private static volatile String lastError = null;
    private static volatile String busyEntryId = null;

    public static List<RepoEntry> getEntries() {
        return cachedEntries;
    }

    public static boolean isLoading() {
        return loading;
    }

    public static boolean hasLoadedOnce() {
        return loadedOnce;
    }

    public static String getLastError() {
        return lastError;
    }

    public static String getBusyEntryId() {
        return busyEntryId;
    }

    public static void ensureLoaded() {
        if (!loading && (!loadedOnce || (System.currentTimeMillis() - lastFetchMs) > 10000L)) {
            fetchIndexAsync(DEFAULT_REPO_INDEX_URL, null);
        }
    }

    public static void fetchIndexAsync(Runnable onComplete) {
        fetchIndexAsync(DEFAULT_REPO_INDEX_URL, onComplete);
    }

    public static void fetchIndexAsync(String indexUrl, Runnable onComplete) {
        if (loading) return;
        loading = true;
        lastError = null;
        Thread t = new Thread(() -> {
            try {
                resolveLatestMainSha();
                String json = httpGet(indexUrl);
                cachedEntries = Collections.unmodifiableList(parseIndexJson(json));
                loadedOnce = true;
                lastFetchMs = System.currentTimeMillis();
                lastError = null;
            } catch (Throwable ex) {
                lastError = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            } finally {
                loading = false;
                if (onComplete != null) {
                    try { onComplete.run(); } catch (Throwable ignored) {}
                }
            }
        }, "PluginRepo-Fetch");
        t.setDaemon(true);
        t.start();
    }

    public static InstallStatus getInstallStatus(RepoEntry entry, PluginManager pm) {
        if (entry == null) return InstallStatus.INCOMPATIBLE;
        if (!PluginManager.isApiCompatible(entry.minApi)) {
            return InstallStatus.INCOMPATIBLE;
        }
        if (pm == null) return InstallStatus.NOT_INSTALLED;

        SemVer installedVer = findInstalledVersion(entry, pm);
        if (installedVer == null) {
            return InstallStatus.NOT_INSTALLED;
        }
        if (entry.getSemVer().isNewerThan(installedVer)) {
            return InstallStatus.UPDATE_AVAILABLE;
        }
        return InstallStatus.UP_TO_DATE;
    }

    public static SemVer findInstalledVersion(RepoEntry entry, PluginManager pm) {
        if (entry == null || pm == null) return null;
        for (ClientPlugin p : pm.getPlugins()) {
            if (p.getName().equalsIgnoreCase(entry.name)) {
                return p.getSemVer();
            }
        }
        for (ClientScript s : pm.getScripts()) {
            if (s.getName().equalsIgnoreCase(entry.name)) {
                return s.getSemVer();
            }
        }
        return null;
    }

    public static int countUpdatesAvailable(PluginManager pm) {
        if (pm == null || cachedEntries == null || cachedEntries.isEmpty()) return 0;
        int count = 0;
        for (RepoEntry entry : cachedEntries) {
            if (getInstallStatus(entry, pm) == InstallStatus.UPDATE_AVAILABLE) {
                count++;
            }
        }
        return count;
    }

    public static void updateAllAsync(PluginManager pm, Runnable onComplete) {
        if (pm == null || busyEntryId != null || cachedEntries == null || cachedEntries.isEmpty()) return;
        List<RepoEntry> toUpdate = new ArrayList<>();
        for (RepoEntry entry : cachedEntries) {
            if (getInstallStatus(entry, pm) == InstallStatus.UPDATE_AVAILABLE
                    && !entry.downloadUrl.isEmpty() && !entry.fileName.isEmpty()) {
                toUpdate.add(entry);
            }
        }
        if (toUpdate.isEmpty()) return;

        lastError = null;
        Thread t = new Thread(() -> {
            int updatedCount = 0;
            try {
                for (RepoEntry entry : toUpdate) {
                    busyEntryId = entry.id.isEmpty() ? entry.name : entry.id;
                    try {
                        String content = httpGet(entry.downloadUrl);
                        String safeName = new File(entry.fileName).getName();
                        if (!DesktopHooks.saveExternalScript(safeName, content)) {
                            File target = resolveTargetFile(entry, pm);
                            if (target == null) {
                                throw new IOException("Plugin directory unavailable");
                            }
                            File parent = target.getParentFile();
                            if (parent != null && !parent.exists()) {
                                parent.mkdirs();
                            }
                            try (FileOutputStream out = new FileOutputStream(target)) {
                                out.write(content.getBytes(StandardCharsets.UTF_8));
                            }
                        }
                        updatedCount++;
                    } catch (Throwable ex) {
                        lastError = "Update failed (" + entry.name + "): "
                                + (ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName());
                    }
                }
                if (updatedCount > 0) {
                    pm.reloadExternal();
                    if (pm.getContext() != null) {
                        pm.getContext().sendClientMessage("Updated " + updatedCount + " plugin(s)/script(s) from online repo.");
                    }
                }
            } finally {
                busyEntryId = null;
                if (onComplete != null) {
                    try { onComplete.run(); } catch (Throwable ignored) {}
                }
            }
        }, "PluginRepo-UpdateAll");
        t.setDaemon(true);
        t.start();
    }

    public static void installOrUpdateAsync(RepoEntry entry, PluginManager pm, Runnable onComplete) {
        if (entry == null || pm == null || busyEntryId != null) return;
        if (entry.downloadUrl.isEmpty() || entry.fileName.isEmpty()) {
            lastError = "Invalid repository entry: missing URL or fileName";
            return;
        }
        busyEntryId = entry.id.isEmpty() ? entry.name : entry.id;
        lastError = null;
        Thread t = new Thread(() -> {
            try {
                String content = httpGet(entry.downloadUrl);
                String safeName = new File(entry.fileName).getName();
                if (!DesktopHooks.saveExternalScript(safeName, content)) {
                    File target = resolveTargetFile(entry, pm);
                    if (target == null) {
                        throw new IOException("Plugin directory unavailable");
                    }
                    File parent = target.getParentFile();
                    if (parent != null && !parent.exists()) {
                        parent.mkdirs();
                    }
                    try (FileOutputStream out = new FileOutputStream(target)) {
                        out.write(content.getBytes(StandardCharsets.UTF_8));
                    }
                }
                pm.reloadExternal();
                if (pm.getContext() != null) {
                    pm.getContext().sendClientMessage("Installed " + entry.name + " v" + entry.version + " from online repo.");
                }
            } catch (Throwable ex) {
                lastError = "Install failed (" + entry.name + "): " + (ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName());
                if (pm.getContext() != null) {
                    pm.getContext().sendClientMessage(lastError);
                }
            } finally {
                busyEntryId = null;
                if (onComplete != null) {
                    try { onComplete.run(); } catch (Throwable ignored) {}
                }
            }
        }, "PluginRepo-Install");
        t.setDaemon(true);
        t.start();
    }

    public static boolean uninstall(RepoEntry entry, PluginManager pm) {
        if (entry == null || pm == null || entry.fileName.isEmpty()) return false;
        String safeName = new File(entry.fileName).getName();
        if (DesktopHooks.deleteExternalScript(safeName)) {
            pm.reloadExternal();
            if (pm.getContext() != null) {
                pm.getContext().sendClientMessage("Removed " + entry.name + ".");
            }
            return true;
        }
        File target = resolveTargetFile(entry, pm);
        if (target != null && target.exists() && target.delete()) {
            pm.reloadExternal();
            if (pm.getContext() != null) {
                pm.getContext().sendClientMessage("Removed " + entry.name + ".");
            }
            return true;
        }
        return false;
    }

    private static File resolveTargetFile(RepoEntry entry, PluginManager pm) {
        File base = pm.getPluginBaseDir();
        if (base == null) return null;
        String subDir = "plugin".equalsIgnoreCase(entry.type) ? "plugins" : "scripts";
        String safeName = new File(entry.fileName).getName();
        return new File(new File(base, subDir), safeName);
    }

    private static void resolveLatestMainSha() {
        try {
            String body = httpGetRaw(REPO_INFO_REFS_URL);
            int idx = body.indexOf(" refs/heads/" + PLUGIN_REPO_BRANCH);
            if (idx >= 40) {
                String candidate = body.substring(idx - 40, idx);
                if (candidate.matches("[0-9a-fA-F]{40}")) {
                    resolvedMainSha = candidate;
                    return;
                }
            }
        } catch (Throwable ignored) {
        }
        // Browser fallback: GitHub REST API commits endpoint supports CORS without preflight
        try {
            String json = httpGetRaw(REPO_COMMIT_API_URL + "?t=" + System.currentTimeMillis());
            int shaKey = json.indexOf("\"sha\"");
            if (shaKey != -1) {
                int q1 = json.indexOf('"', shaKey + 5);
                int q2 = q1 != -1 ? json.indexOf('"', q1 + 1) : -1;
                if (q1 != -1 && q2 - q1 - 1 == 40) {
                    String candidate = json.substring(q1 + 1, q2);
                    if (candidate.matches("[0-9a-fA-F]{40}")) {
                        resolvedMainSha = candidate;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static String rewriteRawMainUrl(String urlStr) {
        String sha = resolvedMainSha;
        if (sha == null || urlStr == null) return urlStr;
        String lower = urlStr.toLowerCase(Locale.ROOT);
        String prefix = (PLUGIN_REPO_RAW_BASE + PLUGIN_REPO_BRANCH + "/").toLowerCase(Locale.ROOT);
        if (lower.startsWith(prefix)) {
            return PLUGIN_REPO_RAW_BASE + sha + "/" + urlStr.substring(prefix.length());
        }
        return urlStr;
    }

    private static String httpGet(String urlStr) throws IOException {
        if (resolvedMainSha == null) {
            resolveLatestMainSha();
        }
        String targetUrl = rewriteRawMainUrl(urlStr);
        String sep = targetUrl.contains("?") ? "&" : "?";
        return httpGetRaw(targetUrl + sep + "t=" + System.currentTimeMillis());
    }

    private static String httpGetRaw(String urlStr) throws IOException {
        String hookRes = DesktopHooks.httpGet(urlStr);
        if (hookRes != null) {
            return hookRes;
        }
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setUseCaches(false);
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(10000);
        conn.setRequestProperty("User-Agent", "2006Scape-Client");
        conn.setRequestProperty("Cache-Control", "no-cache");
        int code = conn.getResponseCode();
        if (code < 200 || code >= 300) {
            throw new IOException("HTTP " + code);
        }
        try (InputStream in = conn.getInputStream();
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) != -1) {
                bos.write(buf, 0, n);
            }
            return new String(bos.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            conn.disconnect();
        }
    }

    /**
     * Parses the repository index.json "plugins" array without external JSON dependencies.
     */
    public static List<RepoEntry> parseIndexJson(String json) {
        List<RepoEntry> result = new ArrayList<>();
        if (json == null || json.isEmpty()) return result;

        int keyIdx = json.indexOf("\"plugins\"");
        if (keyIdx < 0) return result;
        int arrStart = json.indexOf('[', keyIdx);
        if (arrStart < 0) return result;

        int len = json.length();
        int i = arrStart + 1;
        while (i < len) {
            char c = json.charAt(i);
            if (c == ']') break;
            if (c == '{') {
                int objEnd = findMatchingBrace(json, i);
                if (objEnd < 0) break;
                Map<String, String> fields = parseFlatJsonObject(json.substring(i + 1, objEnd));
                String name = fields.get("name");
                String fileName = fields.get("fileName");
                if (name != null && !name.isEmpty() && fileName != null && !fileName.isEmpty()) {
                    result.add(new RepoEntry(
                            fields.get("id"),
                            name,
                            fields.get("version"),
                            fields.get("minApi"),
                            fields.get("type"),
                            fields.get("author"),
                            fields.get("description"),
                            fileName,
                            fields.get("downloadUrl")
                    ));
                }
                i = objEnd + 1;
            } else {
                i++;
            }
        }
        return result;
    }

    private static int findMatchingBrace(String s, int openIdx) {
        boolean inStr = false;
        int depth = 0;
        for (int i = openIdx; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' && (i == 0 || s.charAt(i - 1) != '\\')) {
                inStr = !inStr;
            } else if (!inStr) {
                if (c == '{') depth++;
                else if (c == '}') {
                    depth--;
                    if (depth == 0) return i;
                }
            }
        }
        return -1;
    }

    private static Map<String, String> parseFlatJsonObject(String body) {
        Map<String, String> map = new LinkedHashMap<>();
        int len = body.length();
        int i = 0;
        while (i < len) {
            int kStart = body.indexOf('"', i);
            if (kStart < 0) break;
            int kEnd = findStringEnd(body, kStart + 1);
            if (kEnd < 0) break;
            String key = unescapeJson(body.substring(kStart + 1, kEnd));

            int colon = body.indexOf(':', kEnd + 1);
            if (colon < 0) break;

            int vIdx = colon + 1;
            while (vIdx < len && Character.isWhitespace(body.charAt(vIdx))) vIdx++;
            if (vIdx >= len) break;

            if (body.charAt(vIdx) == '"') {
                int vEnd = findStringEnd(body, vIdx + 1);
                if (vEnd < 0) break;
                map.put(key, unescapeJson(body.substring(vIdx + 1, vEnd)));
                i = vEnd + 1;
            } else {
                int comma = body.indexOf(',', vIdx);
                int end = comma >= 0 ? comma : len;
                map.put(key, body.substring(vIdx, end).trim());
                i = end + 1;
            }
        }
        return map;
    }

    private static int findStringEnd(String s, int start) {
        for (int i = start; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\') {
                i++;
            } else if (c == '"') {
                return i;
            }
        }
        return -1;
    }

    private static String unescapeJson(String s) {
        if (s.indexOf('\\') < 0) return s;
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char next = s.charAt(++i);
                if (next == 'n') sb.append('\n');
                else if (next == 'r') sb.append('\r');
                else if (next == 't') sb.append('\t');
                else sb.append(next);
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
