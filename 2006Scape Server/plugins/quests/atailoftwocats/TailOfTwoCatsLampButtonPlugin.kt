package plugin.quests.atailoftwocats

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ButtonActionEvent
import com.rs2.game.content.StaticItemList.ANTIQUE_LAMP_6543
import com.rs2.game.players.Player
import plugin.game.content.items.lamps.LampInterfaceSupport

@SubscribesTo(ButtonActionEvent::class)
class TailOfTwoCatsLampButtonPlugin : EventSubscriber<ButtonActionEvent> {

    override fun test(event: ButtonActionEvent) = LampInterfaceSupport.isLampButton(event.button)

    override fun subscribe(context: EventContext, player: Player, event: ButtonActionEvent) {
        LampInterfaceSupport.handleLampButton(
            player = player,
            expectedItemId = ANTIQUE_LAMP_6543,
            buttonId = event.button,
            minLevel = 30
        ) { 2_500 }
    }
}
