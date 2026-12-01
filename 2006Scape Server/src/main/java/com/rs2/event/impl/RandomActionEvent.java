package com.rs2.event.impl;

import com.rs2.event.Event;

/**
 * Event posted when a player performs an action or skilling tick that may
 * advance or trigger a random event.
 */
public final class RandomActionEvent implements Event {

    private final String source;

    public RandomActionEvent(String source) {
        this.source = source;
    }

    public String getSource() {
        return source;
    }
}
