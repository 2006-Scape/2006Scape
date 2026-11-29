package plugin.quests.druidicritual

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ItemOnObjectEvent
import com.rs2.game.content.StaticItemList.ENCHANTED_BEAR
import com.rs2.game.content.StaticItemList.ENCHANTED_BEEF
import com.rs2.game.content.StaticItemList.ENCHANTED_CHICKEN
import com.rs2.game.content.StaticItemList.ENCHANTED_RAT
import com.rs2.game.content.StaticItemList.RAW_BEAR_MEAT
import com.rs2.game.content.StaticItemList.RAW_BEEF
import com.rs2.game.content.StaticItemList.RAW_CHICKEN
import com.rs2.game.content.StaticItemList.RAW_RAT_MEAT
import com.rs2.game.content.StaticObjectList.CAULDRON_OF_THUNDER
import com.rs2.game.content.quests.QuestAssistant
import com.rs2.game.players.Player
import plugin.quests.druidicritual.DruidicRitualConstants.PLUGIN_ID
import plugin.quests.druidicritual.DruidicRitualConstants.STAGE_ENCHANT_MEATS
import plugin.quests.druidicritual.DruidicRitualConstants.STAGE_NOT_STARTED

@SubscribesTo(ItemOnObjectEvent::class)
class DruidicRitualCauldronPlugin : EventSubscriber<ItemOnObjectEvent> {
    override fun test(event: ItemOnObjectEvent) = event.gameObject == CAULDRON_OF_THUNDER

    override fun subscribe(context: EventContext, player: Player, event: ItemOnObjectEvent) {
        val enchanted = MEAT_CONVERSIONS[event.item]
        if (enchanted == null) {
            player.packetSender.sendMessage("Nothing interesting happens.")
            return
        }

        val stage = player.pluginData.getInt(PLUGIN_ID, QuestAssistant.STAGE_KEY, STAGE_NOT_STARTED)
        if (stage < STAGE_ENCHANT_MEATS) {
            player.packetSender.sendMessage("You have no reason to do that right now.")
            return
        }

        if (!player.itemAssistant.playerHasItem(event.item, 1)) {
            return
        }

        player.startAnimation(DIP_ANIMATION)
        player.itemAssistant.deleteItem(event.item, 1)
        player.itemAssistant.addItem(enchanted.itemId, 1)
        player.packetSender.sendMessage("You dip the ${enchanted.meatName} in the cauldron.")
    }

    private data class EnchantedMeat(val itemId: Int, val meatName: String)

    private companion object {
        const val DIP_ANIMATION = 832
        val MEAT_CONVERSIONS = mapOf(
            RAW_BEEF to EnchantedMeat(ENCHANTED_BEEF, "raw beef"),
            RAW_RAT_MEAT to EnchantedMeat(ENCHANTED_RAT, "raw rat meat"),
            RAW_BEAR_MEAT to EnchantedMeat(ENCHANTED_BEAR, "raw bear meat"),
            RAW_CHICKEN to EnchantedMeat(ENCHANTED_CHICKEN, "raw chicken")
        )
    }
}
