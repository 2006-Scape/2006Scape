package com.rs2.event.impl;


import com.rs2.event.CancellableEvent;
import com.rs2.world.GameObject;

public final class ObjectFourthClickEvent extends CancellableEvent {

	private final int gameObject;
	
	public ObjectFourthClickEvent(int gameObject) {
		this.gameObject = gameObject;
	}

	public int getGameObject() {
		return gameObject;
	}
	
}
