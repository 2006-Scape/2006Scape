package plugin.npc.thessalia

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.NpcSecondClickEvent
import com.rs2.game.content.StaticNpcList.THESSALIA
import com.rs2.game.players.Player

@SubscribesTo(NpcSecondClickEvent::class)
class ThessaliaSecondClickPlugin : EventSubscriber<NpcSecondClickEvent> {

    override fun test(event: NpcSecondClickEvent) = event.npc == THESSALIA

    override fun subscribe(context: EventContext, player: Player, event: NpcSecondClickEvent) {
        player.shopAssistant.openShop(12)
    }
}
