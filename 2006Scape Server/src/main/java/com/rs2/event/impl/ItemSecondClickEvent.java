package com.rs2.event.impl;

import com.rs2.event.CancellableEvent;

public final class ItemSecondClickEvent extends CancellableEvent {


	private final int id;

	public ItemSecondClickEvent(int id) {
		this.id = id;
	}

	public int getId() {
		return id;
	}

}
