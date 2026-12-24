package plugin.content.tutorial

import com.rs2.Constants
import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ItemDropEvent
import com.rs2.game.players.Player

/**
 * Prevents dropping items on Tutorial Island.
 */
@SubscribesTo(ItemDropEvent::class)
class TutorialDropItemPlugin : EventSubscriber<ItemDropEvent> {
    override fun subscribe(context: EventContext, player: Player, event: ItemDropEvent) {
        if (Constants.TUTORIAL_ISLAND && TutorialConstants.inTutorial(player)) {
            player.packetSender.sendMessage("You can't drop items on tutorial island!")
            event.cancel()
        }
    }
}
