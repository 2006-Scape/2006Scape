package plugin.quests.cooksassistant

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.PlayerLoadDataEvent
import com.rs2.game.content.quests.QuestAssistant
import com.rs2.game.players.Player

import plugin.quests.cooksassistant.CooksAssistantConstants.ITEMS_GIVEN_KEY
import plugin.quests.cooksassistant.CooksAssistantConstants.PLUGIN_ID
import plugin.quests.cooksassistant.CooksAssistantConstants.STAGE_COMPLETE
import plugin.quests.cooksassistant.CooksAssistantConstants.STAGE_IN_PROGRESS
import plugin.quests.cooksassistant.CooksAssistantConstants.STAGE_NOT_STARTED

@SubscribesTo(PlayerLoadDataEvent::class)
class CooksAssistantLoadDataPlugin : EventSubscriber<PlayerLoadDataEvent> {
    override fun subscribe(context: EventContext, player: Player, event: PlayerLoadDataEvent) {
        val currentStage = player.pluginData.getInt(PLUGIN_ID, QuestAssistant.STAGE_KEY, -1)
        if (currentStage >= 0) return

        val legacyStage = event.getLegacyString(LEGACY_STAGE_KEY, "")?.toIntOrNull() ?: return
        val mappedStage = when {
            legacyStage >= 3 -> STAGE_COMPLETE
            legacyStage >= 1 -> STAGE_IN_PROGRESS
            else -> STAGE_NOT_STARTED
        }
        player.pluginData.putInt(PLUGIN_ID, QuestAssistant.STAGE_KEY, mappedStage)
        if (legacyStage == 2) {
            player.pluginData.putInt(PLUGIN_ID, ITEMS_GIVEN_KEY, 1)
        }
    }

    private companion object {
        const val LEGACY_STAGE_KEY = "cookAss"
    }
}
