package plugin.content.tutorial

import com.rs2.Constants
import com.rs2.event.CycleEvent
import com.rs2.event.CycleEventContainer
import com.rs2.event.CycleEventHandler
import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ItemOnObjectEvent
import com.rs2.game.content.StaticItemList
import com.rs2.game.content.StaticObjectList
import com.rs2.game.content.music.sound.SoundList
import com.rs2.game.content.skills.SkillHandler
import com.rs2.game.players.Player
import com.rs2.game.players.PlayerAssistant
import com.rs2.util.Misc
import com.rs2.world.Boundary
import org.apollo.cache.def.ItemDefinition
import plugin.content.tutorial.TutorialConstants.ANIM_COOK_FIRE
import plugin.content.tutorial.TutorialConstants.ANIM_COOK_RANGE
import plugin.content.tutorial.TutorialConstants.COOKING_BREAD_XP
import plugin.content.tutorial.TutorialConstants.COOKING_CYCLE_TICKS
import plugin.content.tutorial.TutorialConstants.COOKING_GAUNTLETS_BONUS
import plugin.content.tutorial.TutorialConstants.COOKING_MAX_RANDOM_CHANCE
import plugin.content.tutorial.TutorialConstants.COOKING_SHRIMP_LEVEL
import plugin.content.tutorial.TutorialConstants.COOKING_SHRIMP_XP
import plugin.content.tutorial.TutorialConstants.DOOR_ARROW_HEIGHT
import plugin.content.tutorial.TutorialConstants.FLASH_MUSIC_TAB
import plugin.content.tutorial.TutorialConstants.HINT_ARROW_EAST
import plugin.content.tutorial.TutorialConstants.INTERFACE_COOK_AMOUNT
import plugin.content.tutorial.TutorialConstants.INTERFACE_COOK_ITEM_MODEL
import plugin.content.tutorial.TutorialConstants.INTERFACE_COOK_ITEM_NAME
import plugin.content.tutorial.TutorialConstants.INTERFACE_COOK_ZOOM
import plugin.content.tutorial.TutorialConstants.INTERFACE_MUSIC
import plugin.content.tutorial.TutorialConstants.INTERFACE_NONE
import plugin.content.tutorial.TutorialConstants.PLUGIN_ID
import plugin.content.tutorial.TutorialConstants.SHRIMP_BURNED_KEY
import plugin.content.tutorial.TutorialConstants.SIDEBAR_MUSIC
import plugin.content.tutorial.TutorialConstants.SKILL_PROP_BURNT_ID
import plugin.content.tutorial.TutorialConstants.SKILL_PROP_CHANCE
import plugin.content.tutorial.TutorialConstants.SKILL_PROP_COOKED_ID
import plugin.content.tutorial.TutorialConstants.SKILL_PROP_COUNT
import plugin.content.tutorial.TutorialConstants.SKILL_PROP_ITEM_ID
import plugin.content.tutorial.TutorialConstants.SKILL_PROP_LEVEL
import plugin.content.tutorial.TutorialConstants.SKILL_PROP_OBJECT_ID
import plugin.content.tutorial.TutorialConstants.SKILL_PROP_XP
import plugin.content.tutorial.TutorialConstants.SOUND_DELAY_NONE
import plugin.content.tutorial.TutorialConstants.SOUND_VOLUME_FULL
import plugin.content.tutorial.TutorialConstants.STAGE_BAKE_BREAD
import plugin.content.tutorial.TutorialConstants.STAGE_COOK_SHRIMP
import plugin.content.tutorial.TutorialConstants.STAGE_LEAVE_SURVIVAL_AREA
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_MUSIC_TAB
import plugin.content.tutorial.TutorialConstants.SURVIVAL_GATE_ARROW_X
import plugin.content.tutorial.TutorialConstants.SURVIVAL_GATE_ARROW_Y
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Handles Tutorial Island shrimp cooking and Master Chef bread baking.
 */
@SubscribesTo(ItemOnObjectEvent::class)
class TutorialCookingPlugin : EventSubscriber<ItemOnObjectEvent> {

    override fun test(event: ItemOnObjectEvent): Boolean =
        event.gameObject == StaticObjectList.RANGE_3039 || COOKABLE_OBJECTS.contains(event.gameObject)

    override fun subscribe(context: EventContext, player: Player, event: ItemOnObjectEvent) {
        if (event.gameObject == StaticObjectList.RANGE_3039) {
            if (player.itemAssistant.playerHasItem(StaticItemList.BREAD_DOUGH) &&
                TutorialConstants.getStage(player) == STAGE_BAKE_BREAD
            ) {
                bakeTutorialBread(player)
            }
            return
        }

        if (!TutorialConstants.inTutorial(player) && !Boundary.isIn(player, Boundary.TUTORIAL)) {
            return
        }

        if (isExcludedCookingSpot(player)) {
            return
        }

        if (event.item == StaticItemList.RAW_SHRIMPS) {
            startTutorialFishCooking(player, event.item, event.gameObject)
        } else {
            player.packetSender.sendMessage("Nothing interesting happens.")
        }
    }

    private fun isExcludedCookingSpot(player: Player): Boolean {
        return (player.absX == 3014 && player.absY in 3236..3237) ||
            (player.absX == 3012 && player.absY == 3239) ||
            (player.absX == 3020 && player.absY in 3237..3238) ||
            (player.absX in 2806..2812) ||
            (player.absY in 3438..3441)
    }

    companion object {
        private const val SINGLE_ITEM_AMOUNT = 1
        private const val BURN_STAGE_PENDING = 1
        private const val BURN_STAGE_DONE = 0

        fun bakeTutorialBread(player: Player) {
            player.startAnimation(ANIM_COOK_RANGE)
            player.playerAssistant.requestUpdates()
            player.itemAssistant.deleteItem(StaticItemList.BREAD_DOUGH, SINGLE_ITEM_AMOUNT)
            player.itemAssistant.addItem(StaticItemList.BREAD, SINGLE_ITEM_AMOUNT)
            player.playerAssistant.addSkillXP(COOKING_BREAD_XP.toDouble(), Constants.COOKING)
            showBreadBakedPrompt(player)
        }

        fun showBreadBakedPrompt(player: Player) {
            showTutorialChatbox(
                player,
                "Well done! Your first loaf of bread. As you gain experience in",
                "Cooking you will be able to make other things like pies, cakes",
                "and even kebabs. Now you've got the hang of cooking, let's",
                "move on. Click on the flashing icon in the bottom right.",
                "Cooking dough"
            )
            PlayerAssistant.removeHintIcon(player)
            player.packetSender.setSidebarInterface(SIDEBAR_MUSIC, INTERFACE_MUSIC)
            player.packetSender.flashSideBarIcon(FLASH_MUSIC_TAB)
            TutorialConstants.setStage(player, STAGE_OPEN_MUSIC_TAB)
        }

        private val COOKABLE_OBJECTS = setOf(
            StaticObjectList.STOVE_12269,
            StaticObjectList.FIRE,
            StaticObjectList.COOKING_POT,
            StaticObjectList.BASKET_385,
            StaticObjectList.RANGE_14919,
            StaticObjectList.RANGE,
            StaticObjectList.RANGE_9682
        )

        private fun startTutorialFishCooking(player: Player, itemId: Int, objectId: Int) {
            if (!SkillHandler.COOKING) {
                player.packetSender.sendMessage("Cooking is currently disabled.")
                return
            }
            if (!SkillHandler.hasRequiredLevel(player, Constants.COOKING, COOKING_SHRIMP_LEVEL, "cooking", "cook this")) {
                return
            }
            var chance = player.playerLevel[Constants.COOKING]
            if (player.playerEquipment[player.playerHands] == StaticItemList.COOKING_GAUNTLETS) {
                chance += COOKING_GAUNTLETS_BONUS
            }
            if (chance <= 0) {
                chance = Misc.random(COOKING_MAX_RANDOM_CHANCE)
            }
            player.playerSkillProp[Constants.COOKING][SKILL_PROP_ITEM_ID] = itemId
            player.playerSkillProp[Constants.COOKING][SKILL_PROP_XP] = COOKING_SHRIMP_XP
            player.playerSkillProp[Constants.COOKING][SKILL_PROP_LEVEL] = COOKING_SHRIMP_LEVEL
            player.playerSkillProp[Constants.COOKING][SKILL_PROP_BURNT_ID] = StaticItemList.BURNT_FISH
            player.playerSkillProp[Constants.COOKING][SKILL_PROP_COOKED_ID] = StaticItemList.SHRIMPS
            player.playerSkillProp[Constants.COOKING][SKILL_PROP_OBJECT_ID] = objectId
            player.playerSkillProp[Constants.COOKING][SKILL_PROP_CHANCE] = chance
            player.stopPlayerSkill = false

            val count = player.itemAssistant.getItemAmount(itemId)
            if (count == SINGLE_ITEM_AMOUNT) {
                player.doAmount = SINGLE_ITEM_AMOUNT
                cookTutorialShrimp(player)
                return
            }
            player.packetSender.sendChatInterface(INTERFACE_COOK_AMOUNT)
            player.packetSender.sendFrame246(INTERFACE_COOK_ITEM_MODEL, INTERFACE_COOK_ZOOM, itemId)
            player.packetSender.sendString(ItemDefinition.lookup(itemId)?.name ?: "Unarmed", INTERFACE_COOK_ITEM_NAME)
        }

        fun cookAmount(player: Player, requestedAmount: Int) {
            val itemId = player.playerSkillProp[Constants.COOKING][SKILL_PROP_ITEM_ID]
            val available = player.itemAssistant.getItemAmount(itemId)
            player.doAmount = minOf(requestedAmount, available)
            cookTutorialShrimp(player)
        }

        private fun resetCooking(player: Player) {
            player.playerSkilling[Constants.COOKING] = false
            player.stopPlayerSkill = false
            for (i in 0 until SKILL_PROP_COUNT) {
                player.playerSkillProp[Constants.COOKING][i] = INTERFACE_NONE
            }
        }

        private fun cookTutorialShrimp(player: Player) {
            if (player.playerSkilling[Constants.COOKING]) {
                return
            }
            if (TutorialConstants.getStage(player) != STAGE_COOK_SHRIMP) {
                return
            }
            player.playerSkilling[Constants.COOKING] = true
            player.stopPlayerSkill = true
            player.packetSender.closeAllWindows()

            val objId = player.playerSkillProp[Constants.COOKING][SKILL_PROP_OBJECT_ID]
            if (objId > 0) {
                val anim = if (objId == StaticObjectList.FIRE || objId == StaticObjectList.STOVE_12269) {
                    ANIM_COOK_FIRE
                } else {
                    ANIM_COOK_RANGE
                }
                player.startAnimation(anim)
                if (Constants.SOUND) {
                    player.packetSender.sendSound(SoundList.COOK_ITEM, SOUND_VOLUME_FULL, SOUND_DELAY_NONE)
                }
            }

            CycleEventHandler.getSingleton().addEvent(player, object : CycleEvent() {
                override fun execute(container: CycleEventContainer) {
                    if (TutorialConstants.getStage(player) != STAGE_COOK_SHRIMP) {
                        container.stop()
                        return
                    }
                    val rawId = player.playerSkillProp[Constants.COOKING][SKILL_PROP_ITEM_ID]
                    val xp = player.playerSkillProp[Constants.COOKING][SKILL_PROP_XP]
                    val burntId = player.playerSkillProp[Constants.COOKING][SKILL_PROP_BURNT_ID]
                    val cookedId = player.playerSkillProp[Constants.COOKING][SKILL_PROP_COOKED_ID]

                    player.itemAssistant.deleteItem(rawId, player.itemAssistant.getItemSlot(rawId), SINGLE_ITEM_AMOUNT)
                    val alreadyBurned = player.pluginData.getInt(PLUGIN_ID, SHRIMP_BURNED_KEY, 0) == BURN_STAGE_PENDING
                    if (!alreadyBurned && player.cookStage1 == BURN_STAGE_PENDING) {
                        showTutorialChatbox(
                            player,
                            "You have just burned your first shrimp. This is normal. As you",
                            "get more experience in Cooking, you will burn stuff less often.",
                            "Let's try cooking without burning it this time. First catch some",
                            "more shrimp then use them on a fire.",
                            "Burning your shrimp."
                        )
                        player.cookStage1 = BURN_STAGE_DONE
                        player.pluginData.putInt(PLUGIN_ID, SHRIMP_BURNED_KEY, BURN_STAGE_PENDING)
                        player.itemAssistant.addItem(burntId, SINGLE_ITEM_AMOUNT)
                    } else {
                        showTutorialChatbox(
                            player,
                            "If you'd like a recap on anything you've learnt so far, speak to",
                            "the Survival Expert. You can now move on to the next",
                            "instructor. Click on the gate shown and follow the path.",
                            "Remember, you can move the camera with the arrow keys.",
                            "Well done, you've just cooked your first ${Constants.SERVER_NAME} meal"
                        )
                        player.packetSender.createArrow(
                            SURVIVAL_GATE_ARROW_X,
                            SURVIVAL_GATE_ARROW_Y,
                            DOOR_ARROW_HEIGHT,
                            HINT_ARROW_EAST
                        )
                        player.playerAssistant.addSkillXP(xp.toDouble(), Constants.COOKING)
                        player.itemAssistant.addItem(cookedId, SINGLE_ITEM_AMOUNT)
                        TutorialConstants.setStage(player, STAGE_LEAVE_SURVIVAL_AREA)
                        container.stop()
                        return
                    }

                    SkillHandler.deleteTime(player)
                    if (!player.itemAssistant.playerHasItem(rawId, SINGLE_ITEM_AMOUNT) || player.doAmount <= 0 || !player.stopPlayerSkill) {
                        container.stop()
                    }
                }

                override fun stop() {
                    resetCooking(player)
                }
            }, COOKING_CYCLE_TICKS)

            CycleEventHandler.getSingleton().addEvent(player, object : CycleEvent() {
                override fun execute(container: CycleEventContainer) {
                    val currentObj = player.playerSkillProp[Constants.COOKING][SKILL_PROP_OBJECT_ID]
                    if (currentObj > 0) {
                        player.startAnimation(if (currentObj == StaticObjectList.FIRE) ANIM_COOK_FIRE else ANIM_COOK_RANGE)
                    }
                    if (!player.stopPlayerSkill) {
                        container.stop()
                    }
                }

                override fun stop() {}
            }, COOKING_CYCLE_TICKS)
        }
    }
}
