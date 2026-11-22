import java.util.Collections;
import java.util.List;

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
        this.status = "Starting";
        onStart(ctx);
    }

    public final void stop() {
        if (!running) return;
        this.running = false;
        this.paused = false;
        this.status = "Stopped";
        onStop();
    }

    public final void pause() {
        this.paused = true;
        this.status = "Paused";
    }

    public final void resume() {
        this.paused = false;
        this.status = "Running";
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

    public final void processTick() {
        if (!running || paused) return;
        long now = System.currentTimeMillis();
        if (now < nextExecutionTimeMs) return;

        try {
            int delayMs = loop();
            if (delayMs < 0) {
                stop();
            } else {
                nextExecutionTimeMs = now + Math.max(50, delayMs);
            }
        } catch (Throwable t) {
            System.err.println("Exception in script " + getName() + ": " + t.getMessage());
            t.printStackTrace();
            status = "Error: " + t.getMessage();
            stop();
        }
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

    public void onRenderOverlay(PluginGraphics g) {
    }
}
