package com.rs2.event.impl;

import com.rs2.event.Event;

/**
 * Dispatched when a player's magic attack resolves against an NPC.
 */
public final class NpcMagicHitEvent implements Event {
    private final int npcType;
    private final int spellId;
    private final boolean magicFailed;
    private final int damage;

    public NpcMagicHitEvent(int npcType, int spellId, boolean magicFailed, int damage) {
        this.npcType = npcType;
        this.spellId = spellId;
        this.magicFailed = magicFailed;
        this.damage = damage;
    }

    public int getNpcType() {
        return npcType;
    }

    public int getSpellId() {
        return spellId;
    }

    public boolean isMagicFailed() {
        return magicFailed;
    }

    public int getDamage() {
        return damage;
    }
}
