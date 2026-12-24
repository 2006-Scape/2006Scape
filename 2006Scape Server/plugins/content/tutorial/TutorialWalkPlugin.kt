package plugin.content.tutorial

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.PlayerWalkEvent
import com.rs2.game.players.Player
import plugin.content.tutorial.TutorialConstants.STAGE_COMPLETE

/**
 * Handles Tutorial Island walking lock and post-tutorial Lumbridge welcome dialogue.
 */
@SubscribesTo(PlayerWalkEvent::class)
class TutorialWalkPlugin : EventSubscriber<PlayerWalkEvent> {
    override fun subscribe(context: EventContext, player: Player, event: PlayerWalkEvent) {
        val stage = TutorialConstants.getStage(player)
        if (!player.closeTutorialInterface && stage == STAGE_COMPLETE) {
            TutorialConstants.openLumbridgePostWalk(player)
        }
        if (!player.canWalkTutorial && TutorialConstants.inTutorial(player)) {
            event.cancel()
            return
        }
        if (TutorialConstants.inTutorial(player)) {
            val wasWaiting = TutorialConstants.isWaitingPrompt(player)
            if (wasWaiting) {
                TutorialConstants.setWaitingPrompt(player, false)
            }
            if (wasWaiting || event.isWindowClosed) {
                TutorialLoginPlugin.restoreChatboxForStage(player, stage)
            }
            if (wasWaiting) {
                TutorialLoginPlugin.restoreHintForStage(player, stage)
            }
        }
    }
}
