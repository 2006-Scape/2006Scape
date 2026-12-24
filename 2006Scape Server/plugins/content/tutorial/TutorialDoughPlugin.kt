package plugin.content.tutorial

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ItemOnItemEvent
import com.rs2.game.content.StaticItemList
import com.rs2.game.players.Player
import plugin.content.tutorial.TutorialConstants.HINT_ARROW_POSITION
import plugin.content.tutorial.TutorialConstants.RANGE_ARROW_HEIGHT
import plugin.content.tutorial.TutorialConstants.RANGE_ARROW_X
import plugin.content.tutorial.TutorialConstants.RANGE_ARROW_Y
import plugin.content.tutorial.TutorialConstants.STAGE_BAKE_BREAD
import plugin.content.tutorial.TutorialConstants.STAGE_MAKE_DOUGH
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Handles mixing flour and water into bread dough on Tutorial Island.
 */
@SubscribesTo(ItemOnItemEvent::class)
class TutorialDoughPlugin : EventSubscriber<ItemOnItemEvent> {
    override fun test(event: ItemOnItemEvent): Boolean =
        event.used == StaticItemList.BUCKET_OF_WATER && event.usedWith == StaticItemList.POT_OF_FLOUR

    override fun subscribe(context: EventContext, player: Player, event: ItemOnItemEvent) {
        if (!TutorialConstants.inTutorial(player)) {
            return
        }
        player.itemAssistant.deleteItem(StaticItemList.BUCKET_OF_WATER, ITEM_AMOUNT)
        player.itemAssistant.deleteItem(StaticItemList.POT_OF_FLOUR, ITEM_AMOUNT)
        player.itemAssistant.addItem(StaticItemList.BREAD_DOUGH, ITEM_AMOUNT)
        player.itemAssistant.addItem(StaticItemList.BUCKET, ITEM_AMOUNT)
        player.itemAssistant.addItem(StaticItemList.POT, ITEM_AMOUNT)
        if (TutorialConstants.getStage(player) == STAGE_MAKE_DOUGH) {
            TutorialConstants.setStage(player, STAGE_BAKE_BREAD)
            showTutorialChatbox(
                player,
                "Now you have made dough, you can cook it. To cook the dough",
                "use it with the range shown by the arrow. If you lose your",
                "dough, talk to Leo - he will give you more ingredients.",
                "",
                "Cooking dough"
            )
            player.packetSender.createArrow(RANGE_ARROW_X, RANGE_ARROW_Y, RANGE_ARROW_HEIGHT, HINT_ARROW_POSITION)
        }
    }

    private companion object {
        const val ITEM_AMOUNT = 1
    }
}
