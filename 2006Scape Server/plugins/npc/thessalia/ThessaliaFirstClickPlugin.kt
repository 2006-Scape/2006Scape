package plugin.npc.thessalia

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.NpcFirstClickEvent
import com.rs2.game.content.StaticItemList.FROG_MASK
import com.rs2.game.content.StaticItemList.FROG_TOKEN
import com.rs2.game.content.StaticItemList.PRINCE_LEGGINGS
import com.rs2.game.content.StaticItemList.PRINCE_TUNIC
import com.rs2.game.content.StaticItemList.PRINCESS_BLOUSE
import com.rs2.game.content.StaticItemList.PRINCESS_SKIRT
import com.rs2.game.content.StaticNpcList.THESSALIA
import com.rs2.game.players.Player
import com.rs2.util.Misc

@SubscribesTo(NpcFirstClickEvent::class)
class ThessaliaFirstClickPlugin : EventSubscriber<NpcFirstClickEvent> {

    override fun test(event: NpcFirstClickEvent) = event.npc == THESSALIA

    override fun subscribe(context: EventContext, player: Player, event: NpcFirstClickEvent) {
        player.nextChat = 0
        player.dialogueAction = 0

        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendNpcChat(
            THESSALIA,
            "Hello ${Misc.capitalize(player.playerName)}.",
            "Are you interested in buying anything?"
        ).sendOption(
            "Yes please.", {
                dialogue.clear()
                dialogue.onAction { player.shopAssistant.openShop(12) }
            },
            "No thanks.", {
                dialogue.clear()
                dialogue.sendPlayerChat("No thanks.")
            },
            "I have a frog token I would like to exchange.", {
                dialogue.clear()
                dialogue.sendOption(
                    "A frog mask please!", {
                        dialogue.clear()
                        if (player.itemAssistant.playerHasItem(FROG_TOKEN, 1)) {
                            player.itemAssistant.deleteItem(FROG_TOKEN, 1)
                            player.itemAssistant.addOrDropItem(FROG_MASK, 1)
                            dialogue.sendPlayerChat("A frog mask please!")
                        } else {
                            dialogue.sendNpcChat(THESSALIA, "You don't have any frog tokens.")
                        }
                    },
                    "A frog outfit, please!", {
                        dialogue.clear()
                        if (!player.itemAssistant.playerHasItem(FROG_TOKEN, 1)) {
                            dialogue.sendNpcChat(THESSALIA, "You don't have any frog tokens.")
                        } else if (player.playerAppearance[0] == 0) {
                            player.itemAssistant.deleteItem(FROG_TOKEN, 1)
                            player.itemAssistant.addOrDropItem(PRINCE_TUNIC, 1)
                            player.itemAssistant.addOrDropItem(PRINCE_LEGGINGS, 1)
                            dialogue.sendPlayerChat("A frog prince outfit, please!")
                        } else {
                            player.itemAssistant.deleteItem(FROG_TOKEN, 1)
                            player.itemAssistant.addOrDropItem(PRINCESS_BLOUSE, 1)
                            player.itemAssistant.addOrDropItem(PRINCESS_SKIRT, 1)
                            dialogue.sendPlayerChat("A frog princess outfit, please!")
                        }
                    }
                )
            }
        ).execute()
    }
}
