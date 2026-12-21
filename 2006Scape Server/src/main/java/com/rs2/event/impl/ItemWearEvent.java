package com.rs2.event.impl;

import com.rs2.event.Event;

/**
 * Dispatched when a player attempts to equip an item.
 */
public final class ItemWearEvent implements Event {
    private final int itemId;
    private boolean cancelled;

    public ItemWearEvent(int itemId) {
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
