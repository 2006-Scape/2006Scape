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
