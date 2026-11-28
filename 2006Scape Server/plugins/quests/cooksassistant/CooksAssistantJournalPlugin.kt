package plugin.quests.cooksassistant

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ButtonActionEvent
import com.rs2.game.players.Player
import com.rs2.game.content.StaticItemList.BUCKET_OF_MILK
import com.rs2.game.content.StaticItemList.EGG
import com.rs2.game.content.StaticItemList.POT_OF_FLOUR

@SubscribesTo(ButtonActionEvent::class)
class CooksAssistantJournalPlugin : EventSubscriber<ButtonActionEvent> {
    override fun test(event: ButtonActionEvent) = event.button == 28165

    override fun subscribe(context: EventContext, player: Player, event: ButtonActionEvent) {
        for (id in 8144 until 8196) player.packetSender.sendString("", id)
        for (id in 12174 until 12224) player.packetSender.sendString("", id)
        for (id in 14945 until 15045) player.packetSender.sendString("", id)
        player.packetSender.sendString("@dre@Cook's Assistant", 8144)
        player.packetSender.sendString("", 8145)
        when (player.pluginData.getInt("quests.cooksassistant", "stage", 0)) {
            0 -> {
                player.packetSender.sendString("Cook's Assistant", 8144)
                player.packetSender.sendString("I can start this quest by speaking to the Cook in the", 8147)
                player.packetSender.sendString("Lumbridge Castle kitchen.", 8148)
                player.packetSender.sendString("", 8149)
                player.packetSender.sendString("There are no minimum requirements.", 8150)
            }
            1 -> {
                player.packetSender.sendString("Cook's Assistant", 8144)
                player.packetSender.sendString("@str@I've talked to the cook.", 8147)
                player.packetSender.sendString("He wants me to gather the following materials:", 8148)
                player.packetSender.sendString(if (player.itemAssistant.playerHasItem(EGG, 1)) "@str@1 egg" else "@red@1 egg", 8149)
                player.packetSender.sendString(if (player.itemAssistant.playerHasItem(BUCKET_OF_MILK, 1)) "@str@1 bucket of milk" else "@red@1 bucket of milk", 8150)
                player.packetSender.sendString(if (player.itemAssistant.playerHasItem(POT_OF_FLOUR, 1)) "@str@1 pot of flour" else "@red@1 pot of flour", 8151)
            }
            2 -> {
                player.packetSender.sendString("Cook's Assistant", 8144)
                player.packetSender.sendString("@str@I talked to the cook.", 8147)
                player.packetSender.sendString("@str@I gave the cook his items.", 8148)
                player.packetSender.sendString("I should go speak to the cook.", 8149)
            }
            3 -> {
                player.packetSender.sendString("Cook's Assistant", 8144)
                player.packetSender.sendString("@str@I talked to the cook.", 8147)
                player.packetSender.sendString("@str@I gave him his items.", 8148)
                player.packetSender.sendString("@red@     QUEST COMPLETE", 8150)
                player.packetSender.sendString("As a reward, I gained 300 Cooking Experience.", 8151)
            }
        }
        player.packetSender.showInterface(8134)
    }
}
