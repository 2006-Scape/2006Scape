package com.rs2.event.impl;

import com.rs2.event.Event;
import com.rs2.game.players.PlayerPluginData;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Provides namespaced plugin values loaded from a player's character save. */
public final class PlayerLoadDataEvent implements Event {
    private final Map<String, String> values = new LinkedHashMap<>();
    private final Map<String, String> legacyValues = new LinkedHashMap<>();

    public PlayerLoadDataEvent(Map<String, String> savedValues, Map<String, String> savedLegacyValues) {
        if (savedValues != null) {
            values.putAll(savedValues);
        }
        if (savedLegacyValues != null) {
            legacyValues.putAll(savedLegacyValues);
        }
    }

    public String getString(String plugin, String key, String defaultValue) {
        String value = values.get(PlayerPluginData.key(plugin, key));
        return value == null ? defaultValue : value;
    }

    public int getInt(String plugin, String key, int defaultValue) {
        String value = getString(plugin, key, null);
        if (value == null) return defaultValue;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return defaultValue;
        }
    }

    public long getLong(String plugin, String key, long defaultValue) {
        String value = getString(plugin, key, null);
        if (value == null) return defaultValue;
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ignored) {
            return defaultValue;
        }
    }

    public boolean getBoolean(String plugin, String key, boolean defaultValue) {
        String value = getString(plugin, key, null);
        return value == null ? defaultValue : Boolean.parseBoolean(value);
    }

    public Map<String, String> getValues() {
        return Collections.unmodifiableMap(values);
    }

    /** Returns a value from an older, non-namespaced character save field. */
    public String getLegacyString(String key, String defaultValue) {
        String value = legacyValues.get(key);
        return value == null ? defaultValue : value;
    }
}
