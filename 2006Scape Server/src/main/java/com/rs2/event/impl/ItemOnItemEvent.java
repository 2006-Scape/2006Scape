package com.rs2.event.impl;

import com.rs2.event.CancellableEvent;
import com.rs2.game.items.Item;

public final class ItemOnItemEvent extends CancellableEvent {
	
	private final int used;
	
	private final int with;
	
	public ItemOnItemEvent(int used, int with) {
		this.used = used;
		this.with = with;
	}

	public int getUsed() {
		return used;
	}

	public int getUsedWith() {
		return with;
	}	

}
