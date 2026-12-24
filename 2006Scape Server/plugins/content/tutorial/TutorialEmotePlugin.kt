package plugin.content.tutorial

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.EmoteEvent
import com.rs2.game.players.Player
import plugin.content.tutorial.TutorialConstants.STAGE_PERFORM_EMOTE
import plugin.content.tutorial.TutorialConstants.STAGE_TURN_RUN_ON
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Handles the Tutorial Island emote step.
 */
@SubscribesTo(EmoteEvent::class)
class TutorialEmotePlugin : EventSubscriber<EmoteEvent> {
    override fun subscribe(context: EventContext, player: Player, event: EmoteEvent) {
        if (!TutorialConstants.inTutorial(player)) return
        if (TutorialConstants.getStage(player) == STAGE_PERFORM_EMOTE) {
            TutorialConstants.setStage(player, STAGE_TURN_RUN_ON)
            showTutorialChatbox(
                player,
                "It's only a short distance to the next guide.",
                "Why not try running there? To do this, click on the",
                "run button at the top of the Player controls panel.",
                "",
                "Running"
            )
        }
    }

    private companion object {
        const val EMOTE_DONE_VALUE = 1
    }
}
