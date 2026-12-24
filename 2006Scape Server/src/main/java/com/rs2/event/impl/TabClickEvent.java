package com.rs2.event.impl;

import com.rs2.event.Event;

/**
 * Dispatched when the client sends the tutorial tab-click packet (ClickTab).
 */
public final class TabClickEvent implements Event {
    private final int length;

    public TabClickEvent(int length) {
        this.length = length;
    }

    public int getLength() {
        return length;
    }
}
