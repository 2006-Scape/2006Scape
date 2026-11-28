package plugin.quests.cooksassistant

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.QuestStatusEvent
import com.rs2.game.players.Player

@SubscribesTo(QuestStatusEvent::class)
class CooksAssistantQuestStatusPlugin : EventSubscriber<QuestStatusEvent> {
    override fun subscribe(context: EventContext, player: Player, event: QuestStatusEvent) {
        val stage = player.pluginData.getInt(PLUGIN_ID, STAGE_KEY, 0)
        val color = when (stage) {
            3 -> COMPLETE_COLOR
            1, 2 -> IN_PROGRESS_COLOR
            else -> NOT_STARTED_COLOR
        }
        player.packetSender.sendString("Cook's Assistant", STRING_ID)
        player.packetSender.sendColor(STRING_ID, color)
    }

    private companion object {
        const val PLUGIN_ID = "quests.cooksassistant"
        const val STAGE_KEY = "stage"
        const val STRING_ID = 7333
        const val NOT_STARTED_COLOR = 31 shl 10
        const val IN_PROGRESS_COLOR = (31 shl 10) or (31 shl 5)
        const val COMPLETE_COLOR = 31 shl 5
    }
}
