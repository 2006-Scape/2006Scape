package plugin.content.tutorial.npcs

import com.rs2.Constants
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
import plugin.content.tutorial.TutorialConstants.FLASH_MAGIC_TAB
import plugin.content.tutorial.TutorialConstants.GROUND_HEIGHT
import plugin.content.tutorial.TutorialConstants.HEADICON_CHICKEN_INDEX
import plugin.content.tutorial.TutorialConstants.INTERFACE_MAGIC
import plugin.content.tutorial.TutorialConstants.ITEM_CHAT_ZOOM_LARGE
import plugin.content.tutorial.TutorialConstants.LUMBRIDGE_SPAWN_X
import plugin.content.tutorial.TutorialConstants.LUMBRIDGE_SPAWN_Y
import plugin.content.tutorial.TutorialConstants.SIDEBAR_MAGIC
import plugin.content.tutorial.TutorialConstants.STAGE_CAST_WIND_STRIKE
import plugin.content.tutorial.TutorialConstants.STAGE_GO_TO_MAGIC_INSTRUCTOR
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_MAGIC_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_MAGIC_FINISH
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_MAGIC_INSTRUCTOR
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Handles first-click interaction and dialogues with the Tutorial Island Magic Instructor.
 */
@SubscribesTo(NpcFirstClickEvent::class)
class MagicInstructorPlugin : EventSubscriber<NpcFirstClickEvent> {
    override fun test(event: NpcFirstClickEvent): Boolean = event.npc == StaticNpcList.MAGIC_INSTRUCTOR

    override fun subscribe(context: EventContext, player: Player, event: NpcFirstClickEvent) {
        player.talkingNpc = event.npc
        when (TutorialConstants.getStage(player)) {
            STAGE_GO_TO_MAGIC_INSTRUCTOR -> startMagicIntro(player, event.npc)
            STAGE_TALK_MAGIC_INSTRUCTOR -> giveRunesAndInstruct(player, event.npc)
            STAGE_CAST_WIND_STRIKE -> reclaimRunes(player, event.npc)
            STAGE_TALK_MAGIC_FINISH -> promptMainlandOption(player, event.npc)
        }
    }

    private fun startMagicIntro(player: Player, npc: Int) {
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendPlayerChat("Hello.")
            .sendNpcChat(
                npc,
                "Good day, newcomer. My name is Terrova. I'm here",
                "to tell you about Magic. Let's start by opening your",
                "spell list."
            ).onAction {
                player.packetSender.closeAllWindows()
                showTutorialChatbox(
                    player,
                    "",
                    "Open up the Magic menu by clicking on the flashing icon next",
                    "to the Prayer button you just learned about.",
                    "",
                    "Open up your final menu"
                )
                player.packetSender.setSidebarInterface(SIDEBAR_MAGIC, INTERFACE_MAGIC)
                player.packetSender.flashSideBarIcon(FLASH_MAGIC_TAB)
                PlayerAssistant.removeHintIcon(player)
                TutorialConstants.setStage(player, STAGE_OPEN_MAGIC_TAB)
            }.execute()
    }

    private fun giveRunesAndInstruct(player: Player, npc: Int) {
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendNpcChat(
            npc,
            "Good. This is a list of your spells. Currently you can",
            "only cast one offensive spell called Wind Strike. Let's",
            "try it out on one of those chickens."
        ).onAction {
            val needsAir = !player.itemAssistant.playerHasItem(StaticItemList.AIR_RUNE)
            val needsMind = !player.itemAssistant.playerHasItem(StaticItemList.MIND_RUNE)
            if (needsAir || needsMind) {
                player.dialogueHandler.sendItemChat(
                    StaticItemList.AIR_RUNE,
                    ITEM_CHAT_ZOOM_LARGE,
                    "",
                    "Terrova gives you five @blu@air runes@bla@ and @blu@five mind runes!"
                )
                if (needsMind) {
                    player.itemAssistant.addOrDropItem(StaticItemList.MIND_RUNE, RUNE_COUNT)
                }
                if (needsAir) {
                    player.itemAssistant.addOrDropItem(StaticItemList.AIR_RUNE, RUNE_COUNT)
                }
                player.nextChat = DIALOGUE_NEXT_NONE
                player.dialogueHandler.chatboxText(
                    "Now you have runes you should see the Wind Strike icon at the",
                    "top left corner of the Magic interface. Walk over to the caged",
                    "chickens, click the Wind Strike icon and then select one of",
                    "the chickens to cast it on. It may take several tries.",
                    "Cast Wind Strike at a chicken."
                )
            } else {
                player.packetSender.closeAllWindows()
                showTutorialChatbox(
                    player,
                    "Now you have runes you should see the Wind Strike icon at the",
                    "top left corner of the Magic interface. Walk over to the caged",
                    "chickens, click the Wind Strike icon and then select one of",
                    "the chickens to cast it on. It may take several tries.",
                    "Cast Wind Strike at a chicken."
                )
            }
            player.packetSender.createArrowToNpc(StaticNpcList.CHICKEN_1401, HEADICON_CHICKEN_INDEX)
            TutorialConstants.setStage(player, STAGE_CAST_WIND_STRIKE)
        }.executeNoClose()
    }

    private fun reclaimRunes(player: Player, npc: Int) {
        val needsAir = !player.itemAssistant.playerHasItem(StaticItemList.AIR_RUNE)
        val needsMind = !player.itemAssistant.playerHasItem(StaticItemList.MIND_RUNE)
        if (!needsAir && !needsMind) {
            val dialogue = player.dialogueFactory
            dialogue.clear()
            dialogue.sendNpcChat(
                npc,
                "You already have enough runes to cast Wind Strike!",
                "Try casting it on one of the chickens."
            ).execute()
            return
        }
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendNpcChat(
            npc,
            "Here are some more runes so you can cast Wind Strike."
        ).onAction {
            if (needsMind) {
                player.itemAssistant.addOrDropItem(StaticItemList.MIND_RUNE, RUNE_COUNT)
            }
            if (needsAir) {
                player.itemAssistant.addOrDropItem(StaticItemList.AIR_RUNE, RUNE_COUNT)
            }
            player.dialogueHandler.sendItemChat(
                StaticItemList.AIR_RUNE,
                ITEM_CHAT_ZOOM_LARGE,
                "",
                "Terrova gives you five @blu@air runes@bla@ and @blu@five mind runes!"
            )
            player.nextChat = DIALOGUE_NEXT_NONE
        }.executeNoClose()
    }

    private fun promptMainlandOption(player: Player, npc: Int) {
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendNpcChat(
            npc,
            "Well you're all finished here now. I'll give you a",
            "reasonable number of runes when you leave."
        ).sendOptionWithHeader(
            "Do you want to go to the mainland?",
            "Yes.",
            { finishMainlandBriefing(player, npc) },
            "No.",
            {
                dialogue.clear()
                player.packetSender.closeAllWindows()
            }
        ).execute()
    }

    private fun finishMainlandBriefing(player: Player, npc: Int) {
        TutorialConstants.setStage(player, STAGE_TALK_MAGIC_FINISH)
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendNpcChat(
            npc,
            "When you get to the mainland you will find yourself in",
            "the town of Lumbridge. If you want some ideas on",
            "where to go next talk to my friend the Lumbridge",
            "Guide. You can't miss him; he's holding a big staff with"
        ).sendNpcChat(
            npc,
            "a question mark on the end. He also has a white beard",
            "and carries a rucksack full of scrolls. There are also",
            "many tutors willing to teach you about the many skills",
            "you could learn."
        ).sendNpcChat(
            npc,
            "If all else fails, visit the ${Constants.SERVER_NAME} website for a whole",
            "chestload of information on quests, skills, and minigames",
            "as well as a very good starter's guide."
        ).onAction {
            player.packetSender.closeAllWindows()
            PlayerAssistant.removeHintIcon(player)
            player.itemAssistant.deleteAllItems()
            player.itemAssistant.clearBank()
            player.playerAssistant.addStarter()
            player.itemAssistant.addItemToBank(StaticItemList.COINS, STARTER_BANK_COINS)
            player.playerAssistant.sendSidebars()
            player.playerAssistant.movePlayer(LUMBRIDGE_SPAWN_X, LUMBRIDGE_SPAWN_Y, GROUND_HEIGHT)
            TutorialConstants.completeTutorialToLumbridge(player)
        }
    }

    private companion object {
        const val RUNE_COUNT = 5
        const val STARTER_BANK_COINS = 25
    }
}
