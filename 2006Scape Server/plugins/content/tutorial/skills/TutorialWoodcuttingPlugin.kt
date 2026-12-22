package plugin.content.tutorial.skills

import com.rs2.Constants
import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.SkillActionEvent
import com.rs2.game.content.StaticItemList
import com.rs2.game.players.Player
import com.rs2.game.players.PlayerAssistant
import plugin.content.tutorial.TutorialConstants
import plugin.content.tutorial.TutorialConstants.ITEM_CHAT_ZOOM
import plugin.content.tutorial.TutorialConstants.STAGE_CHOP_TREE
import plugin.content.tutorial.TutorialConstants.STAGE_LIGHT_FIRE
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Handles Tutorial Island woodcutting prompts and progression.
 */
@SubscribesTo(SkillActionEvent::class)
class TutorialWoodcuttingPlugin : EventSubscriber<SkillActionEvent> {
    override fun test(event: SkillActionEvent): Boolean = event.skillId == Constants.WOODCUTTING

    override fun subscribe(context: EventContext, player: Player, event: SkillActionEvent) {
        if (!TutorialConstants.inTutorial(player)) return
        if (TutorialConstants.getStage(player) != STAGE_CHOP_TREE) return
        if (event.phase == SkillActionEvent.Phase.START) {
            player.packetSender.closeAllWindows()
            val pronoun = if (player.playerAppearance[APPEARANCE_GENDER_INDEX] == GENDER_MALE) "he" else "she"
            showTutorialChatbox(
                player,
                "",
                "Your character is now attempting to cut down the tree. Sit back",
                "for a moment while $pronoun does all the hard work.",
                "",
                "Please wait"
            )
            TutorialConstants.setWaitingPrompt(player, true)
            event.markHandled()
        } else if (event.phase == SkillActionEvent.Phase.COMPLETE) {
            TutorialConstants.setWaitingPrompt(player, false)
            PlayerAssistant.removeHintIcon(player)
            player.dialogueHandler.sendItemChat(StaticItemList.LOGS, ITEM_CHAT_ZOOM, "", "You got some logs")
            showTutorialChatbox(
                player,
                "Well done! You managed to cut some logs from the tree! Next,",
                "use the tinderbox in your inventory to light the logs.",
                "First click on the tinderbox to use it.",
                "Then click on the logs in your inventory to light them.",
                "Making a fire"
            )
            TutorialConstants.setStage(player, STAGE_LIGHT_FIRE)
            event.cancel()
        }
    }

    private companion object {
        const val APPEARANCE_GENDER_INDEX = 0
        const val GENDER_MALE = 0
    }
}
