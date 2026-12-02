package com.rs2.event.impl;

import com.rs2.event.Event;
import com.rs2.game.npcs.Npc;

/**
 * Event posted when an NPC dies and has an associated player killer or spawner.
 */
public final class NpcDeathEvent implements Event {

    private final int npcType;
    private final int npcIndex;
    private final Npc npc;

    public NpcDeathEvent(int npcType, int npcIndex, Npc npc) {
        this.npcType = npcType;
        this.npcIndex = npcIndex;
        this.npc = npc;
    }

    public int getNpcType() {
        return npcType;
    }

    public int getNpcIndex() {
        return npcIndex;
    }

    public Npc getNpc() {
        return npc;
    }
}
