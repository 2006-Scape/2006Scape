package plugin.content.tutorial.skills

import com.rs2.Constants
import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.SkillActionEvent
import com.rs2.game.content.StaticNpcList
import com.rs2.game.players.Player
import plugin.content.tutorial.TutorialConstants
import plugin.content.tutorial.TutorialConstants.FLASH_SKILLS_TAB
import plugin.content.tutorial.TutorialConstants.INTERFACE_SKILLS
import plugin.content.tutorial.TutorialConstants.SIDEBAR_SKILLS
import plugin.content.tutorial.TutorialConstants.STAGE_LIGHT_FIRE
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_SKILLS_TAB
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Handles Tutorial Island firemaking prompts and Skills tab unlocking.
 */
@SubscribesTo(SkillActionEvent::class)
class TutorialFiremakingPlugin : EventSubscriber<SkillActionEvent> {
    override fun test(event: SkillActionEvent): Boolean = event.skillId == Constants.FIREMAKING

    override fun subscribe(context: EventContext, player: Player, event: SkillActionEvent) {
        if (!TutorialConstants.inTutorial(player)) return
        if (TutorialConstants.getStage(player) != STAGE_LIGHT_FIRE) return
        if (event.phase == SkillActionEvent.Phase.START) {
            showTutorialChatbox(
                player,
                "",
                "Your character is now attempting to light the fire.",
                "This should only take a few seconds.",
                "",
                "Please wait"
            )
            TutorialConstants.setWaitingPrompt(player, true)
            event.markHandled()
        } else if (event.phase == SkillActionEvent.Phase.COMPLETE) {
            TutorialConstants.setWaitingPrompt(player, false)
            showTutorialChatbox(
                player,
                "Click on the flashing bar graph icon near the inventory button",
                "to see your skill stats.",
                "",
                "",
                "You gained some experience."
            )
            TutorialConstants.setStage(player, STAGE_OPEN_SKILLS_TAB)
            player.packetSender.flashSideBarIcon(FLASH_SKILLS_TAB)
            player.packetSender.setSidebarInterface(SIDEBAR_SKILLS, INTERFACE_SKILLS)
            player.talkingNpc = StaticNpcList.SURVIVAL_EXPERT
        }
    }
}
