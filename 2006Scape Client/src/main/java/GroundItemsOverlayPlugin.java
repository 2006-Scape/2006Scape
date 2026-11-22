import java.util.ArrayList;
import java.util.List;

/**
 * RuneLite-style Ground Items overlay plugin.
 * Displays names and values over ground items in the 3D world.
 */
public class GroundItemsOverlayPlugin extends ClientPlugin {

    private boolean showNames = true;
    private boolean highlightFeathers = true;
    private int minValue = 1;

    @Override
    public String getName() {
        return "Ground Items";
    }

    @Override
    public String getDescription() {
        return "Renders names and stack quantities over ground items in the 3D viewport.";
    }

    @Override
    public String getAuthor() {
        return "2006Scape";
    }

    @Override
    public boolean isEnabledByDefault() {
        return true;
    }

    @Override
    public List<PluginConfigItem> getConfigItems() {
        List<PluginConfigItem> list = new ArrayList<>();
        list.add(new PluginConfigItem("showNames", "Show Item Names", "Draw item names over ground items", showNames));
        list.add(new PluginConfigItem("highlightFeathers", "Highlight Feathers", "Highlight feathers in cyan", highlightFeathers));
        list.add(new PluginConfigItem("minValue", "Min Value", "Minimum value to display", minValue, 0, 10000));
        return list;
    }

    @Override
    public void onConfigChanged(String key, Object value) {
        if ("showNames".equals(key)) showNames = (Boolean) value;
        else if ("highlightFeathers".equals(key)) highlightFeathers = (Boolean) value;
        else if ("minValue".equals(key)) minValue = ((Number) value).intValue();
    }

    @Override
    public void onRenderOverlay(PluginGraphics g) {
        if (!showNames || ctx == null || !ctx.isLoggedIn()) return;

        List<PluginContext.GroundItemWrapper> items = ctx.getGroundItems();
        for (PluginContext.GroundItemWrapper item : items) {
            if (item.getDistance() > 18) continue;

            int[] screen = g.worldToScreen(item.worldX, item.worldY, 15);
            if (screen == null) continue;

            int color = RSColors.WHITE;
            if (highlightFeathers && item.name.equalsIgnoreCase("Feather")) {
                color = 0x00ffff; // Cyan
            } else if (item.amount > 1000) {
                color = RSColors.GREEN;
            } else if (item.name.toLowerCase().contains("rune")) {
                color = RSColors.CYAN;
            }

            String text = item.amount > 1 ? (item.name + " (" + item.amount + ")") : item.name;
            int textW = g.getTextWidth(text);
            g.fillRect(screen[0] - (textW / 2) - 2, screen[1] - 12, textW + 4, 12, 0x000000, 150);
            g.drawCenteredString(text, screen[0], screen[1] - 3, color);
        }
    }
}
