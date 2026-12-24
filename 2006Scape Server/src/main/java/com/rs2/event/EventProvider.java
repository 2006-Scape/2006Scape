package com.rs2.event;

import com.rs2.game.players.Player;

/**
 * An event provider provides support for dynamic {@link Event} posting,
 * depriving and providing {@link EventSubscriber}s
 *
 * @author Ryley Kimmel <ryley.kimmel@live.com>
 */
public interface EventProvider {

	/**
	 * Provides an {@link EventSubscriber} for the specified event.
	 *
	 * @param subscriber The subscriber to provide.
	 */
	void provideSubscriber(EventSubscriber<?> subscriber);

	/**
	 * Provides an {@link EventSubscriber} explicitly bound to {@code eventClass}.
	 */
	@SuppressWarnings("unchecked")
	default <E extends Event> void provideSubscriber(Class<E> eventClass, EventSubscriber<E> subscriber) {
		provideSubscriber(subscriber);
	}

	/**
	 * Deprives an {@link EventSubscriber} for the specified event.
	 *
	 * @param subscriber The subscriber to deprive.
	 */
	void depriveSubscriber(EventSubscriber<?> subscriber);

	/**
	 * Deprives an {@link EventSubscriber} explicitly bound to {@code eventClass}.
	 */
	default <E extends Event> void depriveSubscriber(Class<E> eventClass, EventSubscriber<E> subscriber) {
		depriveSubscriber(subscriber);
	}

	/**
	 * Posts an {@link Event}, notifying all provided subscribers.
	 *
	 * @param <E> The event type reference.
	 * @param player The player to post the event for.
	 * @param event The event to post.
	 */
	<E extends Event> void post(Player player, E event);

	default boolean postNpcTick(int index, com.rs2.game.npcs.Npc npc) {
		return false;
	}

}
