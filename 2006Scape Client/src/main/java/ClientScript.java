import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

/**
 * Base class for tick-safe automation scripts.
 * Runs deterministically in the client game loop.
 */
public abstract class ClientScript {

    protected PluginContext ctx;
    private volatile boolean running;
    private volatile boolean paused;
    private long nextExecutionTimeMs;
    private long startTimeMs;
    private long lastProgressTimeMs;
    private int lastProgressX = Integer.MIN_VALUE;
    private int lastProgressY = Integer.MIN_VALUE;
    private BooleanSupplier pendingWaitCondition;
    private long pendingWaitDeadlineMs;
    private int pendingWaitPollMs = 100;
    private boolean lastWaitTimedOut;
    private final Map<String, Long> timers = new HashMap<>();
    protected String status = "Idle";

    public abstract String getName();

    public String getDescription() {
        return "";
    }

    public String getAuthor() {
        return "2006Scape";
    }

    public String getCategory() {
        return "Automation";
    }

    public String getVersion() {
        return "1.0.0";
    }

    public String getMinApiVersion() {
        return "1.0.0";
    }

    public final SemVer getSemVer() {
        return SemVer.parse(getVersion());
    }

    public List<String> getCommandNames() {
        return Collections.emptyList();
    }

    public List<PluginConfigItem> getConfigItems() {
        return Collections.emptyList();
    }

    public void onConfigChanged(String key, Object value) {
    }

    public final void start(PluginContext ctx) {
        this.ctx = ctx;
        this.running = true;
        this.paused = false;
        this.startTimeMs = System.currentTimeMillis();
        this.nextExecutionTimeMs = 0;
        this.lastProgressTimeMs = this.startTimeMs;
        this.lastProgressX = Integer.MIN_VALUE;
        this.lastProgressY = Integer.MIN_VALUE;
        this.pendingWaitCondition = null;
        this.lastWaitTimedOut = false;
        this.timers.clear();
        this.status = "Starting";
        ScriptLogger.log(getName(), "Started");
        onStart(ctx);
    }

    public final void stop() {
        if (!running) return;
        this.running = false;
        this.paused = false;
        this.pendingWaitCondition = null;
        this.timers.clear();
        this.status = "Stopped";
        ScriptLogger.log(getName(), "Stopped");
        onStop();
    }

    public final void pause() {
        this.paused = true;
        this.status = "Paused";
        ScriptLogger.log(getName(), "Paused");
    }

    public final void resume() {
        this.paused = false;
        this.status = "Running";
        ScriptLogger.log(getName(), "Resumed");
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isPaused() {
        return paused;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        String next = status != null ? status : "Idle";
        if (!next.equals(this.status)) {
            ScriptLogger.log(getName(), "Status -> " + next);
        }
        this.status = next;
    }

    public long getRuntimeMs() {
        if (!running) return 0;
        return System.currentTimeMillis() - startTimeMs;
    }

    public String getFormattedRuntime() {
        long sec = getRuntimeMs() / 1000;
        long h = sec / 3600;
        long m = (sec % 3600) / 60;
        long s = sec % 60;
        return String.format("%02d:%02d:%02d", h, m, s);
    }

    /** Formats counts/XP >= 1,000 in compact K/M notation (e.g. 10000 -> 10K, 1500 -> 1.5K). */
    public static String formatCompactNumber(long value) {
        if (value < 1000) {
            return String.valueOf(value);
        }
        if (value < 1_000_000) {
            long whole = value / 1000;
            long tenths = (value % 1000) / 100;
            return (tenths > 0 && value < 100_000) ? (whole + "." + tenths + "K") : (whole + "K");
        }
        long whole = value / 1_000_000;
        long tenths = (value % 1_000_000) / 100_000;
        return tenths > 0 ? (whole + "." + tenths + "M") : (whole + "M");
    }

    public final void processTick() {
        if (!running || paused) return;
        long now = System.currentTimeMillis();
        updateWatchdog(now);
        if (now < nextExecutionTimeMs) return;

        try {
            if (pendingWaitCondition != null) {
                boolean satisfied = pendingWaitCondition.getAsBoolean();
                if (!satisfied && now < pendingWaitDeadlineMs) {
                    nextExecutionTimeMs = now + pendingWaitPollMs;
                    return;
                }
                lastWaitTimedOut = !satisfied;
                pendingWaitCondition = null;
            }
            int delayMs = loop();
            if (delayMs < 0) {
                stop();
            } else {
                nextExecutionTimeMs = now + Math.max(50, delayMs);
            }
        } catch (Throwable t) {
            System.err.println("Exception in script " + getName() + ": " + t.getMessage());
            t.printStackTrace();
            ScriptLogger.log(getName(), "ERROR: " + t.getClass().getSimpleName() + ": " + t.getMessage());
            status = "Error: " + t.getMessage();
            stop();
        }
    }

    private void updateWatchdog(long now) {
        if (ctx == null || !ctx.isLoggedIn()) return;
        int px = ctx.getPlayerX();
        int py = ctx.getPlayerY();
        if (px != lastProgressX || py != lastProgressY || ctx.getPlayerAnim() > 0) {
            lastProgressX = px;
            lastProgressY = py;
            lastProgressTimeMs = now;
        }
    }

    /** Resets the idle/stuck watchdog timer to the current time. */
    public final void resetWatchdog() {
        lastProgressTimeMs = System.currentTimeMillis();
        if (ctx != null && ctx.isLoggedIn()) {
            lastProgressX = ctx.getPlayerX();
            lastProgressY = ctx.getPlayerY();
        }
    }

    /** Returns milliseconds elapsed since the player last moved, animated, or reset the watchdog. */
    public final long getTimeSinceProgressMs() {
        return Math.max(0L, System.currentTimeMillis() - lastProgressTimeMs);
    }

    /** Returns true if no progress has been observed for at least thresholdMs. */
    public final boolean isStuck(long thresholdMs) {
        return getTimeSinceProgressMs() >= thresholdMs;
    }

    /** Starts a non-blocking condition wait; returns the poll delay for loop(). */
    protected final int waitUntil(BooleanSupplier condition, int timeoutMs) {
        return waitUntil(condition, timeoutMs, 100);
    }

    /** Starts a non-blocking condition wait with custom poll interval; returns pollMs for loop(). */
    protected final int waitUntil(BooleanSupplier condition, int timeoutMs, int pollMs) {
        this.pendingWaitCondition = condition;
        this.pendingWaitDeadlineMs = System.currentTimeMillis() + Math.max(50, timeoutMs);
        this.pendingWaitPollMs = Math.max(50, pollMs);
        this.lastWaitTimedOut = false;
        return this.pendingWaitPollMs;
    }

    /** Returns true if the most recent waitUntil() exited due to timeout rather than condition success. */
    protected final boolean didWaitTimeout() {
        return lastWaitTimedOut;
    }

    public final void clearWait() {
        this.pendingWaitCondition = null;
    }

    /** Records the current timestamp under a named timer key. */
    public final void markTimer(String key) {
        timers.put(key, System.currentTimeMillis());
    }

    /** Returns true if at least ms milliseconds have elapsed since markTimer(key) (or if never marked). */
    public final boolean hasElapsed(String key, long ms) {
        Long t = timers.get(key);
        return t == null || (System.currentTimeMillis() - t) >= ms;
    }

    public final void clearTimer(String key) {
        timers.remove(key);
    }

    /**
     * Called when the script starts.
     */
    public void onStart(PluginContext ctx) {
    }

    /**
     * Executed periodically on the game thread.
     * @return Delay in milliseconds before next execution, or -1 to stop the script.
     */
    public abstract int loop();

    /**
     * Called when the script stops.
     */
    public void onStop() {
    }

    public void onChatMessage(int type, String sender, String message) {
    }

    public void onXpGained(int skillId, int deltaXp) {
    }

    public void onSkillUpdate(int skillId, int experience, int level) {
    }

    public void onVarpChanged(int varpId, int oldValue, int newValue) {
    }

    public void onServerTick() {
    }

    public void onInventoryChanged(int slot, int oldId, int oldAmount, int newId, int newAmount) {
    }

    public void onInterfaceOpened(int interfaceId) {
    }

    public void onInterfaceClosed(int interfaceId) {
    }

    public void onCustomEvent(String topic, Object payload) {
    }

    public void onNpcSpawned(PluginContext.NpcWrapper npc) {
    }

    public void onNpcDespawned(int npcIndex, int npcId) {
    }

    public void onObjectSpawned(int objectId, int worldX, int worldY, int plane, int type) {
    }

    public void onHitsplat(boolean isNpc, int entityIndex, int damage, int hitType, int currentHp, int maxHp) {
    }

    public void onProjectileMoved(int projectileId, int startWorldX, int startWorldY, int targetWorldX, int targetWorldY, int targetIndex) {
    }

    public void onPlayerSpawned(PluginContext.PlayerWrapper player) {
    }

    public boolean onOverlayButtonClicked(String buttonId) {
        return false;
    }

    public void onObjectDespawned(int worldX, int worldY, int plane, int type) {
    }

    public void onGroundItemDespawned(int itemId, int worldX, int worldY, int plane) {
    }

    public void onPlayerDespawned(int playerIndex) {
    }

    public void onTabChanged(int oldTab, int newTab) {
    }

    public void onOverheadText(boolean isNpc, int entityIndex, String text) {
    }

    public void onEquipmentChanged(int slot, int oldId, int oldAmount, int newId, int newAmount) {
    }

    public void onSoundEffect(int soundId, int type, int delay) {
    }

    public void onKeyPressed(int keyCode) {
    }

    public void onKeyReleased(int keyCode) {
    }

    public void onRegionChanged(int regionX, int regionY) {
    }

    public void onAnimationChanged(int animId) {
    }

    public void onGroundItemSpawned(PluginContext.GroundItemWrapper item) {
    }

    public void onLogin() {
    }

    public void onDisconnect() {
    }

    public void onPlayerDeath() {
    }

    public void onRenderOverlay(PluginGraphics g) {
    }
}
