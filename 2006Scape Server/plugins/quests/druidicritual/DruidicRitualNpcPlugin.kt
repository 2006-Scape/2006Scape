package plugin.quests.druidicritual

import com.rs2.Constants
import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.NpcFirstClickEvent
import com.rs2.game.content.StaticItemList.ENCHANTED_BEAR
import com.rs2.game.content.StaticItemList.ENCHANTED_BEEF
import com.rs2.game.content.StaticItemList.ENCHANTED_CHICKEN
import com.rs2.game.content.StaticItemList.ENCHANTED_RAT
import com.rs2.game.content.StaticItemList.GUAM_LEAF
import com.rs2.game.content.StaticNpcList.KAQEMEEX
import com.rs2.game.content.StaticNpcList.SANFEW
import com.rs2.game.content.quests.QuestAssistant
import com.rs2.game.content.quests.QuestRewards
import com.rs2.game.players.Player
import plugin.quests.druidicritual.DruidicRitualConstants.PLUGIN_ID
import plugin.quests.druidicritual.DruidicRitualConstants.STAGE_COMPLETE
import plugin.quests.druidicritual.DruidicRitualConstants.STAGE_ENCHANT_MEATS
import plugin.quests.druidicritual.DruidicRitualConstants.STAGE_NOT_STARTED
import plugin.quests.druidicritual.DruidicRitualConstants.STAGE_RETURN_TO_KAQEMEEX
import plugin.quests.druidicritual.DruidicRitualConstants.STAGE_TALK_TO_SANFEW

@SubscribesTo(NpcFirstClickEvent::class)
class DruidicRitualNpcPlugin : EventSubscriber<NpcFirstClickEvent> {
    override fun test(event: NpcFirstClickEvent) = event.npc == KAQEMEEX || event.npc == SANFEW

    override fun subscribe(context: EventContext, player: Player, event: NpcFirstClickEvent) {
        player.talkingNpc = event.npc
        val stage = player.pluginData.getInt(PLUGIN_ID, QuestAssistant.STAGE_KEY, STAGE_NOT_STARTED)
        when (event.npc) {
            KAQEMEEX -> handleKaqemeex(player, stage)
            SANFEW -> handleSanfew(player, stage)
        }
    }

    private fun handleKaqemeex(player: Player, stage: Int) {
        val dialogue = player.dialogueFactory
        dialogue.clear()
        when (stage) {
            STAGE_NOT_STARTED -> {
                dialogue.sendPlayerChat("Hello there.")
                    .sendNpcChat(KAQEMEEX, "What brings you to our holy monument?")
                    .sendOption(
                        "Who are you?", {
                            dialogue.clear()
                            dialogue.sendPlayerChat("Who are you?")
                                .sendNpcChat(
                                    KAQEMEEX,
                                    "We are the druids of Guthix. We worship our god at",
                                    "our famous stone circles. You will find them located",
                                    "throughout these lands."
                                )
                        },
                        "I'm in search of a quest.", {
                            dialogue.clear()
                            dialogue.sendPlayerChat("I'm in search of a quest.")
                                .sendNpcChat(
                                    KAQEMEEX,
                                    "Hmm. I think I may have a worthwhile quest for you",
                                    "actually. I don't know if you are familiar with the",
                                    "stone circle south of Varrock or not, but..."
                                )
                                .sendNpcChat(
                                    KAQEMEEX,
                                    "That used to be OUR stone circle. Unfortunately, many",
                                    "many years ago, dark wizards cast a wicked spell upon",
                                    "it so that they could corrupt its power for their own",
                                    "evil ends."
                                )
                                .sendNpcChat(
                                    KAQEMEEX,
                                    "When they cursed the rocks for their rituals they made",
                                    "them useless to us and our magics. We require a brave",
                                    "adventurer to go on a quest for us to help purify the",
                                    "circle of Varrock."
                                )
                                .sendOption(
                                    "Ok, I will try and help.", {
                                        dialogue.clear()
                                        player.pluginData.putInt(PLUGIN_ID, QuestAssistant.STAGE_KEY, STAGE_TALK_TO_SANFEW)
                                        QuestAssistant.sendStages(player)
                                        dialogue.sendPlayerChat("Ok, I will try and help.")
                                            .sendNpcChat(
                                                KAQEMEEX,
                                                "Excellent. Go to the village south of this place and",
                                                "speak to my fellow druid, Sanfew, who is working on the",
                                                "purification ritual. He knows what is required to",
                                                "complete it."
                                            )
                                            .sendPlayerChat("Will do.")
                                    },
                                    "No, that doesn't sound very interesting.", {
                                        dialogue.clear()
                                        dialogue.sendPlayerChat("No, that doesn't sound very interesting.")
                                            .sendNpcChat(
                                                KAQEMEEX,
                                                "I will not try and change your mind adventurer.",
                                                "Some day when you have matured you may reconsider."
                                            )
                                    }
                                )
                        },
                        "Did you build this?", {
                            dialogue.clear()
                            dialogue.sendPlayerChat("Did you build this?")
                                .sendNpcChat(
                                    KAQEMEEX,
                                    "What, personally? No, of course I didn't. However, our",
                                    "forefathers did. The first druids of Guthix built many",
                                    "stone circles across these lands over eight hundred",
                                    "years ago."
                                )
                        }
                    ).execute()
            }
            STAGE_TALK_TO_SANFEW, STAGE_ENCHANT_MEATS -> {
                dialogue.sendNpcChat(
                    KAQEMEEX,
                    "Have you spoken to Sanfew yet? You can find him in the",
                    "village south of here."
                ).execute()
            }
            STAGE_RETURN_TO_KAQEMEEX -> {
                dialogue.sendNpcChat(
                    KAQEMEEX,
                    "I have word from Sanfew that you have been very",
                    "helpful in assisting him with his preparations for the",
                    "purification ritual."
                )
                    .sendNpcChat(
                        KAQEMEEX,
                        "As promised I will now teach you the ancient arts of",
                        "Herblore."
                    )
                    .sendNpcChat(
                        KAQEMEEX,
                        "Herblore is the skill of working with herbs and other",
                        "ingredients, to make useful potions and poison."
                    )
                    .sendNpcChat(
                        KAQEMEEX,
                        "First you will need a vial, which can be found or made",
                        "with the crafting skill."
                    )
                    .sendNpcChat(
                        KAQEMEEX,
                        "Then you must fill your vial with water by using it on a",
                        "fountain or sink. Then you must add the herb to the",
                        "vial of water."
                    )
                    .sendNpcChat(
                        KAQEMEEX,
                        "You must clean the herb before you can use it, however,",
                        "so that you can identify what kind of herb it is. You",
                        "will find many herbs around the world, or from monsters."
                    )
                    .sendNpcChat(
                        KAQEMEEX,
                        "Once you have added the herb to the vial of water, you",
                        "will have an unfinished potion. To finish it, you must",
                        "add another ingredient, which varies by potion."
                    )
                    .sendNpcChat(
                        KAQEMEEX,
                        "Good luck with your Herblore practices, adventurer!"
                    )
                    .onAction { completeQuest(player) }
                    .execute()
            }
            else -> {
                dialogue.sendPlayerChat("Hello there.")
                    .sendNpcChat(
                        KAQEMEEX,
                        "Hello again, my friend. I hope your studies in the",
                        "art of Herblore are going well!"
                    ).execute()
            }
        }
    }

    private fun handleSanfew(player: Player, stage: Int) {
        val dialogue = player.dialogueFactory
        dialogue.clear()
        when (stage) {
            STAGE_NOT_STARTED -> {
                dialogue.sendNpcChat(
                    SANFEW,
                    "What can I do for you young 'un? If you're looking for",
                    "a quest, you should speak to Kaqemeex at the stone",
                    "circle to the north."
                ).execute()
            }
            STAGE_TALK_TO_SANFEW -> {
                dialogue.sendNpcChat(SANFEW, "What can I do for you young 'un?")
                    .sendPlayerChat("I've been sent to assist you with the ritual to purify", "the Varrockian stone circle.")
                    .sendNpcChat(
                        SANFEW,
                        "Well, what I'm struggling with right now is the meats",
                        "needed for the potion to honour Guthix. I need the raw",
                        "meats of four different animals for it, but not just",
                        "any old meats will do."
                    )
                    .sendNpcChat(
                        SANFEW,
                        "Each meat has to be dipped individually into the",
                        "Cauldron of Thunder for it to work correctly."
                    )
                    .sendPlayerChat("Where can I find this cauldron?")
                    .sendNpcChat(
                        SANFEW,
                        "It is located somewhere in the mysterious underground",
                        "halls which are located somewhere in the woods just",
                        "South of here. They are very dangerous for the",
                        "unprepared, so be careful."
                    )
                    .sendNpcChat(
                        SANFEW,
                        "The meats I require are raw beef, raw rat meat, raw",
                        "bear meat, and raw chicken. Once you have dipped all",
                        "four into the cauldron, bring them back to me."
                    )
                    .onAction {
                        player.pluginData.putInt(PLUGIN_ID, QuestAssistant.STAGE_KEY, STAGE_ENCHANT_MEATS)
                        QuestAssistant.sendStages(player)
                        dialogue.clear()
                        player.packetSender.closeAllWindows()
                    }
                    .execute()
            }
            STAGE_ENCHANT_MEATS -> {
                val hasMeats = ENCHANTED_MEATS.all { player.itemAssistant.playerHasItem(it, 1) }
                if (hasMeats) {
                    dialogue.sendNpcChat(SANFEW, "Did you bring me the required ingredients for the", "potion?")
                        .sendPlayerChat("Yes, I have all four now!")
                        .sendNpcChat(
                            SANFEW,
                            "Well hand 'em over then lad!",
                            "Thank you very much adventurer. These will do nicely."
                        )
                        .sendNpcChat(
                            SANFEW,
                            "Now go and talk to Kaqemeex and he will introduce you",
                            "to the wonderful world of Herblore and potion making!"
                        )
                        .onAction {
                            if (ENCHANTED_MEATS.all { player.itemAssistant.playerHasItem(it, 1) }) {
                                ENCHANTED_MEATS.forEach { player.itemAssistant.deleteItem(it, 1) }
                                player.pluginData.putInt(PLUGIN_ID, QuestAssistant.STAGE_KEY, STAGE_RETURN_TO_KAQEMEEX)
                                QuestAssistant.sendStages(player)
                            }
                            dialogue.clear()
                            player.packetSender.closeAllWindows()
                        }
                        .execute()
                } else {
                    dialogue.sendNpcChat(
                        SANFEW,
                        "Have you dipped the raw beef, raw rat meat, raw bear",
                        "meat, and raw chicken in the Cauldron of Thunder yet?"
                    )
                        .sendPlayerChat("Not yet, I'm still working on it.")
                        .execute()
                }
            }
            STAGE_RETURN_TO_KAQEMEEX -> {
                dialogue.sendNpcChat(
                    SANFEW,
                    "Go and talk to Kaqemeex at the stone circle to the",
                    "north and he will teach you Herblore."
                ).execute()
            }
            else -> {
                dialogue.sendNpcChat(
                    SANFEW,
                    "Hello again, adventurer. Thank you once more for",
                    "helping us with the purification ritual!"
                ).execute()
            }
        }
    }

    private fun completeQuest(player: Player) {
        player.dialogueFactory.clear()
        player.pluginData.putInt(PLUGIN_ID, QuestAssistant.STAGE_KEY, STAGE_COMPLETE)
        player.questPoints += 4
        player.playerAssistant.addSkillXP(250.0, Constants.HERBLORE)
        QuestRewards.questReward(
            player,
            "Druidic Ritual",
            "4 Quest Points",
            "250 Herblore XP",
            "Access to Herblore skill",
            "",
            "",
            "",
            GUAM_LEAF
        )
    }

    private companion object {
        val ENCHANTED_MEATS = listOf(ENCHANTED_BEEF, ENCHANTED_RAT, ENCHANTED_BEAR, ENCHANTED_CHICKEN)
    }
}
