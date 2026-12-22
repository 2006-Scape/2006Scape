package plugin

import com.rs2.event.Event
import com.rs2.event.EventContext
import com.rs2.event.EventPriority
import com.rs2.event.EventSubscriber
import com.rs2.event.KeyedEventSubscriber
import com.rs2.event.NpcTickSubscriber
import com.rs2.event.impl.ButtonActionEvent
import com.rs2.event.impl.ItemFirstClickEvent
import com.rs2.event.impl.ItemOnItemEvent
import com.rs2.event.impl.ItemOnObjectEvent
import com.rs2.event.impl.ItemSecondClickEvent
import com.rs2.event.impl.ItemThirdClickEvent
import com.rs2.event.impl.ItemWearEvent
import com.rs2.event.impl.NpcFirstClickEvent
import com.rs2.event.impl.NpcSecondClickEvent
import com.rs2.event.impl.NpcThirdClickEvent
import com.rs2.event.impl.NpcTickEvent
import com.rs2.event.impl.ObjectFirstClickEvent
import com.rs2.event.impl.ObjectFourthClickEvent
import com.rs2.event.impl.ObjectSecondClickEvent
import com.rs2.event.impl.ObjectThirdClickEvent
import com.rs2.event.impl.PlayerLoginEvent
import com.rs2.event.impl.QuestStatusEvent
import com.rs2.game.players.Player
import com.rs2.plugin.PluginModule

/**
 * Base class for multi-handler Kotlin plugins using a concise registration DSL.
 * Subclasses are discovered automatically by [com.rs2.plugin.PluginService], may
 * register any number of unkeyed or O(1) ID-keyed event handlers in their `init`
 * block, and track all registrations so they can be cleanly unregistered on reload.
 */
abstract class KotlinPlugin : PluginModule {

    private val registrations = mutableListOf<Pair<Class<out Event>, EventSubscriber<*>>>()

    protected inline fun <reified E : Event> on(
        priority: EventPriority.Level = EventPriority.Level.NORMAL,
        crossinline predicate: (E) -> Boolean = { true },
        crossinline handler: (EventContext, Player, E) -> Unit
    ) {
        registerSubscriber(E::class.java, object : EventSubscriber<E> {
            override fun priority(): EventPriority.Level = priority
            override fun test(event: E): Boolean = predicate(event)
            override fun subscribe(context: EventContext, player: Player, event: E) {
                handler(context, player, event)
            }
        })
    }

    protected inline fun <reified E : Event> onKeyed(
        vararg ids: Int,
        priority: EventPriority.Level = EventPriority.Level.NORMAL,
        crossinline handler: (EventContext, Player, E) -> Unit
    ) {
        val keysCopy = ids.copyOf()
        registerSubscriber(E::class.java, object : KeyedEventSubscriber<E> {
            override fun keys(): IntArray = keysCopy
            override fun priority(): EventPriority.Level = priority
            override fun subscribe(context: EventContext, player: Player, event: E) {
                handler(context, player, event)
            }
        })
    }

    protected fun onButton(
        vararg buttonIds: Int,
        priority: EventPriority.Level = EventPriority.Level.NORMAL,
        handler: (Player, ButtonActionEvent) -> Unit
    ) = onKeyed<ButtonActionEvent>(*buttonIds, priority = priority) { _, player, event ->
        handler(player, event)
    }

    protected fun onNpcFirstClick(
        vararg npcIds: Int,
        priority: EventPriority.Level = EventPriority.Level.NORMAL,
        handler: (Player, NpcFirstClickEvent) -> Unit
    ) = onKeyed<NpcFirstClickEvent>(*npcIds, priority = priority) { _, player, event ->
        handler(player, event)
    }

    protected fun onNpcSecondClick(
        vararg npcIds: Int,
        priority: EventPriority.Level = EventPriority.Level.NORMAL,
        handler: (Player, NpcSecondClickEvent) -> Unit
    ) = onKeyed<NpcSecondClickEvent>(*npcIds, priority = priority) { _, player, event ->
        handler(player, event)
    }

    protected fun onNpcThirdClick(
        vararg npcIds: Int,
        priority: EventPriority.Level = EventPriority.Level.NORMAL,
        handler: (Player, NpcThirdClickEvent) -> Unit
    ) = onKeyed<NpcThirdClickEvent>(*npcIds, priority = priority) { _, player, event ->
        handler(player, event)
    }

    protected fun onObjectFirstClick(
        vararg objectIds: Int,
        priority: EventPriority.Level = EventPriority.Level.NORMAL,
        handler: (Player, ObjectFirstClickEvent) -> Unit
    ) = onKeyed<ObjectFirstClickEvent>(*objectIds, priority = priority) { _, player, event ->
        handler(player, event)
    }

    protected fun onObjectSecondClick(
        vararg objectIds: Int,
        priority: EventPriority.Level = EventPriority.Level.NORMAL,
        handler: (Player, ObjectSecondClickEvent) -> Unit
    ) = onKeyed<ObjectSecondClickEvent>(*objectIds, priority = priority) { _, player, event ->
        handler(player, event)
    }

    protected fun onObjectThirdClick(
        vararg objectIds: Int,
        priority: EventPriority.Level = EventPriority.Level.NORMAL,
        handler: (Player, ObjectThirdClickEvent) -> Unit
    ) = onKeyed<ObjectThirdClickEvent>(*objectIds, priority = priority) { _, player, event ->
        handler(player, event)
    }

    protected fun onObjectFourthClick(
        vararg objectIds: Int,
        priority: EventPriority.Level = EventPriority.Level.NORMAL,
        handler: (Player, ObjectFourthClickEvent) -> Unit
    ) = onKeyed<ObjectFourthClickEvent>(*objectIds, priority = priority) { _, player, event ->
        handler(player, event)
    }

    protected fun onItemFirstClick(
        vararg itemIds: Int,
        priority: EventPriority.Level = EventPriority.Level.NORMAL,
        handler: (Player, ItemFirstClickEvent) -> Unit
    ) = onKeyed<ItemFirstClickEvent>(*itemIds, priority = priority) { _, player, event ->
        handler(player, event)
    }

    protected fun onItemSecondClick(
        vararg itemIds: Int,
        priority: EventPriority.Level = EventPriority.Level.NORMAL,
        handler: (Player, ItemSecondClickEvent) -> Unit
    ) = onKeyed<ItemSecondClickEvent>(*itemIds, priority = priority) { _, player, event ->
        handler(player, event)
    }

    protected fun onItemThirdClick(
        vararg itemIds: Int,
        priority: EventPriority.Level = EventPriority.Level.NORMAL,
        handler: (Player, ItemThirdClickEvent) -> Unit
    ) = onKeyed<ItemThirdClickEvent>(*itemIds, priority = priority) { _, player, event ->
        handler(player, event)
    }

    protected fun onItemOnItem(
        priority: EventPriority.Level = EventPriority.Level.NORMAL,
        predicate: (ItemOnItemEvent) -> Boolean = { true },
        handler: (Player, ItemOnItemEvent) -> Unit
    ) = on<ItemOnItemEvent>(priority = priority, predicate = predicate) { _, player, event ->
        handler(player, event)
    }

    protected fun onItemOnObject(
        priority: EventPriority.Level = EventPriority.Level.NORMAL,
        predicate: (ItemOnObjectEvent) -> Boolean = { true },
        handler: (Player, ItemOnObjectEvent) -> Unit
    ) = on<ItemOnObjectEvent>(priority = priority, predicate = predicate) { _, player, event ->
        handler(player, event)
    }

    protected fun onItemWear(
        vararg itemIds: Int,
        priority: EventPriority.Level = EventPriority.Level.NORMAL,
        handler: (Player, ItemWearEvent) -> Unit
    ) = on<ItemWearEvent>(
        priority = priority,
        predicate = { itemIds.isEmpty() || itemIds.contains(it.itemId) }
    ) { _, player, event ->
        handler(player, event)
    }

    protected fun onQuestStatus(
        priority: EventPriority.Level = EventPriority.Level.NORMAL,
        handler: (Player, QuestStatusEvent) -> Unit
    ) = on<QuestStatusEvent>(priority = priority) { _, player, event ->
        handler(player, event)
    }

    protected fun onLogin(
        priority: EventPriority.Level = EventPriority.Level.NORMAL,
        handler: (Player, PlayerLoginEvent) -> Unit
    ) = on<PlayerLoginEvent>(priority = priority) { _, player, event ->
        handler(player, event)
    }

    protected fun onNpcTick(
        vararg npcTypes: Int,
        priority: EventPriority.Level = EventPriority.Level.NORMAL,
        handler: (EventContext, NpcTickEvent) -> Unit
    ) {
        val typesCopy = npcTypes.copyOf()
        registerSubscriber(NpcTickEvent::class.java, object : EventSubscriber<NpcTickEvent>, NpcTickSubscriber {
            override fun npcTypes(): IntArray = typesCopy
            override fun priority(): EventPriority.Level = priority
            override fun subscribe(context: EventContext, player: Player?, event: NpcTickEvent) {
                handler(context, event)
            }
        })
    }

    protected fun <E : Event> registerSubscriber(eventClass: Class<E>, subscriber: EventSubscriber<E>) {
        Player.provideSubscriber(eventClass, subscriber)
        registrations.add(eventClass to subscriber)
    }

    @Suppress("UNCHECKED_CAST")
    override fun unregisterAll() {
        for ((eventClass, subscriber) in registrations) {
            Player.depriveSubscriber(eventClass as Class<Event>, subscriber as EventSubscriber<Event>)
        }
        registrations.clear()
    }
}
