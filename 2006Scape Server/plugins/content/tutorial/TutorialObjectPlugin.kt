package plugin.content.tutorial

import com.rs2.Constants
import com.rs2.event.CycleEvent
import com.rs2.event.CycleEventContainer
import com.rs2.event.CycleEventHandler
import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ObjectFirstClickEvent
import com.rs2.game.content.StaticItemList
import com.rs2.game.content.StaticNpcList
import com.rs2.game.content.StaticObjectList
import com.rs2.game.content.music.sound.SoundList
import com.rs2.game.globalworldobjects.PassDoor
import com.rs2.game.objects.impl.UseOther
import com.rs2.game.players.Player
import com.rs2.game.players.PlayerAssistant
import com.rs2.game.players.Position
import com.rs2.world.clip.Region
import plugin.content.tutorial.TutorialConstants.ANIM_CLIMB_LADDER
import plugin.content.tutorial.TutorialConstants.ANIM_COOK_RANGE
import plugin.content.tutorial.TutorialConstants.ANIM_PRAY
import plugin.content.tutorial.TutorialConstants.BANK_ARROW_HEIGHT
import plugin.content.tutorial.TutorialConstants.BANK_BOOTH_ARROW_X
import plugin.content.tutorial.TutorialConstants.BANK_BOOTH_ARROW_Y
import plugin.content.tutorial.TutorialConstants.BANK_DOOR_ARROW_X
import plugin.content.tutorial.TutorialConstants.BANK_DOOR_ARROW_Y
import plugin.content.tutorial.TutorialConstants.BANK_DOOR_X
import plugin.content.tutorial.TutorialConstants.BANK_DOOR_Y
import plugin.content.tutorial.TutorialConstants.BANK_LADDER_DEST_X
import plugin.content.tutorial.TutorialConstants.BANK_LADDER_DEST_Y
import plugin.content.tutorial.TutorialConstants.CHAPEL_DOOR_X_EAST
import plugin.content.tutorial.TutorialConstants.CHAPEL_DOOR_X_WEST
import plugin.content.tutorial.TutorialConstants.CHEF_DOOR_ARROW_X
import plugin.content.tutorial.TutorialConstants.CHEF_DOOR_ARROW_Y
import plugin.content.tutorial.TutorialConstants.CHEF_ENTER_DOOR_X
import plugin.content.tutorial.TutorialConstants.CHEF_ENTER_DOOR_Y
import plugin.content.tutorial.TutorialConstants.COMBAT_GATE_ARROW_X
import plugin.content.tutorial.TutorialConstants.COMBAT_GATE_ARROW_Y
import plugin.content.tutorial.TutorialConstants.COMBAT_GATE_OPEN_X
import plugin.content.tutorial.TutorialConstants.COMBAT_GATE_Y_NORTH
import plugin.content.tutorial.TutorialConstants.COMBAT_GATE_Y_SOUTH
import plugin.content.tutorial.TutorialConstants.DIALOGUE_BANK_BOOTH
import plugin.content.tutorial.TutorialConstants.DIALOGUE_NPC_BANKER
import plugin.content.tutorial.TutorialConstants.DOOR_ARROW_HEIGHT
import plugin.content.tutorial.TutorialConstants.FINANCIAL_DOOR_X
import plugin.content.tutorial.TutorialConstants.FINANCIAL_DOOR_Y
import plugin.content.tutorial.TutorialConstants.FLASH_EMOTES_TAB
import plugin.content.tutorial.TutorialConstants.FLASH_FRIENDS_TAB
import plugin.content.tutorial.TutorialConstants.GROUND_HEIGHT
import plugin.content.tutorial.TutorialConstants.GUIDE_DOOR_X
import plugin.content.tutorial.TutorialConstants.GUIDE_DOOR_Y
import plugin.content.tutorial.TutorialConstants.HEADICON_CHEF_INDEX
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
import plugin.content.tutorial.TutorialConstants.INTERFACE_EMOTES
import plugin.content.tutorial.TutorialConstants.INTERFACE_FRIENDS
import plugin.content.tutorial.TutorialConstants.INTERFACE_NONE
import plugin.content.tutorial.TutorialConstants.MAGE_DOOR_X
import plugin.content.tutorial.TutorialConstants.MAGE_DOOR_Y
import plugin.content.tutorial.TutorialConstants.MINE_LADDER_DEST_X
import plugin.content.tutorial.TutorialConstants.MINE_LADDER_DEST_Y
import plugin.content.tutorial.TutorialConstants.QUEST_DOOR_X
import plugin.content.tutorial.TutorialConstants.QUEST_DOOR_Y
import plugin.content.tutorial.TutorialConstants.QUEST_NPC_ARROW_X
import plugin.content.tutorial.TutorialConstants.QUEST_NPC_ARROW_Y
import plugin.content.tutorial.TutorialConstants.RAT_GATE_ARROW_X
import plugin.content.tutorial.TutorialConstants.RAT_GATE_ARROW_Y
import plugin.content.tutorial.TutorialConstants.RAT_GATE_OPEN_X
import plugin.content.tutorial.TutorialConstants.RAT_GATE_X
import plugin.content.tutorial.TutorialConstants.RAT_GATE_Y_NORTH
import plugin.content.tutorial.TutorialConstants.SIDEBAR_EMOTES
import plugin.content.tutorial.TutorialConstants.SIDEBAR_FRIENDS
import plugin.content.tutorial.TutorialConstants.STAGE_ATTACK_RAT_MELEE
import plugin.content.tutorial.TutorialConstants.STAGE_BAKE_BREAD
import plugin.content.tutorial.TutorialConstants.STAGE_CLIMB_BANK_LADDER
import plugin.content.tutorial.TutorialConstants.STAGE_COMPLETE
import plugin.content.tutorial.TutorialConstants.STAGE_DESCEND_LADDER
import plugin.content.tutorial.TutorialConstants.STAGE_FINANCIAL_ADVISOR
import plugin.content.tutorial.TutorialConstants.STAGE_FIND_MASTER_CHEF
import plugin.content.tutorial.TutorialConstants.STAGE_EXIT_CHAPEL
import plugin.content.tutorial.TutorialConstants.STAGE_EXIT_FINANCIAL
import plugin.content.tutorial.TutorialConstants.STAGE_GO_TO_CHAPEL
import plugin.content.tutorial.TutorialConstants.STAGE_GO_TO_MAGIC_INSTRUCTOR
import plugin.content.tutorial.TutorialConstants.STAGE_LEAVE_BANK_FOR_FINANCIAL
import plugin.content.tutorial.TutorialConstants.STAGE_LEAVE_CHEF_HOUSE
import plugin.content.tutorial.TutorialConstants.STAGE_LEAVE_GUIDE_HOUSE
import plugin.content.tutorial.TutorialConstants.STAGE_LEAVE_SURVIVAL_AREA
import plugin.content.tutorial.TutorialConstants.STAGE_MEET_MINING_INSTRUCTOR
import plugin.content.tutorial.TutorialConstants.STAGE_MOVING_AROUND
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_COMBAT_GATE
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_EMOTES_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_FRIENDS_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_MUSIC_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_QUEST_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_PRAY_AT_ALTAR
import plugin.content.tutorial.TutorialConstants.STAGE_RAT_MELEE_KILLED
import plugin.content.tutorial.TutorialConstants.STAGE_RUN_TO_QUEST_GUIDE
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_COMBAT_INSTRUCTOR
import plugin.content.tutorial.TutorialConstants.STAGE_USE_BANK_BOOTH
import plugin.content.tutorial.TutorialConstants.SURVIVAL_EXPERT_NPC_INDEX
import plugin.content.tutorial.TutorialConstants.SURVIVAL_GATE_ARROW_X
import plugin.content.tutorial.TutorialConstants.SURVIVAL_GATE_ARROW_Y
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox
import plugin.content.tutorial.npcs.TutorialBankerPlugin

/**
 * Handles all Tutorial Island doors, gates, ladders, bank booth, and range click interactions.
 */
@SubscribesTo(ObjectFirstClickEvent::class)
class TutorialObjectPlugin : EventSubscriber<ObjectFirstClickEvent> {

    override fun test(event: ObjectFirstClickEvent): Boolean = TUTORIAL_OBJECTS.contains(event.gameObject)

    override fun subscribe(context: EventContext, player: Player, event: ObjectFirstClickEvent) {
        if (!TutorialConstants.inTutorial(player)) return
        val stage = TutorialConstants.getStage(player)
        when (event.gameObject) {
            StaticObjectList.LARGE_DOOR_1519,
            StaticObjectList.LARGE_DOOR_1516 -> handleChapelEnterDoor(player, stage, event.gameObject)
            StaticObjectList.GATE_3015,
            StaticObjectList.GATE_3016 -> handleSurvivalGate(player, stage)
            StaticObjectList.DOOR_3018 -> handleChefExitDoor(player, stage)
            StaticObjectList.DOOR_3017 -> handleChefEnterDoor(player, stage)
            StaticObjectList.DOOR_3025 -> handleFinancialExitDoor(player, stage)
            StaticObjectList.DOOR_3026 -> handleChapelExitDoor(player, stage)
            StaticObjectList.DOOR_3024 -> handleBankExitToFinancialDoor(player, stage)
            StaticObjectList.BANK_BOOTH_3045 -> handleBankBooth(player, stage)
            StaticObjectList.RANGE_3039 -> handleTutorialRangeClick(player, stage)
            StaticObjectList.DOOR_3019 -> handleQuestBuildingDoor(player, stage)
            StaticObjectList.DOOR_3014 -> handleGuideExitDoor(player, stage)
            StaticObjectList.GATE_3020,
            StaticObjectList.GATE_3021 -> handleCombatGate(player, stage)
            StaticObjectList.GATE_3023,
            StaticObjectList.GATE_3022 -> handleRatCageGate(player, stage)
            StaticObjectList.LADDER_3029 -> handleMineLadderDown(player, stage)
            StaticObjectList.LADDER_3028 -> handleMineLadderUp(stage, player)
            StaticObjectList.LADDER_3031 -> handleBankLadderDown(player, stage, event.gameObject)
            StaticObjectList.LADDER_3030 -> handleBankLadderUp(player, stage, event.gameObject)
            StaticObjectList.ALTAR -> handleChapelAltar(player, stage)
        }
    }

    private fun handleChapelAltar(player: Player, stage: Int) {
        if (stage == STAGE_PRAY_AT_ALTAR) {
            player.startAnimation(ANIM_PRAY)
            val maxPrayer = PlayerAssistant.getLevelForXP(player.playerXP[Constants.PRAYER])
            if (player.playerLevel[Constants.PRAYER] < maxPrayer) {
                player.playerLevel[Constants.PRAYER] = maxPrayer
                player.playerAssistant.refreshSkill(Constants.PRAYER)
            }
            player.packetSender.sendMessage("You recharge your Prayer points.")
            showTutorialChatbox(
                player,
                "You should now see another new icon. Click on the flashing",
                "icon to open your friends list.",
                "",
                "",
                "Friends list"
            )
            player.packetSender.setSidebarInterface(SIDEBAR_FRIENDS, INTERFACE_FRIENDS)
            player.packetSender.flashSideBarIcon(FLASH_FRIENDS_TAB)
            TutorialConstants.setStage(player, STAGE_OPEN_FRIENDS_TAB)
        }
    }

    private fun handleChapelEnterDoor(player: Player, stage: Int, objectId: Int) {
        if (stage < STAGE_GO_TO_CHAPEL) return
        if (player.absX <= CHAPEL_DOOR_X_WEST) {
            player.packetSender.sendMessage(CANNOT_GO_BACK_MSG)
            return
        }
        val objX = player.objectX
        val objY = player.objectY
        enterDoor(player, CHAPEL_DOOR_X_EAST, objY) {
            val leftY = if (objectId == StaticObjectList.LARGE_DOOR_1516) objY else objY - ONE_TILE
            val rightY = leftY + ONE_TILE
            val doorSpecs = listOf(
                Triple(StaticObjectList.LARGE_DOOR_1516, leftY, DOOR_FACE_OPEN_LEFT),
                Triple(StaticObjectList.LARGE_DOOR_1519, rightY, DOOR_FACE_OPEN_RIGHT)
            ).mapNotNull { (doorId, doorY, openFace) ->
                val realObj = Region.getObject(doorId, objX, doorY, GROUND_HEIGHT)
                if (realObj == null && doorId != objectId) {
                    null
                } else {
                    val clipType = realObj?.objectType ?: 0
                    val closedFace = realObj?.objectFace ?: 0
                    Region.removeObject(doorId, objX, doorY, GROUND_HEIGHT, clipType, closedFace)
                    player.packetSender.`object`(INTERFACE_NONE, objX, doorY, GROUND_HEIGHT, closedFace, clipType)
                    player.packetSender.`object`(doorId, objX - ONE_TILE, doorY, GROUND_HEIGHT, openFace, clipType)
                    Triple(doorId, doorY, openFace) to (clipType to closedFace)
                }
            }
            player.packetSender.sendSound(SoundList.OPEN_DOOR, 100, 0)
            player.playerAssistant.walkTo(-ONE_TILE, GROUND_HEIGHT)
            player.stopPlayer = true

            CycleEventHandler.getSingleton().addEvent(player, object : CycleEvent() {
                override fun execute(container: CycleEventContainer) {
                    doorSpecs.forEach { (doorInfo, state) ->
                        val (doorId, doorY, openFace) = doorInfo
                        val (clipType, closedFace) = state
                        player.packetSender.`object`(INTERFACE_NONE, objX - ONE_TILE, doorY, GROUND_HEIGHT, openFace, clipType)
                        Region.addObject(doorId, objX, doorY, GROUND_HEIGHT, clipType, closedFace, false)
                        player.packetSender.`object`(doorId, objX, doorY, GROUND_HEIGHT, closedFace, clipType)
                    }
                    container.stop()
                }

                override fun stop() {
                    player.stopPlayer = false
                }
            }, GATE_CLOSE_TICKS_FAST)
        }
    }

    private fun handleSurvivalGate(player: Player, stage: Int) {
        if (player.absX <= SURVIVAL_GATE_ARROW_X) {
            player.packetSender.sendMessage(CANNOT_GO_BACK_MSG)
            return
        }
        if (stage != STAGE_LEAVE_SURVIVAL_AREA) return
        val northX = SURVIVAL_GATE_ARROW_X
        val northY = SURVIVAL_GATE_ARROW_Y
        val southY = SURVIVAL_GATE_ARROW_Y - ONE_TILE
        val targetY = player.y.coerceIn(southY, northY)
        enterDoor(player, northX + ONE_TILE, targetY) {
            TutorialConstants.setStage(player, STAGE_FIND_MASTER_CHEF)
            val northObj = Region.getObject(StaticObjectList.GATE_3015, northX, northY, GROUND_HEIGHT)
            val southObj = Region.getObject(StaticObjectList.GATE_3016, northX, southY, GROUND_HEIGHT)
            val northType = northObj?.objectType ?: 0
            val northFace = northObj?.objectFace ?: 0
            val southType = southObj?.objectType ?: 0
            val southFace = southObj?.objectFace ?: 0
            val openX1 = northX + ONE_TILE
            val openX2 = openX1 + ONE_TILE

            Region.removeObject(StaticObjectList.GATE_3015, northX, northY, GROUND_HEIGHT, northType, northFace)
            Region.removeObject(StaticObjectList.GATE_3016, northX, southY, GROUND_HEIGHT, southType, southFace)
            player.packetSender.`object`(INTERFACE_NONE, northX, northY, GROUND_HEIGHT, GROUND_HEIGHT, northType)
            player.packetSender.`object`(INTERFACE_NONE, northX, southY, GROUND_HEIGHT, GROUND_HEIGHT, southType)
            player.packetSender.`object`(StaticObjectList.GATE_3015, openX1, northY, GROUND_HEIGHT, 1, northType)
            player.packetSender.`object`(StaticObjectList.GATE_3016, openX2, northY, GROUND_HEIGHT, 1, southType)
            player.packetSender.sendSound(SoundList.OPEN_GATE, 100, 0)
            player.playerAssistant.walkTo(-ONE_TILE, GROUND_HEIGHT)
            player.stopPlayer = true

            CycleEventHandler.getSingleton().addEvent(player, object : CycleEvent() {
                override fun execute(container: CycleEventContainer) {
                    player.packetSender.`object`(INTERFACE_NONE, openX1, northY, GROUND_HEIGHT, 1, northType)
                    player.packetSender.`object`(INTERFACE_NONE, openX2, northY, GROUND_HEIGHT, 1, southType)
                    Region.addObject(StaticObjectList.GATE_3015, northX, northY, GROUND_HEIGHT, northType, northFace, false)
                    Region.addObject(StaticObjectList.GATE_3016, northX, southY, GROUND_HEIGHT, southType, southFace, false)
                    player.packetSender.`object`(StaticObjectList.GATE_3015, northX, northY, GROUND_HEIGHT, northFace, northType)
                    player.packetSender.`object`(StaticObjectList.GATE_3016, northX, southY, GROUND_HEIGHT, southFace, southType)
                    container.stop()
                }

                override fun stop() {
                    player.stopPlayer = false
                }
            }, GATE_CLOSE_TICKS_FAST)

            showTutorialChatbox(
                player,
                "Follow the path until you get to the door with the yellow arrow",
                "above it. Click on the door to open it. Notice the mini-map in",
                "the top right, this shows a top down view of the area around",
                "you. This can also be used for navigation.",
                "Find your next instructor."
            )
            player.packetSender.createArrow(CHEF_ENTER_DOOR_X, CHEF_ENTER_DOOR_Y, DOOR_ARROW_HEIGHT, HINT_ARROW_WEST)
        }
    }

    private fun passThroughObjects(
        player: Player,
        objects: List<Pair<Triple<Int, Int, Int>, Int>>,
        deltaX: Int,
        deltaY: Int
    ) {
        val resolved = objects.map { (coords, faceOffset) ->
            val (objectId, objX, objY) = coords
            val realObj = Region.getObject(objectId, objX, objY, GROUND_HEIGHT)
            val clipType = realObj?.objectType ?: 0
            val closedFace = realObj?.objectFace ?: 0
            val openFace = (closedFace + faceOffset) and 3
            Region.removeObject(objectId, objX, objY, GROUND_HEIGHT, clipType, closedFace)
            player.packetSender.`object`(objectId, objX, objY, GROUND_HEIGHT, openFace, clipType)
            Triple(objectId, objX, objY) to (clipType to closedFace)
        }
        player.packetSender.sendSound(SoundList.OPEN_DOOR, 100, 0)
        player.playerAssistant.walkTo(deltaX, deltaY)
        player.stopPlayer = true

        CycleEventHandler.getSingleton().addEvent(player, object : CycleEvent() {
            override fun execute(container: CycleEventContainer) {
                resolved.forEach { (coords, state) ->
                    val (objectId, objX, objY) = coords
                    val (clipType, closedFace) = state
                    Region.addObject(objectId, objX, objY, GROUND_HEIGHT, clipType, closedFace, false)
                    player.packetSender.`object`(objectId, objX, objY, GROUND_HEIGHT, closedFace, clipType)
                }
                container.stop()
            }

            override fun stop() {
                player.stopPlayer = false
            }
        }, GATE_CLOSE_TICKS_FAST)
    }

    private fun enterDoor(player: Player, doorX: Int, doorY: Int, onAligned: () -> Unit) {
        if (Position.checkPosition(player, doorX, doorY, GROUND_HEIGHT)) {
            onAligned()
            return
        }
        player.playerAssistant.walkTo(doorX - player.absX, doorY - player.absY)
        var ticks = 0
        CycleEventHandler.getSingleton().addEvent(player, object : CycleEvent() {
            override fun execute(container: CycleEventContainer) {
                if (Position.checkPosition(player, doorX, doorY, GROUND_HEIGHT)) {
                    container.stop()
                    onAligned()
                } else if (++ticks >= 4) {
                    container.stop()
                }
            }

            override fun stop() {}
        }, 1)
    }

    private fun handleChefExitDoor(player: Player, stage: Int) {
        if (stage <= STAGE_OPEN_MUSIC_TAB) return
        if (player.absX < CHEF_DOOR_ARROW_X) {
            player.packetSender.sendMessage(CANNOT_GO_BACK_MSG)
            return
        }
        enterDoor(player, CHEF_DOOR_ARROW_X, CHEF_DOOR_ARROW_Y) {
            PassDoor.passThroughDoor(player, StaticObjectList.DOOR_3018, 1, 2, 0, -1, 0, 0)
            if (stage == STAGE_LEAVE_CHEF_HOUSE) {
                TutorialConstants.setStage(player, STAGE_OPEN_EMOTES_TAB)
            }
            showTutorialChatbox(
                player,
                "",
                "Now, how about showing some feelings? You will see a flashing",
                "icon in the shape of a person. Click on that to access your",
                "emotes.",
                "Emotes"
            )
            PlayerAssistant.removeHintIcon(player)
            player.packetSender.setSidebarInterface(SIDEBAR_EMOTES, INTERFACE_EMOTES)
            player.packetSender.flashSideBarIcon(FLASH_EMOTES_TAB)
        }
    }

    private fun handleChefEnterDoor(player: Player, stage: Int) {
        if (stage < STAGE_LEAVE_SURVIVAL_AREA) {
            player.packetSender.sendMessage("You aren't on this part yet.")
            return
        }
        if (player.absX < CHEF_ENTER_DOOR_X) {
            if (stage > STAGE_LEAVE_SURVIVAL_AREA) {
                player.packetSender.sendMessage(CANNOT_GO_BACK_MSG)
            }
            return
        }
        enterDoor(player, CHEF_ENTER_DOOR_X, CHEF_ENTER_DOOR_Y) {
            PassDoor.passThroughDoor(player, StaticObjectList.DOOR_3017, 3, 0, 0, -1, 0, 0)
            player.packetSender.createArrowToNpc(StaticNpcList.MASTER_CHEF, HEADICON_CHEF_INDEX)
        }
    }

    private fun handleFinancialExitDoor(player: Player, stage: Int) {
        if (stage < STAGE_EXIT_FINANCIAL) return
        if (player.absX > FINANCIAL_DOOR_X) {
            player.packetSender.sendMessage(CANNOT_GO_BACK_MSG)
            return
        }
        enterDoor(player, FINANCIAL_DOOR_X, FINANCIAL_DOOR_Y) {
            PassDoor.passThroughDoor(player, StaticObjectList.DOOR_3025, 3, 0, 0, 1, 0, 0)
            if (stage == STAGE_EXIT_FINANCIAL) {
                TutorialConstants.setStage(player, STAGE_GO_TO_CHAPEL)
            }
            showTutorialChatbox(
                player,
                "Follow the path to the chapel and enter it.",
                "Once inside talk to the monk. He'll tell you all about the skill.",
                "",
                "",
                "Prayer"
            )
            player.packetSender.createArrowToNpc(StaticNpcList.BROTHER_BRACE, HEADICON_PRAYER_INDEX)
        }
    }

    private fun handleChapelExitDoor(player: Player, stage: Int) {
        if (stage < STAGE_EXIT_CHAPEL) return
        if (player.absY < MAGE_DOOR_Y) {
            player.packetSender.sendMessage(CANNOT_GO_BACK_MSG)
            return
        }
        enterDoor(player, MAGE_DOOR_X, MAGE_DOOR_Y) {
            if (stage == STAGE_EXIT_CHAPEL) {
                TutorialConstants.setStage(player, STAGE_GO_TO_MAGIC_INSTRUCTOR)
            }
            showTutorialChatbox(
                player,
                "Just follow the path to the wizards house,",
                "where you will be shown how to cast spells.",
                "Just talk with the mage indicated to find out more.",
                "",
                "Your final instructor!"
            )
            player.packetSender.createArrowToNpc(StaticNpcList.MAGIC_INSTRUCTOR, HEADICON_MAGIC_INDEX)
            PassDoor.passThroughDoor(player, StaticObjectList.DOOR_3026, 0, 1, 0, 0, -1, 0)
        }
    }

    private fun handleBankExitToFinancialDoor(player: Player, stage: Int) {
        if (stage < STAGE_LEAVE_BANK_FOR_FINANCIAL) return
        if (player.absX > BANK_DOOR_X) {
            player.packetSender.sendMessage(CANNOT_GO_BACK_MSG)
            return
        }
        enterDoor(player, BANK_DOOR_X, BANK_DOOR_Y) {
            PassDoor.passThroughDoor(player, StaticObjectList.DOOR_3024, 3, 0, 0, 1, 0, 0)
            if (stage == STAGE_LEAVE_BANK_FOR_FINANCIAL) {
                TutorialConstants.setStage(player, STAGE_FINANCIAL_ADVISOR)
            }
            showTutorialChatbox(
                player,
                "The guide here will tell you all about making cash. Just click on",
                "him to hear what he's got to say.",
                "",
                "",
                "Financial advice"
            )
            player.packetSender.createArrowToNpc(StaticNpcList.FINANCIAL_ADVISOR, HEADICON_FINANCIAL_INDEX)
        }
    }

    private fun handleBankBooth(player: Player, stage: Int) {
        if (stage >= STAGE_USE_BANK_BOOTH) {
            TutorialBankerPlugin.startBankerDialogue(player)
        }
    }

    private fun handleTutorialRangeClick(player: Player, stage: Int) {
        if (player.itemAssistant.playerHasItem(StaticItemList.BREAD_DOUGH) && stage == STAGE_BAKE_BREAD) {
            TutorialCookingPlugin.bakeTutorialBread(player)
        }
    }

    private fun handleQuestBuildingDoor(player: Player, stage: Int) {
        if (stage < STAGE_RUN_TO_QUEST_GUIDE) return
        if (player.absY < QUEST_DOOR_Y) {
            if (stage >= STAGE_OPEN_QUEST_TAB) {
                player.packetSender.sendMessage(CANNOT_GO_BACK_MSG)
            }
            return
        }
        enterDoor(player, QUEST_DOOR_X, QUEST_DOOR_Y) {
            player.packetSender.createArrowToNpc(StaticNpcList.QUEST_GUIDE, HEADICON_QUEST_INDEX)
            showTutorialChatbox(
                player,
                "Talk with the Quest Guide.",
                "",
                "He will tell you all about quests.",
                "",
                ""
            )
            TutorialConstants.setStage(player, STAGE_OPEN_QUEST_TAB)
            PassDoor.passThroughDoor(player, StaticObjectList.DOOR_3019, 2, 3, 0, 0, -1, 0)
        }
    }

    private fun handleGuideExitDoor(player: Player, stage: Int) {
        if (player.absX > GUIDE_DOOR_X) {
            if (stage >= STAGE_LEAVE_GUIDE_HOUSE) {
                player.packetSender.sendMessage(CANNOT_GO_BACK_MSG)
            }
            return
        }
        if (stage >= STAGE_LEAVE_GUIDE_HOUSE) {
            enterDoor(player, GUIDE_DOOR_X, GUIDE_DOOR_Y) {
                if (stage == STAGE_LEAVE_GUIDE_HOUSE) {
                    TutorialConstants.setStage(player, STAGE_MOVING_AROUND)
                }
                PassDoor.passThroughDoor(player, StaticObjectList.DOOR_3014, 1, 0, 0, 1, 0, 0)
                player.packetSender.closeAllWindows()
                showTutorialChatbox(
                    player,
                    "Follow the path to find the next instructor. Clicking on the",
                    "ground will walk you to that point. Talk to the Survival Expert by",
                    "the pond to continue the tutorial. Remember you can rotate",
                    "the view by pressing the arrow keys.",
                    "Moving around"
                )
                player.packetSender.createArrowToNpc(StaticNpcList.SURVIVAL_EXPERT, SURVIVAL_EXPERT_NPC_INDEX)
            }
        } else {
            player.packetSender.sendMessage("You aren't on this step yet.")
        }
    }

    private fun handleCombatGate(player: Player, stage: Int) {
        if (player.absX > COMBAT_GATE_ARROW_X) {
            player.packetSender.sendMessage(CANNOT_GO_BACK_MSG)
            return
        }
        if (stage < STAGE_OPEN_COMBAT_GATE) return
        val targetY = player.y.coerceIn(COMBAT_GATE_Y_SOUTH, COMBAT_GATE_Y_NORTH)
        enterDoor(player, COMBAT_GATE_ARROW_X, targetY) {
            if (stage == STAGE_OPEN_COMBAT_GATE) {
                TutorialConstants.setStage(player, STAGE_TALK_COMBAT_INSTRUCTOR)
            }

            showTutorialChatbox(
                player,
                "In this area you will find out about combat with swords and",
                "bows. Speak to the guide and he will tell you all about it.",
                "",
                "",
                "Combat"
            )
            Region.removeObject(StaticObjectList.GATE_3020, COMBAT_GATE_ARROW_X, COMBAT_GATE_Y_NORTH, GROUND_HEIGHT, GROUND_HEIGHT, GATE_FACE_EAST)
            Region.removeObject(StaticObjectList.GATE_3021, COMBAT_GATE_ARROW_X, COMBAT_GATE_Y_SOUTH, GROUND_HEIGHT, GROUND_HEIGHT, GATE_FACE_EAST)
            player.packetSender.`object`(INTERFACE_NONE, COMBAT_GATE_ARROW_X, COMBAT_GATE_Y_SOUTH, GROUND_HEIGHT, GROUND_HEIGHT)
            player.packetSender.`object`(StaticObjectList.GATE_3021, COMBAT_GATE_OPEN_X, COMBAT_GATE_Y_SOUTH, GATE_ROT_SOUTH, GROUND_HEIGHT)
            player.packetSender.`object`(INTERFACE_NONE, COMBAT_GATE_ARROW_X, COMBAT_GATE_Y_NORTH, GROUND_HEIGHT, GROUND_HEIGHT)
            player.packetSender.`object`(StaticObjectList.GATE_3020, COMBAT_GATE_OPEN_X, COMBAT_GATE_Y_NORTH, GATE_ROT_NORTH, GROUND_HEIGHT)
            player.packetSender.sendSound(SoundList.OPEN_GATE, 100, 0)
            player.playerAssistant.walkTo(ONE_TILE, GROUND_HEIGHT)

            CycleEventHandler.getSingleton().addEvent(player, object : CycleEvent() {
                override fun execute(container: CycleEventContainer) {
                    Region.addObject(StaticObjectList.GATE_3020, COMBAT_GATE_ARROW_X, COMBAT_GATE_Y_NORTH, GROUND_HEIGHT, GROUND_HEIGHT, GATE_FACE_EAST, false)
                    Region.addObject(StaticObjectList.GATE_3021, COMBAT_GATE_ARROW_X, COMBAT_GATE_Y_SOUTH, GROUND_HEIGHT, GROUND_HEIGHT, GATE_FACE_EAST, false)
                    player.packetSender.`object`(StaticObjectList.GATE_3020, COMBAT_GATE_ARROW_X, COMBAT_GATE_Y_NORTH, GATE_FACE_EAST, GROUND_HEIGHT)
                    player.packetSender.`object`(StaticObjectList.GATE_3021, COMBAT_GATE_ARROW_X, COMBAT_GATE_Y_SOUTH, GATE_FACE_EAST, GROUND_HEIGHT)
                    player.packetSender.`object`(INTERFACE_NONE, COMBAT_GATE_OPEN_X, COMBAT_GATE_Y_SOUTH, GROUND_HEIGHT, GROUND_HEIGHT)
                    player.packetSender.`object`(INTERFACE_NONE, COMBAT_GATE_OPEN_X, COMBAT_GATE_Y_NORTH, GROUND_HEIGHT, GROUND_HEIGHT)
                    player.packetSender.createArrowToNpc(StaticNpcList.COMBAT_INSTRUCTOR, HEADICON_COMBAT_INDEX)
                    container.stop()
                }

                override fun stop() {}
            }, GATE_CLOSE_TICKS_FAST)
        }
    }

    private fun handleRatCageGate(player: Player, stage: Int) {
        if (stage < STAGE_ATTACK_RAT_MELEE) return
        val entering = player.absX >= RAT_GATE_X
        val gateTileX = if (entering) RAT_GATE_X else RAT_GATE_OPEN_X
        val targetY = player.y.coerceIn(RAT_GATE_ARROW_Y, RAT_GATE_Y_NORTH)
        val deltaX = if (entering) -ONE_TILE else ONE_TILE

        enterDoor(player, gateTileX, targetY) {
            swapRatGate(player, open = true)
            player.packetSender.sendSound(SoundList.OPEN_GATE, 100, 0)
            player.playerAssistant.walkTo(deltaX, GROUND_HEIGHT)
            if (stage == STAGE_ATTACK_RAT_MELEE) {
                if (entering) {
                    showTutorialChatbox(
                        player,
                        "",
                        "To attack the rat, right click it and select the attack option. You",
                        "will then walk over to it and start hitting it.",
                        "",
                        "Attacking"
                    )
                    player.packetSender.createArrowToNpc(StaticNpcList.GIANT_RAT, HEADICON_RAT_INDEX)
                } else {
                    TutorialConstants.showStageChatbox(player, STAGE_ATTACK_RAT_MELEE)
                    player.packetSender.createArrow(RAT_GATE_ARROW_X, RAT_GATE_ARROW_Y, DOOR_ARROW_HEIGHT, HINT_ARROW_WEST)
                }
            }
            CycleEventHandler.getSingleton().addEvent(player, object : CycleEvent() {
                override fun execute(container: CycleEventContainer) {
                    swapRatGate(player, open = false)
                    if (stage >= STAGE_RAT_MELEE_KILLED && !entering) {
                        player.packetSender.createArrowToNpc(StaticNpcList.COMBAT_INSTRUCTOR, HEADICON_COMBAT_INDEX)
                    }
                    container.stop()
                }

                override fun stop() {}
            }, GATE_CLOSE_TICKS_FAST)
        }
    }

    private fun swapRatGate(player: Player, open: Boolean) {
        if (open) {
            Region.removeObject(StaticObjectList.GATE_3022, RAT_GATE_X, RAT_GATE_ARROW_Y, GROUND_HEIGHT, GROUND_HEIGHT, GROUND_HEIGHT)
            Region.removeObject(StaticObjectList.GATE_3023, RAT_GATE_X, RAT_GATE_Y_NORTH, GROUND_HEIGHT, GROUND_HEIGHT, GROUND_HEIGHT)
            player.packetSender.`object`(INTERFACE_NONE, RAT_GATE_X, RAT_GATE_ARROW_Y, GROUND_HEIGHT, GROUND_HEIGHT)
            player.packetSender.`object`(StaticObjectList.GATE_3022, RAT_GATE_OPEN_X, RAT_GATE_ARROW_Y, GATE_ROT_SOUTH, GROUND_HEIGHT)
            player.packetSender.`object`(INTERFACE_NONE, RAT_GATE_X, RAT_GATE_Y_NORTH, GROUND_HEIGHT, GROUND_HEIGHT)
            player.packetSender.`object`(StaticObjectList.GATE_3023, RAT_GATE_OPEN_X, RAT_GATE_Y_NORTH, GATE_ROT_NORTH, GROUND_HEIGHT)
        } else {
            Region.addObject(StaticObjectList.GATE_3022, RAT_GATE_X, RAT_GATE_ARROW_Y, GROUND_HEIGHT, GROUND_HEIGHT, GROUND_HEIGHT, false)
            Region.addObject(StaticObjectList.GATE_3023, RAT_GATE_X, RAT_GATE_Y_NORTH, GROUND_HEIGHT, GROUND_HEIGHT, GROUND_HEIGHT, false)
            player.packetSender.`object`(StaticObjectList.GATE_3022, RAT_GATE_X, RAT_GATE_ARROW_Y, GROUND_HEIGHT, GROUND_HEIGHT)
            player.packetSender.`object`(StaticObjectList.GATE_3023, RAT_GATE_X, RAT_GATE_Y_NORTH, GROUND_HEIGHT, GROUND_HEIGHT)
            player.packetSender.`object`(INTERFACE_NONE, RAT_GATE_OPEN_X, RAT_GATE_ARROW_Y, GATE_ROT_SOUTH, GROUND_HEIGHT)
            player.packetSender.`object`(INTERFACE_NONE, RAT_GATE_OPEN_X, RAT_GATE_Y_NORTH, GATE_ROT_NORTH, GROUND_HEIGHT)
        }
    }

    private fun handleMineLadderDown(player: Player, stage: Int) {
        if (stage < STAGE_DESCEND_LADDER) return
        player.packetSender.closeAllWindows()
        showTutorialChatbox(
            player,
            "Next let's get you a weapon or more to the point, you can",
            "make your first weapon yourself. Don't panic, the Mining",
            "Instructor will help you. Talk to him and he'll tell you all about it.",
            "",
            "Mining and Smithing"
        )
        if (stage == STAGE_DESCEND_LADDER) {
            TutorialConstants.setStage(player, STAGE_MEET_MINING_INSTRUCTOR)
        }
        player.packetSender.createArrowToNpc(StaticNpcList.MINING_INSTRUCTOR, HEADICON_MINING_INDEX)
        player.startAnimation(ANIM_CLIMB_LADDER)
        player.playerAssistant.movePlayer(MINE_LADDER_DEST_X, MINE_LADDER_DEST_Y, GROUND_HEIGHT)
    }

    private fun handleMineLadderUp(stage: Int, player: Player) {
        if (stage >= STAGE_DESCEND_LADDER) {
            player.packetSender.sendMessage("You have already completed this step.")
        }
    }

    private fun handleBankLadderDown(player: Player, stage: Int, objectId: Int) {
        if (stage == STAGE_CLIMB_BANK_LADDER || stage == STAGE_USE_BANK_BOOTH) {
            player.packetSender.sendMessage("You have already completed this step.")
        } else if (stage >= STAGE_COMPLETE) {
            UseOther.useDown(player, objectId)
        }
    }

    private fun handleBankLadderUp(player: Player, stage: Int, objectId: Int) {
        if (stage == STAGE_CLIMB_BANK_LADDER) {
            TutorialConstants.setStage(player, STAGE_USE_BANK_BOOTH)
            showTutorialChatbox(
                player,
                "Follow the path and you will come to the front of the building.",
                "This is the Bank of ${Constants.SERVER_NAME}, where you can store all your",
                "most valued items. To open your bank box just right click on an",
                "open booth indicated and select 'use'.",
                "Banking"
            )
            player.packetSender.createArrow(BANK_BOOTH_ARROW_X, BANK_BOOTH_ARROW_Y, BANK_ARROW_HEIGHT, HINT_ARROW_POSITION)
            player.playerAssistant.movePlayer(BANK_LADDER_DEST_X, BANK_LADDER_DEST_Y, GROUND_HEIGHT)
            player.startAnimation(ANIM_CLIMB_LADDER)
        } else if (stage >= STAGE_COMPLETE) {
            UseOther.useUp(player, objectId)
        }
    }

    private companion object {
        const val ONE_TILE = 1
        const val ONE_ITEM = 1
        const val GATE_FACE_EAST = 2
        const val GATE_ROT_NORTH = 1
        const val GATE_ROT_SOUTH = 7
        const val GATE_CLOSE_TICKS_FAST = 2
        const val GATE_CLOSE_TICKS_SLOW = 4
        const val DOOR_FACE_OPEN_LEFT = 3
        const val DOOR_FACE_OPEN_RIGHT = 1
        const val CANNOT_GO_BACK_MSG = "You can't go back that way."

        val TUTORIAL_OBJECTS = setOf(
            StaticObjectList.LARGE_DOOR_1519,
            StaticObjectList.LARGE_DOOR_1516,
            StaticObjectList.GATE_3015,
            StaticObjectList.GATE_3016,
            StaticObjectList.DOOR_3018,
            StaticObjectList.DOOR_3017,
            StaticObjectList.DOOR_3025,
            StaticObjectList.DOOR_3026,
            StaticObjectList.DOOR_3024,
            StaticObjectList.BANK_BOOTH_3045,
            StaticObjectList.RANGE_3039,
            StaticObjectList.DOOR_3019,
            StaticObjectList.DOOR_3014,
            StaticObjectList.GATE_3020,
            StaticObjectList.GATE_3021,
            StaticObjectList.GATE_3023,
            StaticObjectList.GATE_3022,
            StaticObjectList.LADDER_3029,
            StaticObjectList.LADDER_3028,
            StaticObjectList.LADDER_3031,
            StaticObjectList.LADDER_3030,
            StaticObjectList.ALTAR
        )
    }
}
