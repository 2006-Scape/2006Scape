package plugin.content.tutorial

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.PlayerSaveDataEvent
import com.rs2.game.players.Player
import plugin.content.tutorial.TutorialConstants.CAN_WALK_KEY
import plugin.content.tutorial.TutorialConstants.CLOSE_INTERFACE_KEY
import plugin.content.tutorial.TutorialConstants.PLUGIN_ID

/**
 * Persists Tutorial Island flags via plugin save data rather than core PlayerSave fields.
 */
@SubscribesTo(PlayerSaveDataEvent::class)
class TutorialSaveDataPlugin : EventSubscriber<PlayerSaveDataEvent> {
    override fun subscribe(context: EventContext, player: Player, event: PlayerSaveDataEvent) {
        event.putBoolean(PLUGIN_ID, CAN_WALK_KEY, player.canWalkTutorial)
        event.putBoolean(PLUGIN_ID, CLOSE_INTERFACE_KEY, player.closeTutorialInterface)
    }
}
