package plugin.game.content.randomevents

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ButtonActionEvent
import com.rs2.game.players.Player
import plugin.game.content.items.lamps.LampInterfaceSupport

@SubscribesTo(ButtonActionEvent::class)
class GenieLampButtonPlugin : EventSubscriber<ButtonActionEvent> {

    override fun test(event: ButtonActionEvent) = LampInterfaceSupport.isLampButton(event.button)

    override fun subscribe(context: EventContext, player: Player, event: ButtonActionEvent) {
        LampInterfaceSupport.handleLampButton(
            player = player,
            expectedItemId = GenieLampItemPlugin.GENIE_LAMP,
            buttonId = event.button
        ) { level -> level * 10 }
    }
}
