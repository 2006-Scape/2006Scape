package plugin.objects.dairycow

import com.rs2.event.CycleEvent
import com.rs2.event.CycleEventContainer
import com.rs2.event.CycleEventHandler
import com.rs2.game.content.StaticItemList.BUCKET
import com.rs2.game.content.StaticItemList.BUCKET_OF_MILK
import com.rs2.game.players.Player
import java.util.Collections
import java.util.WeakHashMap

/** Shared implementation for the dairy cow's object, item-on-object, and NPC interactions. */
internal object DairyCowMilking {
    private val activePlayers = Collections.newSetFromMap(WeakHashMap<Player, Boolean>())
    private val lock = Any()

    fun milk(player: Player) {
        synchronized(lock) {
            if (!activePlayers.add(player)) return
        }

        if (!player.itemAssistant.playerHasItem(BUCKET, 1)) {
            player.packetSender.sendMessage("You need a bucket in order to milk this cow.")
            synchronized(lock) { activePlayers.remove(player) }
            return
        }

        player.startAnimation(2305)
        CycleEventHandler.getSingleton().addEvent(player, object : CycleEvent() {
            override fun execute(container: CycleEventContainer) {
                if (player.itemAssistant.playerHasItem(BUCKET, 1)) {
                    player.itemAssistant.deleteItem(BUCKET, 1)
                    player.packetSender.sendMessage("You milk the cow.")
                    player.itemAssistant.addItem(BUCKET_OF_MILK, 1)
                } else {
                    player.packetSender.sendMessage("You need a bucket in order to milk this cow.")
                }
                container.stop()
            }

            override fun stop() {
                synchronized(lock) { activePlayers.remove(player) }
            }
        }, 7)
    }

}
