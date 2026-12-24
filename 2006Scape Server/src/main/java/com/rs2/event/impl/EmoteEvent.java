package com.rs2.event.impl;

import com.rs2.event.Event;

/**
 * Dispatched when a player performs an emote.
 */
public final class EmoteEvent implements Event {
    private final int buttonId;

    public EmoteEvent(int buttonId) {
        this.buttonId = buttonId;
    }

    public int getButtonId() {
        return buttonId;
    }
}
