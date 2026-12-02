package plugin.game.content.randomevents

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.NpcTickSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.NpcTickEvent
import com.rs2.game.content.StaticNpcList.FROG_PRINCE
import com.rs2.game.content.StaticNpcList.FROG_PRINCESS
import com.rs2.game.content.StaticNpcList.GENIE
import com.rs2.game.content.StaticNpcList.SANDWICH_LADY
import com.rs2.game.content.StaticNpcList.ZANARIS_CHOIR
import com.rs2.game.npcs.Npc
import com.rs2.game.npcs.NpcHandler
import com.rs2.game.players.Player
import com.rs2.game.players.PlayerHandler
import com.rs2.util.Misc

@SubscribesTo(NpcTickEvent::class)
class RandomEventFollowPlugin : EventSubscriber<NpcTickEvent>, NpcTickSubscriber {

    private val remainingTicks = IntArray(NpcHandler.npcs.size)

    companion object {
        private const val CHOIR_DURATION_TICKS = 30
        private const val FOLLOW_DURATION_TICKS = 100
        private const val MAX_FOLLOW_DISTANCE = 16
    }

    override fun npcTypes() = intArrayOf(GENIE, SANDWICH_LADY, FROG_PRINCE, FROG_PRINCESS, ZANARIS_CHOIR)

    override fun test(event: NpcTickEvent): Boolean {
        return event.npc.spawnedBy > 0 && event.npc.npcType in npcTypes()
    }

    override fun subscribe(context: EventContext, player: Player?, event: NpcTickEvent) {
        val index = event.index
        val npc = event.npc
        if (index <= 0 || index >= remainingTicks.size) return

        val owner = findOwner(npc)
        if (owner == null ||
            owner.disconnected ||
            owner.heightLevel != npc.heightLevel ||
            owner.distanceToPoint(npc.absX, npc.absY) > MAX_FOLLOW_DISTANCE ||
            (npc.npcType == ZANARIS_CHOIR && !ZanarisChoirPlugin.isInZanaris(owner))
        ) {
            despawn(index, npc, owner)
            event.cancelTick()
            return
        }

        if (remainingTicks[index] <= 0) {
            remainingTicks[index] = if (npc.npcType == ZANARIS_CHOIR) CHOIR_DURATION_TICKS else FOLLOW_DURATION_TICKS
        }
        remainingTicks[index]--
        if (remainingTicks[index] <= 0) {
            despawn(index, npc, owner)
            event.cancelTick()
            return
        }

        npc.facePlayer(owner)
        NpcHandler.followPlayer(index, owner)

        if (npc.npcType == ZANARIS_CHOIR && remainingTicks[index] % 7 == 0) {
            npc.forceChat(ZanarisChoirPlugin.randomLine())
        } else if (npc.npcType == GENIE && remainingTicks[index] % 20 == 0) {
            npc.forceChat("Greetings, ${GeniePlugin.titleFor(owner)} ${owner.playerName}!")
        } else if (npc.npcType == SANDWICH_LADY && remainingTicks[index] % 20 == 0) {
            npc.forceChat("Allo ${owner.playerName}! Have a treat on me!")
        } else if ((npc.npcType == FROG_PRINCE || npc.npcType == FROG_PRINCESS) && remainingTicks[index] % 20 == 0) {
            npc.forceChat("Ribbit! Please help me, ${owner.playerName}!")
        }
    }

    private fun findOwner(npc: Npc): Player? {
        for (p in PlayerHandler.players) {
            if (p != null && p.id == npc.spawnedBy) {
                return p
            }
        }
        return null
    }

    private fun despawn(index: Int, npc: Npc, owner: Player?) {
        remainingTicks[index] = 0
        RandomEventSupport.despawnNpcSlot(index)
        if (owner != null) {
            val state = RandomEventSupport.state(owner)
            when (npc.npcType) {
                ZANARIS_CHOIR -> state.choirNpcSlot = -1
                GENIE -> state.genieNpcSlot = -1
                SANDWICH_LADY -> {
                    state.sandwichNpcSlot = -1
                    state.hasSandwichLady = false
                    state.sandwichItemType = -1
                }
                FROG_PRINCE, FROG_PRINCESS -> {
                    for (slot in state.frogNpcSlots) {
                        if (slot != index) {
                            RandomEventSupport.despawnNpcSlot(slot)
                        }
                    }
                    state.frogNpcSlots.clear()
                }
            }
        }
    }
}
