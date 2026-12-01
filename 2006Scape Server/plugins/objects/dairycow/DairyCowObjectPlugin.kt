package plugin.objects.dairycow

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ObjectFirstClickEvent
import com.rs2.game.content.StaticObjectList.DAIRY_COW
import com.rs2.game.players.Player

@SubscribesTo(ObjectFirstClickEvent::class)
class DairyCowObjectPlugin : EventSubscriber<ObjectFirstClickEvent> {
    override fun subscribe(context: EventContext, player: Player, event: ObjectFirstClickEvent) {
        if (event.gameObject == DAIRY_COW) DairyCowMilking.milk(player)
    }
}
