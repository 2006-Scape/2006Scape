package com.rs2.event.impl;

import com.rs2.event.Event;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import com.rs2.game.players.PlayerPluginData;

/** Allows plugins to add namespaced values to a player's character save. */
public final class PlayerSaveDataEvent implements Event {
    private final Map<String, String> values = new LinkedHashMap<>();

    public void putString(String plugin, String key, String value) {
        if (value == null) {
            throw new IllegalArgumentException("Plugin save values cannot be null.");
        }
        values.put(PlayerPluginData.key(plugin, key), value);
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

    public Map<String, String> getValues() {
        return Collections.unmodifiableMap(values);
    }

}
