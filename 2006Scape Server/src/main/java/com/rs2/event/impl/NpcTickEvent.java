package com.rs2.event.impl;

import com.rs2.event.Event;
import com.rs2.game.npcs.Npc;

/**
 * Dispatched once per game tick for NPC types with registered {@link com.rs2.event.NpcTickSubscriber}s.
 */
public final class NpcTickEvent implements Event {

	private final int index;
	private final Npc npc;
	private boolean tickCancelled = false;

	public NpcTickEvent(int index, Npc npc) {
		this.index = index;
		this.npc = npc;
	}

	public int getIndex() {
		return index;
	}

	public Npc getNpc() {
		return npc;
	}

	public void cancelTick() {
		this.tickCancelled = true;
	}

	public boolean isTickCancelled() {
		return tickCancelled;
	}
}
