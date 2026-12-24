package plugin.content.tutorial

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ButtonActionEvent
import com.rs2.game.players.Player
import plugin.content.tutorial.TutorialConstants.BUTTON_RUN_ON
import plugin.content.tutorial.TutorialConstants.BUTTON_RUN_ORB
import plugin.content.tutorial.TutorialConstants.DOOR_ARROW_HEIGHT
import plugin.content.tutorial.TutorialConstants.HINT_ARROW_SOUTH
import plugin.content.tutorial.TutorialConstants.QUEST_DOOR_ARROW_X
import plugin.content.tutorial.TutorialConstants.QUEST_DOOR_ARROW_Y
import plugin.content.tutorial.TutorialConstants.STAGE_RUN_TO_QUEST_GUIDE
import plugin.content.tutorial.TutorialConstants.STAGE_TURN_RUN_ON
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Advances the Tutorial Island run-toggle step once the player toggles Run on.
 */
@SubscribesTo(ButtonActionEvent::class)
class TutorialRunTogglePlugin : EventSubscriber<ButtonActionEvent> {
    override fun test(event: ButtonActionEvent): Boolean =
        event.button == BUTTON_RUN_ORB || event.button == BUTTON_RUN_ON

    override fun subscribe(context: EventContext, player: Player, event: ButtonActionEvent) {
        if (!TutorialConstants.inTutorial(player)) return
        val turningRunOn = event.button == BUTTON_RUN_ON || (event.button == BUTTON_RUN_ORB && !player.isRunning2)
        if (turningRunOn && TutorialConstants.getStage(player) == STAGE_TURN_RUN_ON) {
            TutorialConstants.setStage(player, STAGE_RUN_TO_QUEST_GUIDE)
            showTutorialChatbox(
                player,
                "Now that you have the run button turned on, follow the path",
                "until you come to the end. You may notice that the numbers on",
                "the button goes down. This is your run energy. If your run",
                "energy reaches zero, you'll stop running.",
                "Run to the next guide"
            )
            player.packetSender.createArrow(QUEST_DOOR_ARROW_X, QUEST_DOOR_ARROW_Y, DOOR_ARROW_HEIGHT, HINT_ARROW_SOUTH)
        }
    }

    private companion object {
        const val EMOTE_DONE_REQUIRED = 1
    }
}
