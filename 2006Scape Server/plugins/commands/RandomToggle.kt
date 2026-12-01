package plugin.commands

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.CommandEvent
import com.rs2.game.players.Player

@SubscribesTo(CommandEvent::class)
class RandomToggle : EventSubscriber<CommandEvent> {

    override fun test(event: CommandEvent): Boolean =
        event.name.equals("random", ignoreCase = true) ||
            event.name.equals("randomtoggle", ignoreCase = true) ||
            event.name.equals("togglerandom", ignoreCase = true)

    override fun subscribe(context: EventContext, player: Player?, event: CommandEvent) {
        if (player == null) return

        context.breakSubscriberChain()
        player.randomEventsEnabled = !player.randomEventsEnabled
        val stateText = if (player.randomEventsEnabled) "now" else "no longer"
        player.packetSender.sendMessage("You will $stateText receive random events.")
    }
}
