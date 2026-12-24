package plugin.content.tutorial.npcs

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.NpcFirstClickEvent
import com.rs2.game.content.StaticItemList
import com.rs2.game.content.StaticNpcList
import com.rs2.game.players.Player
import com.rs2.util.Misc
import plugin.content.tutorial.TutorialConstants
import plugin.content.tutorial.TutorialConstants.ANVIL_ARROW_HEIGHT
import plugin.content.tutorial.TutorialConstants.ANVIL_ARROW_X
import plugin.content.tutorial.TutorialConstants.ANVIL_ARROW_Y
import plugin.content.tutorial.TutorialConstants.DIALOGUE_NEXT_NONE
import plugin.content.tutorial.TutorialConstants.HINT_ARROW_POSITION
import plugin.content.tutorial.TutorialConstants.ITEM_CHAT_ZOOM_LARGE
import plugin.content.tutorial.TutorialConstants.MINING_ROCK_ARROW_X
import plugin.content.tutorial.TutorialConstants.MINING_ROCK_ARROW_Y
import plugin.content.tutorial.TutorialConstants.STAGE_DESCEND_LADDER
import plugin.content.tutorial.TutorialConstants.STAGE_MEET_MINING_INSTRUCTOR
import plugin.content.tutorial.TutorialConstants.STAGE_MINE_TIN
import plugin.content.tutorial.TutorialConstants.STAGE_PROSPECT_TIN
import plugin.content.tutorial.TutorialConstants.STAGE_SMITH_DAGGER
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_MINING_AFTER_PROSPECT
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_MINING_AFTER_SMELT
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Handles first-click interaction and dialogues with the Tutorial Island Mining Instructor.
 */
@SubscribesTo(NpcFirstClickEvent::class)
class MiningInstructorPlugin : EventSubscriber<NpcFirstClickEvent> {
    override fun test(event: NpcFirstClickEvent): Boolean = event.npc == StaticNpcList.MINING_INSTRUCTOR

    override fun subscribe(context: EventContext, player: Player, event: NpcFirstClickEvent) {
        player.talkingNpc = event.npc
        when (TutorialConstants.getStage(player)) {
            STAGE_DESCEND_LADDER,
            STAGE_MEET_MINING_INSTRUCTOR -> startProspecting(player, event.npc)
            STAGE_TALK_MINING_AFTER_PROSPECT -> givePickaxeAndMine(player, event.npc)
            STAGE_TALK_MINING_AFTER_SMELT -> giveHammerAndSmith(player, event.npc)
            STAGE_SMITH_DAGGER -> giveHammerAndSmith(player, event.npc)
        }
    }

    private fun startProspecting(player: Player, npc: Int) {
        val name = Misc.capitalize(player.playerName)
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendNpcChat(
            npc,
            "Hi there. You must be new around here. So what do I",
            "call you? Newcomer seems so impersonal and if we're",
            "going to be working together, I'd rather call you by",
            "name."
        ).sendPlayerChat(
            "You can call me $name."
        ).sendNpcChat(
            npc,
            "Ok then, $name. My name is Dezzick and I'm a",
            "miner by trade. Let's prospect some of those rocks."
        ).onAction {
            player.packetSender.closeAllWindows()
            showTutorialChatbox(
                player,
                "To prospect a mineable rock, just right click it and select the",
                "'prospect rock' option. This will tell you the type of ore you can",
                "mine from it. Try it now on one of the rocks indicated.",
                "",
                "Prospecting"
            )
            player.packetSender.createArrow(MINING_ROCK_ARROW_X, MINING_ROCK_ARROW_Y, player.h, HINT_ARROW_POSITION)
            TutorialConstants.setStage(player, STAGE_PROSPECT_TIN)
        }.execute()
    }

    private fun givePickaxeAndMine(player: Player, npc: Int) {
        val name = Misc.capitalize(player.playerName)
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendPlayerChat(
            "I prospected both types of rocks! One set contains tin",
            "and the other has copper ore inside."
        ).sendNpcChat(
            npc,
            "Absolutely right, $name. These two ore types",
            "can be smelted together to make bronze."
        ).sendNpcChat(
            npc,
            "So now you know what ore is in the rocks over there,",
            "why don't you have a go at mining some tin and",
            "copper? here, you'll need this to start with."
        ).onAction {
            player.dialogueHandler.sendItemChat(
                StaticItemList.BRONZE_PICKAXE,
                ITEM_CHAT_ZOOM_LARGE,
                "",
                "Dezzick gives you a @blu@bronze pickaxe!"
            )
            player.itemAssistant.addOrDropItem(StaticItemList.BRONZE_PICKAXE, ITEM_COUNT)
            player.nextChat = DIALOGUE_NEXT_NONE
            player.dialogueHandler.chatboxText(
                "It's quite simple really. All you need to do is right click on the",
                "rock and select 'mine'. You can only mine when you have a",
                "pickaxe. So give a try: first mine one tin ore.",
                "",
                "Mining"
            )
            player.packetSender.createArrow(MINING_ROCK_ARROW_X, MINING_ROCK_ARROW_Y, player.h, HINT_ARROW_POSITION)
            TutorialConstants.setStage(player, STAGE_MINE_TIN)
        }.executeNoClose()
    }

    private fun giveHammerAndSmith(player: Player, npc: Int) {
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendPlayerChat(
            "How do I make a weapon out of this?"
        ).sendNpcChat(
            npc,
            "Okay, I'll show you how to make a dagger out of it.",
            "You'll be needing this..."
        ).onAction {
            if (!player.itemAssistant.playerHasItem(StaticItemList.HAMMER)) {
                player.dialogueHandler.sendItemChat(
                    StaticItemList.HAMMER,
                    ITEM_CHAT_ZOOM_LARGE,
                    "",
                    "Dezzick gives you a @blu@hammer!"
                )
                player.itemAssistant.addOrDropItem(StaticItemList.HAMMER, ITEM_COUNT)
            } else {
                player.packetSender.closeAllWindows()
            }
            player.nextChat = DIALOGUE_NEXT_NONE
            player.dialogueHandler.chatboxText(
                "To smith you'll need a hammer - like the one you were given by",
                "Dezzick - access to an anvil like the one with the arrow over it",
                "and enough metal bars to make what you are trying to smith.",
                "",
                "Smithing a dagger"
            )
            player.packetSender.createArrow(ANVIL_ARROW_X, ANVIL_ARROW_Y, ANVIL_ARROW_HEIGHT, HINT_ARROW_POSITION)
            TutorialConstants.setStage(player, STAGE_SMITH_DAGGER)
        }.executeNoClose()
    }

    private companion object {
        const val ITEM_COUNT = 1
    }
}
