package plugin.game.content.randomevents

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ObjectFirstClickEvent
import com.rs2.game.content.StaticNpcList.FREAKY_FORESTER
import com.rs2.game.players.Player

@SubscribesTo(ObjectFirstClickEvent::class)
class FreakyForesterPortalPlugin : EventSubscriber<ObjectFirstClickEvent> {

    companion object {
        private const val EXIT_PORTAL_OBJECT_ID = 8972
    }

    override fun test(event: ObjectFirstClickEvent) = event.gameObject == EXIT_PORTAL_OBJECT_ID

    override fun subscribe(context: EventContext, player: Player, event: ObjectFirstClickEvent) {
        val state = RandomEventSupport.state(player)
        if (!state.foresterCanLeave) {
            val dialogue = player.dialogueFactory
            dialogue.clear()
            dialogue.sendNpcChat(FREAKY_FORESTER, "Come back mate! You can't leave yet!")
                .execute()
        } else {
            FreakyForesterPlugin.leaveArea(player)
        }
    }
}
