package com.rs2.event.impl;

import com.rs2.event.Event;

/**
 * Dispatched when a player opens the smithing interface for a metal bar.
 */
public final class SmithingInterfaceEvent implements Event {
    private final int barItemId;

    public SmithingInterfaceEvent(int barItemId) {
        this.barItemId = barItemId;
    }

    public int getBarItemId() {
        return barItemId;
    }
}
