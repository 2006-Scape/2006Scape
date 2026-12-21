package com.rs2.event.impl;

import com.rs2.event.Event;

/**
 * Dispatched when a player attempts to drop an item.
 */
public final class ItemDropEvent implements Event {
    private final int itemId;
    private boolean cancelled;

    public ItemDropEvent(int itemId) {
        this.itemId = itemId;
    }

    public int getItemId() {
        return itemId;
    }

    public void cancel() {
        this.cancelled = true;
    }

    public boolean isCancelled() {
        return cancelled;
    }
}
