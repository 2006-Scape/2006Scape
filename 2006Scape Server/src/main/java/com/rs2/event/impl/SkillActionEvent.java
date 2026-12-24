package com.rs2.event.impl;

import com.rs2.event.Event;

/**
 * Generic skill lifecycle event dispatched on skill start, completion, or prospecting.
 */
public final class SkillActionEvent implements Event {

    public enum Phase {
        START,
        COMPLETE,
        PROSPECT
    }

    private final int skillId;
    private final Phase phase;
    private final int itemId;
    private final String detail;
    private boolean cancelled;
    private boolean handled;

    public SkillActionEvent(int skillId, Phase phase, int itemId, String detail) {
        this.skillId = skillId;
        this.phase = phase;
        this.itemId = itemId;
        this.detail = detail;
    }

    public int getSkillId() {
        return skillId;
    }

    public Phase getPhase() {
        return phase;
    }

    public int getItemId() {
        return itemId;
    }

    public String getDetail() {
        return detail;
    }

    public void cancel() {
        this.cancelled = true;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void markHandled() {
        this.handled = true;
    }

    public boolean isHandled() {
        return handled;
    }
}
