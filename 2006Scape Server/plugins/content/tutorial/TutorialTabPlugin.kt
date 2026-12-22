package plugin.content.tutorial

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.TabClickEvent
import com.rs2.game.content.StaticNpcList
import com.rs2.game.players.Player
import org.apollo.cache.def.ItemDefinition
import plugin.content.tutorial.npcs.BrotherBracePlugin
import plugin.content.tutorial.TutorialConstants.CHEF_EXIT_ARROW_X
import plugin.content.tutorial.TutorialConstants.CHEF_EXIT_ARROW_Y
import plugin.content.tutorial.TutorialConstants.DOOR_ARROW_HEIGHT
import plugin.content.tutorial.TutorialConstants.FLASH_IGNORE_TAB
import plugin.content.tutorial.TutorialConstants.HEADICON_MAGIC_INDEX
import plugin.content.tutorial.TutorialConstants.HEADICON_PRAYER_INDEX
import plugin.content.tutorial.TutorialConstants.HINT_ARROW_POSITION
import plugin.content.tutorial.TutorialConstants.HINT_ARROW_EAST
import plugin.content.tutorial.TutorialConstants.HINT_ARROW_WEST
import plugin.content.tutorial.TutorialConstants.INTERFACE_IGNORE_LIST
import plugin.content.tutorial.TutorialConstants.RAT_GATE_ARROW_X
import plugin.content.tutorial.TutorialConstants.RAT_GATE_ARROW_Y
import plugin.content.tutorial.TutorialConstants.SIDEBAR_IGNORE
import plugin.content.tutorial.TutorialConstants.STAGE_ATTACK_RAT_MELEE
import plugin.content.tutorial.TutorialConstants.STAGE_CHOP_TREE
import plugin.content.tutorial.TutorialConstants.STAGE_CLICK_QUEST_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_EQUIP_DAGGER
import plugin.content.tutorial.TutorialConstants.STAGE_LEAVE_CHEF_HOUSE
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_BACKPACK
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_COMBAT_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_EMOTES_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_FRIENDS_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_IGNORE_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_MAGIC_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_MUSIC_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_PRAYER_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_SKILLS_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_WORN_EQUIPMENT
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_WRENCH
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_WRENCH_DONE
import plugin.content.tutorial.TutorialConstants.STAGE_PERFORM_EMOTE
import plugin.content.tutorial.TutorialConstants.STAGE_SURVIVAL_EXPERT_COOK
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_BROTHER_BRACE_AGAIN
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_MAGIC_INSTRUCTOR
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_QUEST_GUIDE_AGAIN
import plugin.content.tutorial.TutorialConstants.SURVIVAL_EXPERT_NPC_INDEX
import plugin.content.tutorial.TutorialConstants.TAB_CLICK_PACKET_LENGTH
import plugin.content.tutorial.TutorialConstants.TREE_ARROW_HEIGHT
import plugin.content.tutorial.TutorialConstants.TREE_ARROW_X
import plugin.content.tutorial.TutorialConstants.TREE_ARROW_Y
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Handles all Tutorial Island sidebar tab-click prompts and stage advances.
 */
@SubscribesTo(TabClickEvent::class)
class TutorialTabPlugin : EventSubscriber<TabClickEvent> {
    override fun test(event: TabClickEvent): Boolean = event.length == TAB_CLICK_PACKET_LENGTH

    override fun subscribe(context: EventContext, player: Player, event: TabClickEvent) {
        if (!TutorialConstants.inTutorial(player)) return
        when (TutorialConstants.getStage(player)) {
            STAGE_OPEN_WRENCH -> {
                showTutorialChatbox(
                    player,
                    "On the side panel you can now see a variety of options from",
                    "changing your graphic settings and audio and music volume",
                    "to selecting whether your player should accept help from",
                    "other players. Don't worry about these too much for now.",
                    "@blu@Player controls"
                )
                TutorialConstants.setStage(player, STAGE_OPEN_WRENCH_DONE)
            }
            STAGE_OPEN_BACKPACK -> {
                showTutorialChatbox(
                    player,
                    "You can click on the backpack icon at any time to view the",
                    "items that you currently have in your inventory. You will see",
                    "that you now have an axe in your inventory. Use this to get",
                    "some logs by clicking on one of the trees in the area.",
                    "Cut down a tree"
                )
                TutorialConstants.setStage(player, STAGE_CHOP_TREE)
                player.packetSender.createArrow(TREE_ARROW_X, TREE_ARROW_Y, TREE_ARROW_HEIGHT, HINT_ARROW_WEST)
            }
            STAGE_OPEN_SKILLS_TAB -> {
                showTutorialChatbox(
                    player,
                    "Here you will see how good your skills are. As you move your",
                    "mouse over any of the icons in this panel, the small yellow",
                    "popup box will show you the exact amount of experience you",
                    "have and how much is needed to get to the next level.",
                    "Your skill stats"
                )
                TutorialConstants.setStage(player, STAGE_SURVIVAL_EXPERT_COOK)
                player.packetSender.createArrowToNpc(StaticNpcList.SURVIVAL_EXPERT, SURVIVAL_EXPERT_NPC_INDEX)
            }
            STAGE_OPEN_MUSIC_TAB -> {
                showTutorialChatbox(
                    player,
                    "From this interface you can control the music that is played.",
                    "As you explore the world, more of the tunes will become",
                    "unlocked. Once you've examined this menu use the next door",
                    "to continue. If you need a recap, talk to the Master Chef.",
                    "The music player"
                )
                player.packetSender.createArrow(CHEF_EXIT_ARROW_X, CHEF_EXIT_ARROW_Y, DOOR_ARROW_HEIGHT, HINT_ARROW_EAST)
                TutorialConstants.setStage(player, STAGE_LEAVE_CHEF_HOUSE)
            }
            STAGE_OPEN_EMOTES_TAB -> {
                showTutorialChatbox(
                    player,
                    "For those situations where words don't quite describe how you",
                    "feel, try an emote. Go ahead, try one out! You might notice",
                    "that some of the emotes are grey and cannot be used now.",
                    "As you progress further into the game you'll gain more.",
                    "Emotes"
                )
                TutorialConstants.setStage(player, STAGE_PERFORM_EMOTE)
            }
            STAGE_CLICK_QUEST_TAB -> {
                showTutorialChatbox(
                    player,
                    "",
                    "This is your Quest Journal, a list of all the quests in the game.",
                    "Talk to the Quest Guide again for an explanation.",
                    "",
                    "Your Quest Journal"
                )
                TutorialConstants.setStage(player, STAGE_TALK_QUEST_GUIDE_AGAIN)
            }
            STAGE_OPEN_WORN_EQUIPMENT -> {
                showTutorialChatbox(
                    player,
                    "You can see what items you are wearing in the worn inventory",
                    "to the left of the screen with their combined statistics on the",
                    "right. Let's add something. Left click your dagger to 'wield' it.",
                    "",
                    "Worn interface"
                )
                TutorialConstants.setStage(player, STAGE_EQUIP_DAGGER)
            }
            STAGE_OPEN_COMBAT_TAB -> {
                TutorialConstants.setStage(player, STAGE_ATTACK_RAT_MELEE)
                TutorialConstants.showStageChatbox(player, STAGE_ATTACK_RAT_MELEE)
                val weaponId = player.playerEquipment[player.playerWeapon]
                player.itemAssistant.sendWeapon(weaponId, ItemDefinition.lookup(weaponId)?.name ?: "Unarmed")
                player.packetSender.createArrow(RAT_GATE_ARROW_X, RAT_GATE_ARROW_Y, DOOR_ARROW_HEIGHT, HINT_ARROW_WEST)
            }
            STAGE_OPEN_PRAYER_TAB -> {
                player.talkingNpc = StaticNpcList.BROTHER_BRACE
                BrotherBracePlugin.explainPrayerAndFriends(player, StaticNpcList.BROTHER_BRACE)
            }
            STAGE_OPEN_FRIENDS_TAB -> {
                showTutorialChatbox(
                    player,
                    "This will be explained by Brother Brace shortly, but first click",
                    "on the other flashing face to the right of your screen.",
                    "",
                    "",
                    "This is your friends list"
                )
                player.packetSender.setSidebarInterface(SIDEBAR_IGNORE, INTERFACE_IGNORE_LIST)
                player.packetSender.flashSideBarIcon(FLASH_IGNORE_TAB)
                TutorialConstants.setStage(player, STAGE_OPEN_IGNORE_TAB)
            }
            STAGE_OPEN_IGNORE_TAB -> {
                showTutorialChatbox(
                    player,
                    "The two lists - friends and ignore - can be very helpful for",
                    "keeping track of when your friends are online or for blocking",
                    "messages from people you simply don't like. Speak with",
                    "Brother Brace and he will tell you more.",
                    "This is your ignore list"
                )
                TutorialConstants.setStage(player, STAGE_TALK_BROTHER_BRACE_AGAIN)
                player.packetSender.createArrowToNpc(StaticNpcList.BROTHER_BRACE, HEADICON_PRAYER_INDEX)
            }
            STAGE_OPEN_MAGIC_TAB -> {
                TutorialConstants.setStage(player, STAGE_TALK_MAGIC_INSTRUCTOR)
                showTutorialChatbox(
                    player,
                    "",
                    "This is your Magic interface. All your spells can be found",
                    "here. Speak to the Magic Instructor to learn how to cast them.",
                    "",
                    "Your Magic menu"
                )
                player.packetSender.createArrowToNpc(StaticNpcList.MAGIC_INSTRUCTOR, HEADICON_MAGIC_INDEX)
            }
        }
    }
}
