package plugin.game.content.randomevents

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ButtonActionEvent
import com.rs2.game.content.StaticItemList.APPLE_PIE
import com.rs2.game.content.StaticItemList.BAGUETTE
import com.rs2.game.content.StaticItemList.BREAD
import com.rs2.game.content.StaticItemList.CHOCOLATE_BAR
import com.rs2.game.content.StaticItemList.KEBAB
import com.rs2.game.content.StaticItemList.SQUARE_SANDWICH
import com.rs2.game.content.StaticItemList.TRIANGLE_SANDWICH
import com.rs2.game.content.StaticNpcList.SANDWICH_LADY
import com.rs2.game.npcs.NpcHandler
import com.rs2.game.players.Player
import com.rs2.util.Misc

@SubscribesTo(ButtonActionEvent::class)
class SandwichLadyPlugin : EventSubscriber<ButtonActionEvent> {

    private data class SandwichOption(
        val typeIndex: Int,
        val buttonId: Int,
        val itemId: Int,
        val prompt: String
    )

    companion object {
        private val OPTIONS = listOf(
            SandwichOption(0, 63013, APPLE_PIE, "Please select the pie."),
            SandwichOption(1, 63014, KEBAB, "Please select the kebab."),
            SandwichOption(2, 63015, CHOCOLATE_BAR, "Please select the chocolate."),
            SandwichOption(3, 63009, BAGUETTE, "Please select the baguette."),
            SandwichOption(4, 63010, TRIANGLE_SANDWICH, "Please select the triangle sandwich."),
            SandwichOption(5, 63011, SQUARE_SANDWICH, "Please select the square sandwich."),
            SandwichOption(6, 63012, BREAD, "Please select the bread.")
        )

        fun spawn(player: Player): Boolean {
            if (player.inWild()) return false
            val state = RandomEventSupport.state(player)
            if (RandomEventSupport.isNpcActive(player, state.sandwichNpcSlot)) {
                return false
            }
            val (spawnX, spawnY) = RandomEventSupport.findSpawnTile(player)
            val npc = NpcHandler.spawnNpcReturn(
                player,
                SANDWICH_LADY,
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
            val chosen = OPTIONS[Misc.random(OPTIONS.size - 1)]
            state.sandwichItemType = chosen.typeIndex
            state.sandwichNpcSlot = npc.npcId
            state.hasSandwichLady = false
            npc.facePlayer(player)
            npc.forceChat("Allo ${player.playerName}! Have a treat on me!")
            return true
        }

        fun openInterface(player: Player) {
            val state = RandomEventSupport.state(player)
            if (state.sandwichItemType !in OPTIONS.indices) {
                state.sandwichItemType = OPTIONS[Misc.random(OPTIONS.size - 1)].typeIndex
            }
            val chosen = OPTIONS[state.sandwichItemType]
            state.hasSandwichLady = true
            player.packetSender.sendString(" ", 16131)
            player.packetSender.sendString(chosen.prompt, 16145)
            player.packetSender.showInterface(16135)
        }

        fun isOpen(player: Player): Boolean = RandomEventSupport.state(player).hasSandwichLady
    }

    override fun test(event: ButtonActionEvent): Boolean {
        return event.button in 63009..63115
    }

    override fun subscribe(context: EventContext, player: Player, event: ButtonActionEvent) {
        val state = RandomEventSupport.state(player)
        if (!state.hasSandwichLady) {
            if (state.sandwichNpcSlot <= 0) {
                player.packetSender.sendMessage("You have improperly opened the sandwich lady interface.")
            }
            return
        }
        val option = OPTIONS.firstOrNull { it.buttonId == event.button } ?: return
        if (state.sandwichItemType == option.typeIndex) {
            player.packetSender.closeAllWindows()
            player.itemAssistant.addOrDropItem(option.itemId, 1)
            player.packetSender.sendMessage("Congratulations, you have completed the random event!")
        } else {
            player.packetSender.sendMessage("You have chosen the wrong item!")
            RandomEventSupport.failEvent(player)
        }
        if (state.sandwichNpcSlot > 0) {
            RandomEventSupport.despawnNpcSlot(state.sandwichNpcSlot)
            state.sandwichNpcSlot = -1
        }
        state.hasSandwichLady = false
        state.sandwichItemType = -1
    }
}
