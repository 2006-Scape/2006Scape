package plugin.content.tutorial.skills

import com.rs2.Constants
import com.rs2.event.CycleEvent
import com.rs2.event.CycleEventContainer
import com.rs2.event.CycleEventHandler
import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.SkillActionEvent
import com.rs2.game.content.StaticItemList
import com.rs2.game.content.StaticNpcList
import com.rs2.game.players.Player
import plugin.content.tutorial.TutorialConstants
import plugin.content.tutorial.TutorialConstants.COPPER_ROCK_ARROW_X
import plugin.content.tutorial.TutorialConstants.COPPER_ROCK_ARROW_Y
import plugin.content.tutorial.TutorialConstants.FURNACE_ARROW_HEIGHT
import plugin.content.tutorial.TutorialConstants.FURNACE_ARROW_X
import plugin.content.tutorial.TutorialConstants.FURNACE_ARROW_Y
import plugin.content.tutorial.TutorialConstants.GROUND_HEIGHT
import plugin.content.tutorial.TutorialConstants.HEADICON_MINING_INDEX
import plugin.content.tutorial.TutorialConstants.HINT_ARROW_POSITION
import plugin.content.tutorial.TutorialConstants.MINING_ROCK_ARROW_X
import plugin.content.tutorial.TutorialConstants.MINING_ROCK_ARROW_Y
import plugin.content.tutorial.TutorialConstants.STAGE_MINE_COPPER
import plugin.content.tutorial.TutorialConstants.STAGE_MINE_TIN
import plugin.content.tutorial.TutorialConstants.STAGE_MINE_TIN_AFTER_COPPER
import plugin.content.tutorial.TutorialConstants.STAGE_PROSPECT_COPPER
import plugin.content.tutorial.TutorialConstants.STAGE_PROSPECT_TIN
import plugin.content.tutorial.TutorialConstants.STAGE_PROSPECT_TIN_AFTER_COPPER
import plugin.content.tutorial.TutorialConstants.STAGE_SMELT_BRONZE
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_MINING_AFTER_PROSPECT
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Handles Tutorial Island prospecting and mining prompts and progression.
 */
@SubscribesTo(SkillActionEvent::class)
class TutorialMiningPlugin : EventSubscriber<SkillActionEvent> {
    override fun test(event: SkillActionEvent): Boolean = event.skillId == Constants.MINING

    override fun subscribe(context: EventContext, player: Player, event: SkillActionEvent) {
        if (!TutorialConstants.inTutorial(player)) return
        val stage = TutorialConstants.getStage(player)
        when (event.phase) {
            SkillActionEvent.Phase.PROSPECT -> handleProspect(player, event, stage)
            SkillActionEvent.Phase.START -> handleStart(player, event, stage)
            SkillActionEvent.Phase.COMPLETE -> handleComplete(player, event, stage)
            else -> Unit
        }
    }

    private fun handleProspect(player: Player, event: SkillActionEvent, stage: Int) {
        if (stage != STAGE_PROSPECT_TIN && stage != STAGE_PROSPECT_COPPER && stage != STAGE_PROSPECT_TIN_AFTER_COPPER) return
        event.markHandled()
        TutorialConstants.setWaitingPrompt(player, true)
        player.packetSender.closeAllWindows()
        showTutorialChatbox(
            player,
            "Please wait.",
            "Your character is now attempting to prospect the rock. This should",
            "only take a few seconds.",
            "",
            ""
        )
        CycleEventHandler.getSingleton().addEvent(player, object : CycleEvent() {
            override fun execute(container: CycleEventContainer) {
                if (!TutorialConstants.isWaitingPrompt(player)) {
                    container.stop()
                    return
                }
                TutorialConstants.setWaitingPrompt(player, false)
                val oreName = event.detail.lowercase()
                player.packetSender.sendMessage("This rock contains $oreName.")
                val current = TutorialConstants.getStage(player)
                if (current == STAGE_PROSPECT_TIN) {
                    if (isTin(event.detail)) {
                        showTutorialChatbox(
                            player,
                            "",
                            "So now you know there's tin in the grey rocks. Try prospecting",
                            "the brown ones next.",
                            "",
                            "It's tin"
                        )
                        player.packetSender.createArrow(COPPER_ROCK_ARROW_X, COPPER_ROCK_ARROW_Y, player.h, HINT_ARROW_POSITION)
                        TutorialConstants.setStage(player, STAGE_PROSPECT_COPPER)
                    } else if (isCopper(event.detail)) {
                        showTutorialChatbox(
                            player,
                            "",
                            "So now you know there's copper in the brown rocks. Try prospecting",
                            "the grey ones next.",
                            "",
                            "It's copper"
                        )
                        player.packetSender.createArrow(MINING_ROCK_ARROW_X, MINING_ROCK_ARROW_Y, player.h, HINT_ARROW_POSITION)
                        TutorialConstants.setStage(player, STAGE_PROSPECT_TIN_AFTER_COPPER)
                    }
                } else if ((current == STAGE_PROSPECT_COPPER && isCopper(event.detail)) ||
                    (current == STAGE_PROSPECT_TIN_AFTER_COPPER && isTin(event.detail))
                ) {
                    val oreTitle = if (isCopper(event.detail)) "It's copper" else "It's tin"
                    showTutorialChatbox(
                        player,
                        "Talk to the Mining Instructor to find out about these types of",
                        "ore and how you can mine them. He'll even give you the",
                        "required tools.",
                        "",
                        oreTitle
                    )
                    TutorialConstants.setStage(player, STAGE_TALK_MINING_AFTER_PROSPECT)
                    player.packetSender.createArrowToNpc(StaticNpcList.MINING_INSTRUCTOR, HEADICON_MINING_INDEX)
                }
                container.stop()
            }

            override fun stop() {}
        }, PROSPECT_TICKS)
    }

    private fun handleStart(player: Player, event: SkillActionEvent, stage: Int) {
        if (stage == STAGE_MINE_TIN || stage == STAGE_MINE_COPPER || stage == STAGE_MINE_TIN_AFTER_COPPER) {
            showTutorialChatbox(
                player,
                "",
                "Your character is now attempting to mine the rock.",
                "This should only take a few seconds.",
                "",
                "Please wait"
            )
            TutorialConstants.setWaitingPrompt(player, true)
            event.markHandled()
        }
    }

    private fun handleComplete(player: Player, event: SkillActionEvent, stage: Int) {
        TutorialConstants.setWaitingPrompt(player, false)
        if (stage == STAGE_MINE_TIN) {
            if (event.detail == ROCK_TIN && player.itemAssistant.playerHasItem(StaticItemList.TIN_ORE)) {
                player.packetSender.createArrow(COPPER_ROCK_ARROW_X, COPPER_ROCK_ARROW_Y, player.h, HINT_ARROW_POSITION)
                player.dialogueHandler.chatboxText(
                    "Now you have some tin ore you must need some copper ore, then",
                    "you'll have all you need to create a bronze bar. As you did before",
                    "right click on the copper rock and select 'mine'.",
                    "",
                    "Mining"
                )
                TutorialConstants.setStage(player, STAGE_MINE_COPPER)
            } else if (event.detail == ROCK_COPPER && player.itemAssistant.playerHasItem(StaticItemList.COPPER_ORE)) {
                player.packetSender.createArrow(MINING_ROCK_ARROW_X, MINING_ROCK_ARROW_Y, player.h, HINT_ARROW_POSITION)
                player.dialogueHandler.chatboxText(
                    "Now you have some copper ore you must need some tin ore, then",
                    "you'll have all you need to create a bronze bar. As you did before",
                    "right click on the tin rock and select 'mine'.",
                    "",
                    "Mining"
                )
                TutorialConstants.setStage(player, STAGE_MINE_TIN_AFTER_COPPER)
            }
        } else if (stage == STAGE_MINE_COPPER) {
            if (event.detail != ROCK_COPPER) {
                player.dialogueHandler.sendStatement("You have already mined this type of ore, now try the other.")
                event.cancel()
                return
            }
            if (player.itemAssistant.playerHasItem(StaticItemList.COPPER_ORE)) {
                player.packetSender.createArrow(FURNACE_ARROW_X, FURNACE_ARROW_Y, FURNACE_ARROW_HEIGHT, HINT_ARROW_POSITION)
                TutorialConstants.setStage(player, STAGE_SMELT_BRONZE)
                player.dialogueHandler.chatboxText(
                    "You should now have both some copper and tin ore. So let's",
                    "smelt them to make a bronze bar. To do this, right click on",
                    "either tin or copper ore and select use, then left click on the",
                    "furnace. Try it now.",
                    "Smelting"
                )
            }
        } else if (stage == STAGE_MINE_TIN_AFTER_COPPER) {
            if (event.detail != ROCK_TIN) {
                player.dialogueHandler.sendStatement("You have already mined this type of ore, now try the other.")
                event.cancel()
                return
            }
            if (player.itemAssistant.playerHasItem(StaticItemList.TIN_ORE)) {
                player.packetSender.createArrow(FURNACE_ARROW_X, FURNACE_ARROW_Y, FURNACE_ARROW_HEIGHT, HINT_ARROW_POSITION)
                TutorialConstants.setStage(player, STAGE_SMELT_BRONZE)
                player.dialogueHandler.chatboxText(
                    "You should now have both some copper and tin ore. So let's",
                    "smelt them to make a bronze bar. To do this, right click on",
                    "either tin or copper ore and select use, then left click on the",
                    "furnace. Try it now.",
                    "Smelting"
                )
            }
        }
    }

    private companion object {
        const val PROSPECT_TICKS = 3
        const val ROCK_TIN = "TIN"
        const val ROCK_COPPER = "COPPER"

        fun isTin(detail: String): Boolean = detail.contains("tin", ignoreCase = true)
        fun isCopper(detail: String): Boolean = detail.contains("copper", ignoreCase = true)
    }
}
