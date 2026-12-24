package com.rs2.event;

/**
 * Base class for {@link Event}s that can be cancelled/consumed by a subscriber
 * to prevent legacy Java packet handlers from running afterward.
 */
public abstract class CancellableEvent implements Event {

    private boolean cancelled;

    public boolean isCancelled() {
        return cancelled;
    }

    public void cancel() {
        this.cancelled = true;
    }
}
