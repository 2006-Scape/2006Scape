package com.rs2.event.impl;


import com.rs2.event.CancellableEvent;
import com.rs2.game.items.Item;

public final class ItemFirstClickEvent extends CancellableEvent {
	
	private final int item;
	
	public ItemFirstClickEvent(int item) {
		this.item = item;
	}

	public int getItem() {
		return item;
	}

}
