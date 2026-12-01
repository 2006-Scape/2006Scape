package plugin.quests.shadowofthestorm

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ItemFirstClickEvent
import com.rs2.game.content.StaticItemList.LAMP_6796
import com.rs2.game.players.Player
import plugin.game.content.items.lamps.LampInterfaceSupport

@SubscribesTo(ItemFirstClickEvent::class)
class ShadowOfTheStormLampItemPlugin : EventSubscriber<ItemFirstClickEvent> {

    override fun test(event: ItemFirstClickEvent) = event.item == LAMP_6796

    override fun subscribe(context: EventContext, player: Player, event: ItemFirstClickEvent) {
        LampInterfaceSupport.openLampInterface(player, LAMP_6796, "You rub the lamp.")
    }
}
