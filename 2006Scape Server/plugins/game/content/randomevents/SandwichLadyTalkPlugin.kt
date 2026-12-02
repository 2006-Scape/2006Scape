package plugin.game.content.randomevents

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.NpcFirstClickEvent
import com.rs2.game.content.StaticNpcList.SANDWICH_LADY
import com.rs2.game.players.Player

@SubscribesTo(NpcFirstClickEvent::class)
class SandwichLadyTalkPlugin : EventSubscriber<NpcFirstClickEvent> {

    override fun test(event: NpcFirstClickEvent) = event.npc == SANDWICH_LADY

    override fun subscribe(context: EventContext, player: Player, event: NpcFirstClickEvent) {
        val state = RandomEventSupport.state(player)
        if (state.sandwichNpcSlot > 0 && event.npcIndex != state.sandwichNpcSlot) {
            player.packetSender.sendMessage("She is not here for you.")
            return
        }
        SandwichLadyPlugin.openInterface(player)
    }
}
