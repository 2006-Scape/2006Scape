package plugin.content.tutorial.npcs

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.NpcFirstClickEvent
import com.rs2.game.content.StaticNpcList
import com.rs2.game.players.Player
import plugin.content.tutorial.TutorialConstants
import plugin.content.tutorial.TutorialConstants.FLASH_QUEST_TAB
import plugin.content.tutorial.TutorialConstants.HINT_ARROW_POSITION
import plugin.content.tutorial.TutorialConstants.INTERFACE_QUEST
import plugin.content.tutorial.TutorialConstants.QUEST_NPC_ARROW_X
import plugin.content.tutorial.TutorialConstants.QUEST_NPC_ARROW_Y
import plugin.content.tutorial.TutorialConstants.SIDEBAR_QUEST
import plugin.content.tutorial.TutorialConstants.STAGE_CLICK_QUEST_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_DESCEND_LADDER
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_QUEST_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_QUEST_GUIDE_AGAIN
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Handles first-click interaction and dialogues with the Tutorial Island Quest Guide.
 */
@SubscribesTo(NpcFirstClickEvent::class)
class QuestGuidePlugin : EventSubscriber<NpcFirstClickEvent> {
    override fun test(event: NpcFirstClickEvent): Boolean = event.npc == StaticNpcList.QUEST_GUIDE

    override fun subscribe(context: EventContext, player: Player, event: NpcFirstClickEvent) {
        player.talkingNpc = event.npc
        when (TutorialConstants.getStage(player)) {
            STAGE_OPEN_QUEST_TAB -> startQuestIntro(player, event.npc)
            STAGE_TALK_QUEST_GUIDE_AGAIN -> explainQuestJournal(player, event.npc)
        }
    }

    private fun startQuestIntro(player: Player, npc: Int) {
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendNpcChat(
            npc,
            "Ah. Welcome, adventurer. I'm here to tell you all about",
            "quests. Let's start by opening the quest side panel."
        ).onAction {
            player.packetSender.closeAllWindows()
            TutorialConstants.setStage(player, STAGE_CLICK_QUEST_TAB)
            showTutorialChatbox(
                player,
                "Open the Quest Journal.",
                "",
                "Click on the flashing icon next to your inventory.",
                "",
                ""
            )
            player.packetSender.setSidebarInterface(SIDEBAR_QUEST, INTERFACE_QUEST)
            player.packetSender.flashSideBarIcon(FLASH_QUEST_TAB)
        }.execute()
    }

    private fun explainQuestJournal(player: Player, npc: Int) {
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendNpcChat(
            npc,
            "Now you have the journal open. I'll tell you a bit about",
            "it. At the moment all the quests shown in red which",
            "means you have not started them yet."
        ).sendNpcChat(
            npc,
            "When you start a quest it will change colour to yellow",
            "and to green when you've finished. This is so you can",
            "easily see what's complete, what's started, and what's left",
            "to begin."
        ).sendNpcChat(
            npc,
            "The start of quests are easy to find. Look out for the",
            "star icons on the minimap, just like the one you should",
            "see marking my house."
        ).sendNpcChat(
            npc,
            "The quests themselves can vary greatly from collecting",
            "beads to hunting down dragons. Generally quests are",
            "started by talking to a non-player character like me,",
            "and will involve a series of tasks."
        ).sendNpcChat(
            npc,
            "There's not a lot more I can tell you about questing.",
            "You have to experience the thrill of it yourself to fully",
            "understand. You may find some adventure in the caves",
            "under my house."
        ).onAction {
            player.packetSender.closeAllWindows()
            showTutorialChatbox(
                player,
                "",
                "It's time to enter some caves. Click on the ladder to go down to",
                "the next area.",
                "",
                "Moving on"
            )
            player.packetSender.createArrow(QUEST_NPC_ARROW_X, QUEST_NPC_ARROW_Y, player.h, HINT_ARROW_POSITION)
            TutorialConstants.setStage(player, STAGE_DESCEND_LADDER)
        }.execute()
    }
}
