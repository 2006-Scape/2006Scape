package plugin.content.tutorial

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.AppearanceChangeEvent
import com.rs2.game.players.Player
import plugin.content.tutorial.TutorialConstants.STAGE_APPEARANCE
import plugin.content.tutorial.TutorialConstants.STAGE_START

/**
 * Advances Tutorial Island from Character Design (`281 = 0`) to `STAGE_START` (`281 = 1`).
 */
@SubscribesTo(AppearanceChangeEvent::class)
class TutorialAppearancePlugin : EventSubscriber<AppearanceChangeEvent> {
    override fun subscribe(context: EventContext, player: Player, event: AppearanceChangeEvent) {
        if (!TutorialConstants.inTutorial(player)) return
        if (TutorialConstants.getStage(player) == STAGE_APPEARANCE) {
            TutorialConstants.setStage(player, STAGE_START)
        }
    }
}
