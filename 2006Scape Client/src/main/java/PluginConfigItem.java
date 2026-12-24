import java.util.Arrays;

/**
 * Defines a metadata item for configuring a plugin or script.
 */
public class PluginConfigItem {

    public enum Type {
        BOOLEAN,
        INTEGER,
        STRING,
        CHOICE,
        COLOR,
        SLIDER,
        KEYBIND
    }

    private final String key;
    private final String label;
    private final String description;
    private final Type type;
    private final Object defaultValue;
    private final String[] choices;
    private final int minValue;
    private final int maxValue;
    private int stepValue = 1;
    private String section;
    private String visibleWhen;

    public PluginConfigItem(String key, String label, String description, boolean defaultValue) {
        this(key, label, description, Type.BOOLEAN, defaultValue, null, 0, 0);
    }

    public PluginConfigItem(String key, String label, String description, int defaultValue, int minValue, int maxValue) {
        this(key, label, description, Type.INTEGER, defaultValue, null, minValue, maxValue);
    }

    public PluginConfigItem(String key, String label, String description, String defaultValue) {
        this(key, label, description, Type.STRING, defaultValue, null, 0, 0);
    }

    public PluginConfigItem(String key, String label, String description, String defaultValue, String[] choices) {
        this(key, label, description, Type.CHOICE, defaultValue, choices, 0, 0);
    }

    public PluginConfigItem(String key, String label, String description, Type type, Object defaultValue, String[] choices, int minValue, int maxValue) {
        this.key = key;
        this.label = label;
        this.description = description;
        this.type = type;
        this.defaultValue = defaultValue;
        this.choices = choices;
        this.minValue = minValue;
        this.maxValue = maxValue;
    }

    public String getKey() {
        return key;
    }

    public String getLabel() {
        return label;
    }

    public String getDescription() {
        return description;
    }

    public Type getType() {
        return type;
    }

    public Object getDefaultValue() {
        return defaultValue;
    }

    public String[] getChoices() {
        return choices != null ? choices.clone() : new String[0];
    }

    public int getMinValue() {
        return minValue;
    }

    public int getMaxValue() {
        return maxValue;
    }

    public static PluginConfigItem slider(String key, String label, String description, int defaultValue, int minValue, int maxValue, int stepValue) {
        PluginConfigItem item = new PluginConfigItem(key, label, description, Type.SLIDER, defaultValue, null, minValue, maxValue);
        item.stepValue = Math.max(1, stepValue);
        return item;
    }

    public static PluginConfigItem color(String key, String label, String description, int defaultRgb) {
        return new PluginConfigItem(key, label, description, Type.COLOR, defaultRgb & 0xffffff, null, 0, 0xffffff);
    }

    public static PluginConfigItem keybind(String key, String label, String description, String defaultKeyName) {
        return new PluginConfigItem(key, label, description, Type.KEYBIND, defaultKeyName != null ? defaultKeyName : "", null, 0, 0);
    }

    public int getStepValue() {
        return stepValue;
    }

    public PluginConfigItem setStepValue(int stepValue) {
        this.stepValue = Math.max(1, stepValue);
        return this;
    }

    public String getSection() {
        return section;
    }

    public PluginConfigItem setSection(String section) {
        this.section = section;
        return this;
    }

    public PluginConfigItem setVisibleWhen(String key) {
        this.visibleWhen = key;
        return this;
    }

    public String getVisibleWhen() {
        return visibleWhen;
    }

    @Override
    public String toString() {
        return "PluginConfigItem{" +
                "key='" + key + '\'' +
                ", label='" + label + '\'' +
                ", type=" + type +
                ", default=" + defaultValue +
                '}';
    }
}
