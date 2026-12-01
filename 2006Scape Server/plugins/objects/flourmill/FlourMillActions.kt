package plugin.objects.flourmill

import com.rs2.event.CycleEvent
import com.rs2.event.CycleEventContainer
import com.rs2.event.CycleEventHandler
import com.rs2.game.content.StaticItemList.GRAIN
import com.rs2.game.content.StaticItemList.POT
import com.rs2.game.content.StaticItemList.POT_OF_FLOUR
import com.rs2.game.content.StaticObjectList.FLOUR_BIN
import com.rs2.game.content.StaticObjectList.NULL_1781
import com.rs2.game.players.Player
import com.rs2.world.clip.Region

internal object FlourMillActions {
    private const val LIMIT = 30
    private const val BIN_X = 3166
    private const val BIN_Y = 3306

    fun addGrain(player: Player, itemId: Int) {
        if (itemId != GRAIN) {
            player.packetSender.sendMessage("Nothing interesting happens.")
            return
        }

        val grain = FlourMillPluginState.grain(player)
        val flour = FlourMillPluginState.flour(player)
        if (grain == LIMIT - flour || flour == LIMIT) {
            player.packetSender.sendMessage("You can't put anymore grain into the hopper.")
            return
        }

        player.startAnimation(832)
        player.itemAssistant.deleteItem(GRAIN, 1)
        FlourMillPluginState.setGrain(player, grain + 1)
        player.packetSender.sendMessage("You put the grain in the hopper.")
    }

    fun operateHopper(player: Player) {
        val grain = FlourMillPluginState.grain(player)
        val flour = FlourMillPluginState.flour(player)
        if (grain <= 0) {
            player.startAnimation(832)
            player.packetSender.sendMessage("You operate the hopper. Nothing interesting happens.")
            return
        }

        if (flour == LIMIT) {
            player.packetSender.sendMessage("There is currently too much grain in the hopper.")
            return
        }

        player.packetSender.sendMessage("You operate the hopper. The grain slides down the chute.")
        player.startAnimation(832)
        CycleEventHandler.getSingleton().addEvent(player, object : CycleEvent() {
            override fun execute(container: CycleEventContainer) {
                if (player.disconnected || player.distanceToPoint(BIN_X, BIN_Y) > 60) {
                    container.stop()
                    return
                }
                if (player.heightLevel == 2) return
                if (player.heightLevel == 0) {
                    player.packetSender.`object`(FLOUR_BIN, BIN_X, BIN_Y, 0, 10)
                    Region.addObject(FLOUR_BIN, BIN_X, BIN_Y, 0, 10, 0, false)
                    container.stop()
                }
            }

            override fun stop() = Unit
        }, 1)

        FlourMillPluginState.setFlour(player, (flour + grain).coerceAtMost(LIMIT))
        FlourMillPluginState.setGrain(player, 0)
    }

    fun collectFlour(player: Player) {
        val flour = FlourMillPluginState.flour(player)
        if (player.itemAssistant.playerHasItem(POT, 1) && flour > 0) {
            player.itemAssistant.deleteItem(POT, 1)
            player.itemAssistant.addItem(POT_OF_FLOUR, 1)
            player.packetSender.sendMessage("You fill a pot with flour from the bin.")
            val remainingFlour = (flour - 1).coerceAtLeast(0)
            FlourMillPluginState.setFlour(player, remainingFlour)
            if (remainingFlour == 0) {
                player.packetSender.`object`(NULL_1781, BIN_X, BIN_Y, 0, 10)
                Region.addObject(NULL_1781, BIN_X, BIN_Y, 0, 10, 0, false)
                player.packetSender.sendMessage("The flour bin is now empty.")
            }
        } else {
            player.packetSender.sendMessage("You don't have an empty pot to fill flour with.")
        }
    }
}
