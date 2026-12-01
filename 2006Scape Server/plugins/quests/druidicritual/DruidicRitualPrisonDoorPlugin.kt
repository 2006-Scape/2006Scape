package plugin.quests.druidicritual

import com.rs2.GameEngine
import com.rs2.event.CycleEvent
import com.rs2.event.CycleEventContainer
import com.rs2.event.CycleEventHandler
import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ObjectFirstClickEvent
import com.rs2.game.content.StaticNpcList.SUIT_OF_ARMOUR
import com.rs2.game.content.StaticObjectList.PRISON_DOOR_2143
import com.rs2.game.content.StaticObjectList.PRISON_DOOR_2144
import com.rs2.game.content.music.sound.SoundList
import com.rs2.game.npcs.NpcHandler
import com.rs2.game.objects.Objects
import com.rs2.game.players.Player
import com.rs2.world.clip.PathFinder
import com.rs2.world.clip.Region

@SubscribesTo(ObjectFirstClickEvent::class)
class DruidicRitualPrisonDoorPlugin : EventSubscriber<ObjectFirstClickEvent> {
    override fun test(event: ObjectFirstClickEvent) =
        event.gameObject == PRISON_DOOR_2143 || event.gameObject == PRISON_DOOR_2144

    override fun subscribe(context: EventContext, player: Player, event: ObjectFirstClickEvent) {
        if (player.objectX != DOOR_X || (player.objectY != SOUTH_DOOR_Y && player.objectY != NORTH_DOOR_Y)) {
            return
        }
        if (System.currentTimeMillis() - player.doorDelay < 1200) {
            return
        }
        player.doorDelay = System.currentTimeMillis()
        player.packetSender.closeAllWindows()

        val movingEast = player.absX <= DOOR_X - 1
        if (movingEast && player.combatLevel < 55 && !hasNearbySuitOfArmour(player)) {
            spawnSuitOfArmourFromScenery(player)
            player.packetSender.sendMessage("Suddenly the suit of armour comes to life!")
            return
        }

        val targetX = if (movingEast) DOOR_X else DOOR_X - 1
        val targetY = player.objectY

        player.packetSender.sendSound(SoundList.OPEN_GATE, 100, 0)
        openDoors(player)

        player.stopPlayer = true
        val routeFound = PathFinder.getPathFinder().findRoute(player, targetX, targetY, false, 1, 1)
        if (!routeFound) {
            closeDoors(player)
            player.stopPlayer = false
            return
        }

        var ticks = 0
        CycleEventHandler.getSingleton().addEvent(player, object : CycleEvent() {
            override fun execute(container: CycleEventContainer) {
                ticks++
                val crossed = player.absX == targetX && player.absY == targetY
                if ((crossed && ticks >= 3) || ticks >= 8) {
                    closeDoors(player)
                    container.stop()
                }
            }

            override fun stop() {
                player.stopPlayer = false
            }
        }, 1)
    }

    private fun spawnSuitOfArmourFromScenery(player: Player) {
        val h = player.heightLevel
        var found: Objects? = null
        var bestDist = Int.MAX_VALUE
        for (x in 2885..2888) {
            for (y in 9826..9834) {
                for (id in 817..820) {
                    val obj = Region.getObject(id, x, y, h)
                    if (obj != null) {
                        val d = Math.abs(player.absX - x) + Math.abs(player.absY - y)
                        if (d < bestDist) {
                            bestDist = d
                            found = obj
                        }
                    }
                }
            }
        }

        val spawnX = found?.objectX ?: 2887
        val spawnY = found?.objectY ?: 9829

        if (found != null) {
            GameEngine.objectHandler.placeObject(
                Objects(-1, found.objectX, found.objectY, h, found.objectFace, found.objectType, 0)
            )
        }

        NpcHandler.spawnNpc(
            player, SUIT_OF_ARMOUR, spawnX, spawnY, h,
            0, 29, 3, 19, 19, true, false
        )

        if (found != null) {
            val orig = found
            var ticks = 0
            var restored = false
            fun restoreScenery() {
                if (!restored) {
                    restored = true
                    GameEngine.objectHandler.placeObject(
                        Objects(orig.objectId, orig.objectX, orig.objectY, h, orig.objectFace, orig.objectType, 0)
                    )
                }
            }
            CycleEventHandler.getSingleton().addEvent(player, object : CycleEvent() {
                override fun execute(container: CycleEventContainer) {
                    ticks++
                    if (!hasNearbySuitOfArmour(player) || ticks >= 200) {
                        restoreScenery()
                        container.stop()
                    }
                }

                override fun stop() {
                    restoreScenery()
                }
            }, 2)
        }
    }

    private fun hasNearbySuitOfArmour(player: Player): Boolean {
        for (npc in NpcHandler.npcs) {
            if (npc != null && !npc.isDead && npc.npcType == SUIT_OF_ARMOUR &&
                npc.heightLevel == player.heightLevel &&
                Math.abs(npc.absX - DOOR_X) <= 8 && Math.abs(npc.absY - SOUTH_DOOR_Y) <= 8
            ) {
                return true
            }
        }
        return false
    }

    private fun openDoors(player: Player) {
        Region.removeObject(PRISON_DOOR_2144, DOOR_X, SOUTH_DOOR_Y, player.heightLevel, 0, 0)
        Region.removeObject(PRISON_DOOR_2143, DOOR_X, NORTH_DOOR_Y, player.heightLevel, 0, 0)
        Region.addObject(PRISON_DOOR_2144, DOOR_X, SOUTH_DOOR_Y, player.heightLevel, 0, 3, false)
        Region.addObject(PRISON_DOOR_2143, DOOR_X, NORTH_DOOR_Y, player.heightLevel, 0, 1, false)
        GameEngine.objectHandler.placeObject(Objects(PRISON_DOOR_2144, DOOR_X, SOUTH_DOOR_Y, player.heightLevel, 3, 0, 0))
        GameEngine.objectHandler.placeObject(Objects(PRISON_DOOR_2143, DOOR_X, NORTH_DOOR_Y, player.heightLevel, 1, 0, 0))
    }

    private fun closeDoors(player: Player) {
        Region.removeObject(PRISON_DOOR_2144, DOOR_X, SOUTH_DOOR_Y, player.heightLevel, 0, 3)
        Region.removeObject(PRISON_DOOR_2143, DOOR_X, NORTH_DOOR_Y, player.heightLevel, 0, 1)
        Region.addObject(PRISON_DOOR_2144, DOOR_X, SOUTH_DOOR_Y, player.heightLevel, 0, 0, false)
        Region.addObject(PRISON_DOOR_2143, DOOR_X, NORTH_DOOR_Y, player.heightLevel, 0, 0, false)
        GameEngine.objectHandler.placeObject(Objects(PRISON_DOOR_2144, DOOR_X, SOUTH_DOOR_Y, player.heightLevel, 0, 0, 0))
        GameEngine.objectHandler.placeObject(Objects(PRISON_DOOR_2143, DOOR_X, NORTH_DOOR_Y, player.heightLevel, 0, 0, 0))
    }

    private companion object {
        const val DOOR_X = 2889
        const val SOUTH_DOOR_Y = 9830
        const val NORTH_DOOR_Y = 9831
    }
}
