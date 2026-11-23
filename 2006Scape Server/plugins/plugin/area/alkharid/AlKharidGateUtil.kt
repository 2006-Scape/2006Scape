package plugin.area.alkharid

import com.rs2.event.CycleEvent
import com.rs2.event.CycleEventContainer
import com.rs2.event.CycleEventHandler
import com.rs2.GameEngine
import com.rs2.game.content.StaticItemList
import com.rs2.game.content.StaticNpcList
import com.rs2.game.content.StaticObjectList
import com.rs2.game.content.music.sound.SoundList
import com.rs2.game.objects.Objects
import com.rs2.game.players.Player
import com.rs2.world.clip.PathFinder
import com.rs2.world.clip.Region

object AlKharidGateUtil {

    const val GATE_SOUTH = StaticObjectList.GATE_2882
    const val GATE_NORTH = StaticObjectList.GATE_2883
    const val BORDER_GUARD_1 = StaticNpcList.BORDER_GUARD
    const val BORDER_GUARD_2 = StaticNpcList.BORDER_GUARD_926
    const val TOLL_COINS = 10
    const val COINS_ID = StaticItemList.COINS_995

    fun Player.hasCompletedPrinceAli(): Boolean = this.princeAli >= 1

    fun Player.hasTollCoins(): Boolean = this.itemAssistant.playerHasItem(COINS_ID, TOLL_COINS)

    fun Player.payToll(): Boolean {
        if (!hasTollCoins()) return false
        this.itemAssistant.deleteItem(COINS_ID, this.itemAssistant.getItemSlot(COINS_ID), TOLL_COINS)
        return true
    }

    fun isNearGate(player: Player): Boolean {
        return (player.absX in 3266..3269) && (player.absY in 3225..3230)
    }

    fun buildPathToGate(player: Player, movingEast: Boolean): List<Pair<Int, Int>> {
        val gateY = if (player.absY >= 3228) 3228 else 3227
        val entranceX = if (movingEast) 3267 else 3268
        val exitX = if (movingEast) 3268 else 3267
        val bypassX = if (movingEast) 3266 else 3269

        val steps = mutableListOf<Pair<Int, Int>>()
        var curX = player.absX
        var curY = player.absY

        // 1. If player is directly behind a guard on the sentry line (X = 3267 or 3268, Y >= 3229 or Y <= 3226),
        // step outward to the bypass column first so we don't walk straight through the guard
        if (curX == entranceX && (curY >= 3229 || curY <= 3226)) {
            curX = bypassX
            steps.add(Pair(curX, curY))
        }

        // 2. Align Y onto the road (3227 or 3228)
        while (curY != gateY) {
            curY += if (gateY > curY) 1 else -1
            steps.add(Pair(curX, curY))
        }

        // 3. Align X to the gate entrance tile
        while (curX != entranceX) {
            curX += if (entranceX > curX) 1 else -1
            steps.add(Pair(curX, curY))
        }

        // 4. Step through the gate
        steps.add(Pair(exitX, gateY))

        return steps
    }

    fun passThroughGate(player: Player) {
        if (System.currentTimeMillis() - player.doorDelay < 1200) {
            return
        }
        player.doorDelay = System.currentTimeMillis()
        player.packetSender.closeAllWindows()

        val movingEast = player.absX <= 3267
        val steps = buildPathToGate(player, movingEast)

        // Play gate opening sound
        player.packetSender.sendSound(SoundList.OPEN_GATE, 100, 0)

        // Open both gates for this player's scene and remove their server-side
        // clipping too, so the route can actually cross the gate line.
        Region.removeObject(GATE_SOUTH, 3268, 3227, player.heightLevel, 0, 0)
        Region.removeObject(GATE_NORTH, 3268, 3228, player.heightLevel, 0, 0)
        Region.addObject(GATE_SOUTH, 3268, 3227, player.heightLevel, 0, 3, false)
        Region.addObject(GATE_NORTH, 3268, 3228, player.heightLevel, 0, 1, false)
        GameEngine.objectHandler.placeObject(Objects(GATE_SOUTH, 3268, 3227, player.heightLevel, 3, 0, 0))
        GameEngine.objectHandler.placeObject(Objects(GATE_NORTH, 3268, 3228, player.heightLevel, 1, 0, 0))

        // Prevent client click packets from disrupting the transit.
        player.stopPlayer = true

        val targetX = steps.last().first
        val targetY = steps.last().second
        val routeFound = PathFinder.getPathFinder().findRoute(player, targetX, targetY, false, 1, 1)
        if (!routeFound) {
            closeGateForPlayer(player)
            player.stopPlayer = false
            return
        }

        var ticks = 0
        CycleEventHandler.getSingleton().addEvent(player, object : CycleEvent() {
            override fun execute(container: CycleEventContainer) {
                ticks++
                val crossedGate = player.absX == targetX && player.absY == targetY
                // Keep the open state visible long enough for the client to
                // render the swing, even when the player is already at the exit tile.
                if ((crossedGate && ticks >= 3) || ticks >= 8) {
                    closeGateForPlayer(player)
                    container.stop()
                }
            }

            override fun stop() {
                player.stopPlayer = false
            }
        }, 1)
    }

    private fun closeGateForPlayer(player: Player) {
        Region.removeObject(GATE_SOUTH, 3268, 3227, player.heightLevel, 0, 3)
        Region.removeObject(GATE_NORTH, 3268, 3228, player.heightLevel, 0, 1)
        Region.addObject(GATE_SOUTH, 3268, 3227, player.heightLevel, 0, 0, false)
        Region.addObject(GATE_NORTH, 3268, 3228, player.heightLevel, 0, 0, false)
        GameEngine.objectHandler.placeObject(Objects(GATE_SOUTH, 3268, 3227, player.heightLevel, 0, 0, 0))
        GameEngine.objectHandler.placeObject(Objects(GATE_NORTH, 3268, 3228, player.heightLevel, 0, 0, 0))
    }
}
