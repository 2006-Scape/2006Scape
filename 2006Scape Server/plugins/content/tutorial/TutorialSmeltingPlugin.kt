package plugin.content.tutorial

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ItemOnObjectEvent
import com.rs2.game.content.StaticItemList
import com.rs2.game.content.StaticNpcList
import com.rs2.game.content.StaticObjectList
import com.rs2.game.players.Player
import plugin.content.tutorial.TutorialConstants.ANIM_SMELT
import plugin.content.tutorial.TutorialConstants.HEADICON_MINING_INDEX
import plugin.content.tutorial.TutorialConstants.SOUND_DELAY_SHORT
import plugin.content.tutorial.TutorialConstants.SOUND_SMELT
import plugin.content.tutorial.TutorialConstants.SOUND_VOLUME_FULL
import plugin.content.tutorial.TutorialConstants.STAGE_SMELT_BRONZE
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_MINING_AFTER_SMELT
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Handles smelting copper and tin ore into a bronze bar on the Tutorial Island furnace.
 */
@SubscribesTo(ItemOnObjectEvent::class)
class TutorialSmeltingPlugin : EventSubscriber<ItemOnObjectEvent> {
    override fun test(event: ItemOnObjectEvent): Boolean =
        event.gameObject == StaticObjectList.FURNACE_3044 &&
            (event.item == StaticItemList.TIN_ORE || event.item == StaticItemList.COPPER_ORE)

    override fun subscribe(context: EventContext, player: Player, event: ItemOnObjectEvent) {
        if (!TutorialConstants.inTutorial(player)) return
        if (!player.itemAssistant.playerHasItem(StaticItemList.TIN_ORE) ||
            !player.itemAssistant.playerHasItem(StaticItemList.COPPER_ORE)
        ) {
            return
        }
        val stage = TutorialConstants.getStage(player)
        if (stage < STAGE_SMELT_BRONZE) {
            return
        }

        player.startAnimation(ANIM_SMELT)
        player.packetSender.sendSound(SOUND_SMELT, SOUND_VOLUME_FULL, SOUND_DELAY_SHORT)
        player.packetSender.sendMessage("You smelt the copper and tin together in the furnace.")
        player.itemAssistant.deleteItem(StaticItemList.TIN_ORE, ORE_AMOUNT)
        player.itemAssistant.deleteItem(StaticItemList.COPPER_ORE, ORE_AMOUNT)
        player.packetSender.sendMessage("You retrieve a bar of bronze.")
        player.itemAssistant.addItem(StaticItemList.BRONZE_BAR, ORE_AMOUNT)

        if (stage == STAGE_SMELT_BRONZE) {
            TutorialConstants.setStage(player, STAGE_TALK_MINING_AFTER_SMELT)
            showTutorialChatbox(
                player,
                "",
                "Speak to the Mining Instructor and he'll show you how to make",
                "it into a weapon.",
                "",
                "You've made a bronze bar!"
            )
            player.packetSender.createArrowToNpc(StaticNpcList.MINING_INSTRUCTOR, HEADICON_MINING_INDEX)
        }
    }

    private companion object {
        const val ORE_AMOUNT = 1
    }
}
