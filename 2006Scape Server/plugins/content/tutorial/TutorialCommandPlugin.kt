package plugin.content.tutorial

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.DeveloperCommandEvent
import com.rs2.game.players.Player

/**
 * Handles the `::tutprog` developer command inside the Tutorial Island plugin suite.
 */
@SubscribesTo(DeveloperCommandEvent::class)
class TutorialCommandPlugin : EventSubscriber<DeveloperCommandEvent> {
    override fun test(event: DeveloperCommandEvent): Boolean = event.name.equals("tutprog", ignoreCase = true)

    override fun subscribe(context: EventContext, player: Player, event: DeveloperCommandEvent) {
        if (event.arguments.isEmpty()) {
            player.packetSender.sendMessage("You must specify an ID: ::tutprog 10")
            return
        }
        val stage = event.arguments[0].toIntOrNull()
        if (stage == null) {
            player.packetSender.sendMessage("Invalid tutorial stage: ${event.arguments[0]}")
            return
        }
        TutorialConstants.setStage(player, stage)
    }
}
