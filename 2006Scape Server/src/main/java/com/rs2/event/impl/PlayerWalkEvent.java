package com.rs2.event.impl;

import com.rs2.event.Event;

/**
 * Dispatched when a player processes a walking packet.
 */
public final class PlayerWalkEvent implements Event {
    private boolean cancelled;
    private final boolean windowClosed;

    public PlayerWalkEvent() {
        this(false);
    }

    public PlayerWalkEvent(boolean windowClosed) {
        this.windowClosed = windowClosed;
    }

    public void cancel() {
        this.cancelled = true;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public boolean isWindowClosed() {
        return windowClosed;
    }
}
