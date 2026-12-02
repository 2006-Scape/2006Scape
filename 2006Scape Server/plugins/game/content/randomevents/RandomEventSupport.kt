package plugin.game.content.randomevents

import com.rs2.game.npcs.Npc
import com.rs2.game.npcs.NpcHandler
import com.rs2.game.players.Player
import com.rs2.util.Misc
import com.rs2.world.clip.Region
import java.util.Collections
import java.util.WeakHashMap

object RandomEventSupport {
    const val PLUGIN_ID = "randomevents"
    const val RANDOM_ACTIONS_KEY = "randomActions"
    const val FORESTER_REWARDED_KEY = "foresterRewarded"

    private const val BLOCKED_CLIP_MASK = 0x200000 or 0x40000 or 0x100 or 0x20000 or 0x80000

    private val FAIL_COORDS = arrayOf(
        intArrayOf(3333, 3333),
        intArrayOf(3196, 3193),
        intArrayOf(3084, 3549),
        intArrayOf(2974, 3346),
        intArrayOf(2781, 3506),
        intArrayOf(2810, 3508)
    )

    private val ADJACENT_OFFSETS = arrayOf(
        intArrayOf(0, 1),
        intArrayOf(1, 0),
        intArrayOf(0, -1),
        intArrayOf(-1, 0),
        intArrayOf(1, 1),
        intArrayOf(-1, 1),
        intArrayOf(1, -1),
        intArrayOf(-1, -1)
    )

    class PlayerRandomState {
        var nextThreshold: Int = 350 + Misc.random(100)
        var sandwichItemType: Int = -1
        var hasSandwichLady: Boolean = false
        var sandwichNpcSlot: Int = -1
        var chickenNpcSlot: Int = -1
        var riverTrollNpcSlot: Int = -1
        var rockGolemNpcSlot: Int = -1
        var treeSpiritNpcSlot: Int = -1
        var shadeNpcSlot: Int = -1
        var zombieNpcSlot: Int = -1
        var genieNpcSlot: Int = -1
        var choirNpcSlot: Int = -1
        var frogNpcSlots: MutableList<Int> = mutableListOf()
        var foresterTargetPheasant: Int = -1
        var foresterKilledPheasant = BooleanArray(4)
        var foresterCanLeave: Boolean = false
    }

    private val sessionStates = Collections.synchronizedMap(WeakHashMap<Player, PlayerRandomState>())

    fun state(player: Player): PlayerRandomState {
        return sessionStates.computeIfAbsent(player) { PlayerRandomState() }
    }

    fun getRandomActions(player: Player): Int {
        return player.pluginData.getInt(PLUGIN_ID, RANDOM_ACTIONS_KEY, 0)
    }

    fun setRandomActions(player: Player, value: Int) {
        player.pluginData.putInt(PLUGIN_ID, RANDOM_ACTIONS_KEY, value)
    }

    fun resetRandomActions(player: Player) {
        setRandomActions(player, 0)
        state(player).nextThreshold = 350 + Misc.random(100)
    }

    fun failEvent(player: Player) {
        val coords = FAIL_COORDS[Misc.random(FAIL_COORDS.size - 1)]
        player.teleportToX = coords[0]
        player.teleportToY = coords[1]
        player.heightLevel = 0
        player.packetSender.sendMessage("You wake up in a strange location...")
        resetRandomActions(player)
        player.packetSender.closeAllWindows()
    }

    fun isNpcActive(player: Player, slot: Int): Boolean {
        if (slot <= 0 || slot >= NpcHandler.npcs.size) return false
        val npc = NpcHandler.npcs[slot] ?: return false
        if (npc.isDead || npc.applyDead || npc.HP <= 0) return false
        return npc.heightLevel == player.heightLevel && player.distanceToPoint(npc.absX, npc.absY) <= 16
    }

    fun findSpawnTile(player: Player): Pair<Int, Int> {
        val start = Misc.random(ADJACENT_OFFSETS.size - 1)
        for (i in ADJACENT_OFFSETS.indices) {
            val offset = ADJACENT_OFFSETS[(start + i) % ADJACENT_OFFSETS.size]
            val x = player.absX + offset[0]
            val y = player.absY + offset[1]
            if ((Region.getClipping(x, y, player.heightLevel) and BLOCKED_CLIP_MASK) == 0) {
                return x to y
            }
        }
        return player.absX to player.absY
    }

    data class CombatNpcTier(
        val minCombat: Int,
        val maxCombat: Int,
        val npcId: Int,
        val hitpoints: Int,
        val maxHit: Int,
        val attack: Int? = null,
        val defence: Int? = null
    )

    fun spawnScaledCombatNpc(
        player: Player,
        tiers: List<CombatNpcTier>,
        forceChat: String? = null,
        attackOverride: ((Player, CombatNpcTier) -> Int)? = null,
        defenceOverride: ((Player, CombatNpcTier) -> Int)? = null
    ): Npc? {
        val tier = tiers.firstOrNull { player.combatLevel in it.minCombat..it.maxCombat } ?: return null
        val attack = attackOverride?.invoke(player, tier) ?: tier.attack ?: (tier.maxHit * 10)
        val defence = defenceOverride?.invoke(player, tier) ?: tier.defence ?: (tier.maxHit * 10)
        val (spawnX, spawnY) = findSpawnTile(player)
        val npc = NpcHandler.spawnNpcReturn(
            player,
            tier.npcId,
            spawnX,
            spawnY,
            player.heightLevel,
            0,
            tier.hitpoints,
            tier.maxHit,
            attack,
            defence,
            true,
            false
        ) ?: return null
        if (forceChat != null) {
            npc.forceChat(forceChat)
        }
        return npc
    }

    fun despawnNpcSlot(slot: Int) {
        if (slot <= 0 || slot >= NpcHandler.npcs.size) return
        val npc = NpcHandler.npcs[slot] ?: return
        npc.absX = 0
        npc.absY = 0
        npc.isDead = true
        npc.applyDead = true
        NpcHandler.npcs[slot] = null
    }
}
