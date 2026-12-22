package com.rs2.event.impl;


import com.rs2.event.CancellableEvent;
import com.rs2.world.GameObject;

public final class ObjectFirstClickEvent extends CancellableEvent {

	private final int gameObject;
	
	public ObjectFirstClickEvent(int gameObject) {
		this.gameObject = gameObject;
	}

	public int getGameObject() {
		return gameObject;
	}
	
}
