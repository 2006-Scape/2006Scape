package plugin.content.tutorial.npcs

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.NpcFirstClickEvent
import com.rs2.game.content.StaticItemList
import com.rs2.game.content.StaticNpcList
import com.rs2.game.players.Player
import com.rs2.game.players.PlayerAssistant
import plugin.content.tutorial.TutorialConstants
import plugin.content.tutorial.TutorialConstants.DIALOGUE_NEXT_NONE
import plugin.content.tutorial.TutorialConstants.ITEM_CHAT_ZOOM
import plugin.content.tutorial.TutorialConstants.STAGE_FIND_MASTER_CHEF
import plugin.content.tutorial.TutorialConstants.STAGE_LEAVE_SURVIVAL_AREA
import plugin.content.tutorial.TutorialConstants.STAGE_MAKE_DOUGH

/**
 * Handles first-click interaction and dialogues with the Tutorial Island Master Chef.
 */
@SubscribesTo(NpcFirstClickEvent::class)
class MasterChefPlugin : EventSubscriber<NpcFirstClickEvent> {
    override fun test(event: NpcFirstClickEvent): Boolean = event.npc == StaticNpcList.MASTER_CHEF

    override fun subscribe(context: EventContext, player: Player, event: NpcFirstClickEvent) {
        val stage = TutorialConstants.getStage(player)
        if (stage != STAGE_LEAVE_SURVIVAL_AREA && stage != STAGE_FIND_MASTER_CHEF) {
            return
        }
        player.talkingNpc = event.npc
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendNpcChat(
            event.npc,
            "Ah! Welcome newcomer. I am the Master Chef Leo. It",
            "is here I will teach you how to cook food truly fit for a",
            "king."
        ).sendPlayerChat(
            "I already know how to cook. Brynna taught me just",
            "now."
        ).sendNpcChat(
            event.npc,
            "Hahahahahaha! You call THAT cooking? Some shrimp",
            "on an open log fire? Oh no, no, no. I am going to",
            "teach you the fine art of cooking bread."
        ).sendNpcChat(
            event.npc,
            "And no fine meal is complete without good music, so",
            "we'll cover that while you're here too."
        ).onAction {
            player.dialogueHandler.sendItemChat(
                StaticItemList.POT_OF_FLOUR,
                ITEM_CHAT_ZOOM,
                "",
                "The Cooking Guide gives you a @blu@bucket of water@bla@ and a",
                "@blu@pot of flour!"
            )
            player.itemAssistant.addOrDropItem(StaticItemList.POT_OF_FLOUR, ITEM_COUNT)
            player.itemAssistant.addOrDropItem(StaticItemList.BUCKET_OF_WATER, ITEM_COUNT)
            player.nextChat = DIALOGUE_NEXT_NONE
            player.dialogueHandler.chatboxText(
                "This is the base for many of the meals. To make dough we must",
                "mix flour and water. First right click the bucket of water and",
                "select use, then left click on the pot of flour.",
                "",
                "Making dough"
            )
            PlayerAssistant.removeHintIcon(player)
            TutorialConstants.setStage(player, STAGE_MAKE_DOUGH)
        }.executeNoClose()
    }

    private companion object {
        const val ITEM_COUNT = 1
    }
}
