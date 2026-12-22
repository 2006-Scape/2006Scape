package plugin.content.tutorial

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.NpcDeathEvent
import com.rs2.game.content.StaticItemList
import com.rs2.game.content.StaticNpcList
import com.rs2.game.players.Player
import plugin.content.tutorial.TutorialConstants.BANK_ARROW_HEIGHT
import plugin.content.tutorial.TutorialConstants.BANK_LADDER_ARROW_X
import plugin.content.tutorial.TutorialConstants.BANK_LADDER_ARROW_Y
import plugin.content.tutorial.TutorialConstants.HEADICON_COMBAT_INDEX
import plugin.content.tutorial.TutorialConstants.HINT_ARROW_POSITION
import plugin.content.tutorial.TutorialConstants.STAGE_ATTACK_RAT_MELEE
import plugin.content.tutorial.TutorialConstants.STAGE_ATTACK_RAT_RANGED
import plugin.content.tutorial.TutorialConstants.STAGE_CLIMB_BANK_LADDER
import plugin.content.tutorial.TutorialConstants.STAGE_RAT_MELEE_KILLED
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Handles Tutorial Island melee and ranged rat kill progression.
 */
@SubscribesTo(NpcDeathEvent::class)
class TutorialNpcDeathPlugin : EventSubscriber<NpcDeathEvent> {
    override fun subscribe(context: EventContext, player: Player, event: NpcDeathEvent) {
        if (!TutorialConstants.inTutorial(player)) return
        val stage = TutorialConstants.getStage(player)
        if (stage == STAGE_ATTACK_RAT_MELEE) {
            showTutorialChatbox(
                player,
                "",
                "Pass through the gate and talk to the Combat Instructor, he",
                "will give you your next task.",
                "",
                "Well done, you've made your first kill!"
            )
            player.packetSender.createArrowToNpc(StaticNpcList.COMBAT_INSTRUCTOR, HEADICON_COMBAT_INDEX)
            TutorialConstants.setStage(player, STAGE_RAT_MELEE_KILLED)
        } else if (stage == STAGE_ATTACK_RAT_RANGED &&
            player.playerEquipment[player.playerWeapon] == StaticItemList.SHORTBOW
        ) {
            showTutorialChatbox(
                player,
                "You have completed the tasks here. To move on, click on the",
                "ladder shown. If you need to go over any of what you learnt",
                "here, just talk to the Combat Instructor and he'll tell you what",
                "he can.",
                "Moving on"
            )
            TutorialConstants.setStage(player, STAGE_CLIMB_BANK_LADDER)
            player.packetSender.createArrow(BANK_LADDER_ARROW_X, BANK_LADDER_ARROW_Y, BANK_ARROW_HEIGHT, HINT_ARROW_POSITION)
        }
    }
}
