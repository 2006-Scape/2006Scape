package com.rs2.event.impl;

import com.rs2.event.Event;

/**
 * Dispatched when a player initiates a melee, ranged, or magic attack on an NPC.
 */
public final class NpcAttackEvent implements Event {
    private final boolean magic;
    private boolean cancelled;

    public NpcAttackEvent(boolean magic) {
        this.magic = magic;
    }

    public boolean isMagic() {
        return magic;
    }

    public void cancel() {
        this.cancelled = true;
    }

    public boolean isCancelled() {
        return cancelled;
    }
}
