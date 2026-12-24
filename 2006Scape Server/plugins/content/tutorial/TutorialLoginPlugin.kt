package plugin.content.tutorial

import com.rs2.Constants
import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.PlayerLoginEvent
import com.rs2.game.content.StaticNpcList
import com.rs2.game.items.impl.LightSources
import com.rs2.game.players.Player
import com.rs2.game.players.PlayerAssistant
import org.apollo.cache.def.ItemDefinition
import plugin.content.tutorial.TutorialConstants.ANVIL_ARROW_HEIGHT
import plugin.content.tutorial.TutorialConstants.ANVIL_ARROW_X
import plugin.content.tutorial.TutorialConstants.ANVIL_ARROW_Y
import plugin.content.tutorial.TutorialConstants.AUTO_RETALIATE_ON
import plugin.content.tutorial.TutorialConstants.BANK_ARROW_HEIGHT
import plugin.content.tutorial.TutorialConstants.BANK_BOOTH_ARROW_X
import plugin.content.tutorial.TutorialConstants.BANK_BOOTH_ARROW_Y
import plugin.content.tutorial.TutorialConstants.BANK_DOOR_X
import plugin.content.tutorial.TutorialConstants.BANK_DOOR_Y
import plugin.content.tutorial.TutorialConstants.BANK_LADDER_ARROW_X
import plugin.content.tutorial.TutorialConstants.BANK_LADDER_ARROW_Y
import plugin.content.tutorial.TutorialConstants.CHEF_EXIT_ARROW_X
import plugin.content.tutorial.TutorialConstants.CHEF_EXIT_ARROW_Y
import plugin.content.tutorial.TutorialConstants.CHEF_ENTER_ARROW_X
import plugin.content.tutorial.TutorialConstants.CHEF_ENTER_ARROW_Y
import plugin.content.tutorial.TutorialConstants.CHEF_ENTER_DOOR_X
import plugin.content.tutorial.TutorialConstants.CHEF_ENTER_DOOR_Y
import plugin.content.tutorial.TutorialConstants.COMBAT_GATE_ARROW_X
import plugin.content.tutorial.TutorialConstants.COMBAT_GATE_ARROW_Y
import plugin.content.tutorial.TutorialConstants.COPPER_ROCK_ARROW_X
import plugin.content.tutorial.TutorialConstants.COPPER_ROCK_ARROW_Y
import plugin.content.tutorial.TutorialConstants.DOOR_ARROW_HEIGHT
import plugin.content.tutorial.TutorialConstants.FINANCIAL_DOOR_X
import plugin.content.tutorial.TutorialConstants.FINANCIAL_DOOR_Y
import plugin.content.tutorial.TutorialConstants.FISHING_SPOT_ARROW_X
import plugin.content.tutorial.TutorialConstants.FISHING_SPOT_ARROW_Y
import plugin.content.tutorial.TutorialConstants.FLASH_BACKPACK_TAB
import plugin.content.tutorial.TutorialConstants.FLASH_COMBAT_TAB
import plugin.content.tutorial.TutorialConstants.FLASH_EMOTES_TAB
import plugin.content.tutorial.TutorialConstants.FLASH_EQUIPMENT_TAB
import plugin.content.tutorial.TutorialConstants.FLASH_FRIENDS_TAB
import plugin.content.tutorial.TutorialConstants.FLASH_IGNORE_TAB
import plugin.content.tutorial.TutorialConstants.FLASH_MAGIC_TAB
import plugin.content.tutorial.TutorialConstants.FLASH_MUSIC_TAB
import plugin.content.tutorial.TutorialConstants.FLASH_PRAYER_TAB
import plugin.content.tutorial.TutorialConstants.FLASH_QUEST_TAB
import plugin.content.tutorial.TutorialConstants.FLASH_SKILLS_TAB
import plugin.content.tutorial.TutorialConstants.FLASH_WRENCH_TAB
import plugin.content.tutorial.TutorialConstants.FURNACE_ARROW_HEIGHT
import plugin.content.tutorial.TutorialConstants.FURNACE_ARROW_X
import plugin.content.tutorial.TutorialConstants.FURNACE_ARROW_Y
import plugin.content.tutorial.TutorialConstants.GROUND_HEIGHT
import plugin.content.tutorial.TutorialConstants.GUIDE_DOOR_ARROW_X
import plugin.content.tutorial.TutorialConstants.GUIDE_DOOR_ARROW_Y
import plugin.content.tutorial.TutorialConstants.GUIDE_NPC_INDEX
import plugin.content.tutorial.TutorialConstants.HEADICON_CHEF_INDEX
import plugin.content.tutorial.TutorialConstants.HEADICON_CHICKEN_INDEX
import plugin.content.tutorial.TutorialConstants.HEADICON_COMBAT_INDEX
import plugin.content.tutorial.TutorialConstants.HEADICON_FINANCIAL_INDEX
import plugin.content.tutorial.TutorialConstants.HEADICON_MAGIC_INDEX
import plugin.content.tutorial.TutorialConstants.HEADICON_MINING_INDEX
import plugin.content.tutorial.TutorialConstants.HEADICON_PRAYER_INDEX
import plugin.content.tutorial.TutorialConstants.HEADICON_QUEST_INDEX
import plugin.content.tutorial.TutorialConstants.HEADICON_RAT_INDEX
import plugin.content.tutorial.TutorialConstants.HINT_ARROW_EAST
import plugin.content.tutorial.TutorialConstants.HINT_ARROW_POSITION
import plugin.content.tutorial.TutorialConstants.HINT_ARROW_SOUTH
import plugin.content.tutorial.TutorialConstants.HINT_ARROW_WEST
import plugin.content.tutorial.TutorialConstants.INTERFACE_BACKPACK
import plugin.content.tutorial.TutorialConstants.INTERFACE_CHARACTER_DESIGN
import plugin.content.tutorial.TutorialConstants.INTERFACE_EMOTES
import plugin.content.tutorial.TutorialConstants.INTERFACE_EQUIPMENT
import plugin.content.tutorial.TutorialConstants.INTERFACE_FRIENDS
import plugin.content.tutorial.TutorialConstants.INTERFACE_IGNORE_LIST
import plugin.content.tutorial.TutorialConstants.INTERFACE_MAGIC
import plugin.content.tutorial.TutorialConstants.INTERFACE_MUSIC
import plugin.content.tutorial.TutorialConstants.INTERFACE_NONE
import plugin.content.tutorial.TutorialConstants.INTERFACE_PRAYER
import plugin.content.tutorial.TutorialConstants.INTERFACE_QUEST
import plugin.content.tutorial.TutorialConstants.INTERFACE_SKILLS
import plugin.content.tutorial.TutorialConstants.INTERFACE_WRENCH
import plugin.content.tutorial.TutorialConstants.LUMBRIDGE_SPAWN_X
import plugin.content.tutorial.TutorialConstants.LUMBRIDGE_SPAWN_Y
import plugin.content.tutorial.TutorialConstants.MAGE_DOOR_X
import plugin.content.tutorial.TutorialConstants.MAGE_DOOR_Y
import plugin.content.tutorial.TutorialConstants.MINING_ROCK_ARROW_X
import plugin.content.tutorial.TutorialConstants.MINING_ROCK_ARROW_Y
import plugin.content.tutorial.TutorialConstants.QUEST_DOOR_ARROW_X
import plugin.content.tutorial.TutorialConstants.QUEST_DOOR_ARROW_Y
import plugin.content.tutorial.TutorialConstants.QUEST_NPC_ARROW_X
import plugin.content.tutorial.TutorialConstants.QUEST_NPC_ARROW_Y
import plugin.content.tutorial.TutorialConstants.RANGE_ARROW_HEIGHT
import plugin.content.tutorial.TutorialConstants.RANGE_ARROW_X
import plugin.content.tutorial.TutorialConstants.RANGE_ARROW_Y
import plugin.content.tutorial.TutorialConstants.RAT_GATE_ARROW_X
import plugin.content.tutorial.TutorialConstants.RAT_GATE_ARROW_Y
import plugin.content.tutorial.TutorialConstants.RAT_GATE_X
import plugin.content.tutorial.TutorialConstants.SIDEBAR_BACKPACK
import plugin.content.tutorial.TutorialConstants.SIDEBAR_EMOTES
import plugin.content.tutorial.TutorialConstants.SIDEBAR_EQUIPMENT
import plugin.content.tutorial.TutorialConstants.SIDEBAR_FRIENDS
import plugin.content.tutorial.TutorialConstants.SIDEBAR_IGNORE
import plugin.content.tutorial.TutorialConstants.SIDEBAR_MAGIC
import plugin.content.tutorial.TutorialConstants.SIDEBAR_MUSIC
import plugin.content.tutorial.TutorialConstants.SIDEBAR_PRAYER
import plugin.content.tutorial.TutorialConstants.SIDEBAR_QUEST
import plugin.content.tutorial.TutorialConstants.SIDEBAR_SKILLS
import plugin.content.tutorial.TutorialConstants.SIDEBAR_WRENCH
import plugin.content.tutorial.TutorialConstants.STAGE_APPEARANCE
import plugin.content.tutorial.TutorialConstants.STAGE_ATTACK_RAT_MELEE
import plugin.content.tutorial.TutorialConstants.STAGE_ATTACK_RAT_RANGED
import plugin.content.tutorial.TutorialConstants.STAGE_BAKE_BREAD
import plugin.content.tutorial.TutorialConstants.STAGE_CAST_WIND_STRIKE
import plugin.content.tutorial.TutorialConstants.STAGE_CHOP_TREE
import plugin.content.tutorial.TutorialConstants.STAGE_CLICK_QUEST_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_CLIMB_BANK_LADDER
import plugin.content.tutorial.TutorialConstants.STAGE_COMPLETE
import plugin.content.tutorial.TutorialConstants.STAGE_COOK_SHRIMP
import plugin.content.tutorial.TutorialConstants.STAGE_DESCEND_LADDER
import plugin.content.tutorial.TutorialConstants.STAGE_EQUIP_DAGGER
import plugin.content.tutorial.TutorialConstants.STAGE_EQUIP_SWORD_SHIELD
import plugin.content.tutorial.TutorialConstants.STAGE_FINANCIAL_ADVISOR
import plugin.content.tutorial.TutorialConstants.STAGE_FIND_MASTER_CHEF
import plugin.content.tutorial.TutorialConstants.STAGE_FISH_SHRIMP
import plugin.content.tutorial.TutorialConstants.STAGE_EXIT_CHAPEL
import plugin.content.tutorial.TutorialConstants.STAGE_EXIT_FINANCIAL
import plugin.content.tutorial.TutorialConstants.STAGE_GO_TO_CHAPEL
import plugin.content.tutorial.TutorialConstants.STAGE_GO_TO_MAGIC_INSTRUCTOR
import plugin.content.tutorial.TutorialConstants.STAGE_LEAVE_BANK_FOR_FINANCIAL
import plugin.content.tutorial.TutorialConstants.STAGE_LEAVE_CHEF_HOUSE
import plugin.content.tutorial.TutorialConstants.STAGE_LEAVE_GUIDE_HOUSE
import plugin.content.tutorial.TutorialConstants.STAGE_LEAVE_SURVIVAL_AREA
import plugin.content.tutorial.TutorialConstants.STAGE_LIGHT_FIRE
import plugin.content.tutorial.TutorialConstants.STAGE_MAKE_DOUGH
import plugin.content.tutorial.TutorialConstants.STAGE_MEET_MINING_INSTRUCTOR
import plugin.content.tutorial.TutorialConstants.STAGE_MINE_COPPER
import plugin.content.tutorial.TutorialConstants.STAGE_MINE_TIN
import plugin.content.tutorial.TutorialConstants.STAGE_MINE_TIN_AFTER_COPPER
import plugin.content.tutorial.TutorialConstants.STAGE_MOVING_AROUND
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_BACKPACK
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_COMBAT_GATE
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_COMBAT_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_EMOTES_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_FRIENDS_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_IGNORE_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_MAGIC_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_MUSIC_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_PRAYER_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_QUEST_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_SKILLS_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_WORN_EQUIPMENT
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_WRENCH
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_WRENCH_DONE
import plugin.content.tutorial.TutorialConstants.STAGE_PERFORM_EMOTE
import plugin.content.tutorial.TutorialConstants.STAGE_PROSPECT_COPPER
import plugin.content.tutorial.TutorialConstants.STAGE_PROSPECT_TIN
import plugin.content.tutorial.TutorialConstants.STAGE_PROSPECT_TIN_AFTER_COPPER
import plugin.content.tutorial.TutorialConstants.STAGE_RAT_MELEE_KILLED
import plugin.content.tutorial.TutorialConstants.STAGE_RUN_TO_QUEST_GUIDE
import plugin.content.tutorial.TutorialConstants.STAGE_SMELT_BRONZE
import plugin.content.tutorial.TutorialConstants.STAGE_SMITH_DAGGER
import plugin.content.tutorial.TutorialConstants.STAGE_START
import plugin.content.tutorial.TutorialConstants.STAGE_SURVIVAL_EXPERT_COOK
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_BROTHER_BRACE_AGAIN
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_COMBAT_INSTRUCTOR
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_COMBAT_SWORD_SHIELD
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_MAGIC_FINISH
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_MAGIC_INSTRUCTOR
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_MINING_AFTER_PROSPECT
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_MINING_AFTER_SMELT
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_QUEST_GUIDE_AGAIN
import plugin.content.tutorial.TutorialConstants.STAGE_TURN_RUN_ON
import plugin.content.tutorial.TutorialConstants.STAGE_USE_BANK_BOOTH
import plugin.content.tutorial.TutorialConstants.SURVIVAL_EXPERT_NPC_INDEX
import plugin.content.tutorial.TutorialConstants.SURVIVAL_GATE_ARROW_X
import plugin.content.tutorial.TutorialConstants.SURVIVAL_GATE_ARROW_Y
import plugin.content.tutorial.TutorialConstants.TREE_ARROW_HEIGHT
import plugin.content.tutorial.TutorialConstants.TREE_ARROW_X
import plugin.content.tutorial.TutorialConstants.TREE_ARROW_Y
import plugin.content.tutorial.TutorialConstants.TUTORIAL_SPAWN_X
import plugin.content.tutorial.TutorialConstants.TUTORIAL_SPAWN_Y
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Handles Tutorial Island initialization, resume sidebar restoration, and disabled-tutorial bypass on login.
 */
@SubscribesTo(PlayerLoginEvent::class)
class TutorialLoginPlugin : EventSubscriber<PlayerLoginEvent> {
    override fun subscribe(context: EventContext, player: Player, event: PlayerLoginEvent) {
        val stage = TutorialConstants.getStage(player)
        TutorialConstants.syncTutorialVarps(player, stage)

        if (stage > STAGE_APPEARANCE && stage < STAGE_COMPLETE && Constants.TUTORIAL_ISLAND) {
            player.canWalkTutorial = true
            restoreSidebarsForStage(player, stage)
            restoreHintForStage(player, stage)
            restoreChatboxForStage(player, stage)
            return
        }

        if (stage != STAGE_APPEARANCE) {
            return
        }

        if (Constants.TUTORIAL_ISLAND) {
            player.itemAssistant.deleteAllItems()
            player.playerAssistant.hideAllSideBars()
            player.playerAssistant.movePlayer(TUTORIAL_SPAWN_X, TUTORIAL_SPAWN_Y, GROUND_HEIGHT)
            TutorialConstants.setStage(player, STAGE_APPEARANCE)
            player.isRunning2 = false
            player.autoRet = AUTO_RETALIATE_ON
            player.playerAssistant.sendAutoRetalitate()
            LightSources.saveBrightness(player)
            player.canWalkTutorial = true
            player.canChangeAppearance = true
            player.packetSender.showInterface(INTERFACE_CHARACTER_DESIGN)
            player.packetSender.createArrowToNpc(StaticNpcList.RUNESCAPE_GUIDE, GUIDE_NPC_INDEX)
            TutorialConstants.showStageChatbox(player, STAGE_START)
        } else {
            TutorialConstants.setStage(player, STAGE_COMPLETE)
            player.canWalkTutorial = true
            player.playerAssistant.sendSidebars()
            PlayerAssistant.removeHintIcon(player)
            player.packetSender.walkableInterface(INTERFACE_NONE)
            player.packetSender.chatbox(INTERFACE_NONE)
            player.itemAssistant.deleteAllItems()
            player.itemAssistant.clearBank()
            player.playerAssistant.addStarter()
            player.playerAssistant.movePlayer(LUMBRIDGE_SPAWN_X, LUMBRIDGE_SPAWN_Y, GROUND_HEIGHT)
            player.packetSender.sendMessage("Welcome to @blu@${Constants.SERVER_NAME} World: ${Constants.WORLD}@bla@ - we are currently in Server Stage v@blu@${Constants.TEST_VERSION}@bla@.")
            player.packetSender.sendMessage("@red@Did you know?@bla@ We're open source and pull requests are welcome!")
            player.packetSender.sendMessage("Source code: github.com/2006-Scape/2006Scape")
            player.packetSender.sendMessage("Discord: https://discord.gg/hZ6VfWG")
            player.isRunning2 = false
            player.autoRet = AUTO_RETALIATE_ON
            player.playerAssistant.sendAutoRetalitate()
            LightSources.saveBrightness(player)
            if (!player.hasBankpin) {
                player.packetSender.sendMessage("You do not, have a bank pin it is highly recommended you set one.")
            }
            TutorialConstants.completeTutorialToLumbridge(player)
        }
    }

    private fun restoreSidebarsForStage(player: Player, stage: Int) {
        player.playerAssistant.hideAllSideBars()
        if (stage >= STAGE_OPEN_WRENCH) {
            player.packetSender.setSidebarInterface(SIDEBAR_WRENCH, INTERFACE_WRENCH)
        }
        if (stage >= STAGE_OPEN_BACKPACK) {
            player.packetSender.setSidebarInterface(SIDEBAR_BACKPACK, INTERFACE_BACKPACK)
        }
        if (stage >= STAGE_OPEN_SKILLS_TAB) {
            player.packetSender.setSidebarInterface(SIDEBAR_SKILLS, INTERFACE_SKILLS)
        }
        if (stage >= STAGE_OPEN_MUSIC_TAB) {
            player.packetSender.setSidebarInterface(SIDEBAR_MUSIC, INTERFACE_MUSIC)
        }
        if (stage >= STAGE_OPEN_EMOTES_TAB) {
            player.packetSender.setSidebarInterface(SIDEBAR_EMOTES, INTERFACE_EMOTES)
        }
        if (stage >= STAGE_CLICK_QUEST_TAB) {
            player.packetSender.setSidebarInterface(SIDEBAR_QUEST, INTERFACE_QUEST)
        }
        if (stage >= STAGE_OPEN_WORN_EQUIPMENT) {
            player.packetSender.setSidebarInterface(SIDEBAR_EQUIPMENT, INTERFACE_EQUIPMENT)
        }
        if (stage >= STAGE_OPEN_COMBAT_TAB) {
            val weaponId = player.playerEquipment[player.playerWeapon]
            player.itemAssistant.sendWeapon(weaponId, ItemDefinition.lookup(weaponId)?.name ?: "Unarmed")
        }
        if (stage >= STAGE_OPEN_PRAYER_TAB) {
            player.packetSender.setSidebarInterface(SIDEBAR_PRAYER, INTERFACE_PRAYER)
        }
        if (stage >= STAGE_OPEN_FRIENDS_TAB) {
            player.packetSender.setSidebarInterface(SIDEBAR_FRIENDS, INTERFACE_FRIENDS)
        }
        if (stage >= STAGE_OPEN_IGNORE_TAB) {
            player.packetSender.setSidebarInterface(SIDEBAR_IGNORE, INTERFACE_IGNORE_LIST)
        }
        if (stage >= STAGE_OPEN_MAGIC_TAB) {
            player.packetSender.setSidebarInterface(SIDEBAR_MAGIC, INTERFACE_MAGIC)
        }
    }

    companion object {
        fun restoreChatboxForStage(player: Player, stage: Int) {
            if (stage == STAGE_ATTACK_RAT_MELEE && player.absX < RAT_GATE_X) {
                TutorialConstants.showTutorialChatbox(
                    player,
                    "",
                    "To attack the rat, right click it and select the attack option. You",
                    "will then walk over to it and start hitting it.",
                    "",
                    "Attacking"
                )
            } else {
                TutorialConstants.showStageChatbox(player, stage)
            }
        }

        fun restoreHintForStage(player: Player, stage: Int) {
        when (stage) {
            STAGE_START -> player.packetSender.createArrowToNpc(StaticNpcList.RUNESCAPE_GUIDE, GUIDE_NPC_INDEX)
            STAGE_OPEN_WRENCH -> player.packetSender.flashSideBarIcon(FLASH_WRENCH_TAB)
            STAGE_OPEN_WRENCH_DONE -> player.packetSender.createArrowToNpc(StaticNpcList.RUNESCAPE_GUIDE, GUIDE_NPC_INDEX)
            STAGE_LEAVE_GUIDE_HOUSE -> player.packetSender.createArrow(GUIDE_DOOR_ARROW_X, GUIDE_DOOR_ARROW_Y, DOOR_ARROW_HEIGHT, HINT_ARROW_EAST)
            STAGE_MOVING_AROUND -> player.packetSender.createArrowToNpc(StaticNpcList.SURVIVAL_EXPERT, SURVIVAL_EXPERT_NPC_INDEX)
            STAGE_OPEN_BACKPACK -> player.packetSender.flashSideBarIcon(FLASH_BACKPACK_TAB)
            STAGE_CHOP_TREE -> player.packetSender.createArrow(TREE_ARROW_X, TREE_ARROW_Y, TREE_ARROW_HEIGHT, HINT_ARROW_WEST)
            STAGE_OPEN_SKILLS_TAB -> player.packetSender.flashSideBarIcon(FLASH_SKILLS_TAB)
            STAGE_SURVIVAL_EXPERT_COOK -> player.packetSender.createArrowToNpc(StaticNpcList.SURVIVAL_EXPERT, SURVIVAL_EXPERT_NPC_INDEX)
            STAGE_FISH_SHRIMP,
            STAGE_COOK_SHRIMP -> player.packetSender.createArrow(FISHING_SPOT_ARROW_X, FISHING_SPOT_ARROW_Y, player.h, HINT_ARROW_POSITION)
            STAGE_LEAVE_SURVIVAL_AREA -> player.packetSender.createArrow(SURVIVAL_GATE_ARROW_X, SURVIVAL_GATE_ARROW_Y, DOOR_ARROW_HEIGHT, HINT_ARROW_EAST)
            STAGE_FIND_MASTER_CHEF -> player.packetSender.createArrow(CHEF_ENTER_DOOR_X, CHEF_ENTER_DOOR_Y, DOOR_ARROW_HEIGHT, HINT_ARROW_WEST)
            STAGE_BAKE_BREAD -> player.packetSender.createArrow(RANGE_ARROW_X, RANGE_ARROW_Y, RANGE_ARROW_HEIGHT, HINT_ARROW_POSITION)
            STAGE_OPEN_MUSIC_TAB -> player.packetSender.flashSideBarIcon(FLASH_MUSIC_TAB)
            STAGE_LEAVE_CHEF_HOUSE -> player.packetSender.createArrow(CHEF_EXIT_ARROW_X, CHEF_EXIT_ARROW_Y, DOOR_ARROW_HEIGHT, HINT_ARROW_EAST)
            STAGE_OPEN_EMOTES_TAB -> player.packetSender.flashSideBarIcon(FLASH_EMOTES_TAB)
            STAGE_TURN_RUN_ON -> player.packetSender.flashSideBarIcon(FLASH_EMOTES_TAB)
            STAGE_RUN_TO_QUEST_GUIDE -> player.packetSender.createArrow(QUEST_DOOR_ARROW_X, QUEST_DOOR_ARROW_Y, DOOR_ARROW_HEIGHT, HINT_ARROW_SOUTH)
            STAGE_OPEN_QUEST_TAB -> player.packetSender.createArrowToNpc(StaticNpcList.QUEST_GUIDE, HEADICON_QUEST_INDEX)
            STAGE_CLICK_QUEST_TAB -> player.packetSender.flashSideBarIcon(FLASH_QUEST_TAB)
            STAGE_TALK_QUEST_GUIDE_AGAIN -> player.packetSender.createArrowToNpc(StaticNpcList.QUEST_GUIDE, HEADICON_QUEST_INDEX)
            STAGE_DESCEND_LADDER -> player.packetSender.createArrow(QUEST_NPC_ARROW_X, QUEST_NPC_ARROW_Y, player.h, HINT_ARROW_POSITION)
            STAGE_MEET_MINING_INSTRUCTOR -> player.packetSender.createArrowToNpc(StaticNpcList.MINING_INSTRUCTOR, HEADICON_MINING_INDEX)
            STAGE_PROSPECT_TIN -> player.packetSender.createArrow(MINING_ROCK_ARROW_X, MINING_ROCK_ARROW_Y, player.h, HINT_ARROW_POSITION)
            STAGE_PROSPECT_COPPER -> player.packetSender.createArrow(COPPER_ROCK_ARROW_X, COPPER_ROCK_ARROW_Y, player.h, HINT_ARROW_POSITION)
            STAGE_PROSPECT_TIN_AFTER_COPPER -> player.packetSender.createArrow(MINING_ROCK_ARROW_X, MINING_ROCK_ARROW_Y, player.h, HINT_ARROW_POSITION)
            STAGE_TALK_MINING_AFTER_PROSPECT -> player.packetSender.createArrowToNpc(StaticNpcList.MINING_INSTRUCTOR, HEADICON_MINING_INDEX)
            STAGE_MINE_TIN -> player.packetSender.createArrow(MINING_ROCK_ARROW_X, MINING_ROCK_ARROW_Y, player.h, HINT_ARROW_POSITION)
            STAGE_MINE_COPPER -> player.packetSender.createArrow(COPPER_ROCK_ARROW_X, COPPER_ROCK_ARROW_Y, player.h, HINT_ARROW_POSITION)
            STAGE_MINE_TIN_AFTER_COPPER -> player.packetSender.createArrow(MINING_ROCK_ARROW_X, MINING_ROCK_ARROW_Y, player.h, HINT_ARROW_POSITION)
            STAGE_SMELT_BRONZE -> player.packetSender.createArrow(FURNACE_ARROW_X, FURNACE_ARROW_Y, FURNACE_ARROW_HEIGHT, HINT_ARROW_POSITION)
            STAGE_TALK_MINING_AFTER_SMELT -> player.packetSender.createArrowToNpc(StaticNpcList.MINING_INSTRUCTOR, HEADICON_MINING_INDEX)
            STAGE_SMITH_DAGGER -> player.packetSender.createArrow(ANVIL_ARROW_X, ANVIL_ARROW_Y, ANVIL_ARROW_HEIGHT, HINT_ARROW_POSITION)
            STAGE_OPEN_COMBAT_GATE -> player.packetSender.createArrow(COMBAT_GATE_ARROW_X, COMBAT_GATE_ARROW_Y, DOOR_ARROW_HEIGHT, HINT_ARROW_EAST)
            STAGE_TALK_COMBAT_INSTRUCTOR,
            STAGE_TALK_COMBAT_SWORD_SHIELD -> player.packetSender.createArrowToNpc(StaticNpcList.COMBAT_INSTRUCTOR, HEADICON_COMBAT_INDEX)
            STAGE_OPEN_WORN_EQUIPMENT -> player.packetSender.flashSideBarIcon(FLASH_EQUIPMENT_TAB)
            STAGE_OPEN_COMBAT_TAB -> player.packetSender.flashSideBarIcon(FLASH_COMBAT_TAB)
            STAGE_ATTACK_RAT_MELEE -> if (player.absX < RAT_GATE_X) {
                player.packetSender.createArrowToNpc(StaticNpcList.GIANT_RAT, HEADICON_RAT_INDEX)
            } else {
                player.packetSender.createArrow(RAT_GATE_ARROW_X, RAT_GATE_ARROW_Y, DOOR_ARROW_HEIGHT, HINT_ARROW_WEST)
            }
            STAGE_RAT_MELEE_KILLED -> player.packetSender.createArrowToNpc(StaticNpcList.COMBAT_INSTRUCTOR, HEADICON_COMBAT_INDEX)
            STAGE_ATTACK_RAT_RANGED -> player.packetSender.createArrowToNpc(StaticNpcList.GIANT_RAT, HEADICON_RAT_INDEX)
            STAGE_CLIMB_BANK_LADDER -> player.packetSender.createArrow(BANK_LADDER_ARROW_X, BANK_LADDER_ARROW_Y, BANK_ARROW_HEIGHT, HINT_ARROW_POSITION)
            STAGE_USE_BANK_BOOTH -> player.packetSender.createArrow(BANK_BOOTH_ARROW_X, BANK_BOOTH_ARROW_Y, BANK_ARROW_HEIGHT, HINT_ARROW_POSITION)
            STAGE_LEAVE_BANK_FOR_FINANCIAL -> player.packetSender.createArrow(BANK_DOOR_X, BANK_DOOR_Y, DOOR_ARROW_HEIGHT, HINT_ARROW_EAST)
            STAGE_FINANCIAL_ADVISOR -> player.packetSender.createArrowToNpc(StaticNpcList.FINANCIAL_ADVISOR, HEADICON_FINANCIAL_INDEX)
            STAGE_EXIT_FINANCIAL -> player.packetSender.createArrow(FINANCIAL_DOOR_X, FINANCIAL_DOOR_Y, DOOR_ARROW_HEIGHT, HINT_ARROW_EAST)
            STAGE_GO_TO_CHAPEL -> player.packetSender.createArrowToNpc(StaticNpcList.BROTHER_BRACE, HEADICON_PRAYER_INDEX)
            STAGE_OPEN_PRAYER_TAB -> player.packetSender.flashSideBarIcon(FLASH_PRAYER_TAB)
            STAGE_OPEN_FRIENDS_TAB -> player.packetSender.flashSideBarIcon(FLASH_FRIENDS_TAB)
            STAGE_OPEN_IGNORE_TAB -> player.packetSender.flashSideBarIcon(FLASH_IGNORE_TAB)
            STAGE_TALK_BROTHER_BRACE_AGAIN -> player.packetSender.createArrowToNpc(StaticNpcList.BROTHER_BRACE, HEADICON_PRAYER_INDEX)
            STAGE_EXIT_CHAPEL -> player.packetSender.createArrow(MAGE_DOOR_X, MAGE_DOOR_Y, DOOR_ARROW_HEIGHT, HINT_ARROW_SOUTH)
            STAGE_GO_TO_MAGIC_INSTRUCTOR -> player.packetSender.createArrowToNpc(StaticNpcList.MAGIC_INSTRUCTOR, HEADICON_MAGIC_INDEX)
            STAGE_OPEN_MAGIC_TAB -> player.packetSender.flashSideBarIcon(FLASH_MAGIC_TAB)
            STAGE_TALK_MAGIC_INSTRUCTOR -> player.packetSender.createArrowToNpc(StaticNpcList.MAGIC_INSTRUCTOR, HEADICON_MAGIC_INDEX)
            STAGE_CAST_WIND_STRIKE -> player.packetSender.createArrowToNpc(StaticNpcList.CHICKEN_1401, HEADICON_CHICKEN_INDEX)
            STAGE_TALK_MAGIC_FINISH -> player.packetSender.createArrowToNpc(StaticNpcList.MAGIC_INSTRUCTOR, HEADICON_MAGIC_INDEX)
        }
    }

    }
}
