package plugin.npc.imp

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.NpcTickSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.NpcTickEvent
import com.rs2.game.content.StaticNpcList.IMP
import com.rs2.game.content.StaticNpcList.IMP_709
import com.rs2.game.npcs.Npc
import com.rs2.game.npcs.NpcHandler
import com.rs2.game.players.Player
import com.rs2.game.players.PlayerHandler
import com.rs2.util.Misc
import com.rs2.world.clip.PathFinder
import com.rs2.world.clip.Region

@SubscribesTo(NpcTickEvent::class)
class ImpTeleportPlugin : EventSubscriber<NpcTickEvent>, NpcTickSubscriber {

    private val timers = IntArray(NpcHandler.npcs.size)
    private val lastDamageTimes = LongArray(NpcHandler.npcs.size)

    override fun npcTypes() = intArrayOf(IMP, IMP_709)

    override fun test(event: NpcTickEvent) = event.npc.npcType == IMP || event.npc.npcType == IMP_709

    override fun subscribe(context: EventContext, player: Player?, event: NpcTickEvent) {
        if (processImp(event.index, event.npc)) {
            event.cancelTick()
        }
    }

    private fun processImp(index: Int, npc: Npc): Boolean {
        if (index < 0 || index >= timers.size) return false

        if (npc.isDead || npc.HP <= 0) {
            timers[index] = SPAWN_TIMER_TICKS
            lastDamageTimes[index] = npc.lastDamageTaken
            return false
        }

        if (timers[index] <= 0) {
            timers[index] = SPAWN_TIMER_TICKS
        }

        // Authentic 2006 RS2: 1/10 chance to teleport when taking non-lethal damage
        if (npc.lastDamageTaken > 0 && npc.lastDamageTaken != lastDamageTimes[index]) {
            lastDamageTimes[index] = npc.lastDamageTaken
            if (npc.freezeTimer <= 0 && Misc.random(9) == 0 && tryTeleport(index, npc)) {
                return true
            }
        }

        // Authentic 2006 RS2: 70 ticks on spawn, 50-200 ticks thereafter; 1/2 chance if out of combat > 8 ticks
        timers[index]--
        if (timers[index] == 0) {
            timers[index] = Misc.random(MIN_TIMER_TICKS, MAX_TIMER_TICKS)
            val outOfCombat = System.currentTimeMillis() - npc.lastDamageTaken > COMBAT_COOLDOWN_MS
            if (npc.freezeTimer <= 0 && npc.randomWalk && outOfCombat && Misc.random(1) == 0) {
                return tryTeleport(index, npc)
            }
        }
        return false
    }

    private fun tryTeleport(index: Int, npc: Npc): Boolean {
        for (attempt in 0 until MAX_ATTEMPTS) {
            val destX = npc.absX + Misc.random(TELEPORT_RADIUS * 2) - TELEPORT_RADIUS
            val destY = npc.absY + Misc.random(TELEPORT_RADIUS * 2) - TELEPORT_RADIUS
            if (destX == npc.absX && destY == npc.absY) continue
            if ((Region.getClipping(destX, destY, npc.heightLevel) and BLOCKED_CLIP_MASK) != 0) continue
            if (!PathFinder.getPathFinder().accessible(npc.absX, npc.absY, npc.heightLevel, destX, destY)) continue

            teleportImp(index, npc, destX, destY)
            return true
        }
        return false
    }

    private fun teleportImp(index: Int, npc: Npc, destX: Int, destY: Int) {
        val oldX = npc.absX
        val oldY = npc.absY
        for (p in PlayerHandler.players) {
            if (p == null) continue
            if (p.heightLevel == npc.heightLevel && p.distanceToPoint(oldX, oldY) <= 25) {
                p.packetSender.stillGfx(SMOKE_PUFF_GFX, oldX, oldY, npc.heightLevel, 0)
            }
            if (p.npcIndex == index || p.followNpcId == index) {
                p.combatAssistant.resetPlayerAttack()
            }
        }
        npc.underAttack = false
        npc.killerId = 0
        npc.underAttackBy = 0
        npc.walkingHome = false
        npc.moveX = 0
        npc.moveY = 0
        npc.direction = -1
        npc.facePlayer(null)
        npc.absX = destX
        npc.absY = destY
        npc.teleported = true
        npc.gfx0(SMOKE_PUFF_GFX)
    }

    private companion object {
        const val SMOKE_PUFF_GFX = 86
        const val TELEPORT_RADIUS = 20
        const val MAX_ATTEMPTS = 15
        const val SPAWN_TIMER_TICKS = 70
        const val MIN_TIMER_TICKS = 50
        const val MAX_TIMER_TICKS = 200
        const val COMBAT_COOLDOWN_MS = 4800L
        const val BLOCKED_CLIP_MASK = 0x1280180
    }
}
