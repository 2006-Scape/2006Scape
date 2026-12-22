package plugin.content.tutorial

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.NpcAttackEvent
import com.rs2.game.content.StaticItemList
import com.rs2.game.players.Player
import plugin.content.tutorial.TutorialConstants.STAGE_ATTACK_RAT_MELEE
import plugin.content.tutorial.TutorialConstants.STAGE_ATTACK_RAT_RANGED
import plugin.content.tutorial.TutorialConstants.STAGE_CAST_WIND_STRIKE
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Handles Tutorial Island melee rat combat hints and magic chicken attack progression.
 */
@SubscribesTo(NpcAttackEvent::class)
class TutorialNpcAttackPlugin : EventSubscriber<NpcAttackEvent> {
    override fun subscribe(context: EventContext, player: Player, event: NpcAttackEvent) {
        if (!TutorialConstants.inTutorial(player)) return
        val stage = TutorialConstants.getStage(player)
        if (!event.isMagic) {
            if (stage == STAGE_ATTACK_RAT_MELEE) {
                showTutorialChatbox(
                    player,
                    "While you are fighting you will see a bar over your head. The",
                    "bar shows how much health you have left. Your opponent will",
                    "have one too. You will continue to attack the rat until it's dead",
                    "or you do something else.",
                    "Sit back and watch"
                )
            } else if (stage == STAGE_ATTACK_RAT_RANGED) {
                val hasBow = player.playerEquipment[player.playerWeapon] == StaticItemList.SHORTBOW
                val hasArrows = player.playerEquipment[player.playerArrows] == StaticItemList.BRONZE_ARROW &&
                    player.playerEquipmentN[player.playerArrows] > 0
                if (!hasBow) {
                    player.packetSender.sendMessage("You should equip a bow and some arrows before doing that.")
                    event.cancel()
                } else if (!hasArrows) {
                    player.packetSender.sendMessage("You need to equip the arrows you have in your inventory.")
                    event.cancel()
                }
            } else if (stage == STAGE_CAST_WIND_STRIKE) {
                player.packetSender.sendMessage("You can't range these chickens you have to mage them!")
                event.cancel()
            }
        }
    }
}
