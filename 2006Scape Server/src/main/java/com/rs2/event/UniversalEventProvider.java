package com.rs2.event;

import com.google.common.base.Preconditions;
import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import com.rs2.event.impl.ButtonActionEvent;
import com.rs2.event.impl.ItemFirstClickEvent;
import com.rs2.event.impl.ItemSecondClickEvent;
import com.rs2.event.impl.ItemThirdClickEvent;
import com.rs2.event.impl.NpcFirstClickEvent;
import com.rs2.event.impl.NpcSecondClickEvent;
import com.rs2.event.impl.NpcThirdClickEvent;
import com.rs2.event.impl.NpcTickEvent;
import com.rs2.event.impl.ObjectFirstClickEvent;
import com.rs2.event.impl.ObjectFourthClickEvent;
import com.rs2.event.impl.ObjectSecondClickEvent;
import com.rs2.event.impl.ObjectThirdClickEvent;
import com.rs2.game.npcs.Npc;
import com.rs2.game.players.Player;
import com.rs2.util.ClassUtils;
import com.rs2.util.LoggerUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * A universal event provider which posts, provides and deprives subscribers.
 * Supports per-call {@link EventContext} isolation, {@link EventPriority} ordering,
 * and O(1) ID-indexed dispatch for {@link KeyedEventSubscriber} and {@link NpcTickSubscriber}.
 *
 * @author Ryley Kimmel <ryley.kimmel@live.com>
 */
public final class UniversalEventProvider implements EventProvider {

	private static final Logger logger = LoggerUtils.getLogger(UniversalEventProvider.class);

	/**
	 * A {@link Multimap} of {@link Event} classes to unkeyed subscribers.
	 */
	private final Multimap<Class<? extends Event>, EventSubscriber<? super Event>> events = ArrayListMultimap.create();

	/**
	 * O(1) ID-indexed subscribers per event class.
	 */
	private final Map<Class<? extends Event>, Multimap<Integer, EventSubscriber<? super Event>>> keyedEvents = new HashMap<>();

	/**
	 * A {@link Multimap} of NPC type IDs to {@link NpcTickEvent} subscribers for O(1) per-tick lookup.
	 */
	private final Multimap<Integer, EventSubscriber<? super NpcTickEvent>> npcTickSubscribers = ArrayListMultimap.create();

	@SuppressWarnings("unchecked")
	@Override
	public void provideSubscriber(EventSubscriber<?> subscriber) {
		checkSubscriber(subscriber, annotation -> provideSubscriber((Class<Event>) annotation.value(), (EventSubscriber<Event>) subscriber));
	}

	@SuppressWarnings("unchecked")
	@Override
	public <E extends Event> void provideSubscriber(Class<E> eventClass, EventSubscriber<E> subscriber) {
		EventSubscriber<? super Event> cast = (EventSubscriber<? super Event>) subscriber;
		if (eventClass == NpcTickEvent.class && subscriber instanceof NpcTickSubscriber) {
			events.put(eventClass, cast);
			sortBucket((List<EventSubscriber<? super Event>>) events.get(eventClass));
			EventSubscriber<? super NpcTickEvent> tickSub = (EventSubscriber<? super NpcTickEvent>) subscriber;
			for (int npcType : ((NpcTickSubscriber) subscriber).npcTypes()) {
				npcTickSubscribers.put(npcType, tickSub);
				sortBucket((List<EventSubscriber<? super NpcTickEvent>>) npcTickSubscribers.get(npcType));
			}
			return;
		}
		if (subscriber instanceof KeyedEventSubscriber) {
			Multimap<Integer, EventSubscriber<? super Event>> byKey =
					keyedEvents.computeIfAbsent(eventClass, ignored -> ArrayListMultimap.create());
			for (int key : ((KeyedEventSubscriber<?>) subscriber).keys()) {
				byKey.put(key, cast);
				sortBucket((List<EventSubscriber<? super Event>>) byKey.get(key));
			}
			return;
		}
		events.put(eventClass, cast);
		sortBucket((List<EventSubscriber<? super Event>>) events.get(eventClass));
	}

	@SuppressWarnings("unchecked")
	@Override
	public void depriveSubscriber(EventSubscriber<?> subscriber) {
		checkSubscriber(subscriber, annotation -> depriveSubscriber((Class<Event>) annotation.value(), (EventSubscriber<Event>) subscriber));
	}

	@SuppressWarnings("unchecked")
	@Override
	public <E extends Event> void depriveSubscriber(Class<E> eventClass, EventSubscriber<E> subscriber) {
		EventSubscriber<? super Event> cast = (EventSubscriber<? super Event>) subscriber;
		events.remove(eventClass, cast);
		if (eventClass == NpcTickEvent.class && subscriber instanceof NpcTickSubscriber) {
			EventSubscriber<? super NpcTickEvent> tickSub = (EventSubscriber<? super NpcTickEvent>) subscriber;
			for (int npcType : ((NpcTickSubscriber) subscriber).npcTypes()) {
				npcTickSubscribers.remove(npcType, tickSub);
			}
		}
		if (subscriber instanceof KeyedEventSubscriber) {
			Multimap<Integer, EventSubscriber<? super Event>> byKey = keyedEvents.get(eventClass);
			if (byKey != null) {
				for (int key : ((KeyedEventSubscriber<?>) subscriber).keys()) {
					byKey.remove(key, cast);
				}
			}
		}
	}

	private void checkSubscriber(EventSubscriber<?> subscriber, Consumer<SubscribesTo> consumer) {
		Optional<SubscribesTo> optional = ClassUtils.getAnnotation(subscriber.getClass(), SubscribesTo.class);
		Preconditions.checkArgument(optional.isPresent(), String.format("%s is not annotated with @SubscribesTo", subscriber.getClass()));
		consumer.accept(optional.get());
	}

	@Override
	public <E extends Event> void post(Player player, E event) {
		Collection<EventSubscriber<? super Event>> unkeyed = events.get(event.getClass());
		Collection<EventSubscriber<? super Event>> keyed = null;
		Multimap<Integer, EventSubscriber<? super Event>> byKey = keyedEvents.get(event.getClass());
		if (byKey != null) {
			Integer key = extractKey(event);
			if (key != null) {
				keyed = byKey.get(key);
			}
		}

		boolean hasUnkeyed = !unkeyed.isEmpty();
		boolean hasKeyed = keyed != null && !keyed.isEmpty();
		if (!hasUnkeyed && !hasKeyed) {
			return;
		}

		EventContext callContext = new UniversalEventContext();
		if (hasUnkeyed && hasKeyed) {
			List<EventSubscriber<? super Event>> combined = new ArrayList<>(unkeyed.size() + keyed.size());
			combined.addAll(unkeyed);
			combined.addAll(keyed);
			sortBucket(combined);
			dispatch(combined, callContext, player, event);
		} else if (hasKeyed) {
			dispatch(keyed, callContext, player, event);
		} else {
			dispatch(unkeyed, callContext, player, event);
		}
	}

	@Override
	public boolean postNpcTick(int index, Npc npc) {
		Collection<EventSubscriber<? super NpcTickEvent>> subscribers = npcTickSubscribers.get(npc.npcType);
		if (subscribers.isEmpty()) {
			return false;
		}
		EventContext callContext = new UniversalEventContext();
		NpcTickEvent event = new NpcTickEvent(index, npc);
		for (EventSubscriber<? super NpcTickEvent> subscriber : subscribers) {
			if (subscriber.test(event)) {
				try {
					subscriber.subscribe(callContext, null, event);
				} catch (Exception e) {
					logger.log(Level.SEVERE, "Exception in NPC tick subscriber " + subscriber.getClass().getName(), e);
				}
				if (callContext.isChainBroken()) {
					break;
				}
			}
		}
		return event.isTickCancelled();
	}

	private <E extends Event> void dispatch(
			Collection<EventSubscriber<? super Event>> subscribers,
			EventContext callContext,
			Player player,
			E event) {
		for (EventSubscriber<? super Event> subscriber : subscribers) {
			if (subscriber.test(event)) {
				try {
					subscriber.subscribe(callContext, player, event);
				} catch (Exception e) {
					logger.log(Level.SEVERE, "Exception in event subscriber " + subscriber.getClass().getName() + " handling " + event.getClass().getSimpleName(), e);
				}
				if (callContext.isChainBroken()) {
					break;
				}
			}
		}
	}

	private static <T extends EventSubscriber<?>> void sortBucket(List<T> list) {
		if (list.size() > 1) {
			list.sort(Comparator.comparingInt((T sub) -> -resolvePriority(sub).getWeight()));
		}
	}

	private static EventPriority.Level resolvePriority(EventSubscriber<?> subscriber) {
		EventPriority annotation = subscriber.getClass().getAnnotation(EventPriority.class);
		if (annotation != null) {
			return annotation.value();
		}
		return subscriber.priority();
	}

	private static Integer extractKey(Event event) {
		if (event instanceof ButtonActionEvent) {
			return ((ButtonActionEvent) event).getButton();
		}
		if (event instanceof NpcFirstClickEvent) {
			return ((NpcFirstClickEvent) event).getNpc();
		}
		if (event instanceof NpcSecondClickEvent) {
			return ((NpcSecondClickEvent) event).getNpc();
		}
		if (event instanceof NpcThirdClickEvent) {
			return ((NpcThirdClickEvent) event).getNpc();
		}
		if (event instanceof ObjectFirstClickEvent) {
			return ((ObjectFirstClickEvent) event).getGameObject();
		}
		if (event instanceof ObjectSecondClickEvent) {
			return ((ObjectSecondClickEvent) event).getGameObject();
		}
		if (event instanceof ObjectThirdClickEvent) {
			return ((ObjectThirdClickEvent) event).getGameObject();
		}
		if (event instanceof ObjectFourthClickEvent) {
			return ((ObjectFourthClickEvent) event).getGameObject();
		}
		if (event instanceof ItemFirstClickEvent) {
			return ((ItemFirstClickEvent) event).getItem();
		}
		if (event instanceof ItemSecondClickEvent) {
			return ((ItemSecondClickEvent) event).getId();
		}
		if (event instanceof ItemThirdClickEvent) {
			return ((ItemThirdClickEvent) event).getId();
		}
		return null;
	}

	public Multimap<Class<? extends Event>, EventSubscriber<? super Event>> getEvents() {
		return events;
	}

}
