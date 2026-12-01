package plugin.game.content.randomevents

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.NpcDeathEvent
import com.rs2.game.content.StaticNpcList.PHEASANT
import com.rs2.game.content.StaticNpcList.PHEASANT_2460
import com.rs2.game.content.StaticNpcList.PHEASANT_2461
import com.rs2.game.content.StaticNpcList.PHEASANT_2462
import com.rs2.game.players.Player

@SubscribesTo(NpcDeathEvent::class)
class RandomEventNpcDeathPlugin : EventSubscriber<NpcDeathEvent> {

    override fun subscribe(context: EventContext, player: Player, event: NpcDeathEvent) {
        CombatRandoms.onNpcDeath(player, event.npcType)
        when (event.npcType) {
            PHEASANT -> FreakyForesterPlugin.onPheasantKilled(player, 0)
            PHEASANT_2460 -> FreakyForesterPlugin.onPheasantKilled(player, 1)
            PHEASANT_2461 -> FreakyForesterPlugin.onPheasantKilled(player, 2)
            PHEASANT_2462 -> FreakyForesterPlugin.onPheasantKilled(player, 3)
        }
    }
}
