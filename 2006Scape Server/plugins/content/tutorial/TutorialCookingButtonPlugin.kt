package plugin.content.tutorial

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ButtonActionEvent
import com.rs2.game.players.Player
import plugin.content.tutorial.TutorialConstants.BUTTON_COOK_1
import plugin.content.tutorial.TutorialConstants.BUTTON_COOK_10
import plugin.content.tutorial.TutorialConstants.BUTTON_COOK_5
import plugin.content.tutorial.TutorialConstants.BUTTON_COOK_ALL

/**
 * Handles cook-amount buttons on Tutorial Island.
 */
@SubscribesTo(ButtonActionEvent::class)
class TutorialCookingButtonPlugin : EventSubscriber<ButtonActionEvent> {
    override fun test(event: ButtonActionEvent): Boolean =
        event.button == BUTTON_COOK_1 ||
            event.button == BUTTON_COOK_5 ||
            event.button == BUTTON_COOK_10 ||
            event.button == BUTTON_COOK_ALL

    override fun subscribe(context: EventContext, player: Player, event: ButtonActionEvent) {
        if (!TutorialConstants.inTutorial(player)) {
            return
        }
        val amount = when (event.button) {
            BUTTON_COOK_1 -> AMOUNT_1
            BUTTON_COOK_5 -> AMOUNT_5
            BUTTON_COOK_10 -> AMOUNT_10
            BUTTON_COOK_ALL -> AMOUNT_ALL
            else -> return
        }
        TutorialCookingPlugin.cookAmount(player, amount)
    }

    private companion object {
        const val AMOUNT_1 = 1
        const val AMOUNT_5 = 5
        const val AMOUNT_10 = 10
        const val AMOUNT_ALL = 28
    }
}
