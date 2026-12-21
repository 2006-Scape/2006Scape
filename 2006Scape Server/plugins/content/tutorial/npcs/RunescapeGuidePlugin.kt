package plugin.content.tutorial.npcs

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.NpcFirstClickEvent
import com.rs2.game.content.StaticNpcList
import com.rs2.game.players.Player
import plugin.content.tutorial.TutorialConstants
import plugin.content.tutorial.TutorialConstants.DOOR_ARROW_HEIGHT
import plugin.content.tutorial.TutorialConstants.FLASH_WRENCH_TAB
import plugin.content.tutorial.TutorialConstants.GUIDE_DOOR_ARROW_X
import plugin.content.tutorial.TutorialConstants.GUIDE_DOOR_ARROW_Y
import plugin.content.tutorial.TutorialConstants.HINT_ARROW_EAST
import plugin.content.tutorial.TutorialConstants.INTERFACE_WRENCH
import plugin.content.tutorial.TutorialConstants.SIDEBAR_WRENCH
import plugin.content.tutorial.TutorialConstants.STAGE_LEAVE_GUIDE_HOUSE
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_WRENCH
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_WRENCH_DONE
import plugin.content.tutorial.TutorialConstants.STAGE_START
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Handles first-click interaction and dialogues with the Tutorial Island Runescape Guide.
 */
@SubscribesTo(NpcFirstClickEvent::class)
class RunescapeGuidePlugin : EventSubscriber<NpcFirstClickEvent> {
    override fun test(event: NpcFirstClickEvent): Boolean = event.npc == StaticNpcList.RUNESCAPE_GUIDE

    override fun subscribe(context: EventContext, player: Player, event: NpcFirstClickEvent) {
        player.talkingNpc = event.npc
        when (TutorialConstants.getStage(player)) {
            STAGE_START -> startIntroduction(player, event.npc)
            STAGE_OPEN_WRENCH_DONE -> sendMoveOnDialogue(player, event.npc)
            STAGE_LEAVE_GUIDE_HOUSE -> player.dialogueHandler.sendNpcChat1("You should move on now.", event.npc, "Runescape Guide")
        }
    }

    private fun startIntroduction(player: Player, npc: Int) {
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendNpcChat(
            npc,
            "Greetings! I see you are a new arrival to the land. My",
            "job is to welcome all new visitors. So welcome!"
        ).sendNpcChat(
            npc,
            "You have already learned the first thing needed to",
            "succeed in this world: talking to other people!"
        ).sendNpcChat(
            npc,
            "You will find many inhabitants of this world have useful",
            "things to say to you. By clicking on them with your",
            "mouse you can talk to them."
        ).sendNpcChat(
            npc,
            "I would also suggest reading through some of the",
            "supporting information on the website. There you can",
            "find the Knowledge Base, which contains all the",
            "additional information you're ever likely to need. It also"
        ).sendNpcChat(
            npc,
            "contains maps and helpful tips to help you on your",
            "journey."
        ).onAction {
            TutorialConstants.setStage(player, STAGE_OPEN_WRENCH)
            player.dialogueHandler.clearChatBoxText(player)
            player.packetSender.setSidebarInterface(SIDEBAR_WRENCH, INTERFACE_WRENCH)
            player.packetSender.flashSideBarIcon(FLASH_WRENCH_TAB)
            dialogue.clear()
            dialogue.sendNpcChat(
                npc,
                "You will notice a flashing icon of a wrench, please click",
                "on this to continue the tutorial."
            ).onAction {
                player.packetSender.closeAllWindows()
                player.dialogueHandler.chatboxText(
                    "Please click on the flashing wrench icon found at the bottom",
                    "right of your screen. This will display your player controls.",
                    "",
                    "",
                    "Player controls"
                )
            }.execute()
        }.execute()
    }

    private fun sendMoveOnDialogue(player: Player, npc: Int) {
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendNpcChat(
            npc,
            "I'm glad you're making progress!"
        ).sendNpcChat(
            npc,
            "To continue the tutorial go through that door over",
            "there and speak to your first instructor!"
        ).onAction {
            TutorialConstants.setStage(player, STAGE_LEAVE_GUIDE_HOUSE)
            player.packetSender.closeAllWindows()
            showTutorialChatbox(
                player,
                "You can interact with many items of scenery by simply clicking",
                "on them. Right clicking will also give more options. Feel free to",
                "try it with the things in this room, then click on the door",
                "indicated with the yellow arrow to go through to the next instructor.",
                "Interacting with scenery"
            )
            player.packetSender.createArrow(GUIDE_DOOR_ARROW_X, GUIDE_DOOR_ARROW_Y, DOOR_ARROW_HEIGHT, HINT_ARROW_EAST)
        }.execute()
    }
}
