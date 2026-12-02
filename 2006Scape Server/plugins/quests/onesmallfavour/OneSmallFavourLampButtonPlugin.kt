package plugin.quests.onesmallfavour

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ButtonActionEvent
import com.rs2.game.content.StaticItemList.ANTIQUE_LAMP
import com.rs2.game.players.Player
import plugin.game.content.items.lamps.LampInterfaceSupport

@SubscribesTo(ButtonActionEvent::class)
class OneSmallFavourLampButtonPlugin : EventSubscriber<ButtonActionEvent> {

    override fun test(event: ButtonActionEvent) = LampInterfaceSupport.isLampButton(event.button)

    override fun subscribe(context: EventContext, player: Player, event: ButtonActionEvent) {
        LampInterfaceSupport.handleLampButton(
            player = player,
            expectedItemId = ANTIQUE_LAMP,
            buttonId = event.button,
            minLevel = 30
        ) { 10_000 }
    }
}
