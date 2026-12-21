package plugin.content.tutorial.npcs

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.NpcFirstClickEvent
import com.rs2.game.content.StaticNpcList
import com.rs2.game.players.Player
import plugin.content.tutorial.TutorialConstants
import plugin.content.tutorial.TutorialConstants.BANK_DOOR_X
import plugin.content.tutorial.TutorialConstants.BANK_DOOR_Y
import plugin.content.tutorial.TutorialConstants.DOOR_ARROW_HEIGHT
import plugin.content.tutorial.TutorialConstants.HINT_ARROW_EAST
import plugin.content.tutorial.TutorialConstants.STAGE_LEAVE_BANK_FOR_FINANCIAL
import plugin.content.tutorial.TutorialConstants.STAGE_USE_BANK_BOOTH
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Handles first-click interaction and dialogues with the Tutorial Island Bankers.
 */
@SubscribesTo(NpcFirstClickEvent::class)
class TutorialBankerPlugin : EventSubscriber<NpcFirstClickEvent> {
    override fun test(event: NpcFirstClickEvent): Boolean = event.npc == StaticNpcList.BANKER_953

    override fun subscribe(context: EventContext, player: Player, event: NpcFirstClickEvent) {
        if (!TutorialConstants.inTutorial(player)) return
        player.talkingNpc = event.npc
        startBankerDialogue(player, event.npc)
    }

    companion object {
        fun startBankerDialogue(player: Player, npc: Int = StaticNpcList.BANKER_953) {
            val dialogue = player.dialogueFactory
            dialogue.clear()
            dialogue.sendNpcChat(
                npc,
                "Good day, would you like to access your bank account?"
            ).sendOption(
                "Yes.",
                { openTutorialBank(player) },
                "No thanks.",
                {
                    dialogue.clear()
                    dialogue.sendPlayerChat("No thanks.")
                }
            ).execute()
        }

        private fun openTutorialBank(player: Player) {
            val stage = TutorialConstants.getStage(player)
            if (stage < STAGE_USE_BANK_BOOTH) {
                player.packetSender.closeAllWindows()
                return
            }
            if (stage == STAGE_USE_BANK_BOOTH) {
                TutorialConstants.setStage(player, STAGE_LEAVE_BANK_FOR_FINANCIAL)
                showTutorialChatbox(
                    player,
                    "You can store stuff here for safekeeping. If you die anything",
                    "in your bank will be saved. To deposit something, right click it",
                    "and select 'store'. Once you've had a good look, close the",
                    "window and move on through the door indicated.",
                    "This is your bank box"
                )
                player.packetSender.createArrow(BANK_DOOR_X, BANK_DOOR_Y, DOOR_ARROW_HEIGHT, HINT_ARROW_EAST)
            }
            player.packetSender.openUpBank()
        }
    }
}
