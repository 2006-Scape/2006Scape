package plugin.content.tutorial.skills

import com.rs2.Constants
import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.SkillActionEvent
import com.rs2.game.content.StaticItemList
import com.rs2.game.players.Player
import plugin.content.tutorial.TutorialConstants
import plugin.content.tutorial.TutorialConstants.COMBAT_GATE_ARROW_X
import plugin.content.tutorial.TutorialConstants.COMBAT_GATE_ARROW_Y
import plugin.content.tutorial.TutorialConstants.DOOR_ARROW_HEIGHT
import plugin.content.tutorial.TutorialConstants.HINT_ARROW_EAST
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_COMBAT_GATE
import plugin.content.tutorial.TutorialConstants.STAGE_SMITH_DAGGER

/**
 * Handles Tutorial Island bronze dagger smithing completion.
 */
@SubscribesTo(SkillActionEvent::class)
class TutorialSmithingPlugin : EventSubscriber<SkillActionEvent> {
    override fun test(event: SkillActionEvent): Boolean = event.skillId == Constants.SMITHING

    override fun subscribe(context: EventContext, player: Player, event: SkillActionEvent) {
        if (!TutorialConstants.inTutorial(player)) return
        if (TutorialConstants.getStage(player) == STAGE_SMITH_DAGGER &&
            event.phase == SkillActionEvent.Phase.COMPLETE &&
            event.itemId == StaticItemList.BRONZE_DAGGER
        ) {
            player.dialogueHandler.chatboxText(
                "So let's move on. Go through the gates shown by the arrow.",
                "Remember you may need to move the camera to see your",
                "surroundings. Speak to the guide for a recap at any time.",
                "",
                "You've finished in this area"
            )
            TutorialConstants.setStage(player, STAGE_OPEN_COMBAT_GATE)
            player.packetSender.createArrow(COMBAT_GATE_ARROW_X, COMBAT_GATE_ARROW_Y, DOOR_ARROW_HEIGHT, HINT_ARROW_EAST)
        }
    }
}
