package plugin.objects.flourmill

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.PlayerObjectsLoadedEvent
import com.rs2.game.content.StaticObjectList.FLOUR_BIN
import com.rs2.game.players.Player

@SubscribesTo(PlayerObjectsLoadedEvent::class)
class FlourMillRegionPlugin : EventSubscriber<PlayerObjectsLoadedEvent> {
    override fun subscribe(context: EventContext, player: Player, event: PlayerObjectsLoadedEvent) {
        if (player.heightLevel == 0 && FlourMillPluginState.flour(player) > 0) {
            player.packetSender.checkObjectSpawn(FLOUR_BIN, 3166, 3306, 0, 10)
        }
    }
}
