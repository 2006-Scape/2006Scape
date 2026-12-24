package plugin.content.tutorial.npcs

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.NpcFirstClickEvent
import com.rs2.game.content.StaticItemList
import com.rs2.game.content.StaticNpcList
import com.rs2.game.players.Player
import com.rs2.game.players.PlayerAssistant
import com.rs2.util.Misc
import plugin.content.tutorial.TutorialConstants
import plugin.content.tutorial.TutorialConstants.DIALOGUE_NEXT_NONE
import plugin.content.tutorial.TutorialConstants.FLASH_EQUIPMENT_TAB
import plugin.content.tutorial.TutorialConstants.HEADICON_RAT_INDEX
import plugin.content.tutorial.TutorialConstants.INTERFACE_EQUIPMENT
import plugin.content.tutorial.TutorialConstants.ITEM_CHAT_ZOOM_LARGE
import plugin.content.tutorial.TutorialConstants.SIDEBAR_EQUIPMENT
import plugin.content.tutorial.TutorialConstants.STAGE_ATTACK_RAT_RANGED
import plugin.content.tutorial.TutorialConstants.STAGE_EQUIP_SWORD_SHIELD
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_COMBAT_GATE
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_WORN_EQUIPMENT
import plugin.content.tutorial.TutorialConstants.STAGE_RAT_MELEE_KILLED
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_COMBAT_INSTRUCTOR
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_COMBAT_SWORD_SHIELD
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Handles first-click interaction and dialogues with the Tutorial Island Combat Instructor.
 */
@SubscribesTo(NpcFirstClickEvent::class)
class CombatInstructorPlugin : EventSubscriber<NpcFirstClickEvent> {
    override fun test(event: NpcFirstClickEvent): Boolean = event.npc == StaticNpcList.COMBAT_INSTRUCTOR

    override fun subscribe(context: EventContext, player: Player, event: NpcFirstClickEvent) {
        player.talkingNpc = event.npc
        val stage = TutorialConstants.getStage(player)
        val hasShield = player.itemAssistant.playerHasItem(StaticItemList.WOODEN_SHIELD)
        val hasSword = player.itemAssistant.playerHasItem(StaticItemList.BRONZE_SWORD)

        when {
            stage == STAGE_OPEN_COMBAT_GATE || stage == STAGE_TALK_COMBAT_INSTRUCTOR -> startCombatLesson(player, event.npc)
            stage == STAGE_TALK_COMBAT_SWORD_SHIELD -> giveSwordAndShield(player, event.npc)
            stage == STAGE_EQUIP_SWORD_SHIELD && hasShield && hasSword -> {
                player.packetSender.sendMessage("I already gave you a sword and shield.")
                player.nextChat = DIALOGUE_NEXT_NONE
                player.dialogueHandler.chatboxText(
                    "In your worn inventory panel, right click on the dagger and",
                    "select the remove option from the drop down list. After you've",
                    "unequipped the dagger, wield the sword and shield. As you",
                    "pass the mouse over an item you will see its name.",
                    "Unequipping items"
                )
                PlayerAssistant.removeHintIcon(player)
            }
            stage == STAGE_RAT_MELEE_KILLED -> giveBowAndArrows(player, event.npc)
        }
    }

    private fun startCombatLesson(player: Player, npc: Int) {
        val name = Misc.capitalize(player.playerName)
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendPlayerChat(
            "Hi! My name is $name."
        ).sendNpcChat(
            npc,
            "Do I look like I care? To me you're just another",
            "newcomer who thinks they're ready to fight."
        ).sendNpcChat(
            npc,
            "I am Vannaka, the greatest swordsman alive."
        ).sendNpcChat(
            npc,
            "Let's get started by teaching you to wield a weapon"
        ).onAction {
            player.packetSender.closeAllWindows()
            showTutorialChatbox(
                player,
                "",
                "You now have access to a new interface. Click on the flashing",
                "icon of a man the one to the right of your backpack icon.",
                "",
                "Wielding weapons"
            )
            player.packetSender.setSidebarInterface(SIDEBAR_EQUIPMENT, INTERFACE_EQUIPMENT)
            player.packetSender.flashSideBarIcon(FLASH_EQUIPMENT_TAB)
            PlayerAssistant.removeHintIcon(player)
            TutorialConstants.setStage(player, STAGE_OPEN_WORN_EQUIPMENT)
        }.execute()
    }

    private fun giveSwordAndShield(player: Player, npc: Int) {
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendNpcChat(
            npc,
            "Very good, but that little butter knife isn't going to",
            "protect you much. Here, take these."
        ).onAction {
            player.dialogueHandler.sendItemChat(
                StaticItemList.WOODEN_SHIELD,
                ITEM_CHAT_ZOOM_LARGE,
                "",
                "The Combat Guide gives you a @blu@bronze sword@bla@ and a",
                "@blu@wooden shield!"
            )
            player.itemAssistant.addOrDropItem(StaticItemList.WOODEN_SHIELD, SINGLE_ITEM)
            player.itemAssistant.addOrDropItem(StaticItemList.BRONZE_SWORD, SINGLE_ITEM)
            player.nextChat = DIALOGUE_NEXT_NONE
            player.dialogueHandler.chatboxText(
                "In your worn inventory panel, right click on the dagger and",
                "select the remove option from the drop down list. After you've",
                "unequipped the dagger, wield the sword and shield. As you",
                "pass the mouse over an item you will see its name.",
                "Unequipping items"
            )
            PlayerAssistant.removeHintIcon(player)
            TutorialConstants.setStage(player, STAGE_EQUIP_SWORD_SHIELD)
        }.executeNoClose()
    }

    private fun giveBowAndArrows(player: Player, npc: Int) {
        val name = Misc.capitalize(player.playerName)
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendPlayerChat(
            "I did it! I killed a giant rat!"
        ).sendNpcChat(
            npc,
            "I saw, $name. You seem better at this than I",
            "thought. Now that you have grasped basic swordplay",
            "let's move on."
        ).sendNpcChat(
            npc,
            "Let's try some ranged attacking, with this you can kill",
            "foes from a distance. Also, foes unable to reach you are",
            "as good as dead. You'll be able to attack the rats",
            "without entering the pit."
        ).onAction {
            player.dialogueHandler.sendItemChat(
                StaticItemList.SHORTBOW,
                ITEM_CHAT_ZOOM_LARGE,
                "",
                "The Combat Guide gives you some @blu@bronze arrows@bla@ and",
                "a @blu@shortbow!"
            )
            player.itemAssistant.addOrDropItem(StaticItemList.SHORTBOW, SINGLE_ITEM)
            player.itemAssistant.addOrDropItem(StaticItemList.BRONZE_ARROW, ARROW_COUNT)
            player.nextChat = DIALOGUE_NEXT_NONE
            player.dialogueHandler.chatboxText(
                "Now you have a bow and some arrows. Before you can use",
                "them you'll need to equip them. Remember: to attack, right",
                "click on the monster and select attack.",
                "",
                "Rat ranging"
            )
            player.ratdied2 = true
            TutorialConstants.setStage(player, STAGE_ATTACK_RAT_RANGED)
            player.packetSender.createArrowToNpc(StaticNpcList.GIANT_RAT, HEADICON_RAT_INDEX)
        }.executeNoClose()
    }

    private companion object {
        const val SINGLE_ITEM = 1
        const val ARROW_COUNT = 50
    }
}
