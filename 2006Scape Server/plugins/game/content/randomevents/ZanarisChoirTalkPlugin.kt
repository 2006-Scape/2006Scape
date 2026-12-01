package plugin.game.content.randomevents

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.NpcFirstClickEvent
import com.rs2.game.content.StaticNpcList.ZANARIS_CHOIR
import com.rs2.game.players.Player

@SubscribesTo(NpcFirstClickEvent::class)
class ZanarisChoirTalkPlugin : EventSubscriber<NpcFirstClickEvent> {

    override fun test(event: NpcFirstClickEvent) = event.npc == ZANARIS_CHOIR

    override fun subscribe(context: EventContext, player: Player, event: NpcFirstClickEvent) {
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendNpcChat(ZANARIS_CHOIR, "La la la! Where are you going? Can we come too?")
            .sendPlayerChat("Er, I'm a bit busy right now...")
            .execute()
    }
}
