package plugin.game.content.randomevents

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.NpcFirstClickEvent
import com.rs2.game.content.StaticNpcList.GENIE
import com.rs2.game.npcs.NpcHandler
import com.rs2.game.players.Player

@SubscribesTo(NpcFirstClickEvent::class)
class GeniePlugin : EventSubscriber<NpcFirstClickEvent> {

    companion object {
        private const val GENIE_LAMP = GenieLampItemPlugin.GENIE_LAMP

        fun titleFor(player: Player): String = if (player.playerAppearance[0] == 1) "Mistress" else "Master"

        fun spawn(player: Player): Boolean {
            if (player.inWild()) return false
            val state = RandomEventSupport.state(player)
            if (RandomEventSupport.isNpcActive(player, state.genieNpcSlot)) {
                return false
            }
            val (spawnX, spawnY) = RandomEventSupport.findSpawnTile(player)
            val npc = NpcHandler.spawnNpcReturn(
                player,
                GENIE,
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
            npc.forceChat("Greetings, ${titleFor(player)} ${player.playerName}!")
            state.genieNpcSlot = npc.npcId
            return true
        }
    }

    override fun test(event: NpcFirstClickEvent) = event.npc == GENIE

    override fun subscribe(context: EventContext, player: Player, event: NpcFirstClickEvent) {
        val state = RandomEventSupport.state(player)
        val clickedSlot = event.npcIndex
        if (state.genieNpcSlot > 0 && clickedSlot != state.genieNpcSlot) {
            player.packetSender.sendMessage("This genie is not here for you.")
            return
        }
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendNpcChat(
            GENIE,
            "Ah, so you are there, ${titleFor(player)} ${player.playerName}.",
            "Please take this lamp, and make your wish!"
        )
            .onAction {
                player.packetSender.closeAllWindows()
                player.itemAssistant.addOrDropItem(GENIE_LAMP, 1)
                RandomEventSupport.despawnNpcSlot(clickedSlot)
                state.genieNpcSlot = -1
            }
            .execute()
    }
}
