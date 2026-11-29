package plugin.quests.druidicritual

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.QuestStatusEvent
import com.rs2.game.content.quests.QuestAssistant
import com.rs2.game.players.Player
import plugin.quests.druidicritual.DruidicRitualConstants.PLUGIN_ID
import plugin.quests.druidicritual.DruidicRitualConstants.QUEST_LIST_STRING_ID
import plugin.quests.druidicritual.DruidicRitualConstants.STAGE_COMPLETE
import plugin.quests.druidicritual.DruidicRitualConstants.STAGE_NOT_STARTED
import plugin.quests.druidicritual.DruidicRitualConstants.STAGE_RETURN_TO_KAQEMEEX

@SubscribesTo(QuestStatusEvent::class)
class DruidicRitualQuestStatusPlugin : EventSubscriber<QuestStatusEvent> {
    override fun subscribe(context: EventContext, player: Player, event: QuestStatusEvent) {
        val stage = player.pluginData.getInt(PLUGIN_ID, QuestAssistant.STAGE_KEY, STAGE_NOT_STARTED)
        val color = when {
            stage >= STAGE_COMPLETE -> COMPLETE_COLOR
            stage in 1..STAGE_RETURN_TO_KAQEMEEX -> IN_PROGRESS_COLOR
            else -> NOT_STARTED_COLOR
        }
        player.packetSender.sendString("Druidic Ritual", QUEST_LIST_STRING_ID)
        player.packetSender.sendColor(QUEST_LIST_STRING_ID, color)
        player.packetSender.sendConfig(QUEST_VARP_ID, stage)
    }

    private companion object {
        const val QUEST_VARP_ID = 80
        const val NOT_STARTED_COLOR = 31 shl 10
        const val IN_PROGRESS_COLOR = (31 shl 10) or (31 shl 5)
        const val COMPLETE_COLOR = 31 shl 5
    }
}
