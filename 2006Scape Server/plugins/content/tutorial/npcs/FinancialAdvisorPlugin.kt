package plugin.content.tutorial.npcs

import com.rs2.Constants
import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.NpcFirstClickEvent
import com.rs2.game.content.StaticNpcList
import com.rs2.game.players.Player
import plugin.content.tutorial.TutorialConstants
import plugin.content.tutorial.TutorialConstants.DOOR_ARROW_HEIGHT
import plugin.content.tutorial.TutorialConstants.FINANCIAL_DOOR_X
import plugin.content.tutorial.TutorialConstants.FINANCIAL_DOOR_Y
import plugin.content.tutorial.TutorialConstants.HINT_ARROW_EAST
import plugin.content.tutorial.TutorialConstants.STAGE_FINANCIAL_ADVISOR
import plugin.content.tutorial.TutorialConstants.STAGE_EXIT_FINANCIAL
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Handles first-click interaction and dialogues with the Tutorial Island Financial Advisor.
 */
@SubscribesTo(NpcFirstClickEvent::class)
class FinancialAdvisorPlugin : EventSubscriber<NpcFirstClickEvent> {
    override fun test(event: NpcFirstClickEvent): Boolean = event.npc == StaticNpcList.FINANCIAL_ADVISOR

    override fun subscribe(context: EventContext, player: Player, event: NpcFirstClickEvent) {
        val stage = TutorialConstants.getStage(player)
        if (stage != STAGE_FINANCIAL_ADVISOR) {
            return
        }
        player.talkingNpc = event.npc
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendPlayerChat(
            "Hello. Who are you?"
        ).sendNpcChat(
            event.npc,
            "I'm the Financial Advisor. I'm here to tell people how to",
            "make money."
        ).sendPlayerChat(
            "Okay. How can I make money then?"
        ).sendNpcChat(
            event.npc,
            "How you can make money? Quite."
        ).sendNpcChat(
            event.npc,
            "Well there are three basic ways of making money here:",
            "combat, quests, and trading. I will talk you through each",
            "of them very quickly."
        ).sendNpcChat(
            event.npc,
            "Let's start with combat as it is probably still fresh in",
            "your mind. Many enemies, both human and monster,",
            "will drop items when they die."
        ).sendNpcChat(
            event.npc,
            "Now, the next way to earn money quickly is by quests.",
            "Many people on ${Constants.SERVER_NAME} have things they need",
            "doing, which they will reward you for."
        ).sendNpcChat(
            event.npc,
            "By getting a high level in skills such as Cooking, Mining,",
            "Smithing or Fishing, you can create or catch your own",
            "items and sell them for pure profit."
        ).sendNpcChat(
            event.npc,
            "Well that about covers it. Come back if you'd like to go",
            "over this again."
        ).onAction {
            player.packetSender.closeAllWindows()
            TutorialConstants.setStage(player, STAGE_EXIT_FINANCIAL)
            showTutorialChatbox(
                player,
                "",
                "Continue through the next door.",
                "",
                "",
                ""
            )
            player.packetSender.createArrow(FINANCIAL_DOOR_X, FINANCIAL_DOOR_Y, DOOR_ARROW_HEIGHT, HINT_ARROW_EAST)
        }.execute()
    }
}
