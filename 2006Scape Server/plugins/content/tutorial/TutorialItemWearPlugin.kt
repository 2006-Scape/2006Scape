package plugin.content.tutorial

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ItemWearEvent
import com.rs2.game.content.StaticItemList
import com.rs2.game.players.Player
import plugin.content.tutorial.TutorialConstants.SIDEBAR_COMBAT
import plugin.content.tutorial.TutorialConstants.STAGE_EQUIP_DAGGER
import plugin.content.tutorial.TutorialConstants.STAGE_EQUIP_SWORD_SHIELD
import plugin.content.tutorial.TutorialConstants.STAGE_OPEN_COMBAT_TAB
import plugin.content.tutorial.TutorialConstants.STAGE_TALK_COMBAT_SWORD_SHIELD
import plugin.content.tutorial.TutorialConstants.showTutorialChatbox

/**
 * Handles Tutorial Island equipment gating and equip-dagger/sword progression.
 */
@SubscribesTo(ItemWearEvent::class)
class TutorialItemWearPlugin : EventSubscriber<ItemWearEvent> {
    override fun subscribe(context: EventContext, player: Player, event: ItemWearEvent) {
        if (!TutorialConstants.inTutorial(player)) return
        val stage = TutorialConstants.getStage(player)
        if (stage < STAGE_EQUIP_DAGGER) {
            player.packetSender.sendMessage("You'll be told how to equip items later.")
            event.cancel()
            return
        }
        if (stage == STAGE_EQUIP_DAGGER) {
            showTutorialChatbox(
                player,
                "Clothes, armour, weapons and many other items are equipped",
                "like this. You can unequip items by clicking on the item in the",
                "worn inventory. You can close this window by clicking on the",
                "small x. Speak to the Combat Instructor to continue.",
                "You're now holding your dagger"
            )
            TutorialConstants.setStage(player, STAGE_TALK_COMBAT_SWORD_SHIELD)
        } else if (stage == STAGE_EQUIP_SWORD_SHIELD) {
            val hasSword = player.playerEquipment[player.playerWeapon] == StaticItemList.BRONZE_SWORD ||
                event.itemId == StaticItemList.BRONZE_SWORD
            val hasShield = player.playerEquipment[player.playerShield] == StaticItemList.WOODEN_SHIELD ||
                event.itemId == StaticItemList.WOODEN_SHIELD
            if (hasSword && hasShield) {
                TutorialConstants.setStage(player, STAGE_OPEN_COMBAT_TAB)
                showTutorialChatbox(
                    player,
                    "",
                    "Click on the flashing crossed swords icon to see the combat",
                    "interface.",
                    "",
                    "Combat interface"
                )
                player.packetSender.flashSideBarIcon(SIDEBAR_COMBAT)
            }
        }
    }
}
