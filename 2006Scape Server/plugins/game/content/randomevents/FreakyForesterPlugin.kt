package plugin.game.content.randomevents

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.NpcFirstClickEvent
import com.rs2.game.content.StaticItemList.COINS
import com.rs2.game.content.StaticItemList.LEDERHOSEN_HAT
import com.rs2.game.content.StaticItemList.LEDERHOSEN_SHORTS
import com.rs2.game.content.StaticItemList.LEDERHOSEN_TOP
import com.rs2.game.content.StaticItemList.RAW_PHEASANT
import com.rs2.game.content.StaticNpcList.FREAKY_FORESTER
import com.rs2.game.players.Player
import com.rs2.util.Misc

@SubscribesTo(NpcFirstClickEvent::class)
class FreakyForesterPlugin : EventSubscriber<NpcFirstClickEvent> {

    companion object {
        private val PHEASANT_NAMES = arrayOf("one", "two", "three", "four")

        fun teleportToLocation(player: Player) {
            player.lastX = player.absX
            player.lastY = player.absY
            player.lastH = player.heightLevel
            player.teleportToX = 2602
            player.teleportToY = 4775
            player.heightLevel = 0
            player.packetSender.sendMessage("Talk to the freaky forester to get out.")
        }

        fun getPheasantDescription(player: Player): String {
            val state = RandomEventSupport.state(player)
            if (state.foresterTargetPheasant < 0) {
                state.foresterTargetPheasant = Misc.random(3)
            }
            return "${PHEASANT_NAMES[state.foresterTargetPheasant]} tailed"
        }

        fun onPheasantKilled(player: Player, pheasantIndex: Int) {
            val state = RandomEventSupport.state(player)
            state.foresterKilledPheasant.fill(false)
            if (pheasantIndex in state.foresterKilledPheasant.indices) {
                state.foresterKilledPheasant[pheasantIndex] = true
            }
        }

        fun hasKilledAnyPheasant(player: Player): Boolean {
            val state = RandomEventSupport.state(player)
            val killed = state.foresterKilledPheasant.any { it }
            state.foresterCanLeave = killed
            return killed
        }

        fun leaveArea(player: Player) {
            val state = RandomEventSupport.state(player)
            val target = state.foresterTargetPheasant
            if (target in state.foresterKilledPheasant.indices && state.foresterKilledPheasant[target]) {
                val returnX = if (player.lastX > 0) player.lastX else 3222
                val returnY = if (player.lastY > 0) player.lastY else 3218
                val returnH = if (player.lastX > 0) player.lastH else 0
                player.playerAssistant.movePlayer(returnX, returnY, returnH)
                player.packetSender.sendMessage("Congratulations, you've completed the freaky forester event!")
                val alreadyRewarded = player.pluginData.getBoolean(
                    RandomEventSupport.PLUGIN_ID,
                    RandomEventSupport.FORESTER_REWARDED_KEY,
                    false
                )
                if (!alreadyRewarded) {
                    player.itemAssistant.addItem(LEDERHOSEN_TOP, 1)
                    player.itemAssistant.addItem(LEDERHOSEN_SHORTS, 1)
                    player.itemAssistant.addItem(LEDERHOSEN_HAT, 1)
                    player.pluginData.putBoolean(
                        RandomEventSupport.PLUGIN_ID,
                        RandomEventSupport.FORESTER_REWARDED_KEY,
                        true
                    )
                } else {
                    player.itemAssistant.addItem(COINS, 500)
                    player.packetSender.sendMessage("You have already beat the freaky forester event so you get 500 coins.")
                }
                val rawCount = player.itemAssistant.getItemAmount(RAW_PHEASANT)
                if (rawCount > 0) {
                    player.itemAssistant.deleteItem(RAW_PHEASANT, rawCount)
                }
                RandomEventSupport.resetRandomActions(player)
            } else {
                RandomEventSupport.failEvent(player)
            }
            state.foresterKilledPheasant.fill(false)
            state.foresterTargetPheasant = -1
            state.foresterCanLeave = false
        }
    }

    override fun test(event: NpcFirstClickEvent) = event.npc == FREAKY_FORESTER

    override fun subscribe(context: EventContext, player: Player, event: NpcFirstClickEvent) {
        val state = RandomEventSupport.state(player)
        val dialogue = player.dialogueFactory
        dialogue.clear()

        if (state.foresterCanLeave) {
            deleteAllRawPheasants(player)
            dialogue.sendNpcChat(
                FREAKY_FORESTER,
                "Just step through the glowing portal when you're ready",
                "to leave, and I'll ensure you get a nice reward."
            ).execute()
        } else if (hasKilledAnyPheasant(player) && player.itemAssistant.playerHasItem(RAW_PHEASANT, 1)) {
            state.foresterCanLeave = true
            deleteAllRawPheasants(player)
            dialogue.sendNpcChat(
                FREAKY_FORESTER,
                "Thank you. I take that pheasant, you can leave now."
            ).execute()
        } else {
            dialogue.sendNpcChat(
                FREAKY_FORESTER,
                "Hello there mate. Can you please kill a ${getPheasantDescription(player)} and",
                "bring it back to me and I shall let you leave."
            ).execute()
        }
    }

    private fun deleteAllRawPheasants(player: Player) {
        val amount = player.itemAssistant.getItemAmount(RAW_PHEASANT)
        if (amount > 0) {
            player.itemAssistant.deleteItem(RAW_PHEASANT, amount)
        }
    }
}
