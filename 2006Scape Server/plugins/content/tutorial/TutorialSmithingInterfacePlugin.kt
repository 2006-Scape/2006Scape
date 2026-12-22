package plugin.content.tutorial

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.SmithingInterfaceEvent
import com.rs2.game.content.StaticItemList
import com.rs2.game.players.Player
import plugin.content.tutorial.TutorialConstants.STAGE_SMITH_DAGGER
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Handles the Tutorial Island bronze dagger smithing prompt.
 */
@SubscribesTo(SmithingInterfaceEvent::class)
class TutorialSmithingInterfacePlugin : EventSubscriber<SmithingInterfaceEvent> {
    override fun test(event: SmithingInterfaceEvent): Boolean = event.barItemId == StaticItemList.BRONZE_BAR

    override fun subscribe(context: EventContext, player: Player, event: SmithingInterfaceEvent) {
        if (!TutorialConstants.inTutorial(player)) return
        if (TutorialConstants.getStage(player) == STAGE_SMITH_DAGGER) {
            showTutorialChatbox(
                player,
                "Now you have the Smithing menu open, you will see a list of all",
                "the things you can make. Only the dagger can be made at your",
                "skill level, this is shown by the white text under it. You'll need",
                "to select the dagger to continue.",
                "Smithing a dagger"
            )
        }
    }
}
