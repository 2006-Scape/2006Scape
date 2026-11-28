package plugin.quests.cooksassistant

import com.rs2.Constants
import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.NpcFirstClickEvent
import com.rs2.game.content.quests.QuestAssistant
import com.rs2.game.content.quests.QuestRewards
import com.rs2.game.players.Player
import com.rs2.game.content.StaticItemList.BUCKET_OF_MILK
import com.rs2.game.content.StaticItemList.COINS_995
import com.rs2.game.content.StaticItemList.EGG
import com.rs2.game.content.StaticItemList.POT_OF_FLOUR
import com.rs2.game.content.StaticNpcList.COOK

@SubscribesTo(NpcFirstClickEvent::class)
class CooksAssistantNpcPlugin : EventSubscriber<NpcFirstClickEvent> {
    override fun test(event: NpcFirstClickEvent) = event.npc == COOK

    override fun subscribe(context: EventContext, player: Player, event: NpcFirstClickEvent) {
        player.talkingNpc = event.npc
        when (player.pluginData.getInt("quests.cooksassistant", "stage", 0)) {
            0 -> startQuest(player, event.npc)
            1 -> checkIngredients(player, event.npc)
            2 -> finishQuestDialogue(player, event.npc)
            3 -> {
                val dialogue = player.dialogueFactory
                dialogue.clear()
                dialogue.sendNpcChat(event.npc, "Thanks for helping me out friend!").execute()
            }
        }
    }

    private fun startQuest(player: Player, npc: Int) {
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendNpcChat(npc, "What am I to do?")
            .sendOption(
                "What's wrong?", {
                    dialogue.clear()
                    dialogue.sendPlayerChat("What's wrong?").sendNpcChat(npc,
                        "Oh dear, oh dear, oh dear, I'm in a terrible terrible", "mess! It's the Duke's birthday today, and I should be", "making him a lovely big birthday cake!")
                        .sendNpcChat(npc, "I've forgotten to buy the ingredients. I'll never get", "them in time now. He'll sack me! What will I do? I have", "four children and a goat to look after. Would you help", "me? Please?")
                        .sendOption("I'm always happy to help a cook in distress.", { acceptQuest(player, npc) },
                            "I can't right now, Maybe later.", { declineQuest(dialogue, npc) })
                },
                "Can you cook me a cake?", {
                    dialogue.clear()
                    dialogue.sendNpcChat(npc, "Does it look like I have the time?")
                },
                "You don't look very happy.", {
                    dialogue.clear()
                    dialogue.sendPlayerChat("You don't look so happy.")
                        .sendNpcChat(npc, "Oh dear, oh dear, oh dear, I'm in a terrible terrible", "mess! It's the Duke's birthday today, and I should be", "making him a lovely big birthday cake!")
                        .sendNpcChat(npc, "I've forgotten to buy the ingredients. I'll never get", "them in time now. He'll sack me! What will I do? I have", "four children and a goat to look after. Would you help", "me? Please?")
                        .sendOption("I'm always happy to help a cook in distress.", { acceptQuest(player, npc) },
                            "I can't right now, Maybe later.", { declineQuest(dialogue, npc) })
                },
                "Nice hat.", {
                    dialogue.clear()
                    dialogue.sendNpcChat(npc, "I don't have time for your jibber-jabber!")
                }
            ).execute()
    }

    private fun acceptQuest(player: Player, npc: Int) {
        val dialogue = player.dialogueFactory
        dialogue.clear()
        player.pluginData.putInt("quests.cooksassistant", "stage", 1)
        QuestAssistant.sendStages(player)
        dialogue.sendPlayerChat("Yes, I'll help you.")
            .sendNpcChat(npc, "Oh thank you, thank you. I need milk, an egg, and", "flour. I'd be very grateful if you can get them for me.")
            .sendPlayerChat("So where do I find these ingredients then?")
            .sendNpcChat(npc, "You can find flour in any of the shops here.",
                "You can find eggs by killing chickens.", "You can find milk by using a bucket on a cow")
    }

    private fun declineQuest(dialogue: com.rs2.game.dialogues.factory.DialogueFactory, npc: Int) {
        dialogue.clear()
        dialogue.sendPlayerChat("I can't right now, Maybe later.")
            .sendNpcChat(npc, "Oh please! Hurry then!")
    }

    private fun checkIngredients(player: Player, npc: Int) {
        val dialogue = player.dialogueFactory
        dialogue.clear()
        if (player.itemAssistant.playerHasItem(EGG, 1) && player.itemAssistant.playerHasItem(BUCKET_OF_MILK, 1) && player.itemAssistant.playerHasItem(POT_OF_FLOUR, 1)) {
            dialogue.sendPlayerChat("Here's all the items!")
                .onAction {
                    player.itemAssistant.deleteItem(EGG, 1)
                    player.itemAssistant.deleteItem(BUCKET_OF_MILK, 1)
                    player.itemAssistant.deleteItem(POT_OF_FLOUR, 1)
                    player.pluginData.putInt("quests.cooksassistant", "stage", 2)
                    showCompletionDialogue(player, npc)
                }
                .execute()
        } else {
            dialogue.sendPlayerChat("I don't have all the items yet.")
                .sendNpcChat(npc, "Oh please! Hurry then!").execute()
        }
    }

    private fun finishQuestDialogue(player: Player, npc: Int) {
        showCompletionDialogue(player, npc, showThanks = false)
    }

    private fun showCompletionDialogue(player: Player, npc: Int, showThanks: Boolean = true) {
        val dialogue = player.dialogueFactory
        dialogue.clear()
        if (showThanks) {
            dialogue.sendNpcChat(npc, "You brought me everything I need! I'm saved!", "Thank you!")
        }
        dialogue.sendPlayerChat("So do I get to go to the Duke's Party?")
            .sendNpcChat(npc, "I'm afraid not, only the big cheeses get to dine with the", "Duke.")
            .sendPlayerChat("Well, maybe one day I'll be important enough to sit on", "the Duke's table")
            .sendNpcChat(npc, "Maybe, but I won't be holding my breath.")
            .onAction { reward(player) }
            .execute()
    }

    private fun reward(player: Player) {
        player.pluginData.putInt("quests.cooksassistant", "stage", 3)
        QuestRewards.questReward(player, "Cook's Assistant", "1 Quest Point", "500 Coins", "300 Cooking XP", "", "", "", 326)
        player.itemAssistant.addOrDropItem(COINS_995, 500)
        player.playerAssistant.addSkillXP(300.0, Constants.COOKING)
        player.questPoints++
        QuestAssistant.sendStages(player)
    }
}
