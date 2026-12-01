package plugin.quests.druidicritual

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ButtonActionEvent
import com.rs2.game.content.StaticItemList.ENCHANTED_BEAR
import com.rs2.game.content.StaticItemList.ENCHANTED_BEEF
import com.rs2.game.content.StaticItemList.ENCHANTED_CHICKEN
import com.rs2.game.content.StaticItemList.ENCHANTED_RAT
import com.rs2.game.content.quests.QuestAssistant
import com.rs2.game.players.Player
import plugin.quests.druidicritual.DruidicRitualConstants.JOURNAL_BUTTON_ID
import plugin.quests.druidicritual.DruidicRitualConstants.PLUGIN_ID
import plugin.quests.druidicritual.DruidicRitualConstants.STAGE_COMPLETE
import plugin.quests.druidicritual.DruidicRitualConstants.STAGE_ENCHANT_MEATS
import plugin.quests.druidicritual.DruidicRitualConstants.STAGE_NOT_STARTED
import plugin.quests.druidicritual.DruidicRitualConstants.STAGE_RETURN_TO_KAQEMEEX
import plugin.quests.druidicritual.DruidicRitualConstants.STAGE_TALK_TO_SANFEW

@SubscribesTo(ButtonActionEvent::class)
class DruidicRitualJournalPlugin : EventSubscriber<ButtonActionEvent> {
    override fun test(event: ButtonActionEvent) = event.button == JOURNAL_BUTTON_ID

    override fun subscribe(context: EventContext, player: Player, event: ButtonActionEvent) {
        for (id in 8144 until 8196) player.packetSender.sendString("", id)
        for (id in 12174 until 12224) player.packetSender.sendString("", id)
        for (id in 14945 until 15045) player.packetSender.sendString("", id)

        player.packetSender.sendString("@dre@Druidic Ritual", 8144)
        player.packetSender.sendString("", 8145)

        when (player.pluginData.getInt(PLUGIN_ID, QuestAssistant.STAGE_KEY, STAGE_NOT_STARTED)) {
            STAGE_NOT_STARTED -> {
                player.packetSender.sendString("I can start this quest by speaking to Kaqemeex who is", 8147)
                player.packetSender.sendString("at the stone circle north of Taverley.", 8148)
                player.packetSender.sendString("", 8149)
                player.packetSender.sendString("There are no minimum requirements.", 8150)
            }
            STAGE_TALK_TO_SANFEW -> {
                player.packetSender.sendString("@str@I have spoken to Kaqemeex.", 8147)
                player.packetSender.sendString("He asked me to speak to Sanfew in the village", 8148)
                player.packetSender.sendString("south of the stone circle.", 8149)
            }
            STAGE_ENCHANT_MEATS -> {
                player.packetSender.sendString("@str@I have spoken to Kaqemeex and Sanfew.", 8147)
                player.packetSender.sendString("Sanfew needs me to dip four raw meats in the", 8148)
                player.packetSender.sendString("Cauldron of Thunder in Taverley Dungeon:", 8149)
                player.packetSender.sendString(meatLine(player, ENCHANTED_BEEF, "Enchanted beef"), 8150)
                player.packetSender.sendString(meatLine(player, ENCHANTED_RAT, "Enchanted rat meat"), 8151)
                player.packetSender.sendString(meatLine(player, ENCHANTED_BEAR, "Enchanted bear meat"), 8152)
                player.packetSender.sendString(meatLine(player, ENCHANTED_CHICKEN, "Enchanted chicken"), 8153)
            }
            STAGE_RETURN_TO_KAQEMEEX -> {
                player.packetSender.sendString("@str@I have spoken to Kaqemeex and Sanfew.", 8147)
                player.packetSender.sendString("@str@I gave Sanfew the four enchanted meats.", 8148)
                player.packetSender.sendString("I should return to Kaqemeex at the stone circle.", 8149)
            }
            STAGE_COMPLETE -> {
                player.packetSender.sendString("@str@I helped Kaqemeex and Sanfew purify the circle.", 8147)
                player.packetSender.sendString("", 8148)
                player.packetSender.sendString("@red@     QUEST COMPLETE", 8150)
                player.packetSender.sendString("As a reward, I gained 4 Quest Points, 250 Herblore", 8151)
                player.packetSender.sendString("Experience, and access to the Herblore skill.", 8152)
            }
        }
        player.packetSender.showInterface(8134)
    }

    private fun meatLine(player: Player, itemId: Int, label: String): String {
        return if (player.itemAssistant.playerHasItem(itemId, 1)) "@str@$label" else "@red@$label"
    }
}
