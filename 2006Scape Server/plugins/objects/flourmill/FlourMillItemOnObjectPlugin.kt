package plugin.objects.flourmill

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ItemOnObjectEvent
import com.rs2.game.content.StaticItemList.POT
import com.rs2.game.content.StaticObjectList.FLOUR_BIN
import com.rs2.game.content.StaticObjectList.HOPPER_2714
import com.rs2.game.players.Player

@SubscribesTo(ItemOnObjectEvent::class)
class FlourMillItemOnObjectPlugin : EventSubscriber<ItemOnObjectEvent> {
    override fun subscribe(context: EventContext, player: Player, event: ItemOnObjectEvent) {
        when (event.gameObject) {
            HOPPER_2714 -> FlourMillActions.addGrain(player, event.item)
            FLOUR_BIN -> {
                if (event.item == POT) {
                    FlourMillActions.collectFlour(player)
                } else {
                    player.packetSender.sendMessage("Nothing interesting happens.")
                }
            }
        }
    }
}
