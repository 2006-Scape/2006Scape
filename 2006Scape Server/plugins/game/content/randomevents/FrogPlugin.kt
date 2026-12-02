package plugin.game.content.randomevents

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.NpcFirstClickEvent
import com.rs2.game.content.StaticItemList.FROG_TOKEN
import com.rs2.game.content.StaticNpcList.FROG_2469
import com.rs2.game.content.StaticNpcList.FROG_2470
import com.rs2.game.content.StaticNpcList.FROG_2471
import com.rs2.game.content.StaticNpcList.FROG_PRINCE
import com.rs2.game.content.StaticNpcList.FROG_PRINCESS
import com.rs2.game.npcs.NpcHandler
import com.rs2.game.players.Player
import com.rs2.util.Misc

@SubscribesTo(NpcFirstClickEvent::class)
class FrogPlugin : EventSubscriber<NpcFirstClickEvent> {

    companion object {
        private val FROG_NPCS = intArrayOf(FROG_2469, FROG_2470, FROG_2471)

        fun startEvent(player: Player): Boolean {
            if (player.inWild()) return false
            val state = RandomEventSupport.state(player)
            if (state.frogNpcSlots.any { RandomEventSupport.isNpcActive(player, it) }) {
                return false
            }
            state.frogNpcSlots.clear()
            val royalFrogId = if (player.playerAppearance[0] == 1) FROG_PRINCE else FROG_PRINCESS
            val (royalX, royalY) = RandomEventSupport.findSpawnTile(player)
            val royal = NpcHandler.spawnNpcReturn(
                player,
                royalFrogId,
                royalX,
                royalY,
                player.heightLevel,
                0,
                0,
                0,
                0,
                0,
                false,
                false
            ) ?: return false
            royal.forceChat("Ribbit! Please help me, ${player.playerName}!")
            state.frogNpcSlots.add(royal.npcId)

            for (frogId in FROG_NPCS) {
                val (frogX, frogY) = RandomEventSupport.findSpawnTile(player)
                val follower = NpcHandler.spawnNpcReturn(
                    player,
                    frogId,
                    frogX,
                    frogY,
                    player.heightLevel,
                    0,
                    0,
                    0,
                    0,
                    0,
                    false,
                    false
                )
                if (follower != null) {
                    state.frogNpcSlots.add(follower.npcId)
                }
            }
            return true
        }

        private fun despawnPlayerFrogs(player: Player) {
            val state = RandomEventSupport.state(player)
            for (slot in state.frogNpcSlots) {
                RandomEventSupport.despawnNpcSlot(slot)
            }
            state.frogNpcSlots.clear()
        }
    }

    override fun test(event: NpcFirstClickEvent): Boolean {
        return event.npc == FROG_PRINCE || event.npc == FROG_PRINCESS || event.npc in FROG_NPCS
    }

    override fun subscribe(context: EventContext, player: Player, event: NpcFirstClickEvent) {
        val state = RandomEventSupport.state(player)
        if (state.frogNpcSlots.isNotEmpty() && !state.frogNpcSlots.contains(event.npcIndex)) {
            player.packetSender.sendMessage("This frog isn't speaking to you.")
            return
        }
        if (event.npc in FROG_NPCS) {
            val dialogue = player.dialogueFactory
            dialogue.clear()
            dialogue.sendNpcChat(event.npc, "Ribbit! You should speak to our royal frog.")
                .execute()
            return
        }
        val title = if (event.npc == FROG_PRINCE) "frog prince" else "frog princess"
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendNpcChat(event.npc, "Ribbit! I am a $title under a spell. Please kiss me!")
            .sendOption(
                "Alright, I'll kiss you.", {
                    dialogue.clear()
                    dialogue.sendPlayerChat("Alright, here goes nothing...")
                        .onAction {
                            player.packetSender.closeAllWindows()
                            player.itemAssistant.addOrDropItem(FROG_TOKEN, 1)
                            player.packetSender.sendMessage("The frog gives you a frog token and hops away!")
                            despawnPlayerFrogs(player)
                        }
                },
                "No way!", {
                    dialogue.clear()
                    dialogue.sendPlayerChat("No way! I'm not kissing a frog.")
                        .sendNpcChat(event.npc, "Very well... ribbit...")
                        .onAction {
                            player.packetSender.closeAllWindows()
                            despawnPlayerFrogs(player)
                        }
                }
            )
            .execute()
    }
}
