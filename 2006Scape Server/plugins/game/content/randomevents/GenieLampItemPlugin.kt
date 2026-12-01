package plugin.game.content.randomevents

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ItemFirstClickEvent
import com.rs2.game.content.StaticItemList.LAMP
import com.rs2.game.players.Player
import plugin.game.content.items.lamps.LampInterfaceSupport

@SubscribesTo(ItemFirstClickEvent::class)
class GenieLampItemPlugin : EventSubscriber<ItemFirstClickEvent> {

    companion object {
        const val GENIE_LAMP = LAMP
    }

    override fun test(event: ItemFirstClickEvent) = event.item == GENIE_LAMP

    override fun subscribe(context: EventContext, player: Player, event: ItemFirstClickEvent) {
        LampInterfaceSupport.openLampInterface(player, GENIE_LAMP, "You rub the lamp.")
    }
}
