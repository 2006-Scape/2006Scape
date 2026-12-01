package plugin.buttons.combat

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ButtonActionEvent
import com.rs2.game.players.Player
import org.apollo.cache.def.ItemDefinition

@SubscribesTo(ButtonActionEvent::class)
class AutocastCancelButtonPlugin : EventSubscriber<ButtonActionEvent> {
    override fun test(event: ButtonActionEvent) = event.button in CANCEL_BUTTONS

    override fun subscribe(context: EventContext, player: Player, event: ButtonActionEvent) {
        if (player.isDead) return
        val weaponId = player.playerEquipment[player.playerWeapon]
        val weaponName = if (weaponId == -1) {
            "Unarmed"
        } else {
            ItemDefinition.lookup(weaponId)?.name ?: "Unarmed"
        }
        player.itemAssistant.sendWeapon(weaponId, weaponName)
        if (!player.autocasting) {
            player.packetSender.sendFrame36(43, player.fightMode)
        }
    }

    private companion object {
        val CANCEL_BUTTONS = setOf(2004, 6161, 7212, 12101, 24017)
    }
}
