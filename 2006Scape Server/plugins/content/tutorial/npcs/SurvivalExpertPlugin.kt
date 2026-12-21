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
import plugin.content.tutorial.TutorialConstants.FISHING_SPOT_ARROW_X
import plugin.content.tutorial.TutorialConstants.FISHING_SPOT_ARROW_Y
import plugin.content.tutorial.TutorialConstants.FLASH_BACKPACK_TAB
import plugin.content.tutorial.TutorialConstants.HINT_ARROW_POSITION
import plugin.content.tutorial.TutorialConstants.INTERFACE_BACKPACK
import plugin.content.tutorial.TutorialConstants.ITEM_CHAT_ZOOM
import plugin.content.tutorial.TutorialConstants.SIDEBAR_BACKPACK
import plugin.content.tutorial.TutorialConstants.STAGE_FISH_SHRIMP
import plugin.content.tutorial.TutorialConstants.STAGE_LEAVE_GUIDE_HOUSE
import plugin.content.tutorial.TutorialConstants.STAGE_MOVING_AROUND
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_BACKPACK
import plugin.content.tutorial.TutorialConstants.STAGE_SURVIVAL_EXPERT_COOK

/**
 * Handles first-click interaction and dialogues with the Tutorial Island Survival Expert.
 */
@SubscribesTo(NpcFirstClickEvent::class)
class SurvivalExpertPlugin : EventSubscriber<NpcFirstClickEvent> {
    override fun test(event: NpcFirstClickEvent): Boolean = event.npc == StaticNpcList.SURVIVAL_EXPERT

    override fun subscribe(context: EventContext, player: Player, event: NpcFirstClickEvent) {
        player.talkingNpc = event.npc
        when (TutorialConstants.getStage(player)) {
            STAGE_LEAVE_GUIDE_HOUSE,
            STAGE_MOVING_AROUND -> startFiremakingLesson(player, event.npc)
            STAGE_SURVIVAL_EXPERT_COOK -> startFishingLesson(player, event.npc)
        }
    }

    private fun startFiremakingLesson(player: Player, npc: Int) {
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendNpcChat(
            npc,
            "Hello there, newcomer. My name is Brynna. My job is",
            "to teach you a few survival tips and tricks. First off",
            "we're going to start with the most basic survival skill of",
            "all: making a fire."
        ).onAction {
            player.dialogueHandler.sendItemChat(
                StaticItemList.TINDERBOX,
                ITEM_CHAT_ZOOM,
                "",
                "The Survival Guide gives you a @blu@tinderbox @bla@and a",
                "@blu@bronze axe!"
            )
            player.itemAssistant.addOrDropItem(StaticItemList.TINDERBOX, ITEM_COUNT)
            player.itemAssistant.addOrDropItem(StaticItemList.BRONZE_AXE, ITEM_COUNT)
            player.nextChat = DIALOGUE_NEXT_NONE
            player.dialogueHandler.chatboxText(
                "Click on the flashing backpack icons to the right hand side of",
                "the main window to view your inventory. Your inventory is a list",
                "of everything you have in your backpack.",
                "",
                "Viewing the items that you were given"
            )
            player.packetSender.setSidebarInterface(SIDEBAR_BACKPACK, INTERFACE_BACKPACK)
            player.packetSender.flashSideBarIcon(FLASH_BACKPACK_TAB)
            PlayerAssistant.removeHintIcon(player)
            TutorialConstants.setStage(player, STAGE_OPEN_BACKPACK)
        }.executeNoClose()
    }

    private fun startFishingLesson(player: Player, npc: Int) {
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendNpcChat(
            npc,
            "Well done! Next we need to get some food in our",
            "bellies. We'll need something to cook. There are shrimp",
            "in the pond there so let's catch and cook some."
        ).onAction {
            player.dialogueHandler.sendItemChat(
                StaticItemList.SMALL_FISHING_NET,
                ITEM_CHAT_ZOOM,
                "",
                "The Survival Guide gives you a @blu@net!"
            )
            player.itemAssistant.addOrDropItem(StaticItemList.SMALL_FISHING_NET, ITEM_COUNT)
            player.nextChat = DIALOGUE_NEXT_NONE
            player.dialogueHandler.chatboxText(
                "Click on the sparkling fishing spot indicated by the flashing",
                "arrow. Remember, you can check your inventory by clicking the",
                "backpack icon.",
                "",
                "Catch some Shrimp"
            )
            player.packetSender.createArrow(FISHING_SPOT_ARROW_X, FISHING_SPOT_ARROW_Y, player.h, HINT_ARROW_POSITION)
            TutorialConstants.setStage(player, STAGE_FISH_SHRIMP)
        }.executeNoClose()
    }

    private companion object {
        const val ITEM_COUNT = 1
    }
}
