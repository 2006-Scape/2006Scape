package plugin.content.tutorial

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.NpcMagicHitEvent
import com.rs2.game.content.StaticNpcList
import com.rs2.game.players.Player
import plugin.content.tutorial.TutorialConstants.HEADICON_MAGIC_INDEX
import plugin.content.tutorial.TutorialConstants.SPELL_WIND_STRIKE_INDEX
import plugin.content.tutorial.TutorialConstants.STAGE_CAST_WIND_STRIKE
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_MAGIC_FINISH
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Handles Tutorial Island Wind Strike hit/splash progression against caged chickens.
 */
@SubscribesTo(NpcMagicHitEvent::class)
class TutorialMagicHitPlugin : EventSubscriber<NpcMagicHitEvent> {
    override fun subscribe(context: EventContext, player: Player, event: NpcMagicHitEvent) {
        if (!TutorialConstants.inTutorial(player)) return
        if (TutorialConstants.getStage(player) != STAGE_CAST_WIND_STRIKE) return
        if (event.npcType != StaticNpcList.CHICKEN_1401 || event.spellId != SPELL_WIND_STRIKE_INDEX) return

        if (event.isMagicFailed) {
            TutorialConstants.setSplashedWindStrike(player, true)
            showTutorialChatbox(
                player,
                "That's it, you cast a spell! Sadly it didn't have any effect",
                "this time, but the more you practice, the better you'll get.",
                "Repeat this process until you successfully cast the spell.",
                "Click the Wind Strike icon again and select one of the chickens.",
                "Cast Wind Strike at a chicken."
            )
        } else {
            showTutorialChatbox(
                player,
                "",
                "All you need to do is move on to the mainland. Just speak",
                "with Terrova and he'll teleport you to Lumbridge Castle.",
                "",
                "You have almost completed the tutorial!"
            )
            TutorialConstants.setStage(player, STAGE_TALK_MAGIC_FINISH)
            player.packetSender.createArrowToNpc(StaticNpcList.MAGIC_INSTRUCTOR, HEADICON_MAGIC_INDEX)
        }
    }
}
