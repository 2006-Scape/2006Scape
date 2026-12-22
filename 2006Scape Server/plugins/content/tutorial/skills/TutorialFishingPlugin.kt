package plugin.content.tutorial.skills

import com.rs2.Constants
import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.SkillActionEvent
import com.rs2.game.players.Player
import plugin.content.tutorial.TutorialConstants
import plugin.content.tutorial.TutorialConstants.HEADICON_UNUSED
import plugin.content.tutorial.TutorialConstants.STAGE_COOK_SHRIMP
import plugin.content.tutorial.TutorialConstants.STAGE_FISH_SHRIMP
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Handles Tutorial Island fishing prompts and progression.
 */
@SubscribesTo(SkillActionEvent::class)
class TutorialFishingPlugin : EventSubscriber<SkillActionEvent> {
    override fun test(event: SkillActionEvent): Boolean = event.skillId == Constants.FISHING

    override fun subscribe(context: EventContext, player: Player, event: SkillActionEvent) {
        if (!TutorialConstants.inTutorial(player)) return
        if (TutorialConstants.getStage(player) != STAGE_FISH_SHRIMP) return
        if (event.phase == SkillActionEvent.Phase.START) {
            player.packetSender.drawHeadicon(HEADICON_UNUSED, HEADICON_UNUSED, HEADICON_UNUSED, HEADICON_UNUSED)
            showTutorialChatbox(
                player,
                "This should only take a few seconds.",
                "As you gain Fishing experience you'll find that there are many",
                "types of fish and many ways to catch them.",
                "",
                "Please wait"
            )
            TutorialConstants.setWaitingPrompt(player, true)
            event.markHandled()
        } else if (event.phase == SkillActionEvent.Phase.COMPLETE) {
            TutorialConstants.setWaitingPrompt(player, false)
            showTutorialChatbox(
                player,
                "Now right click on the shrimp and select the use option. Next",
                "left click on the fire you just lit. If while doing this you look",
                "in the top left of the screen, you will see the instruction",
                "that you're giving your character.",
                "Cooking your shrimp."
            )
            TutorialConstants.setStage(player, STAGE_COOK_SHRIMP)
            event.cancel()
        }
    }
}
