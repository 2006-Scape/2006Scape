package plugin.game.content.randomevents

import com.rs2.game.content.StaticNpcList.ZANARIS_CHOIR
import com.rs2.game.npcs.NpcHandler
import com.rs2.game.players.Player
import com.rs2.util.Misc

object ZanarisChoirPlugin {
    private val CHOIR_LINES = arrayOf(
        "Where are you going?",
        "Can we come too?",
        "La la la...",
        "Do you always resort to violence so quickly?",
        "If you should think of cutting a tree...",
        "What a lovely day in Zanaris!"
    )

    fun isInZanaris(player: Player): Boolean {
        return player.absX in 2368..2495 && player.absY in 4352..4479
    }

    fun randomLine(): String = CHOIR_LINES[Misc.random(CHOIR_LINES.size - 1)]

    fun spawn(player: Player): Boolean {
        if (!isInZanaris(player)) return false
        val state = RandomEventSupport.state(player)
        if (RandomEventSupport.isNpcActive(player, state.choirNpcSlot)) {
            return false
        }
        val (spawnX, spawnY) = RandomEventSupport.findSpawnTile(player)
        val npc = NpcHandler.spawnNpcReturn(
            player,
            ZANARIS_CHOIR,
            spawnX,
            spawnY,
            player.heightLevel,
            0,
            0,
            0,
            0,
            0,
            false,
            false
        ) ?: return false
        npc.forceChat(randomLine())
        state.choirNpcSlot = npc.npcId
        return true
    }
}
