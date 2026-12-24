package com.rs2.event.impl;


import com.rs2.event.CancellableEvent;
import com.rs2.game.npcs.Npc;

public final class NpcThirdClickEvent extends CancellableEvent {
	
	private final int npc;
	
	public NpcThirdClickEvent(int npc) {
		this.npc = npc;
	}

	public int getNpc() {
		return npc;
	}	

}
