package plugin.content.tutorial.npcs

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.NpcFirstClickEvent
import com.rs2.game.content.StaticNpcList
import com.rs2.game.players.Player
import com.rs2.game.players.PlayerAssistant
import com.rs2.util.Misc
import plugin.content.tutorial.TutorialConstants
import plugin.content.tutorial.TutorialConstants.DOOR_ARROW_HEIGHT
import plugin.content.tutorial.TutorialConstants.FLASH_PRAYER_TAB
import plugin.content.tutorial.TutorialConstants.HINT_ARROW_SOUTH
import plugin.content.tutorial.TutorialConstants.INTERFACE_PRAYER
import plugin.content.tutorial.TutorialConstants.MAGE_DOOR_X
import plugin.content.tutorial.TutorialConstants.MAGE_DOOR_Y
import plugin.content.tutorial.TutorialConstants.SIDEBAR_PRAYER
import plugin.content.tutorial.TutorialConstants.STAGE_EXIT_CHAPEL
import plugin.content.tutorial.TutorialConstants.STAGE_FINANCIAL_ADVISOR
import plugin.content.tutorial.TutorialConstants.STAGE_GO_TO_CHAPEL
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_PRAYER_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_PRAY_AT_ALTAR
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_BROTHER_BRACE_AGAIN
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Handles first-click interaction and dialogues with the Tutorial Island Brother Brace.
 */
@SubscribesTo(NpcFirstClickEvent::class)
class BrotherBracePlugin : EventSubscriber<NpcFirstClickEvent> {
    override fun test(event: NpcFirstClickEvent): Boolean = event.npc == StaticNpcList.BROTHER_BRACE

    override fun subscribe(context: EventContext, player: Player, event: NpcFirstClickEvent) {
        player.talkingNpc = event.npc
        when (TutorialConstants.getStage(player)) {
            STAGE_FINANCIAL_ADVISOR,
            STAGE_GO_TO_CHAPEL -> startPrayerIntro(player, event.npc)
            STAGE_OPEN_PRAYER_TAB,
            STAGE_PRAY_AT_ALTAR -> explainPrayerAndFriends(player, event.npc)
            STAGE_TALK_BROTHER_BRACE_AGAIN -> explainFriendsAndIgnore(player, event.npc)
        }
    }

    private fun startPrayerIntro(player: Player, npc: Int) {
        val name = Misc.capitalize(player.playerName)
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendPlayerChat(
            "Good day, brother, my name's $name."
        ).sendNpcChat(
            npc,
            "Hello, $name. I'm Brother Brace. I'm here to",
            "tell you all about Prayer."
        ).onAction {
            player.packetSender.closeAllWindows()
            showTutorialChatbox(
                player,
                "",
                "Click on the flashing icon to open the Prayer menu.",
                "",
                "",
                "Your Prayer menu"
            )
            player.packetSender.setSidebarInterface(SIDEBAR_PRAYER, INTERFACE_PRAYER)
            player.packetSender.flashSideBarIcon(FLASH_PRAYER_TAB)
            PlayerAssistant.removeHintIcon(player)
            TutorialConstants.setStage(player, STAGE_OPEN_PRAYER_TAB)
        }.execute()
    }

    companion object {
        fun explainPrayerAndFriends(player: Player, npc: Int) {
            val dialogue = player.dialogueFactory
            dialogue.clear()
            dialogue.sendNpcChat(
                npc,
                "This is your Prayer list. Prayers can help a lot in",
                "combat. Click on the prayer you wish to use to activate",
                "it and click it again to deactivate it."
            ).sendNpcChat(
                npc,
                "Active prayers will drain your Prayer Points which",
                "you can recharge by finding an altar or other holy spot",
                "and praying there."
            ).sendNpcChat(
                npc,
                "As you noticed, most enemies will drop bones when",
                "defeated. Burying bones by clicking them in your",
                "inventory will gain you Prayer experience."
            ).onAction {
                player.packetSender.closeAllWindows()
                PlayerAssistant.removeHintIcon(player)
                TutorialConstants.setStage(player, STAGE_PRAY_AT_ALTAR)
                showTutorialChatbox(
                    player,
                    "Click on the altar in the chapel to recharge your Prayer",
                    "points and learn about your friends list.",
                    "",
                    "",
                    "Prayer Altar"
                )
            }.execute()
        }
    }

    private fun explainFriendsAndIgnore(player: Player, npc: Int) {
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendNpcChat(
            npc,
            "Good. Now you have both menus open, I'll tell you a",
            "little about each. You can add people to either list by",
            "clicking the add button then typing their name into the",
            "box that appears."
        ).sendNpcChat(
            npc,
            "You remove people from the lists in the same way. If",
            "you add someone to your ignore list they will not be",
            "able to talk to you or send any form of message to",
            "you."
        ).sendNpcChat(
            npc,
            "Your friends list shows the online status of your",
            "friends. Friends in the red are offline, friends in green are",
            "online and on the same server and friends in yellow",
            "are online but on a different server."
        ).sendPlayerChat(
            "Are there rules on in-game behaviour?"
        ).sendNpcChat(
            npc,
            "Yes, you should read the rules of conduct on the",
            "website to make sure you do nothing to get yourself",
            "banned."
        ).sendNpcChat(
            npc,
            "But in general, always try to be courteous to other",
            "players - remember the people in the game are real",
            "people with real feelings."
        ).sendNpcChat(
            npc,
            "If you go 'round being abusive or causing trouble your",
            "character could end up being the one in trouble."
        ).sendPlayerChat(
            "Okay thanks. I'll bear that in mind."
        ).onAction {
            player.packetSender.closeAllWindows()
            showTutorialChatbox(
                player,
                "You're almost finished on tutorial island. Pass through the",
                "door to find the path leading to your final instructor.",
                "",
                "",
                "Your final instructor!"
            )
            PlayerAssistant.removeHintIcon(player)
            TutorialConstants.setStage(player, STAGE_EXIT_CHAPEL)
            player.packetSender.createArrow(MAGE_DOOR_X, MAGE_DOOR_Y, DOOR_ARROW_HEIGHT, HINT_ARROW_SOUTH)
        }.execute()
    }
}
