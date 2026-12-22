import java.util.Collections;
import java.util.List;

/**
 * Base class for RuneLite-style event-driven plugins.
 */
public abstract class ClientPlugin {

    protected PluginContext ctx;
    private boolean enabled;

    public abstract String getName();

    public String getDescription() {
        return "";
    }

    public String getAuthor() {
        return "2006Scape";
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

    public boolean isEnabledByDefault() {
        return false;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public List<PluginConfigItem> getConfigItems() {
        return Collections.emptyList();
    }

    public void onConfigChanged(String key, Object value) {
    }

    public void onStart(PluginContext ctx) {
        this.ctx = ctx;
    }

    public void onStop() {
    }

    public void onGameTick() {
    }

    /**
     * Called before rendering or executing the right-click menu.
     * The last entry in the list is the default left-click action.
     */
    public void onPreMenuRender(List<MenuEntry> entries) {
    }

    /**
     * Called when a menu action is chosen. Return false to consume/block the action.
     */
    public boolean onMenuAction(MenuEntry entry) {
        return true;
    }

    public void onChatMessage(int type, String sender, String message) {
    }

    public void onGroundItemSpawn(int itemId, int amount, int worldX, int worldY, int plane) {
    }

    public void onGroundItemSpawned(PluginContext.GroundItemWrapper item) {
    }

    public void onXpGained(int skillId, int deltaXp) {
    }

    public void onAnimationChanged(int animId) {
    }

    public void onLogin() {
    }

    public void onDisconnect() {
    }

    public void onPlayerDeath() {
    }

    public void onLogout() {
    }

    public void onRenderOverlay(PluginGraphics g) {
    }

    public void onRenderMinimap(PluginGraphics g) {
    }

    public boolean onMinimapClick(int localX, int localY) {
        return false;
    }

    public void onRenderMinimapBezel(PluginGraphics g) {
    }

    public boolean onMinimapBezelClick(int bezelX, int bezelY) {
        return false;
    }

    public void onRenderChatArea(PluginGraphics g) {
    }

    public void onRenderTabArea(PluginGraphics g, int tabId) {
    }

    public boolean handlesCommandsWhenDisabled() {
        return false;
    }

    public boolean onCommand(String command, String[] args) {
        return false;
    }
}
