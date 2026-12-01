package com.rs2.event;

/**
 * Optional marker for {@link com.rs2.event.impl.NpcTickEvent} subscribers to index dispatch by NPC type.
 */
public interface NpcTickSubscriber {

	int[] npcTypes();
}
