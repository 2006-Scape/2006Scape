package plugin.objects.dairycow

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ItemOnObjectEvent
import com.rs2.game.content.StaticItemList.BUCKET
import com.rs2.game.content.StaticObjectList.DAIRY_COW
import com.rs2.game.players.Player

@SubscribesTo(ItemOnObjectEvent::class)
class DairyCowItemOnObjectPlugin : EventSubscriber<ItemOnObjectEvent> {
    override fun subscribe(context: EventContext, player: Player, event: ItemOnObjectEvent) {
        if (event.gameObject != DAIRY_COW) return
        if (event.item == BUCKET) {
            DairyCowMilking.milk(player)
        } else {
            player.packetSender.sendMessage("Nothing interesting happens.")
        }
    }
}
