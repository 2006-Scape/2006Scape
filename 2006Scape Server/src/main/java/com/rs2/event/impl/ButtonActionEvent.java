package com.rs2.event.impl;


import com.rs2.event.CancellableEvent;

/**
 * An event which manages button actions.
 *
 * @author Ryley Kimmel <ryley.kimmel@live.com>
 */
public final class ButtonActionEvent extends CancellableEvent {

	/**
	 * The id of the button.
	 */
	private final int button;	

	/**
	 * Constructs a new {@link ButtonActionEvent} with the specified button id.
	 *
	 * @param button The buttons id.
	 */
	public ButtonActionEvent(int button) {		
		this.button = button;
	}

	/**
	 * Returns the buttons id.
	 */
	public int getButton() {
		return button;
	}

}