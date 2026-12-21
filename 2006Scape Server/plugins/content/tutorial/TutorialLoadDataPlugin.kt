package plugin.content.tutorial

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.PlayerLoadDataEvent
import com.rs2.game.players.Player
import plugin.content.tutorial.TutorialConstants.CAN_WALK_KEY
import plugin.content.tutorial.TutorialConstants.CLOSE_INTERFACE_KEY
import plugin.content.tutorial.TutorialConstants.LEGACY_STAGE_COMPLETE
import plugin.content.tutorial.TutorialConstants.PLUGIN_ID
import plugin.content.tutorial.TutorialConstants.SHRIMP_BURNED_KEY
import plugin.content.tutorial.TutorialConstants.STAGE_APPEARANCE
import plugin.content.tutorial.TutorialConstants.STAGE_COMPLETE
import plugin.content.tutorial.TutorialConstants.STAGE_KEY

/**
 * Migrates legacy Tutorial Island save fields and restores plugin-backed Tutorial Island state.
 */
@SubscribesTo(PlayerLoadDataEvent::class)
class TutorialLoadDataPlugin : EventSubscriber<PlayerLoadDataEvent> {
    override fun subscribe(context: EventContext, player: Player, event: PlayerLoadDataEvent) {
        val currentStage = player.pluginData.getInt(PLUGIN_ID, STAGE_KEY, -1)
        if (currentStage >= 0) {
            val normalized = if (currentStage == LEGACY_STAGE_COMPLETE) STAGE_COMPLETE else currentStage
            if (normalized != currentStage) {
                player.pluginData.putInt(PLUGIN_ID, STAGE_KEY, normalized)
            }
            player.tutorialProgress = normalized
        } else {
            val legacyStage = event.getLegacyString(LEGACY_STAGE_KEY, "")?.toIntOrNull()
                ?: player.tutorialProgress
            val stage = when {
                legacyStage == LEGACY_STAGE_COMPLETE -> STAGE_COMPLETE
                legacyStage >= STAGE_APPEARANCE -> legacyStage
                else -> STAGE_APPEARANCE
            }
            player.pluginData.putInt(PLUGIN_ID, STAGE_KEY, stage)
            player.tutorialProgress = stage
        }

        if (player.pluginData.getInt(PLUGIN_ID, SHRIMP_BURNED_KEY, 0) == FLAG_SET) {
            player.cookStage1 = COOK_STAGE_BURNED
        }

        val canWalk = loadBooleanOrMigrate(player, event, CAN_WALK_KEY, LEGACY_CAN_WALK_KEY, player.canWalkTutorial)
        player.canWalkTutorial = canWalk

        val closeInterface = loadBooleanOrMigrate(
            player,
            event,
            CLOSE_INTERFACE_KEY,
            LEGACY_CLOSE_INTERFACE_KEY,
            player.closeTutorialInterface
        )
        player.closeTutorialInterface = closeInterface
    }

    private fun loadBooleanOrMigrate(
        player: Player,
        event: PlayerLoadDataEvent,
        pluginKey: String,
        legacyKey: String,
        defaultValue: Boolean
    ): Boolean {
        val saved = player.pluginData.getString(PLUGIN_ID, pluginKey, null)
        if (saved != null) {
            return saved.toBoolean()
        }
        val legacy = event.getLegacyString(legacyKey, "")
        val resolved = if (legacy.isNotEmpty()) legacy.toBoolean() else defaultValue
        player.pluginData.putBoolean(PLUGIN_ID, pluginKey, resolved)
        return resolved
    }

    private companion object {
        const val LEGACY_STAGE_KEY = "tutorial-progress"
        const val LEGACY_CAN_WALK_KEY = "canWalkTutorial"
        const val LEGACY_CLOSE_INTERFACE_KEY = "closeTutorialInterface"
        const val FLAG_SET = 1
        const val COOK_STAGE_BURNED = 0
    }
}
