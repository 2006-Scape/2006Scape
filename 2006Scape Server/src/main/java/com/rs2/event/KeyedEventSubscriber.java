package com.rs2.event;

/**
 * An {@link EventSubscriber} that indexes itself by integer event keys (such as NPC, object,
 * item, or button IDs) for O(1) dispatch in {@link UniversalEventProvider}.
 */
public interface KeyedEventSubscriber<E extends Event> extends EventSubscriber<E> {

    int[] keys();
}
