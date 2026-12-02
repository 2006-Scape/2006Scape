package plugin.quests.onesmallfavour

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ItemFirstClickEvent
import com.rs2.game.content.StaticItemList.ANTIQUE_LAMP
import com.rs2.game.players.Player
import plugin.game.content.items.lamps.LampInterfaceSupport

@SubscribesTo(ItemFirstClickEvent::class)
class OneSmallFavourLampItemPlugin : EventSubscriber<ItemFirstClickEvent> {

    override fun test(event: ItemFirstClickEvent) = event.item == ANTIQUE_LAMP

    override fun subscribe(context: EventContext, player: Player, event: ItemFirstClickEvent) {
        LampInterfaceSupport.openLampInterface(player, ANTIQUE_LAMP, "You rub the antique lamp.")
    }
}
