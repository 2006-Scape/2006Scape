package com.rs2.game.players;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Namespaced, per-player storage for plugin-owned values. */
public final class PlayerPluginData {
    public static final String KEY_PREFIX = "plugin-data.";
    private static final Pattern NAME_PATTERN = Pattern.compile("[A-Za-z0-9_.-]+");

    private final Map<String, String> values = new LinkedHashMap<>();

    public void putString(String plugin, String key, String value) {
        if (value == null) {
            throw new IllegalArgumentException("Plugin data values cannot be null.");
        }
        values.put(key(plugin, key), value);
    }

    public void putInt(String plugin, String key, int value) {
        putString(plugin, key, Integer.toString(value));
    }

    public void putLong(String plugin, String key, long value) {
        putString(plugin, key, Long.toString(value));
    }

    public void putBoolean(String plugin, String key, boolean value) {
        putString(plugin, key, Boolean.toString(value));
    }

    public String getString(String plugin, String key, String defaultValue) {
        String value = values.get(key(plugin, key));
        return value == null ? defaultValue : value;
    }

    public int getInt(String plugin, String key, int defaultValue) {
        try {
            return Integer.parseInt(getString(plugin, key, null));
        } catch (NumberFormatException | NullPointerException ignored) {
            return defaultValue;
        }
    }

    public long getLong(String plugin, String key, long defaultValue) {
        try {
            return Long.parseLong(getString(plugin, key, null));
        } catch (NumberFormatException | NullPointerException ignored) {
            return defaultValue;
        }
    }

    public boolean getBoolean(String plugin, String key, boolean defaultValue) {
        String value = getString(plugin, key, null);
        return value == null ? defaultValue : Boolean.parseBoolean(value);
    }

    public void remove(String plugin, String key) {
        values.remove(key(plugin, key));
    }

    public Map<String, String> getValues() {
        return Collections.unmodifiableMap(values);
    }

    public Map<String, String> getSaveValues() {
        return new LinkedHashMap<>(values);
    }

    public void loadSerializedValues(Map<String, String> serialized) {
        values.clear();
        if (serialized == null) return;
        for (Map.Entry<String, String> entry : serialized.entrySet()) {
            if (entry.getKey().startsWith(KEY_PREFIX)) {
                values.put(entry.getKey(), entry.getValue());
            }
        }
    }

    public static String key(String plugin, String key) {
        if (plugin == null || !NAME_PATTERN.matcher(plugin).matches()
                || key == null || !NAME_PATTERN.matcher(key).matches()) {
            throw new IllegalArgumentException("Plugin and data keys must contain only letters, digits, '.', '_' or '-'.");
        }
        return KEY_PREFIX + plugin + "." + key;
    }

}
