package plugin.quests.cooksassistant

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.PlayerLoadDataEvent
import com.rs2.game.players.Player

@SubscribesTo(PlayerLoadDataEvent::class)
class CooksAssistantLoadDataPlugin : EventSubscriber<PlayerLoadDataEvent> {
    override fun subscribe(context: EventContext, player: Player, event: PlayerLoadDataEvent) {
        val currentStage = player.pluginData.getInt(PLUGIN_ID, STAGE_KEY, -1)
        if (currentStage >= 0) return

        val legacyStage = event.getLegacyString(LEGACY_STAGE_KEY, "")?.toIntOrNull() ?: return
        player.pluginData.putInt(PLUGIN_ID, STAGE_KEY, legacyStage)
    }

    private companion object {
        const val PLUGIN_ID = "quests.cooksassistant"
        const val STAGE_KEY = "stage"
        const val LEGACY_STAGE_KEY = "cookAss"
    }
}
